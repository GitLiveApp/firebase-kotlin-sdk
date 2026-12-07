/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package dev.gitlive.firebase.auth

import com.google.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Android code writes the auth listeners as lambdas, as they are Java interfaces in the Android SDK. On the JVM the
 * header stubs are stripped and the code compiles against firebase-java-sdk's own interfaces, which are `fun interface`s
 * since 0.8.4, so the same lambdas compile and are called.
 */
class ListenerLambdasTest {

    @BeforeTest
    fun initializeFirebase() {
        Firebase.apps(context).firstOrNull() ?: Firebase.initialize(
            context,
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

    @Test
    fun listenersWrittenAsLambdasAreCalled() {
        val auth = FirebaseAuth.getInstance()
        val authState = CountDownLatch(1)
        val idToken = CountDownLatch(1)
        val authStateListener = FirebaseAuth.AuthStateListener { authState.countDown() }
        val idTokenListener = FirebaseAuth.IdTokenListener { idToken.countDown() }
        auth.addAuthStateListener(authStateListener)
        auth.addIdTokenListener(idTokenListener)
        try {
            // Both listeners are called with the current state as soon as they are added.
            assertTrue(authState.await(10, TimeUnit.SECONDS), "the auth state listener was called")
            assertTrue(idToken.await(10, TimeUnit.SECONDS), "the id token listener was called")
        } finally {
            auth.removeAuthStateListener(authStateListener)
            auth.removeIdTokenListener(idTokenListener)
        }
    }
}
