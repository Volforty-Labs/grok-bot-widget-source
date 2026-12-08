package com.voltyinstinct.grokbotwidget

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

enum class OutState { QUEUED, SENT, FAILED }

data class OutItem(
    val id: String, val kind: String, val questionId: String?, val label: String,
    val text: String, val wake: Boolean, val createdAt: Long,
    val attempts: Int, val nextAttemptAt: Long, val state: OutState, val sentAt: Long,
) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("kind", kind).put("qid", questionId ?: JSONObject.NULL)
        .put("label", label).put("text", text).put("wake", wake).put("createdAt", createdAt).put("attempts", attempts)
        .put("next", nextAttemptAt).put("state", state.name).put("sentAt", sentAt)
    companion object {
        fun fromJson(o: JSONObject) = OutItem(o.getString("id"), o.getString("kind"), if (o.isNull("qid")) null else o.getString("qid"),
            o.optString("label"), o.getString("text"), o.getBoolean("wake"), o.getLong("createdAt"), o.getInt("attempts"),
            o.getLong("next"), OutState.valueOf(o.getString("state")), o.optLong("sentAt"))
    }
}

/** Single shared data layer for widgets and the app. Widgets only read snapshots from here. */
object Store {
    private lateinit var p: SharedPreferences
    private lateinit var appCtx: Context
    /** Bumped on every change so Compose screens recompose. */
    val rev = mutableIntStateOf(0)
    var onChanged: (() -> Unit)? = null
    private const val MIN = 60_000L

    fun init(ctx: Context) {
        if (this::p.isInitialized) return
        appCtx = ctx.applicationContext
        p = appCtx.getSharedPreferences("gbw_state", Context.MODE_PRIVATE)
        if (p.getLong("seedAt", 0L) == 0L) { p.edit().putLong("seedAt", System.currentTimeMillis()).apply(); refresh(manual = true, notify = false) }
    }

    /** Tests only: Robolectric recreates the Application per test but this object lives on. */
    fun resetForTest(ctx: Context) {
        appCtx = ctx.applicationContext
        p = appCtx.getSharedPreferences("gbw_state", Context.MODE_PRIVATE)
    }

    fun ctx(): Context = appCtx

    // settings
    fun settings(): Settings = Settings.fromJson(p.getString("settings", null))
    fun updateSettings(f: (Settings) -> Settings) {
        val old = settings(); val new = f(old)
        p.edit().putString("settings", new.toJson()).apply()
        if (old.scenario != new.scenario || old.demo != new.demo) refresh(manual = true, notify = false)
        if (old.demo != new.demo) Refresher.schedule(appCtx)
        changed()
    }

    private fun strSet(key: String): Set<String> = strList(p.getString(key, null)?.let { JSONArray(it) }).toSet()
    private fun putSet(key: String, s: Set<String>) { p.edit().putString(key, JSONArray(s.toList()).toString()).apply() }

    fun seedAt(): Long = p.getLong("seedAt", System.currentTimeMillis())

    private fun outbox(): List<OutItem> {
        val s = p.getString("outbox", null) ?: return emptyList()
        val a = JSONArray(s); return (0 until a.length()).map { OutItem.fromJson(a.getJSONObject(it)) }
    }
    private fun saveOutbox(l: List<OutItem>) { p.edit().putString("outbox", JSONArray(l.takeLast(60).map { it.toJson() }).toString()).apply() }
    fun outboxItems(): List<OutItem> = outbox().sortedByDescending { it.createdAt }

    fun isLive() = !settings().demo

    private fun liveSnapshot(s: Settings): Snapshot {
        val d = Feed.fromCache(p.getString("feedCache", null))
        val configured = ::appCtx.isInitialized && Conn.configured(appCtx)
        val st = when (p.getString("status", "OK")) { "OFFLINE" -> DataStatus.OFFLINE; "ERROR" -> DataStatus.ERROR; else -> DataStatus.OK }
        val note = when {
            !configured -> "Not connected. Add the feed link and access token in Settings."
            else -> p.getString("feedNote", "") ?: ""
        }
        val status = if (!configured) DataStatus.OFFLINE else st
        return Snapshot(
            emptyList(), null, null, emptyList(), emptySet(), emptyMap(), null,
            (d?.alerts ?: emptyList()).filter { it.id !in strSet("acked") }, d?.bots ?: emptyList(),
            emptySet(), emptySet(), status, p.getLong("refreshedAt", 0L), s.scenario,
            0,
            live = true, liveNote = note, generatedAt = d?.generatedAt ?: 0L,
            questionTotal = d?.questionTotal ?: 0, questionCounts = d?.questionCounts ?: emptyList(), usageRows = d?.usage ?: emptyList(),
        )
    }

    fun snapshot(now: Long = System.currentTimeMillis()): Snapshot {
        val s = settings(); val seed = seedAt()
        if (!s.demo) return liveSnapshot(s)
        val answered = strSet("answered")
        val cachedQ = p.getString("cacheQuestions", null)?.let { QuestionsJson.parse(it) } ?: emptyList()
        val extra = p.getString("extraQuestions", null)?.let { QuestionsJson.parse(it) } ?: emptyList()
        val qs = (cachedQ + extra).filter { it.id !in answered }.sortedByDescending { it.createdAt }
        val ob = outbox()
        val queued = ob.filter { it.kind == "answer" && it.state != OutState.SENT }.mapNotNull { it.questionId }.toSet()
        val status = when (p.getString("status", "OK")) { "OFFLINE" -> DataStatus.OFFLINE; "ERROR" -> DataStatus.ERROR; else -> DataStatus.OK }
        val empty = s.scenario == "empty"
        return Snapshot(
            qs, DemoData.volty(seed), DemoData.fund(seed),
            DemoData.reminders(), strSet("doneRem"), snoozeMap(), DemoData.usage(),
            DemoData.alerts(seed, s.scenario).filter { it.id !in strSet("acked") },
            if (empty) emptyList() else DemoData.bots(seed).filter { b -> b.questionId == null || b.questionId !in answered },
            queued, strSet("readBriefs"), status, p.getLong("refreshedAt", 0L), s.scenario,
            ob.count { it.state != OutState.SENT },
        )
    }

    private fun snoozeMap(): Map<String, Long> {
        val s = p.getString("snooze", null) ?: return emptyMap()
        val o = JSONObject(s); return o.keys().asSequence().associateWith { o.getLong(it) }
    }

    // live source
    var liveScope: CoroutineScope? = null
    fun liveReady() = !settings().demo && ::appCtx.isInitialized && Conn.configured(appCtx)

    private const val HOUR = 3_600_000L
    private const val MAX_READS_PER_HOUR = 40 // the server allows 60; stay under it

    /** Reads in the last hour, kept locally so the app never exceeds the team's limit. */
    private fun takeReadSlot(now: Long): Boolean {
        val arr = strList(p.getString("reads", null)?.let { JSONArray(it) }).mapNotNull { it.toLongOrNull() }.filter { now - it < HOUR }
        if (arr.size >= MAX_READS_PER_HOUR) return false
        p.edit().putString("reads", JSONArray((arr + now).map { it.toString() }).toString()).apply()
        return true
    }

    fun feedMessage(r: FeedResult): String = when (r) {
        is FeedResult.Ok -> "Connected"
        FeedResult.WrongToken -> "Wrong access token"
        FeedResult.NoConnection -> "No connection"
        FeedResult.BadLink -> "The feed link must start with https://"
        FeedResult.Limited -> "Read limit reached, try again later"
        is FeedResult.Other -> "The feed answered with an error (${r.code})"
    }

    /** Blocking live refresh. Returns the result so Settings can show it. Never touches demo data. */
    fun refreshLiveBlocking(now: Long = System.currentTimeMillis()): FeedResult? {
        if (!::appCtx.isInitialized || !Conn.configured(appCtx)) {
            p.edit().putString("status", "OFFLINE").putString("feedNote", "Not connected").apply(); return null
        }
        if (!takeReadSlot(now)) {
            p.edit().putString("feedNote", feedMessage(FeedResult.Limited)).apply(); return FeedResult.Limited
        }
        val r = FeedClient.fetch(Conn.url(appCtx), Conn.token(appCtx))
        val e = p.edit()
        when (r) {
            is FeedResult.Ok -> e.putString("status", "OK").putLong("refreshedAt", now).putString("feedCache", Feed.toCache(r.data)).putString("feedNote", "")
            FeedResult.NoConnection -> e.putString("status", "OFFLINE").putString("feedNote", feedMessage(r))
            else -> e.putString("status", "ERROR").putString("feedNote", feedMessage(r))
        }
        e.apply()
        return r
    }

    /** Refresh when the last good read is older than 15 minutes (live mode only). */
    fun refreshIfDue(now: Long = System.currentTimeMillis()) {
        if (!isLive() || !liveReady()) return
        if (now - p.getLong("refreshedAt", 0L) < 15 * MIN) return
        refresh(manual = false)
    }

    /** For the Settings Test connection button: tries the typed values without saving them. */
    fun testConnection(url: String, token: String): String {
        if (url.isBlank() || token.isBlank()) return "Add the feed link and the access token first"
        return feedMessage(FeedClient.fetch(url.trim(), token.trim()))
    }

    // refresh
    fun refresh(manual: Boolean, notify: Boolean = true) {
        if (isLive()) {
            val sc = liveScope
            if (sc != null) sc.launch(Dispatchers.IO) { refreshLiveBlocking(); withContext(Dispatchers.Main) { changed() } }
            else runBlocking(Dispatchers.IO) { refreshLiveBlocking() }
            if (notify && sc == null) changed()
            return
        }
        val s = settings(); val now = System.currentTimeMillis()
        when (s.scenario) {
            "offline" -> p.edit().putString("status", "OFFLINE").apply()
            "error" -> p.edit().putString("status", "ERROR").apply()
            else -> {
                p.edit().putString("status", "OK").putLong("refreshedAt", now)
                    .putString("cacheQuestions", QuestionsJson.write(DemoData.questions(seedAt(), s.scenario))).apply()
            }
        }
        if (s.scenario == "normal" || s.scenario == "busy" || s.scenario == "empty") processOutbox(now)
        Log.d("GBW", "refresh manual=$manual scenario=${s.scenario}")
        if (notify) changed()
    }

    fun isStale(now: Long = System.currentTimeMillis()): Boolean {
        val s = settings(); val last = p.getLong("refreshedAt", 0L)
        val window = (if (s.demo) (if (s.refreshMin == 0) 24 * 60 else s.refreshMin) else 15) * MIN * 2
        return now - last > window
    }

    // outbox
    private fun deliver(item: OutItem): Boolean {
        return when (settings().scenario) {
            "offline", "error" -> false
            else -> true // demo source: accepts everything
        }
    }

    fun processOutbox(now: Long = System.currentTimeMillis()) {
        if (isLive()) return // feed is read-only: notes and answers stay on the phone, never sent
        val list = outbox().toMutableList(); var changed = false
        for (i in list.indices) {
            val it = list[i]
            if (it.state != OutState.QUEUED || it.nextAttemptAt > now) continue
            if (deliver(it)) {
                list[i] = it.copy(state = OutState.SENT, sentAt = now); changed = true
                if (it.kind == "answer" && it.questionId != null) putSet("answered", strSet("answered") + it.questionId)
                Log.d("GBW", "sent ${it.kind} q=${it.questionId}")
            } else {
                val a = it.attempts + 1
                list[i] = it.copy(attempts = a, nextAttemptAt = now + Backoff.delayMs(a), state = if (a >= 8) OutState.FAILED else OutState.QUEUED); changed = true
            }
        }
        if (changed) saveOutbox(list)
    }

    fun retryNow(id: String) {
        saveOutbox(outbox().map { if (it.id == id && it.state != OutState.SENT) it.copy(state = OutState.QUEUED, nextAttemptAt = 0L, attempts = 0) else it })
        processOutbox(); changed()
    }
    fun discard(id: String) { saveOutbox(outbox().filter { !(it.id == id && it.state != OutState.SENT) }); changed() }
    fun clearSent() { saveOutbox(outbox().filter { it.state != OutState.SENT }); changed() }

    fun submitAnswer(q: Question, answer: String, wake: Boolean) {
        if (answer.isBlank()) return
        val now = System.currentTimeMillis()
        saveOutbox(outbox() + OutItem(UUID.randomUUID().toString(), "answer", q.id, q.text, answer.trim(), wake, now, 0, 0L, OutState.QUEUED, 0L))
        setDraft("answer:${q.id}", "")
        processOutbox(now); changed()
    }

    fun submitNote(text: String, wake: Boolean, target: String = "Everyone") {
        if (text.isBlank()) return
        val now = System.currentTimeMillis()
        saveOutbox(outbox() + OutItem(UUID.randomUUID().toString(), "note", null, target, text.trim(), wake, now, 0, 0L, OutState.QUEUED, 0L))
        setDraft("note", "")
        processOutbox(now); changed()
    }

    // drafts survive process death
    fun draft(key: String): String = p.getString("draft:$key", "") ?: ""
    fun setDraft(key: String, v: String) { p.edit().putString("draft:$key", v).apply() }

    // local state
    fun toggleReminder(id: String) {
        val d = strSet("doneRem"); putSet("doneRem", if (id in d) d - id else d + id); changed()
    }
    fun snooze(id: String, forMin: Int = 60) {
        val m = snoozeMap().toMutableMap(); m[id] = System.currentTimeMillis() + forMin * MIN
        p.edit().putString("snooze", JSONObject(m as Map<*, *>).toString()).apply(); changed()
    }
    fun ack(id: String) { putSet("acked", strSet("acked") + id); changed() }
    fun markRead(id: String, read: Boolean = true) { val s = strSet("readBriefs"); putSet("readBriefs", if (read) s + id else s - id); changed() }

    fun simulateNewQuestion() {
        val extras = (p.getString("extraQuestions", null)?.let { QuestionsJson.parse(it) } ?: emptyList()).toMutableList()
        val n = extras.size + 1
        extras += Question("q_new_$n", listOf("Research assistant", "Copi", "Ops bot", "Volty")[n % 4],
            listOf("A new source landed. Add it to the report?", "Rebalance now or wait for the open?", "Should I rebook the 4pm sync?")[n % 3],
            if (n % 2 == 1) listOf("Yes", "No", "Later") else emptyList(), System.currentTimeMillis())
        p.edit().putString("extraQuestions", QuestionsJson.write(extras)).apply(); changed()
    }

    fun resetDemo() {
        p.edit().remove("answered").remove("acked").remove("doneRem").remove("snooze").remove("readBriefs").remove("outbox")
            .remove("extraQuestions").putLong("seedAt", System.currentTimeMillis()).apply()
        refresh(manual = true, notify = false); changed()
    }

    fun currentWakeStart(): Boolean {
        val s = settings(); val c = Calendar.getInstance()
        return NightGuard.startingWake(s.wakeDefault, s.nightGuard, c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE), s.nightStart, s.nightEnd)
    }

    // per-widget-instance state
    private val ws get() = appCtx.getSharedPreferences("gbw_widgets", Context.MODE_PRIVATE)
    fun widgetTab(id: Int, fallback: Tab): Tab = Tab.fromKey(ws.getString("w$id.tab", fallback.key))
    fun setWidgetTab(id: Int, t: Tab) { ws.edit().putString("w$id.tab", t.key).apply() }
    fun pending(id: Int): Triple<String, String, Boolean>? {
        val q = ws.getString("w$id.pq", null) ?: return null
        return Triple(q, ws.getString("w$id.po", "") ?: "", ws.getBoolean("w$id.pw", false))
    }
    fun setPending(id: Int, q: String?, option: String = "", wake: Boolean = false) {
        ws.edit().apply { if (q == null) { remove("w$id.pq"); remove("w$id.po"); remove("w$id.pw") } else { putString("w$id.pq", q); putString("w$id.po", option); putBoolean("w$id.pw", wake) } }.apply()
    }
    fun expanded(id: Int): String? = ws.getString("w$id.sel", null)
    fun setExpanded(id: Int, q: String?) { ws.edit().apply { if (q == null) remove("w$id.sel") else putString("w$id.sel", q) }.apply() }
    fun forgetWidget(id: Int) { ws.edit().remove("w$id.tab").remove("w$id.pq").remove("w$id.po").remove("w$id.pw").remove("w$id.sel").apply() }

    fun changed() { rev.intValue++; onChanged?.invoke() }
}
