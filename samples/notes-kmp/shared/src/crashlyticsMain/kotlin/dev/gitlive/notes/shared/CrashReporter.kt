package dev.gitlive.notes.shared

import com.google.firebase.crashlytics.FirebaseCrashlytics

actual class CrashReporter {
    private val crashlytics = FirebaseCrashlytics.getInstance()
    actual fun setUserId(id: String) = crashlytics.setUserId(id)
    actual fun log(message: String) = crashlytics.log(message)
    actual fun setCustomKey(key: String, value: String) = crashlytics.setCustomKey(key, value)
    actual fun recordException(error: Throwable) = crashlytics.recordException(error)
}
