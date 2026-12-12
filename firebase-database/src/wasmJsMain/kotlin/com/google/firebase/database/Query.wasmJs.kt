/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase.database

import com.google.android.gms.tasks.Task
import dev.gitlive.firebase.database.REFLECTIVE_WRITE
import dev.gitlive.firebase.database.REFLECTIVE_UPDATE
import com.google.android.gms.tasks.TaskCompletionSource
import dev.gitlive.firebase.Unsubscribe
import dev.gitlive.firebase.UnsupportedOnJs
import dev.gitlive.firebase.database.externals.Database
import dev.gitlive.firebase.database.externals.QueryConstraint
import dev.gitlive.firebase.database.externals.onChildAdded
import dev.gitlive.firebase.database.externals.onChildChanged
import dev.gitlive.firebase.database.externals.onChildMoved
import dev.gitlive.firebase.database.externals.onChildRemoved
import dev.gitlive.firebase.database.externals.onValue
import dev.gitlive.firebase.database.externals.query
import dev.gitlive.firebase.externals.jsGet
import dev.gitlive.firebase.externals.jsObject
import dev.gitlive.firebase.externals.json
import dev.gitlive.firebase.externals.toKotlin
import kotlin.js.JsException
import kotlin.js.Promise
import dev.gitlive.firebase.database.externals.DatabaseReference as JsDatabaseReference
import dev.gitlive.firebase.database.externals.child as jsChild
import dev.gitlive.firebase.database.externals.get as jsGetSnapshot
import dev.gitlive.firebase.database.externals.getDatabase as jsGetDatabase
import dev.gitlive.firebase.database.externals.goOffline as jsGoOffline
import dev.gitlive.firebase.database.externals.goOnline as jsGoOnline
import dev.gitlive.firebase.database.externals.onDisconnect as jsOnDisconnect
import dev.gitlive.firebase.database.externals.push as jsPush
import dev.gitlive.firebase.database.externals.remove as jsRemove
import dev.gitlive.firebase.database.externals.set as jsSet
import dev.gitlive.firebase.database.externals.setPriority as jsSetPriority
import dev.gitlive.firebase.database.externals.setWithPriority as jsSetWithPriority
import dev.gitlive.firebase.database.externals.update as jsUpdate
import dev.gitlive.firebase.database.externals.OnDisconnect as JsOnDisconnect
import dev.gitlive.firebase.database.externals.Query as JsQuery
import dev.gitlive.firebase.database.externals.endAt as jsEndAt
import dev.gitlive.firebase.database.externals.endBefore as jsEndBefore
import dev.gitlive.firebase.database.externals.equalTo as jsEqualTo
import dev.gitlive.firebase.database.externals.limitToFirst as jsLimitToFirst
import dev.gitlive.firebase.database.externals.limitToLast as jsLimitToLast
import dev.gitlive.firebase.database.externals.orderByChild as jsOrderByChild
import dev.gitlive.firebase.database.externals.orderByKey as jsOrderByKey
import dev.gitlive.firebase.database.externals.orderByPriority as jsOrderByPriority
import dev.gitlive.firebase.database.externals.orderByValue as jsOrderByValue
import dev.gitlive.firebase.database.externals.runTransaction as jsRunTransaction
import dev.gitlive.firebase.database.externals.startAfter as jsStartAfter
import dev.gitlive.firebase.database.externals.startAt as jsStartAt

/**
 * @property js The underlying Firebase JS SDK object.
 * @property jsDatabase The JS SDK database the query belongs to (the JS SDK does not expose it on the query).
 */
public actual open class Query internal constructor(public open val js: JsQuery, public val jsDatabase: Database) {
    public actual val ref: DatabaseReference get() = DatabaseReference(js.ref, jsDatabase)

    public actual fun addValueEventListener(listener: ValueEventListener): ValueEventListener {
        val unsubscribe = rethrow {
            onValue(js, { listener.onDataChange(DataSnapshot(it, jsDatabase)) }, { listener.onCancelled(it.toDatabaseError()) })
        }
        Subscriptions.add(listener, js, unsubscribe)
        return listener
    }

    public actual fun addChildEventListener(listener: ChildEventListener): ChildEventListener {
        val cancel: (JsAny) -> Unit = { listener.onCancelled(it.toDatabaseError()) }
        rethrow {
            Subscriptions.add(listener, js, onChildAdded(js, { snapshot, previous -> listener.onChildAdded(DataSnapshot(snapshot, jsDatabase), previous) }, cancel))
            Subscriptions.add(listener, js, onChildChanged(js, { snapshot, previous -> listener.onChildChanged(DataSnapshot(snapshot, jsDatabase), previous) }, cancel))
            Subscriptions.add(listener, js, onChildMoved(js, { snapshot, previous -> listener.onChildMoved(DataSnapshot(snapshot, jsDatabase), previous) }, cancel))
            Subscriptions.add(listener, js, onChildRemoved(js, { snapshot, _ -> listener.onChildRemoved(DataSnapshot(snapshot, jsDatabase)) }, cancel))
        }
        return listener
    }

    public actual fun addListenerForSingleValueEvent(listener: ValueEventListener) {
        rethrow {
            onValue(js, { listener.onDataChange(DataSnapshot(it, jsDatabase)) }, { listener.onCancelled(it.toDatabaseError()) }, json("onlyOnce" to true))
        }
    }

    public actual fun removeEventListener(listener: ValueEventListener) {
        Subscriptions.remove(listener, js)
    }

    public actual fun removeEventListener(listener: ChildEventListener) {
        Subscriptions.remove(listener, js)
    }

    public actual fun get(): Task<DataSnapshot> = task({ jsGetSnapshot(js) }) { DataSnapshot(it, jsDatabase) }

    /** A no-op: the JS SDK has no persistent cache to keep a query synchronized in. */
    @UnsupportedOnJs
    public actual fun keepSynced(keepSynced: Boolean): Unit = Unit

    private fun constrained(constraint: QueryConstraint): Query = rethrow { Query(query(js, constraint), jsDatabase) }

    public actual fun orderByChild(path: String): Query = constrained(jsOrderByChild(path))
    public actual fun orderByKey(): Query = constrained(jsOrderByKey())
    public actual fun orderByPriority(): Query = constrained(jsOrderByPriority())
    public actual fun orderByValue(): Query = constrained(jsOrderByValue())
    public actual fun limitToFirst(limit: Int): Query = constrained(jsLimitToFirst(limit))
    public actual fun limitToLast(limit: Int): Query = constrained(jsLimitToLast(limit))

    // Kotlin/Wasm has no `undefined`: with a null key the single-argument form is called, which takes the external's default.
    public actual fun startAt(value: String?): Query = constrained(jsStartAt(value?.toJsString()))
    public actual fun startAt(value: String?, key: String?): Query = constrained(if (key == null) jsStartAt(value?.toJsString()) else jsStartAt(value?.toJsString(), key))
    public actual fun startAt(value: Double): Query = constrained(jsStartAt(value.toJsNumber()))
    public actual fun startAt(value: Double, key: String?): Query = constrained(if (key == null) jsStartAt(value.toJsNumber()) else jsStartAt(value.toJsNumber(), key))
    public actual fun startAt(value: Boolean): Query = constrained(jsStartAt(value.toJsBoolean()))
    public actual fun startAt(value: Boolean, key: String?): Query = constrained(if (key == null) jsStartAt(value.toJsBoolean()) else jsStartAt(value.toJsBoolean(), key))
    public actual fun startAfter(value: String?): Query = constrained(jsStartAfter(value?.toJsString()))
    public actual fun startAfter(value: String?, key: String?): Query = constrained(if (key == null) jsStartAfter(value?.toJsString()) else jsStartAfter(value?.toJsString(), key))
    public actual fun startAfter(value: Double): Query = constrained(jsStartAfter(value.toJsNumber()))
    public actual fun startAfter(value: Double, key: String?): Query = constrained(if (key == null) jsStartAfter(value.toJsNumber()) else jsStartAfter(value.toJsNumber(), key))
    public actual fun startAfter(value: Boolean): Query = constrained(jsStartAfter(value.toJsBoolean()))
    public actual fun startAfter(value: Boolean, key: String?): Query = constrained(if (key == null) jsStartAfter(value.toJsBoolean()) else jsStartAfter(value.toJsBoolean(), key))
    public actual fun endAt(value: String?): Query = constrained(jsEndAt(value?.toJsString()))
    public actual fun endAt(value: String?, key: String?): Query = constrained(if (key == null) jsEndAt(value?.toJsString()) else jsEndAt(value?.toJsString(), key))
    public actual fun endAt(value: Double): Query = constrained(jsEndAt(value.toJsNumber()))
    public actual fun endAt(value: Double, key: String?): Query = constrained(if (key == null) jsEndAt(value.toJsNumber()) else jsEndAt(value.toJsNumber(), key))
    public actual fun endAt(value: Boolean): Query = constrained(jsEndAt(value.toJsBoolean()))
    public actual fun endAt(value: Boolean, key: String?): Query = constrained(if (key == null) jsEndAt(value.toJsBoolean()) else jsEndAt(value.toJsBoolean(), key))
    public actual fun endBefore(value: String?): Query = constrained(jsEndBefore(value?.toJsString()))
    public actual fun endBefore(value: String?, key: String?): Query = constrained(if (key == null) jsEndBefore(value?.toJsString()) else jsEndBefore(value?.toJsString(), key))
    public actual fun endBefore(value: Double): Query = constrained(jsEndBefore(value.toJsNumber()))
    public actual fun endBefore(value: Double, key: String?): Query = constrained(if (key == null) jsEndBefore(value.toJsNumber()) else jsEndBefore(value.toJsNumber(), key))
    public actual fun endBefore(value: Boolean): Query = constrained(jsEndBefore(value.toJsBoolean()))
    public actual fun endBefore(value: Boolean, key: String?): Query = constrained(if (key == null) jsEndBefore(value.toJsBoolean()) else jsEndBefore(value.toJsBoolean(), key))
    public actual fun equalTo(value: String?): Query = constrained(jsEqualTo(value?.toJsString()))
    public actual fun equalTo(value: String?, key: String?): Query = constrained(if (key == null) jsEqualTo(value?.toJsString()) else jsEqualTo(value?.toJsString(), key))
    public actual fun equalTo(value: Double): Query = constrained(jsEqualTo(value.toJsNumber()))
    public actual fun equalTo(value: Double, key: String?): Query = constrained(if (key == null) jsEqualTo(value.toJsNumber()) else jsEqualTo(value.toJsNumber(), key))
    public actual fun equalTo(value: Boolean): Query = constrained(jsEqualTo(value.toJsBoolean()))
    public actual fun equalTo(value: Boolean, key: String?): Query = constrained(if (key == null) jsEqualTo(value.toJsBoolean()) else jsEqualTo(value.toJsBoolean(), key))

    /** The JS SDK creates a new object per call, so queries are equal when they are of the same location and constraints. */
    override fun equals(other: Any?): Boolean = other is Query && (other.js == js || js.isEqual(other.js))

    override fun hashCode(): Int = jsToString(js).hashCode()

    override fun toString(): String = jsToString(js)
}

/** The JS SDK unsubscribe functions of each listener and the query it listens to, so that a listener can be removed the Android way: from that query only. */
private object Subscriptions {
    private class Subscription(val listener: Any, val query: JsQuery, val unsubscribe: Unsubscribe)

    private val subscriptions = mutableListOf<Subscription>()

    fun add(listener: Any, query: JsQuery, unsubscribe: Unsubscribe) {
        subscriptions += Subscription(listener, query, unsubscribe)
    }

    fun remove(listener: Any, query: JsQuery) {
        val removed = subscriptions.filter { it.listener == listener && (it.query == query || it.query.isEqual(query)) }
        subscriptions -= removed
        removed.forEach { rethrow { it.unsubscribe() } }
    }
}

/** @property js The underlying Firebase JS SDK object. */
public actual open class DatabaseReference internal constructor(override val js: JsDatabaseReference, jsDatabase: Database) : Query(js, jsDatabase) {
    public actual val database: FirebaseDatabase get() = FirebaseDatabase(jsDatabase)
    public actual val key: String? get() = js.key
    public actual val parent: DatabaseReference? get() = js.parent?.let { DatabaseReference(it, jsDatabase) }
    public actual val root: DatabaseReference get() = DatabaseReference(js.root, jsDatabase)

    public actual fun child(pathString: String): DatabaseReference = rethrow { DatabaseReference(jsChild(js, pathString), jsDatabase) }

    public actual fun push(): DatabaseReference = rethrow { DatabaseReference(jsPush(js), jsDatabase) }

    public actual fun onDisconnect(): OnDisconnect = rethrow { OnDisconnect(jsOnDisconnect(js), this) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?): Task<Nothing?> = write { jsSet(js, value.toJs()) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, listener: CompletionListener?) {
        write { jsSet(js, value.toJs()) }.notify(listener, this)
    }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: Any?): Task<Nothing?> = write { jsSetWithPriority(js, value.toJs(), priority.toJs()) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: Any?, listener: CompletionListener?) {
        write { jsSetWithPriority(js, value.toJs(), priority.toJs()) }.notify(listener, this)
    }

    public actual fun setPriority(priority: Any?): Task<Nothing?> = write { jsSetPriority(js, priority.toJs()) }

    public actual fun setPriority(priority: Any?, listener: CompletionListener?) {
        write { jsSetPriority(js, priority.toJs()) }.notify(listener, this)
    }

    @Deprecated(REFLECTIVE_UPDATE, ReplaceWith("updateData(update)", "com.google.firebase.serialization.updateData"), DeprecationLevel.ERROR)
    public actual fun updateChildren(update: Map<String, Any?>): Task<Nothing?> = write { jsUpdate(js, update.toJs()!!) }

    @Deprecated(REFLECTIVE_UPDATE, ReplaceWith("updateData(update, listener)", "com.google.firebase.serialization.updateData"), DeprecationLevel.ERROR)
    public actual fun updateChildren(update: Map<String, Any?>, listener: CompletionListener?) {
        write { jsUpdate(js, update.toJs()!!) }.notify(listener, this)
    }

    public actual fun removeValue(): Task<Nothing?> = write { jsRemove(js) }

    public actual fun removeValue(listener: CompletionListener?) {
        write { jsRemove(js) }.notify(listener, this)
    }

    public actual fun runTransaction(handler: Transaction.Handler) {
        runTransaction(handler, true)
    }

    public actual fun runTransaction(handler: Transaction.Handler, fireLocalEvents: Boolean) {
        // The JS SDK aborts when the update returns `undefined`, which Kotlin/Wasm cannot produce: a marker object stands for it
        // and a JS function (see aborting) turns it into `undefined` without the result passing through Kotlin again.
        val abort = jsObject()
        // As on Android, an exception from doTransaction aborts the transaction and is reported to onComplete. Letting it escape
        // into the JS SDK would leave the transaction queued, so later transactions at this location would never run.
        var thrown: Throwable? = null
        val transaction = try {
            jsRunTransaction(
                js,
                transactionUpdate = aborting({ current ->
                    // The result's MutableData is the node to commit, priority included (a child's data replaces the location's, as on Android).
                    val result = try {
                        handler.doTransaction(MutableData(current, key))
                    } catch (e: Throwable) {
                        thrown = e
                        Transaction.abort()
                    }
                    if (result.isSuccess) result.resultData!!.jsNode else abort
                }, abort),
                options = json("applyLocally" to fireLocalEvents),
            )
        } catch (e: Throwable) {
            handler.onComplete(e.toDatabaseError(), false, null)
            return
        }
        transaction.then(
            onFulfilled = { result ->
                val error = thrown
                if (error != null) {
                    handler.onComplete(DatabaseError.fromException(error), false, null)
                } else {
                    handler.onComplete(null, result.committed, DataSnapshot(result.snapshot, jsDatabase))
                }
                null
            },
            onRejected = { error ->
                handler.onComplete(error.toDatabaseError(), false, null)
                null
            },
        )
    }

    public actual fun interface CompletionListener {
        public actual fun onComplete(error: DatabaseError?, ref: DatabaseReference)
    }

    public actual companion object {
        /** The JS SDK disconnects per database: this disconnects the default app's. */
        public actual fun goOffline() {
            rethrow { jsGoOffline(jsGetDatabase()) }
        }

        /** The JS SDK reconnects per database: this reconnects the default app's. */
        public actual fun goOnline() {
            rethrow { jsGoOnline(jsGetDatabase()) }
        }
    }
}

/** [update] as the JS function the SDK calls, which returns `undefined` (an abort) where [update] returned [abort]. */
private fun aborting(update: (JsAny?) -> JsAny?, abort: JsAny): JsAny = js("(current) => { const result = update(current); return result === abort ? undefined : result; }")

/**
 * @property js The underlying Firebase JS SDK object.
 */
public actual class OnDisconnect internal constructor(public val js: JsOnDisconnect, internal val ref: DatabaseReference) {
    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?): Task<Nothing?> = write { js.set(value.toJs()) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, listener: DatabaseReference.CompletionListener?) {
        write { js.set(value.toJs()) }.notify(listener, ref)
    }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: String?): Task<Nothing?> = write { js.setWithPriority(value.toJs(), priority?.toJsString()) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: String?, listener: DatabaseReference.CompletionListener?) {
        write { js.setWithPriority(value.toJs(), priority?.toJsString()) }.notify(listener, ref)
    }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: Double): Task<Nothing?> = write { js.setWithPriority(value.toJs(), priority.toJsNumber()) }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: Double, listener: DatabaseReference.CompletionListener?) {
        write { js.setWithPriority(value.toJs(), priority.toJsNumber()) }.notify(listener, ref)
    }

    @Deprecated(REFLECTIVE_WRITE, ReplaceWith("setData(value, priority, listener)", "com.google.firebase.serialization.setData"), DeprecationLevel.ERROR)
    public actual fun setValue(value: Any?, priority: Map<*, *>?, listener: DatabaseReference.CompletionListener?) {
        write { js.setWithPriority(value.toJs(), priority.toJs()) }.notify(listener, ref)
    }

    @Deprecated(REFLECTIVE_UPDATE, ReplaceWith("updateData(update)", "com.google.firebase.serialization.updateData"), DeprecationLevel.ERROR)
    public actual fun updateChildren(update: Map<String, Any?>): Task<Nothing?> = write { js.update(update.toJs()!!) }

    @Deprecated(REFLECTIVE_UPDATE, ReplaceWith("updateData(update, listener)", "com.google.firebase.serialization.updateData"), DeprecationLevel.ERROR)
    public actual fun updateChildren(update: Map<String, Any?>, listener: DatabaseReference.CompletionListener?) {
        write { js.update(update.toJs()!!) }.notify(listener, ref)
    }

    public actual fun removeValue(): Task<Nothing?> = write { js.remove() }

    public actual fun removeValue(listener: DatabaseReference.CompletionListener?) {
        write { js.remove() }.notify(listener, ref)
    }

    public actual fun cancel(): Task<Nothing?> = write { js.cancel() }

    public actual fun cancel(listener: DatabaseReference.CompletionListener) {
        write { js.cancel() }.notify(listener, ref)
    }
}

/** Calls [listener] with the outcome of this write. */
private fun Task<Nothing?>.notify(listener: DatabaseReference.CompletionListener?, ref: DatabaseReference) {
    if (listener == null) return
    addOnCompleteListener { task -> listener.onComplete(task.exception?.toDatabaseError(), ref) }
}

private inline fun write(start: () -> Promise<JsAny?>): Task<Nothing?> = task(start) { null }

internal inline fun <T : JsAny?, R> task(start: () -> Promise<T>, crossinline result: (T) -> R): Task<R> {
    val source = TaskCompletionSource<R>()
    try {
        start().then(
            onFulfilled = {
                source.setResult(result(it))
                null
            },
            onRejected = {
                source.setException(it.toDatabaseException())
                null
            },
        )
    } catch (e: Throwable) {
        source.setException(e.toDatabaseException())
    }
    return source.task
}

internal inline fun <R> rethrow(function: () -> R): R = try {
    function()
} catch (e: Throwable) {
    throw e.toDatabaseException()
}

/** The JS SDK reports failures as errors whose message starts with the Android SDK's code name (`PERMISSION_DENIED: ...`). */
internal fun Throwable.toDatabaseError(): DatabaseError = when {
    this is DatabaseException && cause != null && cause !is DatabaseException -> cause!!.toDatabaseError()
    this is JsException && thrownValue != null -> thrownValue!!.toDatabaseError()
    else -> databaseError(message ?: toString())
}

/** A promise rejection or a cancel callback carries the JS error itself rather than a [Throwable]. */
internal fun JsAny.toDatabaseError(): DatabaseError = databaseError(jsGet(this, "message").toKotlin()?.toString() ?: jsGet(this, "code").toKotlin()?.toString() ?: jsToString(this))

private fun databaseError(rawMessage: String): DatabaseError {
    val message = rawMessage.removePrefix(DATABASE_ERROR_PREFIX)
    val codeName = message.substringBefore(':').trim().takeIf { name -> name.isNotEmpty() && name.all { it == '_' || it.isUpperCase() } }
    return DatabaseError.of(codeName, message)
}

internal fun Throwable.toDatabaseException(): DatabaseException = this as? DatabaseException ?: DatabaseException("$DATABASE_ERROR_PREFIX${toDatabaseError().message}", this)

internal fun JsAny.toDatabaseException(): DatabaseException = DatabaseException("$DATABASE_ERROR_PREFIX${toDatabaseError().message}", toThrowableOrNull() ?: Exception(jsToString(this)))

private const val DATABASE_ERROR_PREFIX = "Firebase Database error: "
