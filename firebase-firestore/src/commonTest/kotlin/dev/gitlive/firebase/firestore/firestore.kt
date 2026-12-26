/*
 * Copyright (c) 2020 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.firestore

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseApp
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import dev.gitlive.firebase.runBlockingTest
import dev.gitlive.firebase.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

expect val emulatorHost: String
expect val context: Any

/** Whether the platform SDK reads inside a transaction synchronously; the JS SDK does not. */
expect val transactionGetIsSynchronous: Boolean

/** @return a map extracted from the encoded data. */
expect fun encodedAsMap(encoded: Any?): Map<String, Any?>

/** @return pairs as raw encoded data. */
expect fun Map<String, Any?>.asEncoded(): Any

@IgnoreForAndroidUnitTest
abstract class BaseFirebaseFirestoreTest {

    companion object {
        // A fresh instance of the test class is created per test, so the counter has to
        // live here for the generated app names to stay unique across the whole run.
        private var nextAppId = 0
    }

    @Serializable
    data class FirestoreTest(
        val prop1: String,
        val time: Double = 0.0,
        val count: Int = 0,
        val list: List<String> = emptyList(),
        val optional: String? = null,
        val nested: NestedObject? = null,
        val nestedList: List<NestedObject> = emptyList(),
        @Serializable(with = DurationAsIntSerializer::class)
        val duration: Duration = Duration.ZERO,
    )

    @Serializable
    data class NestedObject(
        val prop2: String,
    )

    // Long would be better but JS does not seem to support it on the Firebase level https://stackoverflow.com/questions/31930406/storing-long-type-in-firebase
    class DurationAsIntSerializer : KSerializer<Duration> {

        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("millisecondsSinceEpoch", PrimitiveKind.INT)

        override fun serialize(encoder: Encoder, value: Duration) {
            encoder.encodeInt(value.inWholeMilliseconds.toInt())
        }

        override fun deserialize(decoder: Decoder): Duration = decoder.decodeInt().milliseconds
    }

    lateinit var firebaseApp: FirebaseApp
    lateinit var firestore: FirebaseFirestore

    // These tests need a genuinely fresh client per test, so each one gets its own
    // uniquely named app which is deleted again in teardown. Reusing whatever
    // Firebase.apps() returned would hand back the deleted app from the previous test
    // and fail with "FirebaseApp was deleted".
    @BeforeTest
    fun initializeFirebase() {
        firebaseApp = Firebase.initialize(
            context,
            FirebaseOptions(
                applicationId = "1:846484016111:ios:dd1f6688bad7af768c841a",
                apiKey = "AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0",
                databaseUrl = "https://fir-kotlin-sdk.firebaseio.com",
                storageBucket = "fir-kotlin-sdk.appspot.com",
                projectId = "fir-kotlin-sdk",
                gcmSenderId = "846484016111",
            ),
            "firestoreTest${nextAppId++}",
        )

        firestore = Firebase.firestore(firebaseApp).apply {
            settings = firestoreSettings {
                cacheSettings = memoryCacheSettings {
                    gcSettings = memoryEagerGcSettings { }
                }
            }
            useEmulator(emulatorHost, 8080)
        }
    }

    @AfterTest
    fun deinitializeFirebase() = runBlockingTest {
        firebaseApp.delete()
    }
}

@IgnoreForAndroidUnitTest
class FirebaseFirestoreTest : BaseFirebaseFirestoreTest() {

    @Test
    fun testSettingsHost() = runTest {
        // The host of the wrapper's settings reaches the SDK (a builder property of the same name shadows it inside applyTo).
        // On its own app: the Android and JVM SDK merges the emulator settings of useEmulator over any host set later.
        val app = Firebase.initialize(context, firebaseApp.options, "firestoreHostTest${firebaseApp.name}")
        try {
            val plain = Firebase.firestore(app)
            plain.settings = firestoreSettings {
                host = "firestore.example.test"
                sslEnabled = false
            }
            assertEquals("firestore.example.test", plain.compat.firestoreSettings.host)
            assertFalse(plain.compat.firestoreSettings.isSslEnabled)
        } finally {
            app.delete()
        }
    }

    @Test
    fun testMultiple() = runTest {
        Firebase.firestore(firebaseApp).disableNetwork()
        Firebase.firestore(firebaseApp).enableNetwork()
    }

    @Test
    fun testWaitForPendingWrites() = runTest {
        val doc = firestore.collection("testFirestoreWaitForPendingWrites").document("test1")
        doc.set(FirestoreTest.serializer(), FirestoreTest("waitForPendingWrites"))
        // Completes once the pending write above is acknowledged by the backend.
        firestore.waitForPendingWrites()
        doc.delete()
    }

    @Test
    fun testTerminate() = runTest {
        // terminate must be the last operation on this instance; further use is expected to fail.
        firestore.terminate()
    }
}
