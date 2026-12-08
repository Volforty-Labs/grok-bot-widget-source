package com.voltyinstinct.grokbotwidget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * In-app updater, same behaviour as Remote Panel: on open, quietly checks a small JSON on Drive;
 * if a newer build exists the app asks "update now?", downloads the APK and hands it to the system
 * installer. Same signing key, so it installs over the old one and keeps everything.
 * The browser-link updater above stays as the fallback when a link cannot be reached.
 */
object AppUpdate {
    private const val MANIFEST_URL = "https://drive.usercontent.google.com/download?id=1HgGCQt8GNQYAtmOqjSdIzN22Oh6AqZjM&export=download&confirm=t"

    data class Info(val versionCode: Int, val versionName: String, val url: String, val notes: String)

    var available by mutableStateOf<Info?>(null)
    var downloading by mutableStateOf(false)
    var progress by mutableIntStateOf(0)

    const val BROKEN_MSG = "The update link is broken. Ask your Instinct bot for a new link."

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("grokupdate", Context.MODE_PRIVATE)

    private fun get(url: String, timeoutMs: Int = 6000): ByteArray {
        val h = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        h.connectTimeout = timeoutMs; h.readTimeout = timeoutMs
        h.instanceFollowRedirects = true
        h.setRequestProperty("User-Agent", "GrokBotWidget-Updater")
        return h.inputStream.use { it.readBytes() }
    }

    /** Blocking. Returns the newer version, null when up to date. Throws on network/broken. */
    fun fetchNewer(ctx: Context): Info? {
        val j = JSONObject(String(get(MANIFEST_URL)))
        val info = Info(j.getInt("versionCode"), j.getString("versionName"), j.getString("url"), j.optString("notes"))
        return if (info.versionCode > Updater.installedCode(ctx)) info else null
    }

    /** Quiet check on app open: newer version -> dialog; network trouble -> nothing shown. */
    fun autoCheck(ctx: Context) {
        try { fetchNewer(ctx)?.let { available = it } } catch (e: Exception) { /* stay silent */ }
    }

    /** Manual check from Settings: reports everything, including a broken link. */
    fun manualCheck(ctx: Context): String = try {
        val n = fetchNewer(ctx)
        if (n != null) { available = n; "New version ${n.versionName} found." } else "You are on the latest version."
    } catch (e: Exception) { BROKEN_MSG }

    /** Blocking download with validation. Throws on failure so the caller can show BROKEN_MSG. */
    fun download(ctx: Context, info: Info, onProgress: (Int) -> Unit): File {
        val h = java.net.URL(info.url).openConnection() as java.net.HttpURLConnection
        h.connectTimeout = 8000; h.readTimeout = 15000; h.instanceFollowRedirects = true
        h.setRequestProperty("User-Agent", "GrokBotWidget-Updater")
        val total = h.contentLength
        val dir = File(ctx.getExternalFilesDir(null), "updates"); dir.mkdirs()
        val f = File(dir, "grok-widget-update.apk")
        h.inputStream.use { inp ->
            f.outputStream().use { out ->
                val buf = ByteArray(64 * 1024); var done = 0L; var n: Int
                while (inp.read(buf).also { n = it } != -1) {
                    out.write(buf, 0, n); done += n
                    if (total > 0) onProgress(((done * 100) / total).toInt())
                }
            }
        }
        // Validation: an APK is a zip (PK). Drive sends an HTML page when the link is broken or blocked.
        val head = ByteArray(2)
        f.inputStream().use { if (it.read(head) != 2) throw Exception("empty") }
        if (head[0] != 'P'.code.toByte() || head[1] != 'K'.code.toByte() || f.length() < 300_000) {
            f.delete(); throw Exception("not an apk")
        }
        // Never install an older or same build: read the APK's own versionCode.
        @Suppress("DEPRECATION") val ai = ctx.packageManager.getPackageArchiveInfo(f.absolutePath, 0)
        val newCode = ai?.longVersionCode ?: 0L
        if (newCode <= Updater.installedCode(ctx)) { f.delete(); throw Exception("not newer") }
        return f
    }

    /** Remember what shipped, so the next open after the update can say what changed. */
    fun markWhatsNew(ctx: Context, info: Info) {
        prefs(ctx).edit().putString("whatsnew", JSONObject().put("code", info.versionCode).put("name", info.versionName).put("notes", info.notes).toString()).apply()
    }

    /** After an update landed, returns its notes once and clears the marker; null otherwise. */
    fun consumeWhatsNew(ctx: Context): Info? {
        val s = prefs(ctx).getString("whatsnew", null) ?: return null
        return try {
            val j = JSONObject(s)
            if (Updater.installedCode(ctx) >= j.getInt("code")) {
                prefs(ctx).edit().remove("whatsnew").apply()
                Info(j.getInt("code"), j.getString("name"), "", j.optString("notes")).takeIf { it.notes.isNotBlank() }
            } else null
        } catch (e: Exception) { null }
    }

    /** Hands the APK to the system installer. First time, Android asks to allow installs from this app. */
    fun install(ctx: Context, f: File): String? {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            try {
                ctx.startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return "Android asks once: allow installs from this app, then tap Update now again."
            } catch (e: Exception) { return "Open Android Settings > Apps > this app > Install unknown apps, then try again." }
        }
        return try {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            null
        } catch (e: Exception) { "The installer could not open the file. Download it from the link your bot sent instead." }
    }
}

// ---- dialogs ----

@Composable
fun UpdateDialogs(whatsNew: AppUpdate.Info?, dismissWhatsNew: () -> Unit) {
    val ctx = LocalContext.current
    AppUpdate.available?.let { info ->
        var err by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        val busy = AppUpdate.downloading
        val prog = AppUpdate.progress
        AlertDialog(onDismissRequest = { if (!busy) AppUpdate.available = null },
            title = { Text("Version ${info.versionName} is ready") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (info.notes.isNotBlank()) Text(info.notes)
                    Text("The update downloads inside the app and installs over this one. Your settings and widgets stay as they are.")
                    if (busy) {
                        LinearProgressIndicator(progress = { prog / 100f }, modifier = Modifier.fillMaxWidth())
                        Text("Downloading... $prog%")
                    }
                    if (note.isNotBlank()) Text(note)
                    if (err.isNotBlank()) Text(err)
                }
            },
            confirmButton = {
                TextButton({
                    err = ""; note = ""
                    AppUpdate.downloading = true
                    GlobalScope.launch(Dispatchers.IO) {
                        try {
                            val f = AppUpdate.download(ctx, info) { p -> AppUpdate.progress = p }
                            AppUpdate.downloading = false
                            AppUpdate.markWhatsNew(ctx, info)
                            val e = AppUpdate.install(ctx, f)
                            if (e != null) withContext(Dispatchers.Main) { note = e }
                        } catch (ex: Exception) {
                            AppUpdate.downloading = false
                            withContext(Dispatchers.Main) { err = AppUpdate.BROKEN_MSG }
                        }
                    }
                }, enabled = !busy) { Text(if (busy) "Working..." else "Update now") }
            },
            dismissButton = { TextButton({ AppUpdate.available = null }, enabled = !busy) { Text("Later") } })
    }
    whatsNew?.let { info ->
        AlertDialog(onDismissRequest = dismissWhatsNew,
            title = { Text("What's new in ${info.versionName}") },
            text = { Text(info.notes) },
            confirmButton = { TextButton(dismissWhatsNew) { Text("Nice") } })
    }
}
