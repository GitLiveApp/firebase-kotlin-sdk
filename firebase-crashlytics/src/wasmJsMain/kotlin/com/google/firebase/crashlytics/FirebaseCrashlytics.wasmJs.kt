/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase.crashlytics

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.firebase.FirebaseApp
import dev.gitlive.firebase.UnsupportedOnJs

/**
 * Crashlytics has no JS SDK, so on JS and Wasm this is a no-op: recorded exceptions and log messages are written to the
 * console and dropped, custom keys and the user ID are dropped, there are never unsent reports or a previous crash, and
 * the collection flag is kept in memory. Every member carries [UnsupportedOnJs], as the firebase-java-sdk stand-in does
 * the same on the JVM.
 */
public actual class FirebaseCrashlytics private constructor() {

    private var collectionEnabled = true

    /** A task completed with false: nothing is reported, so nothing is ever unsent. */
    @UnsupportedOnJs
    public actual fun checkForUnsentReports(): Task<Boolean> = TaskCompletionSource<Boolean>().apply { setResult(false) }.task

    @UnsupportedOnJs
    public actual fun deleteUnsentReports(): Unit = Unit

    /** Always false: no crash is recorded. */
    @UnsupportedOnJs
    public actual fun didCrashOnPreviousExecution(): Boolean = false

    /** The value set with [setCrashlyticsCollectionEnabled], true by default; nothing is collected either way. */
    @UnsupportedOnJs
    public actual val isCrashlyticsCollectionEnabled: Boolean get() = collectionEnabled

    /** Written to the console, as there is no report to attach it to. */
    @UnsupportedOnJs
    public actual fun log(message: String) {
        println("Crashlytics log: $message")
    }

    /** Written to the console, as there is no report to send. */
    @UnsupportedOnJs
    public actual fun recordException(throwable: Throwable) {
        println("Crashlytics recorded exception: ${throwable.stackTraceToString()}")
    }

    @UnsupportedOnJs
    public actual fun recordException(throwable: Throwable, keysAndValues: CustomKeysAndValues): Unit = recordException(throwable)

    @UnsupportedOnJs
    public actual fun sendUnsentReports(): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }

    /** Null restores the default, which is enabled. */
    @UnsupportedOnJs
    public actual fun setCrashlyticsCollectionEnabled(enabled: Boolean?) {
        collectionEnabled = enabled ?: true
    }

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: Boolean): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: Double): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: Float): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: Int): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: Long): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKey(key: String, value: String): Unit = Unit

    @UnsupportedOnJs
    public actual fun setCustomKeys(keysAndValues: CustomKeysAndValues): Unit = Unit

    @UnsupportedOnJs
    public actual fun setUserId(identifier: String): Unit = Unit

    override fun toString(): String = "FirebaseCrashlytics"

    public actual companion object {
        private val instance = FirebaseCrashlytics()

        /** The no-op singleton; like the Android SDK, it needs the default [FirebaseApp] to be initialized. */
        @UnsupportedOnJs
        public actual fun getInstance(): FirebaseCrashlytics {
            FirebaseApp.getInstance()
            return instance
        }
    }
}

/** Custom keys and values, held in memory like the Apple implementation; nothing reads them on JS. */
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
