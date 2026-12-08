package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback

object K {
    val TAB = ActionParameters.Key<String>("tab")
    val DIR = ActionParameters.Key<Int>("dir")
    val QID = ActionParameters.Key<String>("qid")
    val OPT = ActionParameters.Key<String>("opt")
    val WAKE = ActionParameters.Key<Boolean>("wake")
    val RID = ActionParameters.Key<String>("rid")
    val AID = ActionParameters.Key<String>("aid")
    val KEY = ActionParameters.Key<String>("wkey")
    val ROUTE = ActionParameters.Key<String>("route")
    val PREFILL = ActionParameters.Key<String>("prefill")
}

private suspend fun wid(ctx: Context, id: GlanceId) = GlanceAppWidgetManager(ctx).getAppWidgetId(id)

private fun refresh(ctx: Context) = WidgetUpdater.updateAllAsync(ctx)

class SwitchTabAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context)
        val id = wid(context, glanceId)
        val s = Store.settings(); val tabs = s.orderedTabs(); if (tabs.isEmpty()) return
        val cur = Store.widgetTab(id, Tab.fromKey(s.widget("all").defaultTab))
        val target = parameters[K.TAB]?.let { Tab.fromKey(it) } ?: run {
            val i = tabs.indexOf(cur).let { if (it < 0) 0 else it }
            tabs[(i + (parameters[K.DIR] ?: 1) + tabs.size) % tabs.size]
        }
        Store.setWidgetTab(id, target); Store.setPending(id, null); Store.setExpanded(id, null)
        refresh(context)
    }
}

class SelectQuestionAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); val id = wid(context, glanceId)
        Store.setExpanded(id, parameters[K.QID]); Store.setPending(id, null); refresh(context)
    }
}

class SelectOptionAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); val id = wid(context, glanceId)
        val q = parameters[K.QID] ?: return; val o = parameters[K.OPT] ?: return
        val s = Store.settings()
        if (s.confirmInWidget) { Store.setPending(id, q, o, Store.currentWakeStart()); refresh(context) }
        else Store.snapshot().questions.firstOrNull { it.id == q }?.let { Store.submitAnswer(it, o, Store.currentWakeStart()) }
    }
}

class ConfirmSendAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); val id = wid(context, glanceId)
        val p = Store.pending(id) ?: return
        val wake = parameters[K.WAKE] ?: p.third
        Store.setPending(id, null)
        Store.snapshot().questions.firstOrNull { it.id == p.first }?.let { Store.submitAnswer(it, p.second, wake) }
        refresh(context)
    }
}

class CancelPendingAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); Store.setPending(wid(context, glanceId), null); refresh(context)
    }
}

class TickReminderAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); parameters[K.RID]?.let { Store.toggleReminder(it) }; refresh(context)
    }
}

class AckAlertAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Store.init(context); parameters[K.AID]?.let { Store.ack(it) }; refresh(context)
    }
}
