package com.voltyinstinct.grokbotwidget

import org.json.JSONArray
import org.json.JSONObject

enum class Tab(val key: String, val title: String, val short: String, val icon: Int) {
    QUESTIONS("questions", "Waiting questions", "Questions", R.drawable.ic_questions),
    VOLTY("volty", "Volty morning brief", "Volty", R.drawable.ic_brief),
    FUND("fund", "Fund morning brief", "Fund", R.drawable.ic_fund),
    REMINDERS("reminders", "Today's reminders", "Reminders", R.drawable.ic_reminders),
    USAGE("usage", "Usage", "Usage", R.drawable.ic_usage),
    NOTES("notes", "Quick notes", "Notes", R.drawable.ic_note),
    ALERTS("alerts", "Alerts", "Alerts", R.drawable.ic_alert),
    BOTS("bots", "Bot status", "Bots", R.drawable.ic_bot);

    companion object {
        fun fromKey(k: String?): Tab = values().firstOrNull { it.key == k } ?: QUESTIONS
    }
}

data class Question(
    val id: String, val from: String, val text: String,
    val options: List<String>, val createdAt: Long,
)

data class Brief(
    val id: String, val title: String, val author: String, val createdAt: Long,
    val headline: String, val highlights: List<String>,
    val numbers: List<Pair<String, String>>, val body: String,
)

data class Reminder(val id: String, val title: String, val minuteOfDay: Int?, val detail: String = "")

data class Usage(
    val planName: String, val planUsedPct: Int, val planResetDays: Int,
    val tokensUsedK: Int, val tokensCapK: Int, val tokensResetDays: Int,
    val dailyTokensK: List<Int>,
)

data class Alert(val id: String, val title: String, val reason: String, val createdAt: Long)

enum class BotState { WORKING, WAITING, STUCK }

data class Bot(
    val id: String, val name: String, val state: BotState, val detail: String,
    val lastActive: Long, val questionId: String? = null,
)

enum class DataStatus { OK, OFFLINE, ERROR }

data class Snapshot(
    val questions: List<Question>,
    val volty: Brief?, val fund: Brief?,
    val reminders: List<Reminder>, val doneReminders: Set<String>,
    val snoozed: Map<String, Long>,
    val usage: Usage?, val alerts: List<Alert>, val bots: List<Bot>,
    val queuedQuestionIds: Set<String>,
    val readBriefs: Set<String>,
    val status: DataStatus, val refreshedAt: Long, val scenario: String,
    val unsent: Int,
    val live: Boolean = false, val liveNote: String = "", val generatedAt: Long = 0L,
    val questionTotal: Int = 0, val questionCounts: List<Pair<String, Int>> = emptyList(),
    val usageRows: List<Pair<String, Int>> = emptyList(),
)

/** Wire format of GET /questions, kept stable. The same parser would serve a live source later. */
object QuestionsJson {
    fun parse(json: String): List<Question> {
        val arr = JSONObject(json).optJSONArray("questions") ?: JSONArray()
        val out = ArrayList<Question>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val opts = ArrayList<String>()
            o.optJSONArray("options")?.let { a -> for (j in 0 until a.length()) opts += a.getString(j) }
            out += Question(o.getString("id"), o.optString("from", "Assistant"), o.getString("text"), opts, Iso.parse(o.optString("created_at")))
        }
        return out.sortedByDescending { it.createdAt }
    }

    fun write(list: List<Question>): String {
        val arr = JSONArray()
        list.forEach { q ->
            arr.put(JSONObject().put("id", q.id).put("from", q.from).put("text", q.text)
                .put("options", JSONArray(q.options)).put("created_at", Iso.format(q.createdAt)))
        }
        return JSONObject().put("questions", arr).toString()
    }
}

/** Body of POST /questions/{id}/answers. The id is only in the path. wake is required. */
object AnswerJson {
    fun body(answer: String, wake: Boolean): String = JSONObject().put("answer", answer).put("wake", wake).toString()
}

object Iso {
    private fun f(p: String) = java.text.SimpleDateFormat(p, java.util.Locale.US)
    fun format(ms: Long): String = f("yyyy-MM-dd'T'HH:mm:ss'Z'").apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(ms))
    /** Accepts Z, +02:00 and +0200 offsets, with or without fractional seconds. */
    fun parse(s0: String): Long {
        val s = s0.trim().replace(Regex("\\.\\d+"), "")
        if (s.isEmpty()) return 0L
        for (p in listOf("yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ssZ")) {
            try { f(p).parse(s)?.time?.let { return it } } catch (e: Exception) { }
        }
        return 0L
    }
}
