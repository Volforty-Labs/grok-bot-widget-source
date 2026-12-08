@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.voltyinstinct.grokbotwidget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun upd(f: (Settings) -> Settings) = Store.updateSettings(f)

@Composable
fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        GCard(tone = MaterialTheme.colorScheme.surfaceContainerLow, content = content)
    }
}

@Composable
fun Choice(label: String, options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (k, name) -> FilterChip(value == k, { onPick(k) }, label = { Text(name) }) }
        }
    }
}

@Composable
fun Toggle(label: String, sub: String? = null, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange)
    }
}

@Composable
fun SliderRow(label: String, value: Float, min: Float, max: Float, shown: String, onChange: (Float) -> Unit) {
    Column {
        Row { Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge); Text(shown, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        Slider(value, onChange, valueRange = min..max)
    }
}

@Composable
fun Swatches(current: Int, inheritOption: Boolean, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (inheritOption) {
            Box(Modifier.size(40.dp).clip(CircleShape).border(2.dp, if (current == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape).clickable { onPick(0) }, Alignment.Center) { Text("Auto", style = MaterialTheme.typography.labelSmall) }
        }
        Settings.ACCENTS.forEach { (name, c) ->
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(c)).border(if (current == c) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape).clickable { onPick(c) }.padding(0.dp)) {}
        }
    }
}

@Composable
fun SettingsScreen(s: Settings, snap: Snapshot, wide: Boolean) {
    var sect by rememberSaveable { mutableStateOf("Connection") }
    val preview: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Eyebrow("Live preview")
            TabPreview(Tab.QUESTIONS, s, snap)
        }
    }
    val body: @Composable (Modifier) -> Unit = { m ->
        LazyColumn(m, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { ScreenTitle("Settings", "Changes apply to the widgets and this app right away") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SECTIONS.forEach { n -> FilterChip(sect == n, { sect = n }, label = { Text(n) }) }
                }
            }
            if (sect == "Connection") item { ConnectionGroup() }
            if (sect == "Appearance") item { AppearanceGroup(s) }
            if (sect == "Tabs and widgets") { item { TabsGroup(s) }; item { WidgetGroup(s) } }
            if (sect == "Notes") item { NoteBotsGroup(s, snap) }
            if (sect == "Behavior") item { BehaviorGroup(s, snap) }
            if (sect == "Data and updates") { item { UpdatesGroup(s) }; item { BackupGroup() } }
            if (sect == "Demo") item { DemoGroup(s) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (wide) Row(Modifier.fillMaxSize()) { body(Modifier.weight(1.3f)); preview(Modifier.weight(1f).padding(20.dp)) }
    else Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) { preview(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
        body(Modifier.weight(1f))
    }
}

@Composable
fun AppearanceGroup(s: Settings) = Group("Appearance") {
    Choice("Preset", Settings.PRESETS.map { it to it.replaceFirstChar { c -> c.uppercase() } }, s.preset) { p -> upd { Settings.preset(p, it) } }
    Choice("Theme", listOf("system" to "System", "light" to "Light", "dark" to "Dark", "dynamic" to "Dynamic"), s.theme) { v -> upd { it.copy(theme = v, preset = "custom") } }
    Text("Accent", style = MaterialTheme.typography.labelLarge)
    Swatches(s.accent, false) { c -> upd { it.copy(accent = c, preset = "custom", theme = if (it.theme == "dynamic") "system" else it.theme) } }
    var hue by remember { mutableStateOf(FloatArray(3).also { android.graphics.Color.colorToHSV(s.accent, it) }[0]) }
    SliderRow("Custom hue", hue, 0f, 360f, "${hue.toInt()}°") { h -> hue = h; upd { it.copy(accent = android.graphics.Color.HSVToColor(floatArrayOf(h, 0.72f, 0.82f)), preset = "custom") } }
    Choice("Font", listOf("sans" to "Sans", "rounded" to "Rounded", "serif" to "Serif", "mono" to "Mono"), s.font) { v -> upd { it.copy(font = v, preset = "custom") } }
    Text("Widgets can use sans, serif or mono. Rounded applies in the app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Choice("Density", listOf("comfortable" to "Comfortable", "compact" to "Compact", "large" to "Large type"), s.density) { v -> upd { it.copy(density = v, preset = "custom") } }
    SliderRow("Corner radius", s.radius.toFloat(), 8f, 36f, "${s.radius} dp") { v -> upd { it.copy(radius = v.toInt(), preset = "custom") } }
    SliderRow("Widget transparency", s.alpha.toFloat(), 40f, 100f, "${s.alpha}% opaque") { v -> upd { it.copy(alpha = v.toInt()) } }
    Text("Text stays readable at any transparency.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun TabsGroup(s: Settings) = Group("Widgets and tabs") {
    Text("Tabs", style = MaterialTheme.typography.labelLarge)
    val order = (s.tabOrder.map { Tab.fromKey(it) }.distinct() + Tab.values().filter { t -> s.tabOrder.none { it == t.key } })
    order.forEachIndexed { i, t ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TabGlyph(t); Spacer(Modifier.width(6.dp))
            Text(t.title, Modifier.weight(1f))
            IconButton(onClick = { if (i > 0) upd { o -> o.copy(tabOrder = order.map { it.key }.toMutableList().also { l -> val x = l.removeAt(i); l.add(i - 1, x) }) } }, enabled = i > 0) { Glyph(R.drawable.ic_chev_l, "Move up", size = 20.dp) }
            IconButton(onClick = { if (i < order.lastIndex) upd { o -> o.copy(tabOrder = order.map { it.key }.toMutableList().also { l -> val x = l.removeAt(i); l.add(i + 1, x) }) } }, enabled = i < order.lastIndex) { Glyph(R.drawable.ic_chev_r, "Move down", size = 20.dp) }
            Switch(s.enabled(t), { on -> upd { o -> o.copy(tabEnabled = o.tabEnabled + (t.key to on)) } })
        }
    }
    Text("A hidden tab leaves the all-in-one widget and is not offered as a separate widget.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun WidgetGroup(s: Settings) = Group("Each widget") {
    var key by remember { mutableStateOf("all") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WIDGET_KEYS.forEach { k -> FilterChip(key == k, { key = k }, label = { Text(if (k == "all") "All-in-one" else Tab.fromKey(k).short) }) }
    }
    WidgetCfgEditor(key, s)
}

@Composable
fun WidgetCfgEditor(key: String, s: Settings) {
    val cfg = s.widget(key)
    fun set(f: (WidgetCfg) -> WidgetCfg) = upd { o -> o.copy(widgets = o.widgets + (key to f(o.widget(key)))) }
    Choice("Style", listOf("card" to "Card", "flat" to "Flat", "glass" to "Glass", "minimal" to "Minimal"), cfg.style) { v -> set { it.copy(style = v) } }
    Toggle("Header", "Icon, title and count", cfg.showHeader) { v -> set { it.copy(showHeader = v) } }
    Choice("Max rows", listOf("0" to "Auto", "1" to "1", "2" to "2", "3" to "3", "4" to "4", "5" to "5"), cfg.maxRows.toString()) { v -> set { it.copy(maxRows = v.toInt()) } }
    Text("Accent for this widget", style = MaterialTheme.typography.labelLarge)
    Swatches(cfg.accent, true) { c -> set { it.copy(accent = c) } }
    if (key == "all") {
        Choice("Tab bar", listOf("icons" to "Icons", "labels" to "Labels", "hidden" to "Hidden"), cfg.chipMode) { v -> set { it.copy(chipMode = v) } }
        Choice("Opens on", s.orderedTabs().map { it.key to it.short }, cfg.defaultTab) { v -> set { it.copy(defaultTab = v) } }
    }
    val tabsWithSections = if (key == "all") Sections.byTab.keys.toList() else listOfNotNull(Tab.fromKey(key).takeIf { Sections.byTab.containsKey(it) })
    tabsWithSections.forEach { t ->
        Text("${t.short} cards", style = MaterialTheme.typography.labelLarge)
        val all = Sections.byTab[t]!!
        val ord = (cfg.order[t.key]?.filter { it in all } ?: emptyList()).let { o -> o + all.filter { it !in o } }
        ord.forEachIndexed { i, sec ->
            val hidden = "${t.key}.$sec" in cfg.hidden
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Sections.label(sec), Modifier.weight(1f))
                IconButton(onClick = { set { c -> c.copy(order = c.order + (t.key to ord.toMutableList().also { l -> val x = l.removeAt(i); l.add(i - 1, x) })) } }, enabled = i > 0) { Glyph(R.drawable.ic_chev_l, "Up", size = 20.dp) }
                IconButton(onClick = { set { c -> c.copy(order = c.order + (t.key to ord.toMutableList().also { l -> val x = l.removeAt(i); l.add(i + 1, x) })) } }, enabled = i < ord.lastIndex) { Glyph(R.drawable.ic_chev_r, "Down", size = 20.dp) }
                Switch(!hidden, { on -> set { c -> c.copy(hidden = if (on) c.hidden - "${t.key}.$sec" else c.hidden + "${t.key}.$sec") } })
            }
        }
    }
}

@Composable
fun BehaviorGroup(s: Settings, snap: Snapshot) {
    val ctx = LocalContext.current
    Group("Behavior") {
        Choice("Wake default for new answers and notes", listOf("quiet" to "Quiet", "wake" to "Wake"), if (s.wakeDefault) "wake" else "quiet") { v -> upd { it.copy(wakeDefault = v == "wake") } }
        Toggle("Night guard", "New composers start quiet during the window below, even if wake is the default. You can still switch wake on for one message.", s.nightGuard) { v -> upd { it.copy(nightGuard = v) } }
        if (s.nightGuard) {
            Stepper("From", fmtMinute(s, s.nightStart), { upd { o -> o.copy(nightStart = (o.nightStart - 30 + 1440) % 1440) } }, { upd { o -> o.copy(nightStart = (o.nightStart + 30) % 1440) } })
            Stepper("Until", fmtMinute(s, s.nightEnd), { upd { o -> o.copy(nightEnd = (o.nightEnd - 30 + 1440) % 1440) } }, { upd { o -> o.copy(nightEnd = (o.nightEnd + 30) % 1440) } })
        }
        Choice("Refresh interval", listOf("0" to "Manual", "15" to "15 min", "30" to "30 min", "60" to "1 h", "120" to "2 h"), s.refreshMin.toString()) { v -> upd { it.copy(refreshMin = v.toInt()) }; Refresher.schedule(ctx) }
        Text("Never faster than every 15 minutes. In the demo this reloads sample data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Toggle("Stale hint", "Show a hint when data is older than twice the interval", s.staleHint) { v -> upd { it.copy(staleHint = v) } }
        Toggle("Confirm before sending from a widget", "Tap an option, then confirm. Prevents stray taps.", s.confirmInWidget) { v -> upd { it.copy(confirmInWidget = v) } }
        Toggle("Haptics", null, s.haptics) { v -> upd { it.copy(haptics = v) } }
        Choice("Clock", listOf("system" to "System", "12" to "12 hour", "24" to "24 hour"), s.clock) { v -> upd { it.copy(clock = v) } }
        Toggle("Relative times", "\"8 min ago\" instead of the clock time", s.relativeTimes) { v -> upd { it.copy(relativeTimes = v) } }
    }
}

@Composable
fun DemoGroup(s: Settings) {
    Group("Demo mode") {
        Toggle("Demo mode", "On shows sample data. Off shows live data only, never sample data.", s.demo) { v -> upd { it.copy(demo = v) } }
        if (!s.demo) return@Group
        Text("Sample data so you can try every state. Not needed for daily use.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Choice("Scenario", listOf("normal" to "Normal", "busy" to "Busy", "empty" to "Empty", "offline" to "Offline", "error" to "Error"), s.scenario) { v -> upd { it.copy(scenario = v) } }
        Text("Try the empty, offline and error states. Offline and error queue your sends and retry with backoff.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { Store.simulateNewQuestion() }) { Text("New question arrives") }
            FilledTonalButton(onClick = { Store.refresh(true) }) { Text("Refresh now") }
            OutlinedButton(onClick = { Store.resetDemo() }) { Text("Reset demo data") }
        }
    }
}

@Composable
fun Stepper(label: String, value: String, minus: () -> Unit, plus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        OutlinedButton(onClick = minus) { Text("-30 min") }
        Text(value, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = plus) { Text("+30 min") }
    }
}

@Composable
fun ConnectionGroup() {
    val ctx = LocalContext.current
    var url by remember { mutableStateOf(Conn.url(ctx)) }
    var token by remember { mutableStateOf(Conn.token(ctx)) }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun paste(): String? {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim()
    }
    fun scan(into: (String) -> Unit) {
        try {
            com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(ctx).startScan()
                .addOnSuccessListener { b -> b.rawValue?.trim()?.let(into) }
                .addOnFailureListener { msg = "Scan did not work: ${it.message ?: "cancelled"}. Paste instead." }
        } catch (e: Throwable) { msg = "Scanner is not available on this phone. Paste instead." }
    }
    Group("Live feed connection") {
        Text(if (Conn.configured(ctx)) "Saved, encrypted, on this phone." else "Not connected yet.", style = MaterialTheme.typography.titleMedium)
        Text("Read-only. The app reads the feed link below (nothing added to it) with your access token, about every 15 minutes, and sends nothing back. Notes you write stay on this phone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Feed link (https://...)") }, singleLine = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Paste link", primary = false) { paste()?.let { url = it } }
            PillButton("Scan QR", primary = false) { scan { url = it } }
        }
        OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth(), label = { Text("Access token") }, singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Paste token", primary = false) { paste()?.let { token = it } }
            PillButton("Scan QR", primary = false) { scan { token = it } }
        }
        if (url.isNotBlank() && !url.startsWith("https://")) Text("The link must start with https:// so the connection is encrypted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Save", enabled = url.startsWith("https://") && token.isNotBlank()) {
                Conn.save(ctx, url.trim(), token.trim()); msg = "Saved, encrypted, on this phone."; Store.refresh(true)
            }
            PillButton("Test connection", primary = false, enabled = !busy) {
                busy = true; msg = "Testing..."
                kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val r = Store.testConnection(url, token)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { msg = r; busy = false }
                }
            }
            if (Conn.configured(ctx)) PillButton("Clear", primary = false) { Conn.clear(ctx); url = ""; token = ""; msg = "Cleared."; Store.changed() }
        }
        if (msg.isNotBlank()) Text(msg, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun UpdatesGroup(s: Settings) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf("") }
    Group("App updates") {
        Text("Installed: ${Updater.installedName(ctx)} (build ${Updater.installedCode(ctx)})", style = MaterialTheme.typography.titleMedium)
        Text("The app checks for a new version when it opens and asks before doing anything. Updates install over this one and keep your settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PillButton("Check for update") {
            status = "Checking..."
            kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val r = AppUpdate.manualCheck(ctx)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { status = r }
            }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium)
        Text("If a link ever breaks, the browser way still works:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(s.updateUrl, { v -> upd { it.copy(updateUrl = v) } }, Modifier.fillMaxWidth(), label = { Text("Update link") }, singleLine = true)
        PillButton("Open update link", enabled = s.updateUrl.isNotBlank()) { status = Updater.openLink(ctx, s.updateUrl) ?: "" }
    }
}


@Composable
fun BackupGroup() {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    Group("Backup and reset") {
        Text("Copy your whole look and widget setup as text, keep it anywhere, and paste it back later or on another phone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Copy settings") {
                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Grok Bot Widget settings", Store.settings().toJson()))
                msg = "Settings copied."
            }
            PillButton("Paste settings") {
                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                val ok = t != null && Settings.isValidExport(t)
                if (ok) { val n = Settings.fromJson(t); upd { n }; msg = "Settings applied." } else msg = "Clipboard does not hold Grok Bot Widget settings."
            }
            PillButton("Reset to defaults") { upd { Settings().copy(updateUrl = it.updateUrl) }; msg = "Reset. Update link kept." }
        }
        if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodyMedium)
    }
}

val SECTIONS = listOf("Connection", "Appearance", "Tabs and widgets", "Notes", "Behavior", "Data and updates", "Demo")

/** Bot names known to the app: from the live feed or the demo data. */
fun knownBots(snap: Snapshot): List<String> = snap.bots.map { it.name }.distinct()

@Composable
fun NoteBotsGroup(s: Settings, snap: Snapshot) = Group("Notes: which bot") {
    val bots = knownBots(snap)
    Text("Star the leadership bots so they sit at the top of the list when you address a note. Turn on Chip to get a bot as a one-tap chip on the Notes page.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (bots.isEmpty()) Text("No bots known yet. They appear once the feed has been read.", style = MaterialTheme.typography.bodyMedium)
    sortedBots(bots, s).forEach { b ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(b, Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = { upd { o -> o.copy(starBots = if (b in o.starBots) o.starBots - b else o.starBots + b) } }) { Text(if (b in s.starBots) "Starred" else "Star") }
            FilterChip(b in s.chipBots, { upd { o -> o.copy(chipBots = if (b in o.chipBots) o.chipBots - b else o.chipBots + b) } }, label = { Text("Chip") })
        }
    }
}

fun sortedBots(bots: List<String>, s: Settings): List<String> = bots.sortedWith(compareBy({ it !in s.starBots }, { it.lowercase() }))
