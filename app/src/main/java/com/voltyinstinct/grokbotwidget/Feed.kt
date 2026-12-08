package com.voltyinstinct.grokbotwidget

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Parsed read-only team feed. Keys are matched loosely; unknown keys are ignored. */
data class FeedData(
    val generatedAt: Long,
    val bots: List<Bot>,
    val alerts: List<Alert>,
    val usage: List<Pair<String, Int>>,
    val questionTotal: Int,
    val questionCounts: List<Pair<String, Int>>,
)

object Feed {
    private fun arrays(o: JSONObject, pred: (String) -> Boolean): JSONArray? =
        o.keys().asSequence().filter(pred).mapNotNull { o.optJSONArray(it) }.firstOrNull()

    private fun rows(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }

    fun botState(s: String): BotState {
        val l = s.lowercase()
        return when {
            listOf("stuck", "error", "fail", "stall", "down", "crash").any { l.contains(it) } -> BotState.STUCK
            listOf("wait", "blocked", "need", "paused", "idle").any { l.contains(it) } -> BotState.WAITING
            else -> BotState.WORKING
        }
    }

    fun parse(json: String): FeedData {
        val o = JSONObject(json)
        val gen = Iso.parse(o.optString("generated_at", o.optString("generatedAt", "")))
        val statusArr = arrays(o) { it.lowercase().endsWith("status") }
        val bots = rows(statusArr).mapIndexed { i, r ->
            val title = r.optString("title", "Team member ${i + 1}")
            val state = r.optString("state", "")
            Bot("b_$title", title, botState(state), state.ifBlank { "no state" }, Iso.parse(r.optString("last_run", "")))
        }
        val alerts = rows(o.optJSONArray("alerts")).mapIndexed { i, r ->
            val sev = r.optString("severity", "")
            val line = r.optString("line", "")
            val member = r.keys().asSequence().filter { it !in setOf("severity", "line", "id", "time", "at", "created_at") }
                .mapNotNull { k -> r.optString(k, "").takeIf { it.isNotBlank() && r.opt(k) is String } }.firstOrNull() ?: ""
            Alert("a_${i}_${line.hashCode()}", line.ifBlank { "Alert" }, listOf(sev, member).filter { it.isNotBlank() }.joinToString(" · "), gen)
        }
        val usage = rows(arrays(o) { it.lowercase().contains("usage") }).map { Pair(it.optString("label", ""), it.optInt("pct", 0)) }
        val byArr = arrays(o) { it.startsWith("by_") }
        val counts = rows(byArr).map { Pair(it.optString("title", ""), it.optInt("count", 0)) }
        var total = -1
        val q = o.opt("questions")
        if (q is Number) total = q.toInt()
        else if (q is JSONObject) total = q.optInt("total", q.optInt("count", -1))
        if (total < 0) total = o.keys().asSequence().filter { it.lowercase().contains("question") && o.opt(it) is Number }.map { o.optInt(it) }.firstOrNull() ?: -1
        if (total < 0) total = counts.sumOf { it.second }
        return FeedData(gen, bots, alerts, usage, total, counts)
    }

    fun toCache(d: FeedData): String = JSONObject()
        .put("generated_at", if (d.generatedAt > 0) Iso.format(d.generatedAt) else "")
        .put("bots", JSONArray(d.bots.map { JSONObject().put("t", it.name).put("s", it.state.name).put("d", it.detail).put("l", it.lastActive) }))
        .put("alerts", JSONArray(d.alerts.map { JSONObject().put("id", it.id).put("t", it.title).put("r", it.reason) }))
        .put("usage", JSONArray(d.usage.map { JSONObject().put("label", it.first).put("pct", it.second) }))
        .put("total", d.questionTotal)
        .put("counts", JSONArray(d.questionCounts.map { JSONObject().put("title", it.first).put("count", it.second) })).toString()

    fun fromCache(s: String?): FeedData? = try {
        if (s == null) null else {
            val o = JSONObject(s)
            val gen = Iso.parse(o.optString("generated_at"))
            FeedData(gen,
                rows(o.optJSONArray("bots")).map { Bot("b_" + it.optString("t"), it.optString("t"), BotState.valueOf(it.optString("s", "WORKING")), it.optString("d"), it.optLong("l")) },
                rows(o.optJSONArray("alerts")).map { Alert(it.optString("id"), it.optString("t"), it.optString("r"), gen) },
                rows(o.optJSONArray("usage")).map { Pair(it.optString("label"), it.optInt("pct")) },
                o.optInt("total"), rows(o.optJSONArray("counts")).map { Pair(it.optString("title"), it.optInt("count")) })
        }
    } catch (e: Exception) { null }
}

sealed class FeedResult {
    data class Ok(val data: FeedData) : FeedResult()
    object WrongToken : FeedResult()
    object NoConnection : FeedResult()
    object BadLink : FeedResult()
    object Limited : FeedResult()
    data class Other(val code: Int) : FeedResult()
}

object FeedClient {
    /** GET of the exact saved link, nothing appended, https only, no redirects, Bearer token. Blocking. */
    fun fetch(url: String, token: String): FeedResult {
        if (!url.startsWith("https://")) return FeedResult.BadLink
        return try {
            val h = URL(url).openConnection() as HttpURLConnection
            h.requestMethod = "GET"; h.connectTimeout = 8000; h.readTimeout = 10000; h.instanceFollowRedirects = false
            h.setRequestProperty("Authorization", "Bearer $token")
            h.setRequestProperty("Accept", "application/json")
            val code = h.responseCode
            when {
                code == 401 || code == 403 -> FeedResult.WrongToken
                code == 429 -> FeedResult.Limited
                code in 200..299 -> {
                    val body = h.inputStream.bufferedReader().readText()
                    try { FeedResult.Ok(Feed.parse(body)) } catch (e: Exception) { FeedResult.Other(-1) }
                }
                else -> FeedResult.Other(code)
            }
        } catch (e: Exception) { FeedResult.NoConnection }
    }
}
