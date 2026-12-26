/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.auth

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.initialize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

// #978: the Apple FirebaseAuth is shared, and collectors add and remove its listeners from several threads at once.
// Needs no Firebase project, emulator or network.
class AuthStateListenersTest {

    @Test
    fun collectAuthStateFromSeveralThreads() = runBlocking {
        val options = FirebaseOptions(
            applicationId = "1:123456789012:ios:0123456789abcdef012345",
            apiKey = "A".repeat(39),
            projectId = "auth-listeners",
            gcmSenderId = "123456789012",
        )
        val auth = Firebase.auth(Firebase.initialize(context = null, options = options, name = "auth-listeners"))

        var failures = 0
        repeat(200) {
            // Eight collectors start together and stop 5 ms later
            failures += List(8) {
                async(Dispatchers.Default) {
                    runCatching {
                        withTimeoutOrNull(5.milliseconds) { auth.authStateChanged.collect {} }
                        withTimeoutOrNull(5.milliseconds) { auth.idTokenChanged.collect {} }
                    }
                }
            }.awaitAll().count { it.isFailure }
        }
        assertEquals(0, failures)
    }
}
