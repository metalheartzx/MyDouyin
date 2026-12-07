package dev.margbug.mydouyin.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import dev.margbug.mydouyin.phone.core.CoreBridge
import dev.margbug.mydouyin.phone.core.CoreRuntime
import dev.margbug.mydouyin.phone.ui.PhoneHome
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PhoneHome() }
        lifecycleScope.launch {
            runCatching { CoreRuntime.start(applicationContext) }
                .onSuccess { endpoint ->
                    getSharedPreferences("phone-core", MODE_PRIVATE).edit()
                        .putString("apiBaseUrl", endpoint.apiBaseUrl)
                        .putString("token", endpoint.token)
                        .apply()
                }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (CoreBridge.loadError == null) runCatching { CoreBridge.trimMemory(level) }
    }

    override fun onDestroy() {
        if (isFinishing && CoreBridge.loadError == null) runCatching { CoreBridge.stopCore() }
        super.onDestroy()
    }
}
