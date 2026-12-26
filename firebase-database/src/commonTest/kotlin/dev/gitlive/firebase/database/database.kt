@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.database

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import dev.gitlive.firebase.runBlockingTest
import dev.gitlive.firebase.runBlockingTestBlocks
import dev.gitlive.firebase.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.builtins.nullable
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

expect val emulatorHost: String
expect val context: Any
expect annotation class IgnoreForAndroidUnitTest()
expect annotation class IgnoreForAndroidTest()
expect suspend fun FirebaseDatabase.verifyPurgeOutstandingWrites()

@IgnoreForAndroidUnitTest
class FirebaseDatabaseTest {

    lateinit var database: FirebaseDatabase

    @Serializable
    data class FirebaseDatabaseChildTest(val prop1: String? = null, val time: Double = 0.0, val boolean: Boolean = true)

    @Serializable
    data class DatabaseTest(val title: String, val likes: Int = 0)

    // useEmulator is only valid before the database instance has been used, so it is applied when
    // the app is created rather than every time a test reuses one.
    @BeforeTest
    fun initializeFirebase() {
        val app = Firebase.apps(context).firstOrNull() ?: Firebase.initialize(
            context,
            FirebaseOptions(
                applicationId = "1:846484016111:ios:dd1f6688bad7af768c841a",
                apiKey = "AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0",
                databaseUrl = "https://fir-kotlin-sdk-default-rtdb.firebaseio.com",
                storageBucket = "fir-kotlin-sdk.appspot.com",
                projectId = "fir-kotlin-sdk-default-rtdb",
                gcmSenderId = "846484016111",
            ),
        ).also {
            Firebase.database(it).useEmulator(emulatorHost, 9000)
        }

        database = Firebase.database(app)
        // On JS and wasmJs the app outlives each test and is left offline in between (see deinitializeFirebase).
        if (!runBlockingTestBlocks) database.goOnline()
    }

    // Each test gets a fresh app where the deletion can complete before the next test starts. On JS
    // and wasmJs runBlockingTest cannot block, so the next test would reuse the app while its
    // deletion was still pending and call useEmulator on an already initialized database ("Cannot
    // call useEmulator() after instance has already been initialized"). There the app is kept for
    // the whole class instead and only taken offline, which closes its connection so the node test
    // process can exit after the last test.
    @AfterTest
    fun deinitializeFirebase() {
        if (runBlockingTestBlocks) {
            runBlockingTest {
                Firebase.apps(context).forEach {
                    it.delete()
                }
            }
        } else {
            database.goOffline()
        }
    }

    @Test
    fun testSetValue() = runTest {
        ensureDatabaseConnected()
        val testValue = "test"
        val testReference = database.reference("testPath")

        testReference.setValue(testValue)

        val testReferenceValue = testReference
            .valueEvents
            .first()
            .value<String>()

        assertEquals(testValue, testReferenceValue)
    }

    @Test
    fun testGet() = runTest {
        ensureDatabaseConnected()
        val testValue = "testGetValue"
        val testReference = database.reference("testGet")

        testReference.setValue(testValue)

        val snapshot = testReference.get()

        assertEquals(testValue, snapshot.value<String>())
    }

    @Test
    fun testChildCount() = runTest {
        setupRealtimeData()
        val dataSnapshot = database
            .reference("FirebaseRealtimeDatabaseTest")
            .valueEvents
            .first()

        val firebaseDatabaseChildCount = dataSnapshot.child("values").children.count()
        assertEquals(3, firebaseDatabaseChildCount)
    }

    @Test
    fun testBasicIncrementTransaction() = runTest {
        ensureDatabaseConnected()
        val data = DatabaseTest("PostOne", 2)
        val userRef = database.reference("users/user_1/post_id_1")
        setupDatabase(userRef, data, DatabaseTest.serializer())

        // Check database before transaction
        val userDocBefore = userRef.valueEvents.first().value(DatabaseTest.serializer())
        assertEquals(data.title, userDocBefore.title)
        assertEquals(data.likes, userDocBefore.likes)

        // Run transaction
        val transactionSnapshot = userRef.runTransaction(DatabaseTest.serializer()) { it.copy(likes = it.likes + 1) }
        val userDocAfter = transactionSnapshot.value(DatabaseTest.serializer())

        // Check the database after transaction
        assertEquals(data.title, userDocAfter.title)
        assertEquals(data.likes + 1, userDocAfter.likes)
    }

    @Test
    fun testBasicDecrementTransaction() = runTest {
        ensureDatabaseConnected()
        val data = DatabaseTest("PostTwo", 2)
        val userRef = database.reference("users/user_1/post_id_2")
        setupDatabase(userRef, data, DatabaseTest.serializer())

        // Check database before transaction
        val userDocBefore = userRef.valueEvents.first().value(DatabaseTest.serializer())
        assertEquals(data.title, userDocBefore.title)
        assertEquals(data.likes, userDocBefore.likes)

        // Run transaction
        val transactionSnapshot = userRef.runTransaction(DatabaseTest.serializer()) { it.copy(likes = it.likes - 1) }
        val userDocAfter = transactionSnapshot.value(DatabaseTest.serializer())

        // Check the database after transaction
        assertEquals(data.title, userDocAfter.title)
        assertEquals(data.likes - 1, userDocAfter.likes)
    }

    @Test
    fun testMutableDataTransactionSuccess() = runTest {
        ensureDatabaseConnected()
        val userRef = database.reference("mutableDataTransaction/counter")
        userRef.setValue(5.0)

        val snapshot = userRef.runTransaction { currentData ->
            val current = currentData.value<Double?>() ?: 0.0
            currentData.setValue(current + 1.0)
            success(currentData)
        }

        assertNotNull(snapshot)
        assertEquals(6.0, snapshot.value<Double>())
    }

    @Test
    fun testMutableDataTransactionAbort() = runTest {
        ensureDatabaseConnected()
        val userRef = database.reference("mutableDataTransaction/abortCounter")
        userRef.setValue(5.0)

        val snapshot = userRef.runTransaction { abort() }

        assertNull(snapshot)
        val unchanged = userRef.valueEvents.first().value<Double>()
        assertEquals(5.0, unchanged)
    }

    @Test
    fun testMutableDataTransactionWithSerializableType() = runTest {
        ensureDatabaseConnected()
        val data = DatabaseTest("PostFive", 5)
        val userRef = database.reference("users/user_1/post_id_5")
        setupDatabase(userRef, data, DatabaseTest.serializer())

        val newTitle = "title"
        val increment = 1

        val snapshot = userRef.runTransaction { currentData ->
            val current = currentData.value(DatabaseTest.serializer().nullable)
                ?: return@runTransaction success(currentData)

            currentData.setValue(
                current.copy(
                    title = newTitle,
                    likes = current.likes + increment,
                ),
            )
            success(currentData)
        }

        assertNotNull(snapshot, "Transaction result is null")
        val result = snapshot.value(DatabaseTest.serializer())
        assertEquals(newTitle, result.title)
        assertEquals(data.likes + increment, result.likes)
    }

    @Test
    fun testMutableDataTransactionChildWritesToParent() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("users/user_1/post_id_6")
        reference.setValue(mapOf("title" to "PostSix", "likes" to 6, "removed" to "soon"))

        val snapshot = reference.runTransaction { currentData ->
            val likes = currentData.child("likes")
            val current = likes.value<Int?>() ?: return@runTransaction success(currentData)
            assertEquals("likes", likes.key)
            assertTrue(currentData.hasChildren)
            assertEquals(setOf("likes", "removed", "title"), currentData.children.mapNotNull { it.key }.toSet())
            likes.setValue(current + 1)
            currentData.child("removed").setValue<String?>(null)
            success(currentData)
        }

        assertNotNull(snapshot)
        assertEquals(DatabaseTest("PostSix", 7), snapshot.value(DatabaseTest.serializer()))
        assertFalse(snapshot.child("removed").exists)
    }

    @Test
    fun testMutableDataTransactionSetValuePlainTypes() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("mutableDataTransaction/plainTypes")
        reference.setValue(mapOf("removed" to "soon"))

        val snapshot = reference.runTransaction { currentData ->
            currentData.child("boolean").setValue(true)
            currentData.child("int").setValue(1)
            currentData.child("long").setValue(2L)
            currentData.child("double").setValue(3.5)
            currentData.child("string").setValue("text")
            currentData.child("list").setValue(listOf(1, 2))
            currentData.child("map").setValue(mapOf<String, Any?>("nested" to "value", "flag" to false))
            currentData.child("removed").setValue<String?>(null)
            success(currentData)
        }

        assertNotNull(snapshot)
        assertEquals(true, snapshot.child("boolean").value<Boolean>())
        assertEquals(1, snapshot.child("int").value<Int>())
        assertEquals(2L, snapshot.child("long").value<Long>())
        assertEquals(3.5, snapshot.child("double").value<Double>())
        assertEquals("text", snapshot.child("string").value<String>())
        assertEquals(listOf(1, 2), snapshot.child("list").value<List<Int>>())
        assertEquals("value", snapshot.child("map/nested").value<String>())
        assertEquals(false, snapshot.child("map/flag").value<Boolean>())
        assertFalse(snapshot.child("removed").exists)
    }

    @Test
    fun testMutableDataTransactionReadsRawLeafValues() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("mutableDataTransaction/rawLeaves")
        reference.setValue(mapOf("title" to "PostEight", "likes" to 8, "flag" to true))

        var seen: Triple<Any?, Any?, Boolean?>? = null
        val snapshot = reference.runTransaction { currentData ->
            // Apple reads booleans back as the numbers 1 and 0, which value<Boolean>() accepts
            seen = Triple(currentData.child("title").value, currentData.child("likes").value, currentData.child("flag").value<Boolean?>())
            success(currentData)
        }

        assertNotNull(snapshot)
        assertEquals("PostEight", seen?.first)
        assertEquals(8L, (seen?.second as? Number)?.toLong())
        assertEquals(true, seen?.third)
    }

    @Test
    fun testTransactionThrowsDatabaseException() = runTest {
        ensureDatabaseConnected()
        // The rules only allow a number here, so writing an object fails the transaction
        val ref = database.reference("FirebaseRealtimeDatabaseTest/lastActivity")
        ref.removeValue()
        assertFailsWith<DatabaseException> {
            ref.runTransaction(DatabaseTest.serializer().nullable) { DatabaseTest("title", 1) }
        }
    }

    @Test
    fun testMutableDataTransactionThrowsDatabaseException() = runTest {
        ensureDatabaseConnected()
        val ref = database.reference("FirebaseRealtimeDatabaseTest/lastActivity")
        ref.setValue(1)
        assertFailsWith<DatabaseException> {
            ref.runTransaction { currentData ->
                currentData.setValue("stringNotAllowed")
                success(currentData)
            }
        }
    }

    @Test
    fun testSetServerTimestamp() = runTest {
        ensureDatabaseConnected()
        val testReference = database.reference("testSetServerTimestamp")

        testReference.setValue(ServerValue.TIMESTAMP)

        val timestamp = testReference
            .valueEvents
            .first()
            .value<Long>()

        assertTrue(timestamp > 0)
    }

    @Test
    fun testIncrement() = runTest {
        ensureDatabaseConnected()
        val testReference = database.reference("testIncrement")

        testReference.setValue(2.0)

        val value = testReference
            .valueEvents
            .first()
            .value<Double>()

        assertEquals(2.0, value)

        testReference.setValue(ServerValue.increment(5.0))
        val updatedValue = testReference
            .valueEvents
            .first()
            .value<Double>()

        assertEquals(7.0, updatedValue)
    }

    @Test
    fun testBreakRules() = runTest {
        ensureDatabaseConnected()
        val reference = database
            .reference("FirebaseRealtimeDatabaseTest")
        val child = reference.child("lastActivity")
        assertFailsWith<DatabaseException> {
            child.setValue("stringNotAllowed")
        }
        child.setValue(2)
        assertFailsWith<DatabaseException> {
            reference.updateChildren(mapOf("lastActivity" to "stringNotAllowed"))
        }
    }

    @Test
    fun testUpdateChildren() = runTest {
        setupRealtimeData()
        val reference = database
            .reference("FirebaseRealtimeDatabaseTest")
        val valueEvents = reference.child("lastActivity").valueEvents
        assertTrue(valueEvents.first().exists)
        reference.updateChildren(mapOf("test" to false, "nested" to mapOf("lastActivity" to null), "lastActivity" to null))
        assertFalse(valueEvents.first().exists)
    }

    @Test
    fun testBooleanValue() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("FirebaseRealtimeDatabaseBooleanTest")
        val falseRef = reference.child("false")
        val trueRef = reference.child("true")
        falseRef.setValue(false)
        trueRef.setValue(true)
        val falseValue = falseRef.valueEvents.first().value<Boolean>()
        val trueValue = trueRef.valueEvents.first().value<Boolean>()
        assertFalse(falseValue)
        assertTrue(trueValue)
    }

    @Test
    fun testBooleanValueInChild() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("FirebaseRealtimeDatabaseBooleanInChildTest")
        reference.setValue(FirebaseDatabaseChildTest())
        val value = reference.valueEvents.first().value<FirebaseDatabaseChildTest>()
        assertEquals(FirebaseDatabaseChildTest(), value)
    }

    // The raw snapshot value distinguishes a stored boolean from a stored 0/1, while the typed decoder deliberately
    // accepts both. Booleans written from Apple targets used to arrive as 1/0 because Kotlin/Native boxes Boolean as a
    // non-CFBoolean NSNumber.
    @Test
    fun testBooleansAreStoredAsBooleans() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("FirebaseRealtimeDatabaseRawBooleanTest")

        reference.child("direct").setValue(true)
        assertEquals(true, reference.child("direct").valueEvents.first().value)

        reference.child("nested").setValue(FirebaseDatabaseChildTest(boolean = false))
        assertEquals(false, reference.child("nested").child("boolean").valueEvents.first().value)

        reference.updateChildren(mapOf("updated" to true, "updatedNested" to mapOf("flag" to false)))
        assertEquals(true, reference.child("updated").valueEvents.first().value)
        assertEquals(false, reference.child("updatedNested").child("flag").valueEvents.first().value)

        val transactionRef = reference.child("transaction")
        transactionRef.setValue(FirebaseDatabaseChildTest(boolean = false))
        transactionRef.runTransaction(FirebaseDatabaseChildTest.serializer()) { it.copy(boolean = true) }
        assertEquals(true, transactionRef.child("boolean").valueEvents.first().value)
    }

    @Test
    fun testBooleanQueriesMatchStoredBooleans() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("FirebaseRealtimeDatabaseBooleanQueryTest")
        reference.child("boolTrue").setValue(true)
        reference.child("boolFalse").setValue(false)
        reference.child("numberOne").setValue(1)
        reference.child("numberZero").setValue(0)

        val equalToTrue = reference.orderByValue().equalTo(true).valueEvents.first().children.map { it.key }
        assertEquals(listOf("boolTrue"), equalToTrue)

        val equalToFalse = reference.orderByValue().equalTo(false).valueEvents.first().children.map { it.key }
        assertEquals(listOf("boolFalse"), equalToFalse)

        val equalToTrueWithKey = reference.orderByValue().equalTo(true, "boolTrue").valueEvents.first().children.map { it.key }
        assertEquals(listOf("boolTrue"), equalToTrueWithKey)

        // Value order is null < false < true < numbers, so starting at true excludes only false.
        val startAtTrue = reference.orderByValue().startAt(true).valueEvents.first().children.map { it.key }
        assertEquals(listOf("boolTrue", "numberZero", "numberOne"), startAtTrue)

        val endAtFalse = reference.orderByValue().endAt(false).valueEvents.first().children.map { it.key }
        assertEquals(listOf("boolFalse"), endAtFalse)
    }

    // Ignoring on Android Instrumented Tests due to bug in Firebase: https://github.com/firebase/firebase-android-sdk/issues/5870
    @IgnoreForAndroidTest
    @Test
    fun testUpdateChildrenOnDisconnect() = runTest {
        setupRealtimeData()
        val reference = database
            .reference("FirebaseRealtimeDatabaseTest")
        val valueEvents = reference.child("lastActivity").valueEvents
        assertTrue(valueEvents.first().exists)
        reference.onDisconnect().updateChildren(mapOf("test" to false, "nested" to mapOf("lastActivity" to null), "lastActivity" to null))
        database.goOffline()

        database.goOnline()
        ensureDatabaseConnected()
        assertFalse(valueEvents.first().exists)
    }

    @Test
    fun testPurgeOutstandingWrites() = runTest {
        ensureDatabaseConnected()

        database.verifyPurgeOutstandingWrites()

        ensureDatabaseConnected()
    }

    // Ignoring on Android Instrumented Tests due to bug in Firebase: https://github.com/firebase/firebase-android-sdk/issues/5870
    @IgnoreForAndroidTest
    @Test
    fun testWriteWhileOfflineCompletesAfterReconnect() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("FirebaseRealtimeDatabaseTest").child("writtenWhileOffline")

        // The SDKs queue writes while offline and acknowledge them after reconnecting, so the
        // suspending write must complete once the connection is back rather than fail while offline.
        database.goOffline()
        val write = async { reference.setValue("queued") }
        database.goOnline()
        write.await()
        ensureDatabaseConnected()

        assertEquals("queued", reference.valueEvents.first().value())
        reference.removeValue()
    }

    @Test
    fun testOrderByKeyWithStartAtAndEndAt() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("testOrderByKey")
        reference.child("prefix_a").setValue("valueA")
        reference.child("prefix_b").setValue("valueB")
        reference.child("prefix_c").setValue("valueC")
        reference.child("other_d").setValue("valueD")

        val snapshot = reference
            .orderByKey()
            .startAt("prefix_")
            .endAt("prefix_\uf8ff") // \uf8ff is a high Unicode char used as a wildcard to match all keys starting with "prefix_"
            .valueEvents
            .first()

        val childKeys = snapshot.children.map { it.key }
        assertEquals(3, childKeys.count())
        assertTrue(childKeys.all { it!!.startsWith("prefix_") })
    }

    @Test
    fun testOrderByKeyWithStartAt() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("testOrderByKeyStartAt")
        reference.child("a_first").setValue(1)
        reference.child("b_second").setValue(2)
        reference.child("c_third").setValue(3)

        val snapshot = reference
            .orderByKey()
            .startAt("b")
            .valueEvents
            .first()

        val childKeys = snapshot.children.map { it.key }
        assertEquals(2, childKeys.count())
        assertTrue(childKeys.contains("b_second"))
        assertTrue(childKeys.contains("c_third"))
    }

    @Test
    fun testOrderByKeyWithEndAt() = runTest {
        ensureDatabaseConnected()
        val reference = database.reference("testOrderByKeyEndAt")
        reference.child("a_first").setValue(1)
        reference.child("b_second").setValue(2)
        reference.child("c_third").setValue(3)

        val snapshot = reference
            .orderByKey()
            .endAt("b\uf8ff") // \uf8ff is a high Unicode char used as a wildcard to match all keys starting with "b"
            .valueEvents
            .first()

        val childKeys = snapshot.children.map { it.key }
        assertEquals(2, childKeys.count())
        assertTrue(childKeys.contains("a_first"))
        assertTrue(childKeys.contains("b_second"))
    }

    private suspend fun setupRealtimeData() {
        ensureDatabaseConnected()
        val firebaseDatabaseTestReference = database
            .reference("FirebaseRealtimeDatabaseTest")

        val firebaseDatabaseChildTest1 = FirebaseDatabaseChildTest("aaa")
        val firebaseDatabaseChildTest2 = FirebaseDatabaseChildTest("bbb")
        val firebaseDatabaseChildTest3 = FirebaseDatabaseChildTest("ccc")

        val values = firebaseDatabaseTestReference.child("values")
        values.child("1").setValue(firebaseDatabaseChildTest1)
        values.child("2").setValue(firebaseDatabaseChildTest2)
        values.child("3").setValue(firebaseDatabaseChildTest3)
        firebaseDatabaseTestReference.child("lastActivity").setValue(1)
        firebaseDatabaseTestReference.child("test").setValue(true)
        firebaseDatabaseTestReference.child("nested").setValue(mapOf("lastActivity" to 0))
    }

    private suspend fun <T> setupDatabase(ref: DatabaseReference, data: T, strategy: SerializationStrategy<T>) {
        try {
            ref.setValue(strategy, data)
        } catch (err: DatabaseException) {
            println(err)
            throw err
        }
    }

    private suspend fun ensureDatabaseConnected() = withContext(Dispatchers.Default.limitedParallelism(1)) {
        withTimeout(2.minutes) {
            database.reference(".info/connected").valueEvents.first { it.value() }
        }
    }
}
