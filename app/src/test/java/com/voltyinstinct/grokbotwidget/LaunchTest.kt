package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Launch regression, same idea as Remote Panel's LaunchTest: 0.3.2 changed the manifest (INTERNET,
 * install permission, FileProvider) and added updater hooks at the root, so startup itself is now
 * guarded. Any exception during launch or first composition fails the suite instead of a phone.
 */
/** WorkManager is not auto-initialized under Robolectric; give GrokApp.onCreate a test instance first. */
class GrokTestApp : GrokApp() {
    override fun onCreate() {
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(this)
        super.onCreate()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = GrokTestApp::class)
class LaunchTest {

    @Test
    fun `launches fresh and composes the home screen`() {
        ApplicationProvider.getApplicationContext<Context>()
        Robolectric.buildActivity(MainActivity::class.java).create().start().resume().visible().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun `launches with stored settings from 0-3-1`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("gbw_state", Context.MODE_PRIVATE).edit()
            .putString("settings", """{"updateUrl":"https://drive.google.com/file/d/1DiK_zW4g-0XScVMUXfTpa1q6KQ3ugaES/view"}""")
            .putLong("seedAt", 1L)
            .apply()
        Robolectric.buildActivity(MainActivity::class.java).create().start().resume().visible().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun `launches in live mode with no connection and shows not connected`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("gbw_state", Context.MODE_PRIVATE).edit()
            .putString("settings", """{"demo":false}""").putLong("seedAt", 1L).apply()
        Store.resetForTest(ctx)
        Robolectric.buildActivity(MainActivity::class.java).create().start().resume().visible().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val snap = Store.snapshot()
        org.junit.Assert.assertTrue(snap.live)
        org.junit.Assert.assertTrue(snap.questions.isEmpty() && snap.bots.isEmpty())
    }

    @Test
    fun `launches live mode with a cached feed`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val d = Feed.parse(FeedTest.SAMPLE)
        ctx.getSharedPreferences("gbw_state", Context.MODE_PRIVATE).edit()
            .putString("settings", """{"demo":false}""").putLong("seedAt", 1L).putString("feedCache", Feed.toCache(d)).apply()
        Store.resetForTest(ctx)
        Robolectric.buildActivity(MainActivity::class.java).create().start().resume().visible().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        org.junit.Assert.assertEquals(3, Store.snapshot().bots.size)
    }
}
