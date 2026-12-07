package dev.gitlive.notes.shared

import com.google.firebase.messaging.FirebaseMessaging

actual class CrashReporter {
    actual fun setUserId(id: String) {}
    actual fun log(message: String) {}
    actual fun setCustomKey(key: String, value: String) {}
    actual fun recordException(error: Throwable) {}
}

actual fun configureMessagingExports(messaging: FirebaseMessaging) {}
