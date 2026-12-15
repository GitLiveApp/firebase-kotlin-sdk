/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase.crashlytics

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import dev.gitlive.firebase.UnsupportedOnJs
import dev.gitlive.firebase.crashlytics.externals.getCrashlytics
import dev.gitlive.firebase.crashlytics.externals.recordError
import kotlin.js.json
import dev.gitlive.firebase.crashlytics.externals.Crashlytics as JsCrashlytics
import dev.gitlive.firebase.crashlytics.externals.log as jsLog

/**
 * The JS SDK sends each error and log as it is recorded and has no custom keys, user ID or collection setting of its
 * own, so this class keeps them: the custom keys and the user ID (as the `user.id` attribute) are attached to every
 * error and log it sends, uncaught errors included, which it reports itself (the SDK's own listeners are off).
 *
 * @property js The underlying Firebase JS SDK object.
 */
public actual class FirebaseCrashlytics internal constructor(public val js: JsCrashlytics) {
    private val customKeys = mutableMapOf<String, Any>()
    private var collectionEnabled = true

    init {
        reportUncaughtErrors { error -> if (collectionEnabled) recordError(js, error, attributes(emptyMap())) }
    }

    /** Completes with `false`: the JS SDK sends every report as it is recorded and keeps none on the device. */
    public actual fun checkForUnsentReports(): Task<Boolean> = TaskCompletionSource<Boolean>().apply { setResult(false) }.task

    /** Does nothing: the JS SDK keeps no reports on the device. */
    public actual fun deleteUnsentReports() {}

    /** Returns `false`: the JS SDK does not track previous runs. */
    @UnsupportedOnJs
    public actual fun didCrashOnPreviousExecution(): Boolean = false

    public actual val isCrashlyticsCollectionEnabled: Boolean get() = collectionEnabled

    /** Sends [message] as a log entry of the current session, with the custom keys and the user ID. */
    public actual fun log(message: String) {
        if (collectionEnabled) jsLog(js, message, attributes(emptyMap()))
    }

    public actual fun recordException(throwable: Throwable) {
        recordException(throwable, emptyMap())
    }

    public actual fun recordException(throwable: Throwable, keysAndValues: CustomKeysAndValues) {
        recordException(throwable, keysAndValues.keysAndValues)
    }

    private fun recordException(throwable: Throwable, eventKeys: Map<String, Any>) {
        if (collectionEnabled) recordError(js, throwable.toJsError(), attributes(eventKeys))
    }

    /** Does nothing: the JS SDK keeps no reports on the device; with collection disabled they are dropped. */
    @UnsupportedOnJs
    public actual fun sendUnsentReports() {}

    /**
     * Enables or disables collection. The JS SDK has no such setting, so with collection disabled this class drops
     * every error and log instead of keeping them on the device.
     */
    public actual fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }

    /** Like the `Boolean` overload, where `null` clears the setting: collection is then enabled, the JS SDK's default. */
    public actual fun setCrashlyticsCollectionEnabled(enabled: Boolean?) {
        collectionEnabled = enabled ?: true
    }

    public actual fun setCustomKey(key: String, value: Boolean) {
        customKeys[key] = value
    }
    public actual fun setCustomKey(key: String, value: Double) {
        customKeys[key] = value
    }
    public actual fun setCustomKey(key: String, value: Float) {
        customKeys[key] = value
    }
    public actual fun setCustomKey(key: String, value: Int) {
        customKeys[key] = value
    }
    public actual fun setCustomKey(key: String, value: Long) {
        customKeys[key] = value
    }
    public actual fun setCustomKey(key: String, value: String) {
        customKeys[key] = value
    }

    public actual fun setCustomKeys(keysAndValues: CustomKeysAndValues) {
        customKeys += keysAndValues.keysAndValues
    }

    public actual fun setUserId(identifier: String) {
        customKeys[USER_ID] = identifier
    }

    // A Kotlin Long is not a JS number, so it is sent as a Double.
    private fun attributes(eventKeys: Map<String, Any>) = json(*(customKeys + eventKeys).map { (key, value) -> key to if (value is Long) value.toDouble() else value }.toTypedArray())

    override fun equals(other: Any?): Boolean = other is FirebaseCrashlytics && other.js == js

    override fun hashCode(): Int = js.hashCode()

    override fun toString(): String = "FirebaseCrashlytics"

    public actual companion object {
        private var instance: FirebaseCrashlytics? = null

        /** The Crashlytics instance of the default app, which keeps the custom keys and user ID between calls. */
        public actual fun getInstance(): FirebaseCrashlytics {
            val js = getCrashlytics(options = json("captureUnhandledErrors" to false))
            return instance?.takeIf { it.js == js } ?: FirebaseCrashlytics(js).also { instance = it }
        }
    }
}

// The OpenTelemetry semantic convention for the user ID.
private const val USER_ID = "user.id"

/** The throwable as a JS `Error` with its class name, message and Kotlin stack trace, causes included. */
private fun Throwable.toJsError(): dynamic {
    val error: dynamic = js("new Error()")
    error.name = this::class.simpleName ?: "Throwable"
    error.message = message ?: ""
    error.stack = stackTraceToString()
    return error
}

/** Hands the page's uncaught errors and unhandled promise rejections to [report]; does nothing outside a browser. */
private fun reportUncaughtErrors(report: (Any?) -> Unit) {
    val window: dynamic = js("typeof window === 'undefined' ? null : window") ?: return
    window.addEventListener("error", { event: dynamic -> report(event.error ?: event.message) })
    window.addEventListener("unhandledrejection", { event: dynamic -> report(event.reason) })
}

/** The keys and their values as Kotlin types, converted to JS values when a report is sent. */
public actual class CustomKeysAndValues internal constructor(internal val keysAndValues: Map<String, Any>) {

    override fun toString(): String = "CustomKeysAndValues($keysAndValues)"

    public actual class Builder actual constructor() {
        private val keysAndValues = mutableMapOf<String, Any>()

        public actual fun putString(key: String, value: String): Builder = apply { keysAndValues[key] = value }
        public actual fun putBoolean(key: String, value: Boolean): Builder = apply { keysAndValues[key] = value }
        public actual fun putDouble(key: String, value: Double): Builder = apply { keysAndValues[key] = value }
        public actual fun putFloat(key: String, value: Float): Builder = apply { keysAndValues[key] = value }
        public actual fun putLong(key: String, value: Long): Builder = apply { keysAndValues[key] = value }
        public actual fun putInt(key: String, value: Int): Builder = apply { keysAndValues[key] = value }
        public actual fun build(): CustomKeysAndValues = CustomKeysAndValues(keysAndValues.toMap())
    }
}

public actual class KeyValueBuilder internal actual constructor() {
    private val builder = CustomKeysAndValues.Builder()

    public actual fun key(key: String, value: Boolean) {
        builder.putBoolean(key, value)
    }
    public actual fun key(key: String, value: Double) {
        builder.putDouble(key, value)
    }
    public actual fun key(key: String, value: Float) {
        builder.putFloat(key, value)
    }
    public actual fun key(key: String, value: Int) {
        builder.putInt(key, value)
    }
    public actual fun key(key: String, value: Long) {
        builder.putLong(key, value)
    }
    public actual fun key(key: String, value: String) {
        builder.putString(key, value)
    }

    internal actual fun build(): CustomKeysAndValues = builder.build()
}
