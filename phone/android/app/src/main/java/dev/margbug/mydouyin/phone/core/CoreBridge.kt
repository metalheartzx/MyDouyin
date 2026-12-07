package dev.margbug.mydouyin.phone.core

/** JNI contract implemented by cmd/phonecore. */
object CoreBridge {
    val loadError: Throwable? = try {
        System.loadLibrary("mydouyin_phone_core")
        null
    } catch (e: UnsatisfiedLinkError) {
        e
    } catch (e: SecurityException) {
        e
    }

    external fun startCore(dataDir: String, cacheDir: String, configJson: String): String
    external fun stopCore()
    external fun trimMemory(level: Int)
}
