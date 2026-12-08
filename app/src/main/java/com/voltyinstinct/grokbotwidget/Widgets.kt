package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import java.util.Calendar

enum class SizeCls { COMPACT, TALL, MEDIUM, LARGE }

/** Everything a widget draw needs, resolved once per composition. */
class WD(
    val ctx: Context, val key: String, val cls: SizeCls, val s: Settings, val cfg: WidgetCfg,
    val snap: Snapshot, val widgetId: Int, val light: ColorScheme, val dark: ColorScheme,
) {
    val k = Themer.scale(s.density)
    val pad = (14 * Themer.padScale(s.density)).dp
    val gap = (8 * Themer.padScale(s.density)).dp
    val radius = s.radius.dp
    val inner = (s.radius * 0.7f).coerceAtLeast(8f).dp
    val a = s.alpha / 100f
    val glass = cfg.style == "glass"; val flat = cfg.style == "flat"; val minimal = cfg.style == "minimal"
    val bgAlpha = if (glass) a * 0.6f else a
    val ff = when (s.font) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }
    val now = System.currentTimeMillis()
    private fun cp(f: (ColorScheme) -> Color, alpha: Float = 1f) = ColorProvider(f(light).copy(alpha = alpha), f(dark).copy(alpha = alpha))
    val bg = cp({ it.surface }, bgAlpha)
    val card = if (flat || minimal) cp({ it.surface }, 0f) else cp({ it.surfaceContainer }, if (glass) a * 0.55f else a)
    val cardHi = cp({ it.primaryContainer }, if (glass) a * 0.7f else a)
    val ink = cp({ it.onSurface }); val muted = cp({ it.onSurfaceVariant })
    val primary = cp({ it.primary }); val onPrimary = cp({ it.onPrimary })
    val chip = cp({ it.secondaryContainer }, a.coerceAtLeast(0.6f)); val onChip = cp({ it.onSecondaryContainer })
    val err = cp({ it.error }); val errBg = cp({ it.errorContainer }, a); val onErrBg = cp({ it.onErrorContainer })
    val onHi = cp({ it.onPrimaryContainer })
    fun text(size: Float, color: ColorProvider = ink, bold: Boolean = false, align: TextAlign? = null) =
        TextStyle(color = color, fontSize = (size * k).sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = ff, textAlign = align)
    fun rows(tabDefault: Int, tall: Int = tabDefault): Int {
        val auto = when (cls) { SizeCls.COMPACT -> 1; SizeCls.TALL -> tall; SizeCls.MEDIUM -> tabDefault; SizeCls.LARGE -> tabDefault + 2 }
        return if (cfg.maxRows > 0) minOf(cfg.maxRows, auto.coerceAtLeast(1)).coerceAtLeast(1) else auto
    }
}

fun openApp(route: String, qid: String? = null, prefill: String? = null): Action {
    // Glance turns action parameters into intent extras, keyed by the parameter name.
    val pairs = mutableListOf<androidx.glance.action.ActionParameters.Pair<*>>(
        androidx.glance.action.ActionParameters.Key<String>("route") to route)
    if (qid != null) pairs.add(androidx.glance.action.ActionParameters.Key<String>("qid") to qid)
    if (prefill != null) pairs.add(androidx.glance.action.ActionParameters.Key<String>("prefill") to prefill)
    return actionStartActivity(android.content.Intent().setClassName("com.voltyinstinct.grokbotwidget", "com.voltyinstinct.grokbotwidget.MainActivity"), actionParametersOf(*pairs.toTypedArray()))
}

class GbwWidget(private val key: String) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(250.dp, 110.dp), DpSize(250.dp, 250.dp), DpSize(330.dp, 250.dp), DpSize(440.dp, 330.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Store.init(context)
        val wid = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val size = LocalSize.current
            val cls = when { size.width >= 400.dp -> SizeCls.LARGE; size.width >= 300.dp -> SizeCls.MEDIUM; size.height >= 180.dp -> SizeCls.TALL; else -> SizeCls.COMPACT }
            val s = Store.settings(); val snap = Store.snapshot(); val cfg = s.widget(key)
            val (l, d) = Themer.schemes(context, s, cfg.accent)
            Render(WD(context, key, cls, s, cfg, snap, wid, l, d))
        }
    }

    @Composable
    private fun Render(d: WD) {
        val all = d.key == "all"
        val tabs = d.s.orderedTabs()
        val tab: Tab? = if (all) tabs.let { t -> if (t.isEmpty()) null else Store.widgetTab(d.widgetId, Tab.fromKey(d.cfg.defaultTab)).let { if (it in t) it else t.first() } }
        else Tab.fromKey(d.key).takeIf { d.s.enabled(it) }
        Column(GlanceModifier.fillMaxSize().background(d.bg).cornerRadius(d.radius).padding(d.pad)) {
            if (tab == null) { Disabled(d); return@Column }
            val showHeader = d.cfg.showHeader && !d.minimal
            if (showHeader) Header(d, tab, all, tabs)
            if (all && !d.minimal && d.cfg.chipMode != "hidden" && (d.cls == SizeCls.MEDIUM || d.cls == SizeCls.LARGE)) { Spacer(GlanceModifier.height(d.gap)); ChipBar(d, tab, tabs) }
            if (all && !d.minimal && (d.cls == SizeCls.TALL) && tabs.size > 1) { Spacer(GlanceModifier.height(4.dp)); Dots(d, tab, tabs) }
            Spacer(GlanceModifier.height(d.gap))
            Box(GlanceModifier.defaultWeight().fillMaxWidth()) { Body(d, tab) }
            Footer(d)
        }
    }

    @Composable
    private fun Disabled(d: WD) {
        Column(GlanceModifier.fillMaxSize().clickable(openApp("settings")), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("This tab is turned off", style = d.text(14f, bold = true))
            Text("Tap to open settings", style = d.text(12f, d.muted))
        }
    }

    @Composable
    private fun Header(d: WD, tab: Tab, all: Boolean, tabs: List<Tab>) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (all && tabs.size > 1) IconBtn(d, R.drawable.ic_chev_l, "Previous tab", actionRunCallback<SwitchTabAction>(actionParametersOf(K.DIR to -1)))
            Row(GlanceModifier.defaultWeight().clickable(openApp(Dest.forTab(tab).name.lowercase().let { if (tab == Tab.VOLTY || tab == Tab.FUND) tab.key else it })), verticalAlignment = Alignment.CenterVertically) {
                if (all && tabs.size > 1) Spacer(GlanceModifier.width(4.dp))
                Image(ImageProvider(tab.icon), tab.title, GlanceModifier.size((18 * d.k).dp), colorFilter = ColorFilter.tint(d.primary))
                Spacer(GlanceModifier.width(6.dp))
                Text(if (d.cls == SizeCls.COMPACT || d.cls == SizeCls.TALL) tab.short else tab.title, style = d.text(13f, d.primary, true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
            }
            val c = headerCount(d, tab)
            if (c != null) Text(c, style = d.text(13f, if (tab == Tab.ALERTS && d.snap.alerts.isNotEmpty()) d.err else d.ink, true), modifier = GlanceModifier.padding(horizontal = 6.dp))
            if (all && tabs.size > 1) IconBtn(d, R.drawable.ic_chev_r, "Next tab", actionRunCallback<SwitchTabAction>(actionParametersOf(K.DIR to 1)))
        }
    }

    private fun headerCount(d: WD, tab: Tab): String? = when {
        d.snap.status != DataStatus.OK && d.cls == SizeCls.COMPACT -> if (d.snap.status == DataStatus.OFFLINE) "offline" else "error"
        else -> tabCount(tab, d.snap)
    }

    @Composable
    private fun IconBtn(d: WD, res: Int, desc: String, action: Action) {
        Box(GlanceModifier.size(36.dp).clickable(action), contentAlignment = Alignment.Center) {
            Image(ImageProvider(res), desc, GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(d.muted))
        }
    }

    @Composable
    private fun Dots(d: WD, active: Tab, tabs: List<Tab>) {
        Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            tabs.forEach { t -> Text(if (t == active) "●" else "○", style = d.text(9f, if (t == active) d.primary else d.muted), modifier = GlanceModifier.padding(horizontal = 2.dp)) }
        }
    }

    @Composable
    private fun ChipBar(d: WD, active: Tab, tabs: List<Tab>) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { t ->
                val on = t == active
                val label = d.cfg.chipMode == "labels" && on && d.cls == SizeCls.LARGE
                val bgc = if (on) d.primary else d.chip
                Row(GlanceModifier.padding(end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(GlanceModifier.height(30.dp).background(bgc).cornerRadius(15.dp).padding(horizontal = if (label) 10.dp else 8.dp).clickable(actionRunCallback<SwitchTabAction>(actionParametersOf(K.TAB to t.key))), verticalAlignment = Alignment.CenterVertically) {
                        Image(ImageProvider(t.icon), t.title, GlanceModifier.size(16.dp), colorFilter = ColorFilter.tint(if (on) d.onPrimary else d.onChip))
                        if (label) { Spacer(GlanceModifier.width(5.dp)); Text(t.short, style = d.text(12f, d.onPrimary, true), maxLines = 1) }
                        if (!on && t == Tab.ALERTS && d.snap.alerts.isNotEmpty()) { Spacer(GlanceModifier.width(3.dp)); Text("${d.snap.alerts.size}", style = d.text(10f, d.err, true)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Footer(d: WD) {
        if (d.cls == SizeCls.COMPACT) return
        val msg = when {
            d.snap.status == DataStatus.OFFLINE -> "Offline. Showing saved data."
            d.snap.status == DataStatus.ERROR -> "Could not refresh. Showing saved data."
            d.s.staleHint && Store.isStale(d.now) -> "Updated ${RelTime.relative(d.now, d.snap.refreshedAt)}"
            d.snap.unsent > 0 -> "${d.snap.unsent} waiting to send"
            else -> null
        } ?: return
        Text(msg, style = d.text(10f, if (d.snap.status == DataStatus.ERROR) d.err else d.muted), modifier = GlanceModifier.padding(top = 4.dp), maxLines = 1)
    }

    // ---------- bodies ----------
    @Composable
    private fun Body(d: WD, tab: Tab) {
        if (d.snap.live && tab in listOf(Tab.QUESTIONS, Tab.VOLTY, Tab.FUND, Tab.REMINDERS, Tab.USAGE)) { LiveBody(d, tab); return }
        when (tab) {
            Tab.QUESTIONS -> QuestionsBody(d)
            Tab.VOLTY, Tab.FUND -> BriefBody(d, tab)
            Tab.REMINDERS -> RemindersBody(d)
            Tab.USAGE -> UsageBody(d)
            Tab.NOTES -> NotesBody(d)
            Tab.ALERTS -> AlertsBody(d)
            Tab.BOTS -> BotsBody(d)
        }
    }

    @Composable
    private fun LiveBody(d: WD, tab: Tab) {
        val sn = d.snap
        when (tab) {
            Tab.QUESTIONS -> Card(d, false, openApp("questions")) {
                Text("${sn.questionTotal} waiting", style = d.text(18f, d.primary, true), maxLines = 1)
                if (d.cls != SizeCls.COMPACT) sn.questionCounts.take(d.rows(3, 2)).forEach { Text("${it.first}  ${it.second}", style = d.text(12f, d.ink), maxLines = 1) }
            }
            Tab.USAGE -> if (sn.usageRows.isEmpty()) Empty(d, "No usage data yet") else Card(d, false, openApp("usage")) {
                sn.usageRows.take(if (d.cls == SizeCls.COMPACT) 1 else d.rows(4, 3)).forEach { (l, p) ->
                    Text("$l  $p%", style = d.text(12f, d.ink, true), maxLines = 1); Bar(d, p / 100f, p >= 90)
                    Spacer(GlanceModifier.height(4.dp))
                }
            }
            else -> Empty(d, "Coming later")
        }
    }

    @Composable
    private fun Pill(d: WD, label: String, primary: Boolean, action: Action, modifier: GlanceModifier = GlanceModifier) {
        Box(modifier.height(34.dp).background(if (primary) d.primary else d.chip).cornerRadius(17.dp).padding(horizontal = 14.dp).clickable(action), contentAlignment = Alignment.Center) {
            Text(label, style = d.text(12f, if (primary) d.onPrimary else d.onChip, true), maxLines = 1)
        }
    }

    @Composable
    private fun Empty(d: WD, title: String, sub: String? = null) {
        Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = d.text(14f, d.ink, true, TextAlign.Center))
            if (sub != null && d.cls != SizeCls.COMPACT) Text(sub, style = d.text(11f, d.muted, false, TextAlign.Center))
        }
    }

    @Composable
    private fun Card(d: WD, hi: Boolean = false, action: Action? = null, content: @Composable () -> Unit) {
        val m = GlanceModifier.fillMaxWidth().background(if (hi) d.cardHi else d.card).cornerRadius(d.inner).padding(d.gap + 2.dp)
        Column(if (action != null) m.clickable(action) else m) { content() }
    }

    // Questions
    @Composable
    private fun QuestionsBody(d: WD) {
        val qs = d.snap.questions
        if (qs.isEmpty()) { Empty(d, "No questions are waiting.", "Nice and quiet."); return }
        val pending = Store.pending(d.widgetId)
        when (d.cls) {
            SizeCls.COMPACT -> QuestionCard(d, qs.first(), pending, withOptions = false, lines = 2)
            SizeCls.TALL -> Column { qs.take(d.rows(2)).forEachIndexed { i, q -> if (i > 0) Spacer(GlanceModifier.height(d.gap)); QuestionCard(d, q, pending, withOptions = i == 0, lines = 2) } }
            SizeCls.MEDIUM -> Column {
                qs.take(d.rows(2)).forEachIndexed { i, q -> if (i > 0) Spacer(GlanceModifier.height(d.gap)); QuestionCard(d, q, pending, withOptions = i == 0, lines = if (i == 0) 2 else 1) }
            }
            SizeCls.LARGE -> {
                val selId = Store.expanded(d.widgetId)?.takeIf { id -> qs.any { it.id == id } } ?: qs.first().id
                val sel = qs.first { it.id == selId }
                Row(GlanceModifier.fillMaxSize()) {
                    Column(GlanceModifier.width(170.dp)) {
                        qs.take(d.rows(3)).forEach { q ->
                            val on = q.id == selId
                            Column(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                Column(GlanceModifier.fillMaxWidth().background(if (on) d.cardHi else d.card).cornerRadius(d.inner).padding(8.dp).clickable(actionRunCallback<SelectQuestionAction>(actionParametersOf(K.QID to q.id)))) {
                                    Text(q.from + " · " + fmtTime(d.s, d.now, q.createdAt), style = d.text(10f, if (on) d.onHi else d.muted), maxLines = 1)
                                    Text(q.text, style = d.text(12f, if (on) d.onHi else d.ink, true), maxLines = 2)
                                }
                            }
                        }
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Column(GlanceModifier.defaultWeight().fillMaxHeight()) { QuestionCard(d, sel, pending, withOptions = true, lines = 6, hi = true) }
                }
            }
        }
    }

    @Composable
    private fun QuestionCard(d: WD, q: Question, pending: Triple<String, String, Boolean>?, withOptions: Boolean, lines: Int, hi: Boolean = false) {
        val mine = pending?.takeIf { it.first == q.id }
        val queued = q.id in d.snap.queuedQuestionIds
        Card(d, hi, openApp("questions", q.id)) {
            Text(q.from + " · " + fmtTime(d.s, d.now, q.createdAt), style = d.text(10f, if (hi) d.onHi else d.muted), maxLines = 1)
            Text(q.text, style = d.text(13f, if (hi) d.onHi else d.ink, true), maxLines = lines)
            if (queued) Text("Answer queued, will retry", style = d.text(10f, d.primary, true))
            else if (mine != null) {
                Spacer(GlanceModifier.height(6.dp))
                Text("Send \"${mine.second}\"?", style = d.text(12f, if (hi) d.onHi else d.ink, true), maxLines = 1)
                Spacer(GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val wakeFirst = mine.third
                    Pill(d, if (wakeFirst) "Send + wake" else "Send quietly", true, actionRunCallback<ConfirmSendAction>(actionParametersOf(K.WAKE to wakeFirst)))
                    Spacer(GlanceModifier.width(6.dp))
                    Pill(d, if (wakeFirst) "Quiet" else "Wake", false, actionRunCallback<ConfirmSendAction>(actionParametersOf(K.WAKE to !wakeFirst)))
                    Spacer(GlanceModifier.width(6.dp))
                    Pill(d, "Cancel", false, actionRunCallback<CancelPendingAction>())
                }
            } else if (withOptions) {
                Spacer(GlanceModifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val limit = if (d.cls == SizeCls.TALL) 2 else 3
                    q.options.take(limit).forEach { o ->
                        Pill(d, o, false, actionRunCallback<SelectOptionAction>(actionParametersOf(K.QID to q.id, K.OPT to o)), GlanceModifier.padding(end = 6.dp))
                    }
                    Pill(d, if (q.options.isEmpty()) "Answer" else "Write", q.options.isEmpty(), openApp("questions", q.id))
                }
            }
        }
    }

    // Briefs
    @Composable
    private fun BriefBody(d: WD, tab: Tab) {
        val b = if (tab == Tab.VOLTY) d.snap.volty else d.snap.fund
        if (b == null) { Empty(d, "No brief yet", "The next one lands in the morning."); return }
        val unread = b.id !in d.snap.readBriefs
        val sections = d.cfg.sections(tab)
        Card(d, false, openApp(tab.key)) {
            Text(b.author + " · " + fmtTime(d.s, d.now, b.createdAt) + if (unread) "  ●" else "", style = d.text(10f, d.muted), maxLines = 1)
            sections.forEach { sec ->
                when (sec) {
                    "headline" -> Text(b.headline, style = d.text(if (d.cls == SizeCls.COMPACT) 13f else 15f, d.ink, true), maxLines = if (d.cls == SizeCls.COMPACT) 2 else 3)
                    "numbers" -> if (d.cls == SizeCls.MEDIUM || d.cls == SizeCls.LARGE) {
                        Spacer(GlanceModifier.height(6.dp))
                        Row(GlanceModifier.fillMaxWidth()) {
                            b.numbers.forEach { (n, v) ->
                                Column(GlanceModifier.defaultWeight().padding(end = 6.dp)) {
                                    Text(n, style = d.text(10f, d.muted), maxLines = 1); Text(v, style = d.text(16f, d.primary, true), maxLines = 1)
                                }
                            }
                        }
                    }
                    "highlights" -> if (d.cls != SizeCls.COMPACT) {
                        Spacer(GlanceModifier.height(6.dp))
                        b.highlights.take(when (d.cls) { SizeCls.TALL -> 2; SizeCls.MEDIUM -> 2; else -> 4 }.let { if (d.cfg.maxRows > 0) minOf(it, d.cfg.maxRows) else it }).forEach { Text("· $it", style = d.text(12f, d.ink), maxLines = 1) }
                    }
                }
            }
            if (d.cls == SizeCls.LARGE) { Spacer(GlanceModifier.height(8.dp)); Row { Pill(d, if (unread) "Open" else "Read again", true, openApp(tab.key)) } }
        }
    }

    // Reminders
    @Composable
    private fun RemindersBody(d: WD) {
        val rs = d.snap.reminders
        val timed = rs.filter { it.minuteOfDay != null }.sortedBy { it.minuteOfDay }; val standing = rs.filter { it.minuteOfDay == null }
        val ordered = d.cfg.sections(Tab.REMINDERS).flatMap { if (it == "timed") timed else standing }
        if (ordered.isEmpty()) { Empty(d, "No reminders today"); return }
        val open = ordered.filter { it.id !in d.snap.doneReminders }
        if (d.cls == SizeCls.COMPACT) {
            val r = open.firstOrNull()
            if (r == null) Empty(d, "All done for today") else ReminderRow(d, r, false)
            return
        }
        Column {
            Text("${d.snap.doneReminders.size} of ${rs.size} done", style = d.text(11f, d.muted), modifier = GlanceModifier.padding(bottom = 4.dp))
            ordered.take(d.rows(4, 3)).forEach { ReminderRow(d, it, it.id in d.snap.doneReminders) }
        }
    }

    @Composable
    private fun ReminderRow(d: WD, r: Reminder, done: Boolean) {
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(GlanceModifier.size(40.dp).clickable(actionRunCallback<TickReminderAction>(actionParametersOf(K.RID to r.id))), contentAlignment = Alignment.Center) {
                Image(ImageProvider(if (done) R.drawable.ic_check_circle else R.drawable.ic_circle), if (done) "Done, tap to undo" else "Mark done", GlanceModifier.size(24.dp), colorFilter = ColorFilter.tint(if (done) d.primary else d.muted))
            }
            Column(GlanceModifier.defaultWeight().clickable(openApp("reminders"))) {
                Text(r.title, style = d.text(13f, if (done) d.muted else d.ink, true), maxLines = 1)
                Text(r.minuteOfDay?.let { fmtMinute(d.s, it) } ?: "Standing", style = d.text(10f, d.muted), maxLines = 1)
            }
        }
    }

    // Usage
    @Composable
    private fun UsageBody(d: WD) {
        val u = d.snap.usage ?: run { Empty(d, "No usage data yet"); return }
        val days = Projection.describe(Projection.daysLeft(u.tokensUsedK, u.tokensCapK, u.dailyTokensK), u.tokensResetDays)
        Card(d, false, openApp("usage")) {
            if (d.cls == SizeCls.COMPACT) {
                Text("${u.planUsedPct}% of plan used", style = d.text(15f, d.ink, true)); Bar(d, u.planUsedPct / 100f, u.planUsedPct >= 90)
                return@Card
            }
            Text(u.planName + " · resets in ${u.planResetDays} days", style = d.text(10f, d.muted))
            Row(verticalAlignment = Alignment.CenterVertically) { Text("${u.planUsedPct}%", style = d.text(22f, d.primary, true)); Spacer(GlanceModifier.width(8.dp)); Text("of plan", style = d.text(12f, d.muted)) }
            Bar(d, u.planUsedPct / 100f, u.planUsedPct >= 90)
            Spacer(GlanceModifier.height(8.dp))
            Text("Tokens ${u.tokensUsedK}k of ${u.tokensCapK}k", style = d.text(12f, d.ink, true)); Bar(d, u.tokensUsedK / u.tokensCapK.toFloat(), u.tokensUsedK > u.tokensCapK * 0.9f)
            Spacer(GlanceModifier.height(6.dp))
            Text(days, style = d.text(11f, d.muted), maxLines = 2)
            if (d.cls == SizeCls.LARGE && d.cfg.sections(Tab.USAGE).contains("history")) {
                Spacer(GlanceModifier.height(8.dp))
                val mx = (u.dailyTokensK.maxOrNull() ?: 1).coerceAtLeast(1)
                Row(GlanceModifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.Bottom) {
                    u.dailyTokensK.forEach { v -> Box(GlanceModifier.defaultWeight().padding(horizontal = 2.dp).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) { Box(GlanceModifier.fillMaxWidth().height((6 + 34 * v / mx.toFloat()).dp).background(d.primary).cornerRadius(4.dp)) {} } }
                }
            }
        }
    }

    @Composable
    private fun Bar(d: WD, f: Float, warn: Boolean) {
        LinearProgressIndicator(progress = f.coerceIn(0f, 1f), modifier = GlanceModifier.fillMaxWidth().height(8.dp), color = if (warn) d.err else d.primary, backgroundColor = d.chip)
    }

    // Notes
    @Composable
    private fun NotesBody(d: WD) {
        Column(GlanceModifier.fillMaxSize()) {
            if (d.cls != SizeCls.COMPACT) {
                Text("Quiet by default. Nobody is woken unless you say so.", style = d.text(11f, d.muted), maxLines = 2)
                Spacer(GlanceModifier.height(6.dp))
                Spacer(GlanceModifier.height(8.dp))
            }
            Row { Pill(d, "Write a note", true, openApp("notes")) }
            val last = Store.outboxItems().firstOrNull { it.kind == "note" }
            if (last != null && (d.cls == SizeCls.MEDIUM || d.cls == SizeCls.LARGE)) {
                Spacer(GlanceModifier.height(8.dp))
                Text("Last note: " + (if (last.state == OutState.SENT) "sent ${fmtTime(d.s, d.now, last.sentAt)}" else "queued"), style = d.text(10f, d.muted), maxLines = 1)
            }
        }
    }

    // Alerts
    @Composable
    private fun AlertsBody(d: WD) {
        val al = d.snap.alerts
        if (al.isEmpty()) { Empty(d, "All clear", "Nothing critical."); return }
        Column {
            al.take(d.rows(2, 2)).forEachIndexed { i, a ->
                if (i > 0) Spacer(GlanceModifier.height(d.gap))
                Row(GlanceModifier.fillMaxWidth().background(d.errBg).cornerRadius(d.inner).padding(d.gap + 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight().clickable(openApp("alerts"))) {
                        Text(a.title, style = d.text(13f, d.onErrBg, true), maxLines = 2)
                        if (d.cls != SizeCls.COMPACT) Text(a.reason, style = d.text(11f, d.onErrBg), maxLines = 1)
                    }
                    Box(GlanceModifier.height(34.dp).background(d.primary).cornerRadius(17.dp).padding(horizontal = 12.dp).clickable(actionRunCallback<AckAlertAction>(actionParametersOf(K.AID to a.id))), contentAlignment = Alignment.Center) {
                        Text("Got it", style = d.text(12f, d.onPrimary, true))
                    }
                }
            }
        }
    }

    // Bots
    @Composable
    private fun BotsBody(d: WD) {
        val bs = d.snap.bots
        if (bs.isEmpty()) { Empty(d, "No bots reporting"); return }
        if (d.cls == SizeCls.COMPACT) {
            val need = bs.count { it.state == BotState.WAITING }; val stuck = bs.count { it.state == BotState.STUCK }
            Column(GlanceModifier.fillMaxSize().clickable(openApp("bots"))) {
                Text(if (need + stuck == 0) "All bots working" else "$need waiting on you, $stuck stuck", style = d.text(14f, d.ink, true), maxLines = 2)
                Text("${bs.size} bots total", style = d.text(11f, d.muted))
            }
            return
        }
        val sorted = bs.sortedBy { when (it.state) { BotState.STUCK -> 0; BotState.WAITING -> 1; BotState.WORKING -> 2 } }
        Column {
            sorted.take(d.rows(4, 3)).forEach { b ->
                Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp).clickable(if (b.questionId != null) openApp("questions", b.questionId) else openApp("bots")), verticalAlignment = Alignment.CenterVertically) {
                    val (g, c) = when (b.state) { BotState.WORKING -> "●" to ColorProvider(Color(0xFF2E9E4F), Color(0xFF6FD08C)); BotState.WAITING -> "■" to ColorProvider(Color(0xFFB26A00), Color(0xFFFFB74D)); BotState.STUCK -> "▲" to d.err }
                    Text(g, style = d.text(14f, c), modifier = GlanceModifier.width(22.dp))
                    Column(GlanceModifier.defaultWeight()) {
                        Text(b.name, style = d.text(13f, d.ink, true), maxLines = 1)
                        Text(b.detail, style = d.text(10f, d.muted), maxLines = 1)
                    }
                }
            }
        }
    }
}
