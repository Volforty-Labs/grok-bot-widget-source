package com.voltyinstinct.grokbotwidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shown when a widget is dropped on the home screen (and on reconfigure): pick what this widget shows. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)
        val wid = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        Store.init(this)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(wid)?.provider?.className ?: ""
        val key = when (provider.substringAfterLast('.')) {
            "AllWidgetReceiver" -> "all"; "QuestionsWidgetReceiver" -> "questions"; "VoltyWidgetReceiver" -> "volty"
            "FundWidgetReceiver" -> "fund"; "RemindersWidgetReceiver" -> "reminders"; "UsageWidgetReceiver" -> "usage"
            "NotesWidgetReceiver" -> "notes"; "AlertsWidgetReceiver" -> "alerts"; "BotsWidgetReceiver" -> "bots"
            else -> "all"
        }
        val label = if (key == "all") "All-in-one" else Tab.fromKey(key).short
        setContent {
            val rev = Store.rev.intValue
            val s = remember(rev) { Store.settings() }
            GbwTheme(s) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
                        Text("Set up: $label", style = MaterialTheme.typography.headlineSmall)
                        Text("Changes save as you tap and show on the widget right away. You can change everything later in the app under Settings > Each widget.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        WidgetCfgEditor(key, s)
                    }
                    Button({
                        WidgetUpdater.updateAllAsync(applicationContext)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)); finish()
                    }, Modifier.fillMaxWidth().padding(20.dp)) { Text("Add widget") }
                }
            }
        }
    }
}
