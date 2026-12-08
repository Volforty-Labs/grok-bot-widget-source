@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.voltyinstinct.grokbotwidget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun rememberStore(): Pair<Settings, Snapshot> {
    val rev = Store.rev.intValue
    return remember(rev) { Store.settings() to Store.snapshot() }
}

@Composable
fun rememberHaptics(s: Settings): () -> Unit {
    val h = LocalHapticFeedback.current
    return { if (s.haptics) h.performHapticFeedback(HapticFeedbackType.LongPress) }
}

fun fmtTime(s: Settings, now: Long, then: Long): String {
    if (s.relativeTimes) return RelTime.relative(now, then)
    val pattern = when (s.clock) { "24" -> "EEE HH:mm"; "12" -> "EEE h:mm a"; else -> if (android.text.format.DateFormat.is24HourFormat(Store.ctx())) "EEE HH:mm" else "EEE h:mm a" }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(then))
}

fun fmtMinute(s: Settings, minute: Int): String {
    val h24 = when (s.clock) { "24" -> true; "12" -> false; else -> android.text.format.DateFormat.is24HourFormat(Store.ctx()) }
    return RelTime.clock(minute, h24)
}

@Composable
fun GCard(modifier: Modifier = Modifier, tone: Color = MaterialTheme.colorScheme.surfaceContainer, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.large
    val brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(tone, tone.copy(alpha = 0.82f)))
    val m = modifier.clip(shape).background(brush).let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Column(m.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun Eyebrow(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, letterSpacing = 1.sp)
}

@Composable
fun TabGlyph(tab: Tab, tint: Color = MaterialTheme.colorScheme.primary, size: Dp = 22.dp) {
    Icon(painterResource(tab.icon), contentDescription = tab.title, tint = tint, modifier = Modifier.size(size))
}

@Composable
fun Glyph(res: Int, desc: String?, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 22.dp) {
    Icon(painterResource(res), contentDescription = desc, tint = tint, modifier = Modifier.size(size))
}

/** Shape plus color so color is never the only signal: round working, square waiting, triangle stuck. */
@Composable
fun StatusDot(state: BotState, size: Dp = 14.dp) {
    val c = when (state) { BotState.WORKING -> Color(0xFF2E9E4F); BotState.WAITING -> Color(0xFFE08A00); BotState.STUCK -> Color(0xFFD93025) }
    val desc = when (state) { BotState.WORKING -> "working"; BotState.WAITING -> "waiting"; BotState.STUCK -> "stuck" }
    Canvas(Modifier.size(size).semantics { contentDescription = desc }) {
        when (state) {
            BotState.WORKING -> drawCircle(c)
            BotState.WAITING -> drawRoundRect(c, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.toPx() * 0.15f), size = Size(this.size.width, this.size.height))
            BotState.STUCK -> drawPath(Path().apply { moveTo(this@Canvas.size.width / 2, 0f); lineTo(this@Canvas.size.width, this@Canvas.size.height); lineTo(0f, this@Canvas.size.height); close() }, c)
        }
    }
}

@Composable
fun Gauge(fraction: Float, label: String, caption: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    val anim by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "gauge")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val fill = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Box(modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val st = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 135f, 270f, false, style = st)
            drawArc(fill, 135f, 270f * anim, false, style = st)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleLarge)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BarsChart(values: List<Int>, modifier: Modifier = Modifier, labels: List<String> = emptyList()) {
    val max = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    val c = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(modifier.height(88.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            val f by animateFloatAsState(v.toFloat() / max, tween(700), label = "bar$i")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(track))
                    Box(Modifier.fillMaxWidth().fillMaxHeight(f.coerceAtLeast(0.04f)).clip(RoundedCornerShape(6.dp)).background(c))
                }
                if (labels.isNotEmpty()) Text(labels.getOrElse(i) { "" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Banner(text: String, tone: Color, onTone: Color, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(tone).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = onTone, style = MaterialTheme.typography.bodyMedium)
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action, color = onTone, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun StatusBanners(s: Settings, snap: Snapshot) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (snap.live) {
            val t = if (snap.generatedAt > 0) " Last updated ${fmtTime(s, System.currentTimeMillis(), snap.generatedAt)}." else ""
            when {
                snap.liveNote.startsWith("Not connected") -> Banner(snap.liveNote, cs.secondaryContainer, cs.onSecondaryContainer)
                snap.status == DataStatus.OFFLINE -> Banner("No connection. Showing saved data.$t", cs.secondaryContainer, cs.onSecondaryContainer, "Retry") { Store.refresh(true) }
                snap.status == DataStatus.ERROR -> Banner("${snap.liveNote.ifBlank { "Could not refresh" }}. Showing saved data.$t", cs.errorContainer, cs.onErrorContainer, "Retry") { Store.refresh(true) }
                s.staleHint && Store.isStale() -> Banner("Data is out of date.$t", cs.surfaceContainerHigh, cs.onSurface, "Refresh") { Store.refresh(true) }
            }
            return@Column
        }
        when (snap.status) {
            DataStatus.OFFLINE -> Banner("Offline. Showing saved data. Answers and notes are queued and will send when you are back.", cs.secondaryContainer, cs.onSecondaryContainer, "Retry") { Store.refresh(true) }
            DataStatus.ERROR -> Banner("Could not refresh. Showing saved data.", cs.errorContainer, cs.onErrorContainer, "Retry") { Store.refresh(true) }
            else -> if (s.staleHint && Store.isStale()) Banner("Data is out of date.", cs.surfaceContainerHigh, cs.onSurface, "Refresh") { Store.refresh(true) }
        }
        if (snap.unsent > 0) Banner("${snap.unsent} message${if (snap.unsent == 1) "" else "s"} waiting to send.", cs.tertiaryContainer, cs.onSurface)
    }
}

@Composable
fun EmptyState(title: String, body: String, icon: Int) {
    Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Glyph(icon, null, MaterialTheme.colorScheme.onPrimaryContainer, 32.dp)
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PillButton(text: String, primary: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) {
    if (primary) Button(onClick, enabled = enabled, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)) { Text(text) }
    else FilledTonalButton(onClick, enabled = enabled, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) { Text(text) }
}
