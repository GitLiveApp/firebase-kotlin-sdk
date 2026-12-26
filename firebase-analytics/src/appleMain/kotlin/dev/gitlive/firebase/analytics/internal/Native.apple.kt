/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.analytics.internal

import android.os.Bundle
import swiftPMImport.dev.gitlive.firebase.analytics.FIRAnalytics
import swiftPMImport.dev.gitlive.firebase.analytics.setConsent
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.LongVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFArrayAppendValue
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanFalse
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberFloat64Type
import platform.CoreFoundation.kCFNumberSInt64Type
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSArray
import platform.Foundation.NSError
import platform.Foundation.NSMutableArray
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSNull
import platform.Foundation.arrayWithObject

/** Firebase Analytics over `FIRAnalytics`, whose API is static: there is one client per process. */
internal actual class NativeAnalytics(val ios: FIRAnalytics.Companion) {
    actual fun logEvent(name: String, params: Bundle?): Unit = ios.logEventWithName(name, params?.toParameters()?.toIos())

    actual fun setDefaultEventParameters(parameters: Bundle?): Unit = ios.setDefaultEventParameters(parameters?.toParameters()?.toIos())

    actual fun setUserProperty(name: String, value: String?): Unit = ios.setUserPropertyString(value, name)

    actual fun setConsent(consentSettings: Map<FirebaseAnalytics.ConsentType, FirebaseAnalytics.ConsentStatus>): Unit = ios.setConsent(consentSettings.entries.associate<_, Any?, Any?> { (type, status) -> type.key to status.key })

    actual fun setAnalyticsCollectionEnabled(enabled: Boolean): Unit = ios.setAnalyticsCollectionEnabled(enabled)

    actual fun setUserId(id: String?): Unit = ios.setUserID(id)

    actual fun setSessionTimeoutDuration(milliseconds: Long): Unit = ios.setSessionTimeoutInterval(milliseconds / 1000.0)

    actual fun getAppInstanceId(): Task<String?> = TaskCompletionSource<String?>().apply { setResult(ios.appInstanceID()) }.task

    actual fun getFirebaseInstanceId(): String? = ios.appInstanceID()

    actual fun getSessionId(): Task<Long?> {
        val source = TaskCompletionSource<Long?>()
        ios.sessionIDWithCompletion { sessionId, error: NSError? ->
            if (error == null) source.setResult(sessionId) else source.setException(FirebaseException(error.localizedDescription))
        }
        return source.task
    }

    actual fun resetAnalyticsData(): Unit = ios.resetAnalyticsData()

    override fun equals(other: Any?): Boolean = other is NativeAnalytics

    override fun hashCode(): Int = 0
}

private val instance = NativeAnalytics(FIRAnalytics)

internal actual fun nativeAnalytics(app: FirebaseApp?): NativeAnalytics = instance

/**
 * The parameters as the `NSDictionary` `FIRAnalytics` takes, with Foundation's own numbers and booleans in it.
 *
 * A Kotlin number handed to the iOS SDK as it is arrives as Kotlin/Native's own `NSNumber` subclass, and Firebase Analytics
 * drops a `Long` parameter passed that way (#911). Kotlin/Native turns a Foundation number back into a Kotlin one wherever
 * Kotlin code holds it, so the dictionary is written through the CoreFoundation API, where a number is a `CFNumber` and a
 * boolean `kCFBooleanTrue`/`kCFBooleanFalse` that Kotlin never sees; the Kotlin view of the dictionary passes the
 * Foundation object, as it is, to the SDK. Nested maps and lists (the `items` parameter) are written the same way.
 */
@Suppress("UNCHECKED_CAST")
internal fun Map<String, Any?>.toIos(): Map<Any?, Any?> {
    val dictionary = NSMutableDictionary()
    withCFRef(dictionary) { cfDictionary ->
        forEach { (key, value) -> withCFRef(key) { cfKey -> withCFValue(value) { CFDictionarySetValue(cfDictionary.reinterpret(), cfKey, it) } } }
    }
    return kotlinView(dictionary) as Map<Any?, Any?>
}

private fun List<*>.toIos(): List<*> {
    val array = NSMutableArray()
    withCFRef(array) { cfArray -> forEach { element -> withCFValue(element) { CFArrayAppendValue(cfArray.reinterpret(), it) } } }
    return kotlinView(array) as List<*>
}

/** The Kotlin collection Kotlin/Native gives for a Foundation [collection] it meets as an `id`: a view of it. */
private fun kotlinView(collection: Any): Any? = NSArray.arrayWithObject(collection)[0]

/** Runs [block] with the Foundation object behind [value] as a retained CoreFoundation reference. */
private inline fun <T> withCFRef(value: Any, block: (CFTypeRef) -> T): T {
    val ref = checkNotNull(CFBridgingRetain(value))
    try {
        return block(ref)
    } finally {
        CFRelease(ref)
    }
}

/** Runs [block] with the CoreFoundation reference to store for a parameter value. */
private inline fun <T> withCFValue(value: Any?, block: (CFTypeRef?) -> T): T = when (value) {
    is Boolean -> block(if (value) kCFBooleanTrue else kCFBooleanFalse)
    is Double, is Float -> withCFNumber((value as Number).toDouble(), block)
    is Long, is Int, is Short, is Byte -> withCFNumber((value as Number).toLong(), block)
    is Map<*, *> -> withCFRef(value.entries.associate { (key, element) -> key.toString() to element }.toIos(), block)
    is List<*> -> withCFRef(value.toIos(), block)
    else -> withCFRef(value ?: NSNull.`null`(), block)
}

private inline fun <T> withCFNumber(value: Long, block: (CFTypeRef?) -> T): T {
    val number = memScoped {
        val bits = alloc<LongVar>()
        bits.value = value
        CFNumberCreate(kCFAllocatorDefault, kCFNumberSInt64Type, bits.ptr)
    }
    try {
        return block(number)
    } finally {
        number?.let { CFRelease(it) }
    }
}

private inline fun <T> withCFNumber(value: Double, block: (CFTypeRef?) -> T): T {
    val number = memScoped {
        val bits = alloc<DoubleVar>()
        bits.value = value
        CFNumberCreate(kCFAllocatorDefault, kCFNumberFloat64Type, bits.ptr)
    }
    try {
        return block(number)
    } finally {
        number?.let { CFRelease(it) }
    }
}
