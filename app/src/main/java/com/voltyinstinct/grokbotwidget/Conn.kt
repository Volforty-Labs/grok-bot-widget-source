package com.voltyinstinct.grokbotwidget

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Encrypted storage for the future live-server connection. No network in this build. */
object Conn {
    private fun prefs(ctx: Context) = EncryptedSharedPreferences.create(
        ctx, "gbw_conn",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)

    fun url(ctx: Context) = try { prefs(ctx).getString("url", "") ?: "" } catch (e: Throwable) { "" }
    fun token(ctx: Context) = try { prefs(ctx).getString("token", "") ?: "" } catch (e: Throwable) { "" }
    fun configured(ctx: Context) = url(ctx).isNotBlank() && token(ctx).isNotBlank()
    fun save(ctx: Context, url: String, token: String) { try { prefs(ctx).edit().putString("url", url).putString("token", token).apply() } catch (e: Throwable) { } }
    fun clear(ctx: Context) { try { prefs(ctx).edit().clear().apply() } catch (e: Throwable) { } }
}
