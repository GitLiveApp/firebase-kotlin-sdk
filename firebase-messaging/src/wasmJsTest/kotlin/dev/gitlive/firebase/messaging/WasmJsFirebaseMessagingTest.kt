/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.messaging

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import kotlin.test.BeforeTest

/**
 * The common tests over a real `getMessaging()` instance: the test browser serves the page from localhost, a secure
 * context with service worker and push support, so the JS SDK hands out an instance (a token would still need a
 * registered service worker and a VAPID key). Without the sender id the SDK refuses to start.
 */
class WasmJsFirebaseMessagingTest : FirebaseMessagingTest() {

    override val supportsAutoInit: Boolean = false

    @BeforeTest
    fun initializeFirebase() {
        Firebase.apps(Unit).firstOrNull() ?: Firebase.initialize(
            Unit,
            FirebaseOptions(
                applicationId = "1:846484016111:ios:dd1f6688bad7af768c841a",
                apiKey = "AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0",
                databaseUrl = "https://fir-kotlin-sdk.firebaseio.com",
                storageBucket = "fir-kotlin-sdk.appspot.com",
                projectId = "fir-kotlin-sdk",
                gcmSenderId = "846484016111",
            ),
        )
    }
}
