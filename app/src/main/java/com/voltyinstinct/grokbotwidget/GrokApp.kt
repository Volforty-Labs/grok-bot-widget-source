package com.voltyinstinct.grokbotwidget

import android.app.Application
import androidx.work.*
import java.util.concurrent.TimeUnit

open class GrokApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Store.onChanged = { WidgetUpdater.updateAllAsync(this) }
        Store.liveScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main + kotlinx.coroutines.SupervisorJob())
        Refresher.schedule(this)
    }
}

object Refresher {
    fun schedule(ctx: android.content.Context) {
        val wm = WorkManager.getInstance(ctx)
        val st = Store.settings()
        val min = if (st.demo) st.refreshMin else 15
        if (min == 0) { wm.cancelUniqueWork("refresh"); return }
        val req = PeriodicWorkRequestBuilder<RefreshWorker>(min.coerceAtLeast(15).toLong(), TimeUnit.MINUTES).build()
        wm.enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}

class RefreshWorker(ctx: android.content.Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        Store.init(applicationContext)
        if (Store.isLive()) { Store.refreshLiveBlocking(); Store.onChanged?.invoke() }
        else Store.refresh(manual = false)
        return Result.success()
    }
}
