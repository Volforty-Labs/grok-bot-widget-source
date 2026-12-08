package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetUpdater {
    private val scope = CoroutineScope(Dispatchers.Default)
    fun updateAllAsync(ctx: Context) {
        val c = ctx.applicationContext
        scope.launch { WIDGET_KEYS.forEach { runCatching { GbwWidget(it).updateAll(c) } } }
    }
}
