package dev.gitlive.notes.shared

/** Crashlytics where it exists (Android, Apple); a no-op on the JVM, JS and Wasm, which have no Crashlytics SDK. */
expect class CrashReporter() {
    fun setUserId(id: String)
    fun log(message: String)
    fun setCustomKey(key: String, value: String)
    fun recordException(error: Throwable)
}

/** Cloud Messaging settings only the Android SDK has; see the androidMain actual. */
expect fun configureMessagingExports(messaging: com.google.firebase.messaging.FirebaseMessaging)
