package dev.margbug.mydouyin.phone.core

import android.content.Context
import org.json.JSONObject
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Starts the in-process Go backend and returns its authenticated loopback endpoint. */
object CoreRuntime {
    data class Endpoint(val apiBaseUrl: String, val token: String)

    suspend fun start(context: Context): Endpoint = withContext(Dispatchers.IO) {
        CoreBridge.loadError?.let { error("Go core unavailable: ${it.message}") }
        val prefs = context.getSharedPreferences("phone-core", Context.MODE_PRIVATE)
        val deviceId = prefs.getString("deviceId", null) ?: "android-phone-${UUID.randomUUID()}".also {
            prefs.edit().putString("deviceId", it).apply()
        }
        val dataDir = context.filesDir.resolve("core").apply { mkdirs() }
        val cacheDir = context.cacheDir.resolve("core").apply { mkdirs() }
        val config = JSONObject()
            .put("deviceId", deviceId)
            .put("deviceName", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            .put("appVersion", "0.1.0")
            .put("enableRemoteWeb", false)
        val result = JSONObject(CoreBridge.startCore(dataDir.absolutePath, cacheDir.absolutePath, config.toString()))
        result.optString("error").takeIf { it.isNotBlank() }?.let { error(it) }
        val base = result.optString("apiBaseUrl")
        val token = result.optString("token")
        check(base.isNotBlank() && token.isNotBlank()) { "Go core returned no API endpoint" }
        Endpoint(base, token)
    }
}
