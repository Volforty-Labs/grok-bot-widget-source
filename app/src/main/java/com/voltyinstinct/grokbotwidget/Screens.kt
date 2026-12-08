@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.voltyinstinct.grokbotwidget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Calendar

@Composable
fun ScreenTitle(title: String, sub: String? = null, action: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action?.invoke()
    }
}

// ---------------- Home ----------------
@Composable
fun HomeScreen(s: Settings, snap: Snapshot, go: (Dest) -> Unit) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greet = when { hour < 5 -> "Late night"; hour < 12 -> "Good morning"; hour < 18 -> "Good afternoon"; else -> "Good evening" }
    val now = System.currentTimeMillis()
    LazyVerticalGrid(GridCells.Adaptive(300.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenTitle(greet, if (snap.live) (if (snap.generatedAt > 0) "Live · last updated ${RelTime.relative(now, snap.generatedAt)}" else "Live · not updated yet") else "Demo data${if (snap.refreshedAt > 0) " · refreshed ${RelTime.relative(now, snap.refreshedAt)}" else ""}") {
                    FilledTonalButton(onClick = { Store.refresh(true) }) { Text("Refresh") }
                }
                StatusBanners(s, snap)
            }
        }
        items(s.orderedTabs()) { tab -> TabPreview(tab, s, snap) { go(Dest.forTab(tab)) } }
    }
}

/** A Compose twin of the widget card, shared by Home and the settings preview. */
@Composable
fun TabPreview(tab: Tab, s: Settings, snap: Snapshot, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val now = System.currentTimeMillis(); val cs = MaterialTheme.colorScheme
    GCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TabGlyph(tab); Eyebrow(tab.short, cs.primary)
            Spacer(Modifier.weight(1f))
            val c = tabCount(tab, snap)
            if (c != null) Text(c, style = MaterialTheme.typography.titleMedium, color = if (tab == Tab.ALERTS && c != "0") cs.error else cs.onSurface)
        }
        if (snap.live && tab in listOf(Tab.QUESTIONS, Tab.VOLTY, Tab.FUND, Tab.REMINDERS, Tab.USAGE, Tab.NOTES)) {
            when (tab) {
                Tab.QUESTIONS -> { Text("${snap.questionTotal} waiting", style = MaterialTheme.typography.titleMedium); snap.questionCounts.take(2).forEach { Text("${it.first}: ${it.second}", color = cs.onSurfaceVariant, maxLines = 1) } }
                Tab.USAGE -> { if (snap.usageRows.isEmpty()) Text("No usage yet.", color = cs.onSurfaceVariant) else snap.usageRows.take(2).forEach { Text("${it.first} ${it.second}%", color = cs.onSurfaceVariant, maxLines = 1) } }
                Tab.NOTES -> Text("Notes stay on this phone while the feed is read-only.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                else -> Text("Coming later.", color = cs.onSurfaceVariant)
            }
            return@GCard
        }
        when (tab) {
            Tab.QUESTIONS -> {
                val q = snap.questions.firstOrNull()
                if (q == null) Text("No questions are waiting.", color = cs.onSurfaceVariant) else {
                    Text(q.text, style = MaterialTheme.typography.titleMedium, maxLines = 3)
                    Text("${q.from} · ${fmtTime(s, now, q.createdAt)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    if (q.options.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { q.options.take(3).forEach { AssistChip(onClick = {}, label = { Text(it) }) } }
                }
            }
            Tab.VOLTY, Tab.FUND -> {
                val b = if (tab == Tab.VOLTY) snap.volty else snap.fund
                if (b == null) Text("No brief yet.", color = cs.onSurfaceVariant) else {
                    Text(b.headline, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    b.highlights.take(2).forEach { Text("· $it", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1) }
                    if (b.id !in snap.readBriefs) Eyebrow("Unread", cs.primary)
                }
            }
            Tab.REMINDERS -> {
                val open = snap.reminders.filter { it.id !in snap.doneReminders }
                Text("${snap.doneReminders.size} of ${snap.reminders.size} done", style = MaterialTheme.typography.titleMedium)
                open.take(2).forEach { Text("${it.minuteOfDay?.let { m -> fmtMinute(s, m) } ?: "Anytime"}  ${it.title}", color = cs.onSurfaceVariant, maxLines = 1) }
            }
            Tab.USAGE -> snap.usage?.let { u ->
                Text("${u.planUsedPct}% of plan", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { u.planUsedPct / 100f }, Modifier.fillMaxWidth(), trackColor = cs.surfaceContainerHighest)
                Text(Projection.describe(Projection.daysLeft(u.tokensUsedK, u.tokensCapK, u.dailyTokensK), u.tokensResetDays), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Tab.NOTES -> {
                Text("Write a note to your assistants.", style = MaterialTheme.typography.titleMedium)
                Text("Quiet by default. Nobody is woken unless you say so.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Tab.ALERTS -> {
                val a = snap.alerts.firstOrNull()
                if (a == null) Text("All clear. Nothing critical.", color = cs.onSurfaceVariant) else {
                    Text(a.title, style = MaterialTheme.typography.titleMedium, color = cs.error, maxLines = 2)
                    Text(a.reason, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
                }
            }
            Tab.BOTS -> {
                snap.bots.take(3).forEach { b -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatusDot(b.state); Text(b.name, maxLines = 1) } }
                if (snap.bots.isEmpty()) Text("No bots reporting.", color = cs.onSurfaceVariant)
            }
        }
    }
}

fun tabCount(tab: Tab, snap: Snapshot): String? = when (tab) {
    Tab.QUESTIONS -> if (snap.live) snap.questionTotal.toString() else snap.questions.size.toString()
    Tab.REMINDERS -> if (snap.live) null else "${snap.reminders.size - snap.doneReminders.size} left"
    Tab.ALERTS -> snap.alerts.size.toString()
    Tab.BOTS -> "${snap.bots.count { it.state != BotState.WORKING }} need you"
    else -> null
}

// ---------------- Questions ----------------
@Composable
fun QuestionsScreen(s: Settings, snap: Snapshot, wide: Boolean, selectedInit: String?) {
    if (snap.live) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ScreenTitle("Waiting questions", "${snap.questionTotal} waiting. Answer them in your usual place."); Spacer(Modifier.height(8.dp)); StatusBanners(s, snap) }
            if (snap.questionCounts.isEmpty()) item { EmptyState(if (snap.questionTotal == 0) "No questions are waiting." else "${snap.questionTotal} waiting", "The feed shows counts only.", Tab.QUESTIONS.icon) }
            items(snap.questionCounts) { (t, n) -> GCard { Row(verticalAlignment = Alignment.CenterVertically) { Text(t, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text("$n", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) } } }
        }
        return
    }
    var selected by remember { mutableStateOf(selectedInit) }
    val sel = snap.questions.firstOrNull { it.id == selected } ?: if (wide) snap.questions.firstOrNull() else null
    Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ScreenTitle("Waiting questions", "${snap.questions.size} open, newest first"); Spacer(Modifier.height(8.dp)); StatusBanners(s, snap) }
            if (snap.questions.isEmpty()) item { EmptyState("No questions are waiting.", "When an assistant needs you, it shows up here.", Tab.QUESTIONS.icon) }
            items(snap.questions, key = { it.id }) { q ->
                val open = sel?.id == q.id
                GCard(tone = if (open) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer, onClick = { selected = if (open && !wide) null else q.id }) {
                    Eyebrow("${q.from} · ${fmtTime(s, System.currentTimeMillis(), q.createdAt)}")
                    Text(q.text, style = MaterialTheme.typography.titleMedium)
                    if (q.id in snap.queuedQuestionIds) Text("Answer queued, will retry", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium)
                    if (open && !wide) { Spacer(Modifier.height(4.dp)); AnswerPanel(q, s, snap) }
                }
            }
        }
        if (wide) {
            Column(Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 20.dp, end = 20.dp, bottom = 20.dp)) {
                if (sel == null) EmptyState("Pick a question", "Answers are quiet unless you switch wake on.", Tab.QUESTIONS.icon)
                else GCard(tone = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Eyebrow("${sel.from} · ${fmtTime(s, System.currentTimeMillis(), sel.createdAt)}")
                    Text(sel.text, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp)); AnswerPanel(sel, s, snap)
                }
            }
        }
    }
}

@Composable
fun AnswerPanel(q: Question, s: Settings, snap: Snapshot) {
    val buzz = rememberHaptics(s)
    var text by remember(q.id) { mutableStateOf(Store.draft("answer:${q.id}")) }
    var wake by remember(q.id) { mutableStateOf(Store.currentWakeStart()) }
    val queued = q.id in snap.queuedQuestionIds
    val guardActive = s.nightGuard && !NightGuard.startingWake(true, true, Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }, s.nightStart, s.nightEnd)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (q.options.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            q.options.forEach { o -> FilterChip(selected = text == o, onClick = { buzz(); text = o; Store.setDraft("answer:${q.id}", o) }, label = { Text(o) }, enabled = !queued) }
        }
        OutlinedTextField(text, { text = it; Store.setDraft("answer:${q.id}", it) }, Modifier.fillMaxWidth(), enabled = !queued,
            label = { Text(if (q.options.isEmpty()) "Your answer" else "Or write your own answer") }, minLines = 2, maxLines = 6)
        WakeRow(wake, guardActive && !wake) { wake = it }
        PillButton(if (queued) "Queued" else if (wake) "Send and wake" else "Send quietly", enabled = text.isNotBlank() && !queued) { buzz(); Store.submitAnswer(q, text, wake) }
    }
}

@Composable
fun WakeRow(wake: Boolean, guardNote: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Wake the assistant", style = MaterialTheme.typography.bodyLarge)
            Text(if (wake) "It will be woken when this arrives." else if (guardNote) "Night guard is keeping this quiet. Switch on to wake anyway." else "Stored quietly. Nobody is woken.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(wake, onChange)
    }
}

// ---------------- Briefs ----------------
@Composable
fun BriefsScreen(s: Settings, snap: Snapshot, start: Tab) {
    if (snap.live) { Column(Modifier.fillMaxSize().padding(20.dp)) { ScreenTitle("Morning briefs"); EmptyState("Coming later", "Briefs are not in the feed yet.", Tab.VOLTY.icon) }; return }
    var which by remember { mutableStateOf(if (start == Tab.FUND) Tab.FUND else Tab.VOLTY) }
    val b = if (which == Tab.VOLTY) snap.volty else snap.fund
    val shown = listOf(Tab.VOLTY, Tab.FUND).filter { s.enabled(it) }.ifEmpty { listOf(which) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenTitle("Morning briefs")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { t -> FilterChip(which == t, { which = t }, label = { Text(t.short + if ((if (t == Tab.VOLTY) snap.volty else snap.fund)?.id !in snap.readBriefs) "  ●" else "") }, leadingIcon = { TabGlyph(t, size = 18.dp) }) }
        }
        if (b == null) EmptyState("No brief yet", "The next one lands in the morning.", which.icon) else {
            GCard {
                Eyebrow("${b.author} · ${fmtTime(s, System.currentTimeMillis(), b.createdAt)}")
                Text(b.headline, style = MaterialTheme.typography.headlineSmall)
            }
            val cfg = s.widget("all")
            cfg.sections(which).forEach { sec ->
                when (sec) {
                    "numbers" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { b.numbers.forEach { (k, v) -> GCard(Modifier.weight(1f)) { Eyebrow(k); Text(v, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) } } }
                    "highlights" -> GCard { Eyebrow("Highlights"); b.highlights.forEach { Text("· $it", style = MaterialTheme.typography.bodyLarge) } }
                }
            }
            GCard(tone = MaterialTheme.colorScheme.surfaceContainerLow) { Eyebrow("Full note"); Text(b.body, style = MaterialTheme.typography.bodyLarge) }
            val read = b.id in snap.readBriefs
            PillButton(if (read) "Mark unread" else "Mark read", primary = !read) { Store.markRead(b.id, !read) }
        }
    }
}

// ---------------- Reminders ----------------
@Composable
fun RemindersScreen(s: Settings, snap: Snapshot) {
    if (snap.live) { Column(Modifier.fillMaxSize().padding(20.dp)) { ScreenTitle("Today's reminders"); EmptyState("Coming later", "Reminders are not in the feed yet.", Tab.REMINDERS.icon) }; return }
    val now = System.currentTimeMillis()
    val cfg = s.widget("reminders")
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ScreenTitle("Today's reminders", "${snap.doneReminders.size} of ${snap.reminders.size} done")
            LinearProgressIndicator(progress = { if (snap.reminders.isEmpty()) 0f else snap.doneReminders.size / snap.reminders.size.toFloat() }, Modifier.fillMaxWidth().padding(vertical = 8.dp), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
        val groups = cfg.sections(Tab.REMINDERS)
        groups.forEach { g ->
            val list = snap.reminders.filter { (it.minuteOfDay != null) == (g == "timed") }
            if (list.isNotEmpty()) {
                item { Eyebrow(if (g == "timed") "Timed" else "Standing") }
                items(list, key = { it.id }) { r ->
                    val done = r.id in snap.doneReminders; val snoozed = snap.snoozed[r.id]?.takeIf { it > now }
                    val buzz = rememberHaptics(s)
                    GCard(tone = if (done) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Checkbox(done, { buzz(); Store.toggleReminder(r.id) })
                            Column(Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleMedium, color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                Text(listOfNotNull(r.minuteOfDay?.let { fmtMinute(s, it) }, r.detail.ifBlank { null }, snoozed?.let { "snoozed to " + java.text.SimpleDateFormat("HH:mm").format(java.util.Date(it)) }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!done) TextButton(onClick = { buzz(); Store.snooze(r.id) }) { Text("Snooze 1h") }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Usage ----------------
@Composable
fun UsageScreen(s: Settings, snap: Snapshot) {
    if (snap.live) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ScreenTitle("Usage"); StatusBanners(s, snap)
            if (snap.usageRows.isEmpty()) EmptyState("No usage data yet", "It appears after the first refresh.", Tab.USAGE.icon)
            snap.usageRows.forEach { (l, pct) -> GCard { Row { Text(l, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text("$pct%", style = MaterialTheme.typography.titleMedium, color = if (pct >= 90) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }; LinearProgressIndicator(progress = { pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest) } }
        }
        return
    }
    val u = snap.usage
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenTitle("Usage")
        if (u == null) { EmptyState("No usage data yet", "It appears after the first refresh.", Tab.USAGE.icon); return@Column }
        val days = Projection.daysLeft(u.tokensUsedK, u.tokensCapK, u.dailyTokensK)
        val cfg = s.widget("usage")
        cfg.sections(Tab.USAGE).forEach { sec ->
            when (sec) {
                "gauges" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GCard(Modifier.weight(1f)) { Eyebrow(u.planName); Box(Modifier.fillMaxWidth(), Alignment.Center) { Gauge(u.planUsedPct / 100f, "${u.planUsedPct}%", "of plan", warn = u.planUsedPct >= 90) }; Text("Resets in ${u.planResetDays} days", style = MaterialTheme.typography.bodySmall) }
                    GCard(Modifier.weight(1f)) { Eyebrow("Tokens"); Box(Modifier.fillMaxWidth(), Alignment.Center) { Gauge(u.tokensUsedK / u.tokensCapK.toFloat(), "${u.tokensUsedK}k", "of ${u.tokensCapK}k", warn = u.tokensUsedK > u.tokensCapK * 0.9f) }; Text("Resets in ${u.tokensResetDays} days", style = MaterialTheme.typography.bodySmall) }
                }
                "projection" -> GCard(tone = MaterialTheme.colorScheme.primaryContainer) { Eyebrow("Run-out estimate", MaterialTheme.colorScheme.onPrimaryContainer); Text(Projection.describe(days, u.tokensResetDays), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                "history" -> GCard { Eyebrow("Tokens per day, last 7 days (k)"); BarsChart(u.dailyTokensK, Modifier.fillMaxWidth(), u.dailyTokensK.map { it.toString() }) }
            }
        }
    }
}

// ---------------- Alerts ----------------
@Composable
fun AlertsScreen(s: Settings, snap: Snapshot) {
    val buzz = rememberHaptics(s)
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenTitle("Alerts", "Critical items only"); StatusBanners(s, snap) }
        if (snap.alerts.isEmpty()) item { EmptyState("All clear", "Nothing critical right now.", Tab.ALERTS.icon) }
        items(snap.alerts, key = { it.id }) { a ->
            GCard(tone = MaterialTheme.colorScheme.errorContainer) {
                Text(a.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(a.reason, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(fmtTime(s, System.currentTimeMillis(), a.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                FilledTonalButton(onClick = { buzz(); Store.ack(a.id) }) { Text("Got it") }
            }
        }
    }
}

// ---------------- Bots ----------------
@Composable
fun BotsScreen(s: Settings, snap: Snapshot, openQuestion: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenTitle("Bot status", "Round is working, square is waiting on you, triangle is stuck"); StatusBanners(s, snap) }
        if (snap.bots.isEmpty()) item { EmptyState("No bots reporting", "They appear here once they check in.", Tab.BOTS.icon) }
        items(snap.bots, key = { it.id }) { b ->
            GCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusDot(b.state, 18.dp)
                    Column(Modifier.weight(1f)) {
                        Text(b.name, style = MaterialTheme.typography.titleMedium)
                        Text("${b.detail} · ${fmtTime(s, System.currentTimeMillis(), b.lastActive)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (b.questionId != null) TextButton(onClick = { openQuestion(b.questionId) }) { Text("Open question") }
                }
            }
        }
    }
}

// ---------------- Notes ----------------
@Composable
fun NotesScreen(s: Settings, snap: Snapshot, prefill: String?) {
    val buzz = rememberHaptics(s)
    var text by remember { mutableStateOf(prefill ?: Store.draft("note")) }
    var wake by remember { mutableStateOf(Store.currentWakeStart()) }
    val sent = remember(Store.rev.intValue) { Store.outboxItems().filter { it.kind == "note" }.take(5) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Quick note", if (snap.live) "Saved on this phone. The feed is read-only, so notes are not sent." else "A note to your assistants, not tied to a question")
        StatusBanners(s, snap)
        var target by remember { mutableStateOf(Store.draft("noteTarget")) }
        var pickBot by remember { mutableStateOf(false) }
        val allBots = knownBots(snap)
        Eyebrow("To")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(target.isBlank(), { target = ""; Store.setDraft("noteTarget", "") }, label = { Text("Everyone") })
            s.chipBots.filter { it in allBots || it == target }.forEach { b -> FilterChip(target == b, { target = b; Store.setDraft("noteTarget", b) }, label = { Text(b) }) }
            AssistChip(onClick = { pickBot = true }, label = { Text(if (target.isNotBlank() && target !in s.chipBots) target else "All bots...") })
        }
        if (pickBot) AlertDialog(onDismissRequest = { pickBot = false }, confirmButton = { TextButton(onClick = { pickBot = false }) { Text("Close") } },
            title = { Text("Address the note to") },
            text = {
                LazyColumn {
                    item { TextButton(onClick = { target = ""; Store.setDraft("noteTarget", ""); pickBot = false }) { Text("Everyone") } }
                    if (allBots.isEmpty()) item { Text("No bots known yet.") }
                    val sorted = sortedBots(allBots, s)
                    items(sorted) { b -> TextButton(onClick = { target = b; Store.setDraft("noteTarget", b); pickBot = false }) { Text((if (b in s.starBots) "\u2605 " else "") + b) } }
                }
            })
        OutlinedTextField(text, { text = it; Store.setDraft("note", it) }, Modifier.fillMaxWidth(), label = { Text("Note") }, minLines = 4, maxLines = 10)
        WakeRow(wake, s.nightGuard && !NightGuard.startingWake(true, true, Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }, s.nightStart, s.nightEnd) && !wake) { wake = it }
        PillButton(if (wake) "Send and wake" else "Send quietly", enabled = text.isNotBlank()) { buzz(); Store.submitNote(text, wake, target.ifBlank { "Everyone" }); text = "" }
        if (sent.isNotEmpty()) { Eyebrow("Recent notes"); sent.forEach { OutRow(it, s, compact = true) } }
    }
}

// ---------------- Outbox ----------------
@Composable
fun OutRow(it: OutItem, s: Settings, compact: Boolean = false) {
    val now = System.currentTimeMillis()
    GCard(tone = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow(if (it.kind == "answer") "Answer" else "Note")
                Text(it.text, maxLines = 3, style = MaterialTheme.typography.bodyLarge)
                if (!compact || it.kind == "note") Text("To: ${it.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                val st = when (it.state) {
                    OutState.SENT -> "Sent ${if (it.wake) "and woke" else "quietly"} · ${fmtTime(s, now, it.sentAt)}"
                    OutState.QUEUED -> if (Store.isLive()) "Saved on this phone, not sent (read-only)" else "Queued · attempt ${it.attempts}" + if (it.nextAttemptAt > now) " · retry in ${((it.nextAttemptAt - now) / 1000).coerceAtLeast(1)} s" else ""
                    OutState.FAILED -> "Failed after ${it.attempts} tries"
                }
                Text(st, style = MaterialTheme.typography.labelMedium, color = if (it.state == OutState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        }
        if (!compact && it.state != OutState.SENT) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { Store.retryNow(it.id) }) { Text("Retry now") }
            TextButton(onClick = { Store.discard(it.id) }) { Text("Discard") }
        }
    }
}

@Composable
fun OutboxScreen(s: Settings, snap: Snapshot) {
    val items = remember(Store.rev.intValue) { Store.outboxItems() }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenTitle("Outbox", "Everything you sent, and anything still waiting") { if (items.any { it.state == OutState.SENT }) TextButton(onClick = { Store.clearSent() }) { Text("Clear sent") } }; StatusBanners(s, snap) }
        if (items.isEmpty()) item { EmptyState("Nothing sent yet", "Answers and notes you send show up here.", Tab.NOTES.icon) }
        items(items, key = { it.id }) { OutRow(it, s) }
    }
}
