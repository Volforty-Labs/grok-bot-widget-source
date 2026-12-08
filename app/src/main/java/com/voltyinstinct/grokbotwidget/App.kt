@file:OptIn(ExperimentalMaterial3Api::class)

package com.voltyinstinct.grokbotwidget

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class Dest(val label: String, val icon: Int, val tab: Tab? = null) {
    HOME("Home", R.drawable.ic_home), QUESTIONS("Questions", R.drawable.ic_questions, Tab.QUESTIONS),
    BRIEFS("Briefs", R.drawable.ic_brief, Tab.VOLTY), REMINDERS("Today", R.drawable.ic_reminders, Tab.REMINDERS),
    USAGE("Usage", R.drawable.ic_usage, Tab.USAGE), ALERTS("Alerts", R.drawable.ic_alert, Tab.ALERTS),
    BOTS("Bots", R.drawable.ic_bot, Tab.BOTS), NOTES("Notes", R.drawable.ic_note, Tab.NOTES),
    OUTBOX("Outbox", R.drawable.ic_send), SETTINGS("Settings", R.drawable.ic_tune);

    companion object {
        fun forTab(t: Tab) = when (t) { Tab.VOLTY, Tab.FUND -> BRIEFS; else -> values().first { it.tab == t } }
        fun fromRoute(r: String?): Dest = when (r) {
            "questions" -> QUESTIONS; "notes" -> NOTES; "volty", "fund", "briefs" -> BRIEFS; "reminders" -> REMINDERS
            "usage" -> USAGE; "alerts" -> ALERTS; "bots" -> BOTS; "outbox" -> OUTBOX; "settings" -> SETTINGS; else -> HOME
        }
    }
}

@Composable
fun GbwApp(route: String?, qid: String?, prefill: String?) {
    val (s, snap) = rememberStore()
    var dest by remember(route) { mutableStateOf(Dest.fromRoute(route)) }
    var selectedQ by remember(qid) { mutableStateOf(qid) }
    val briefStart = remember(route) { if (route == "fund") Tab.FUND else Tab.VOLTY }
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    BackHandler(enabled = dest != Dest.HOME) { dest = Dest.HOME }

    // In-app updater: quiet check on open, then the dialogs live at the root so they show over any screen.
    val updCtx = LocalContext.current
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(1200); kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppUpdate.autoCheck(updCtx) } }
    var whatsNew by remember { mutableStateOf<AppUpdate.Info?>(null) }
    LaunchedEffect(Unit) { whatsNew = AppUpdate.consumeWhatsNew(updCtx) }
    UpdateDialogs(whatsNew) { whatsNew = null }

    // Order follows Settings > Tabs and widgets: Home first, your tabs in your order, Outbox, Settings always last.
    val ordered = s.orderedTabs().map { Dest.forTab(it) }.distinct()
    val visible = listOf(Dest.HOME) + ordered + Dest.OUTBOX + Dest.SETTINGS
    val bottom = listOf(Dest.HOME) + ordered.take(3) + Dest.SETTINGS

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            if (!wide) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                bottom.forEach { d ->
                    val badge = when (d) { Dest.QUESTIONS -> if (snap.live) snap.questionTotal else snap.questions.size; Dest.OUTBOX -> snap.unsent; else -> 0 }
                    NavigationBarItem(selected = dest == d || (dest !in bottom && d == Dest.HOME), onClick = { dest = d },
                        icon = { BadgedBox(badge = { if (badge > 0) Badge { Text("$badge") } }) { Glyph(d.icon, d.label) } }, label = { Text(d.label) })
                }
            }
        },
    ) { pad ->
        Row(Modifier.padding(pad).fillMaxSize()) {
            if (wide) NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Spacer(Modifier.height(12.dp))
                visible.forEach { d ->
                    NavigationRailItem(selected = dest == d, onClick = { dest = d }, icon = { Glyph(d.icon, d.label) }, label = { Text(d.label) })
                }
            }
            AnimatedContent(dest, Modifier.weight(1f), transitionSpec = { (slideInHorizontally { it / 12 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 12 } + fadeOut()) }, label = "dest") { d ->
                when (d) {
                    Dest.HOME -> HomeScreen(s, snap) { dest = it }
                    Dest.QUESTIONS -> QuestionsScreen(s, snap, wide, selectedQ)
                    Dest.BRIEFS -> BriefsScreen(s, snap, briefStart)
                    Dest.REMINDERS -> RemindersScreen(s, snap)
                    Dest.USAGE -> UsageScreen(s, snap)
                    Dest.ALERTS -> AlertsScreen(s, snap)
                    Dest.BOTS -> BotsScreen(s, snap) { id -> selectedQ = id; dest = Dest.QUESTIONS }
                    Dest.NOTES -> NotesScreen(s, snap, prefill)
                    Dest.OUTBOX -> OutboxScreen(s, snap)
                    Dest.SETTINGS -> SettingsScreen(s, snap, wide)
                }
            }
        }
    }
}
