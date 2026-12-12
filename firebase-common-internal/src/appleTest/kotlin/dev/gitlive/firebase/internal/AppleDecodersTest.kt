/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package dev.gitlive.firebase.internal

import kotlinx.serialization.Serializable
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSNumber
import kotlin.test.Test
import kotlin.test.assertEquals

@Serializable
data class NumberData(
    val double: Double = 0.0,
    val float: Float = 0f,
    val long: Long = 0,
    val int: Int = 0,
    val short: Short = 0,
    val byte: Byte = 0,
    val bool: Boolean = false,
    val nullableDouble: Double? = null,
)

// The iOS SDK can return a number the server sent with many digits as an NSDecimalNumber (#917).
class AppleDecodersTest {

    @Test
    fun decodeNSDecimalNumberAsDouble() {
        val decoded = decode<NumberData>(mapOf("double" to NSDecimalNumber("0.029661016538739204"), "nullableDouble" to NSDecimalNumber("0.5")))
        assertEquals(0.029661016538739204, decoded.double)
        assertEquals(0.5, decoded.nullableDouble)
    }

    @Test
    fun decodeNSDecimalNumberAsOtherNumbers() {
        val decoded = decode<NumberData>(
            mapOf(
                "long" to NSDecimalNumber("9007199254740993"),
                "int" to NSDecimalNumber("42"),
                "short" to NSDecimalNumber("7"),
                "byte" to NSDecimalNumber("3"),
                "float" to NSDecimalNumber("1.5"),
                "bool" to NSDecimalNumber("1"),
            ),
        )
        assertEquals(NumberData(long = 9_007_199_254_740_993, int = 42, short = 7, byte = 3, float = 1.5f, bool = true), decoded)
    }

    @Test
    fun decodeTopLevelNSDecimalNumber() {
        assertEquals(0.029661016538739204, decode<Double>(NSDecimalNumber("0.029661016538739204")))
        assertEquals(42L, decode<Long>(NSDecimalNumber("42")))
    }

    @Test
    fun decodePlainNSNumber() {
        val decoded = decode<NumberData>(mapOf("double" to NSNumber(double = 0.5), "long" to NSNumber(longLong = 12L)))
        assertEquals(0.5, decoded.double)
        assertEquals(12L, decoded.long)
    }
}
