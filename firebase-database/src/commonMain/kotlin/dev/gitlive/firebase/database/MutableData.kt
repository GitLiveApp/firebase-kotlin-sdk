/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.database

import dev.gitlive.firebase.DecodeSettings
import dev.gitlive.firebase.EncodeSettings
import dev.gitlive.firebase.internal.decode
import dev.gitlive.firebase.internal.encode
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import com.google.firebase.database.MutableData as CompatMutableData

/**
 * The data at a location during a transaction run with [DatabaseReference.runTransaction]. Read it with [value] and
 * write the new data with [setValue], at this location or at any [child] of it.
 *
 * @property compat The Android-SDK-shaped [com.google.firebase.database.MutableData] this wraps.
 */
@Deprecated("The dev.gitlive data API encodes with the older dev.gitlive serializer; use the com.google.firebase API with the com.google.firebase.serialization functions (setData, updateData, toObject, getValue, ...) instead.", ReplaceWith("com.google.firebase.database.MutableData"))
public class MutableData internal constructor(public val compat: CompatMutableData) {
    /**
     * @return The key name of this location, or null if it is the top-most location.
     */
    public val key: String? get() = compat.key

    /**
     * The data at this location as plain values: null, a [Boolean], a number, a [String], or a [List] or [Map] of those
     * for a location with children. To read the data as a Kotlin type, use [value] with a type argument or a
     * deserialization strategy. To change it, use [setValue].
     *
     * @return The current data at this location, or null if no data exists.
     */
    public val value: Any? get() = compat.value

    /** The data as the platform SDK holds it, which the decoders take. */
    @PublishedApi
    internal val nativeValue: Any? get() = compat.nativeValue

    /** Writes an already encoded value, which is safe to pass to the platform SDK as is. */
    @PublishedApi
    internal fun setEncodedValue(encodedValue: Any?) {
        compat.nativeValue = encodedValue
    }

    /**
     * Used to obtain a MutableData instance that represents the data at the given relative path.
     * Changes made to the child MutableData instance are visible to the parent.
     *
     * @param path A relative path from this location to the child location
     * @return A MutableData instance representing the data at the given path
     */
    public fun child(path: String): MutableData = MutableData(compat.child(path))

    /**
     * Indicates whether this MutableData has any children.
     *
     * @return True if this MutableData has any children, otherwise false
     */
    public val hasChildren: Boolean get() = compat.hasChildren()

    /**
     * Gives access to all the immediate children of this MutableData.
     *
     * @return The immediate children of this MutableData
     */
    public val children: Iterable<MutableData> get() = compat.children.map(::MutableData)

    override fun equals(other: Any?): Boolean = other is MutableData && other.compat == compat

    override fun hashCode(): Int = compat.hashCode()

    override fun toString(): String = "MutableData($compat)"
}

/**
 * Deserializes the data at this location into [T].
 *
 * @return The current data at this location as [T].
 */
public inline fun <reified T> MutableData.value(): T = decode<T>(value = nativeValue)

/**
 * Deserializes the data at this location with [strategy].
 *
 * @return The current data at this location as [T].
 */
public inline fun <T> MutableData.value(strategy: DeserializationStrategy<T>, buildSettings: DecodeSettings.Builder.() -> Unit = {}): T = decode(strategy, nativeValue, buildSettings)

/**
 * Serializes [value] and sets it as the data at this location.
 *
 * @param value The value to write, encoded with [buildSettings], or null to remove the data
 */
public inline fun <reified T> MutableData.setValue(value: T?, buildSettings: EncodeSettings.Builder.() -> Unit = {}) {
    setEncodedValue(encode(value, buildSettings))
}

/**
 * Serializes [value] with [strategy] and sets it as the data at this location.
 *
 * @param value The value to write, encoded with [buildSettings]
 */
public inline fun <T> MutableData.setValue(strategy: SerializationStrategy<T>, value: T, buildSettings: EncodeSettings.Builder.() -> Unit = {}) {
    setEncodedValue(encode(strategy, value, buildSettings))
}

/** The receiver of the update function of [DatabaseReference.runTransaction], which returns [success] or [abort]. */
public class Transaction internal constructor() {
    /** Commits the data of [resultData], normally the `currentData` the update function was given. */
    public fun success(resultData: MutableData): Result = Result.Success(data = resultData)

    /** Ends the transaction without changing the data. */
    public fun abort(): Result = Result.Abort

    /** The outcome of the update function of [DatabaseReference.runTransaction]. */
    public sealed class Result {
        /** Commits [data]. */
        public data class Success internal constructor(val data: MutableData) : Result()

        /** Leaves the data unchanged. */
        public object Abort : Result()
    }
}
