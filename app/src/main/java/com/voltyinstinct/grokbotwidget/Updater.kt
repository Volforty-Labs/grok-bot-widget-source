package com.voltyinstinct.grokbotwidget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/**
 * Updates are manual. The app has no network permission and cannot install anything: it only shows the
 * installed version and opens the update link in the browser. The browser downloads the APK and the
 * phone's own installer takes over.
 */
object Updater {
    fun installedCode(ctx: Context): Long {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    }

    fun installedName(ctx: Context): String = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"

    /** Returns an error message, or null when the browser was opened. */
    fun openLink(ctx: Context, rawLink: String): String? {
        val link = rawLink.trim()
        if (link.isEmpty()) return "Paste the update link first."
        if (!DriveLink.isHttps(link)) return "The link must start with https://"
        return try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); null
        } catch (e: Exception) { "No browser found to open the link." }
    }
}
