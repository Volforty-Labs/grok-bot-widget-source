package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

abstract class BaseReceiver(private val k: String) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget get() = GbwWidget(k)
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        Store.init(context); appWidgetIds.forEach { Store.forgetWidget(it) }
        super.onDeleted(context, appWidgetIds)
    }
}

class AllWidgetReceiver : BaseReceiver("all")
class QuestionsWidgetReceiver : BaseReceiver("questions")
class VoltyWidgetReceiver : BaseReceiver("volty")
class FundWidgetReceiver : BaseReceiver("fund")
class RemindersWidgetReceiver : BaseReceiver("reminders")
class UsageWidgetReceiver : BaseReceiver("usage")
class NotesWidgetReceiver : BaseReceiver("notes")
class AlertsWidgetReceiver : BaseReceiver("alerts")
class BotsWidgetReceiver : BaseReceiver("bots")
