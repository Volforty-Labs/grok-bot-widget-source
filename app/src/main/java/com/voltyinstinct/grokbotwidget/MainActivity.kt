package com.voltyinstinct.grokbotwidget

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    private var route by mutableStateOf<String?>(null)
    private var qid by mutableStateOf<String?>(null)
    private var prefill by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIntent(intent)
        setContent {
            val rev = Store.rev.intValue
            val s = remember(rev) { Store.settings() }
            GbwTheme(s) { GbwApp(route, qid, prefill) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        Store.processOutbox(); Store.refreshIfDue(); Store.changed()
    }

    private fun readIntent(i: Intent?) {
        route = i?.getStringExtra("route"); qid = i?.getStringExtra("qid"); prefill = i?.getStringExtra("prefill")
    }
}
