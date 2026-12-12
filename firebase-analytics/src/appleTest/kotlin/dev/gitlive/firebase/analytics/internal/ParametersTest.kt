/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package dev.gitlive.firebase.analytics.internal

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.LongVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFArrayGetValueAtIndex
import platform.CoreFoundation.CFBooleanGetTypeID
import platform.CoreFoundation.CFBooleanGetValue
import platform.CoreFoundation.CFDictionaryGetValue
import platform.CoreFoundation.CFGetTypeID
import platform.CoreFoundation.CFNumberGetTypeID
import platform.CoreFoundation.CFNumberGetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.kCFNumberFloat64Type
import platform.CoreFoundation.kCFNumberSInt64Type
import platform.Foundation.CFBridgingRetain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// Firebase Analytics drops a Long parameter that reaches it as Kotlin/Native's NSNumber subclass (#911), so the
// parameters are written as CoreFoundation numbers; they are read back here through CoreFoundation, where Kotlin/Native
// does not turn them into Kotlin values.
class ParametersTest {

    @Test
    fun writesNumbersAndBooleansAsCoreFoundationValues() {
        val parameters = mapOf(
            "long" to 5_000_000_000L,
            "int" to 3,
            "double" to 1.5,
            "flag" to true,
            "text" to "value",
            "items" to listOf(mapOf("quantity" to 7L)),
        ).toIos()
        val dictionary = checkNotNull(CFBridgingRetain(parameters))
        try {
            assertEquals(5_000_000_000L, longValue(dictionary.value("long")))
            assertEquals(3L, longValue(dictionary.value("int")))
            assertEquals(1.5, doubleValue(dictionary.value("double")))
            val flag = dictionary.value("flag")
            assertEquals(CFBooleanGetTypeID(), CFGetTypeID(flag))
            assertEquals(true, CFBooleanGetValue(flag?.reinterpret()))
            assertEquals("value", parameters["text"])
            val item = CFArrayGetValueAtIndex(dictionary.value("items")?.reinterpret(), 0)
            assertEquals(7L, longValue(item?.value("quantity")))
        } finally {
            CFRelease(dictionary)
        }
    }

    private fun COpaquePointer.value(key: String): COpaquePointer? {
        val cfKey = checkNotNull(CFBridgingRetain(key))
        try {
            return assertNotNull(CFDictionaryGetValue(reinterpret(), cfKey), key)
        } finally {
            CFRelease(cfKey)
        }
    }

    private fun longValue(number: COpaquePointer?): Long = memScoped {
        assertEquals(CFNumberGetTypeID(), CFGetTypeID(number))
        val value = alloc<LongVar>()
        CFNumberGetValue(number?.reinterpret(), kCFNumberSInt64Type, value.ptr)
        value.value
    }

    private fun doubleValue(number: COpaquePointer?): Double = memScoped {
        assertEquals(CFNumberGetTypeID(), CFGetTypeID(number))
        val value = alloc<DoubleVar>()
        CFNumberGetValue(number?.reinterpret(), kCFNumberFloat64Type, value.ptr)
        value.value
    }
}
