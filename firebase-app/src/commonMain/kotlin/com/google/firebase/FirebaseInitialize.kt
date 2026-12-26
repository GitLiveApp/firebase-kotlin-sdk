/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:JvmName("FirebaseInitializeKt")

package com.google.firebase

import com.google.android.gms.tasks.Task
import kotlin.jvm.JvmName

/*
 * Multiplatform additions to the Android-SDK-shaped API. Unlike the rest of this package they are not header stubs:
 * the Firebase Android SDK has no such members, so their Android and JVM actuals are shipped (see keepClasses in the
 * build file).
 */

/**
 * Deletes this app and frees its resources, completing once it is deleted: the multiplatform form of the Android
 * SDK's [FirebaseApp.delete], which returns before the asynchronous deletion of the Apple and JS SDKs completes.
 * A no-op that completes immediately if the app was already deleted.
 */
public expect fun FirebaseApp.deleteApp(): Task<Nothing?>

/**
 * Creates [FirebaseOptions] from named values: the multiplatform form of the Android SDK's [FirebaseOptions.Builder],
 * taking the same values as the `dev.gitlive.firebase.FirebaseOptions` data class. [authDomain] is used by the JS SDK
 * and ignored on the other platforms.
 */
public expect fun FirebaseOptions(
    applicationId: String,
    apiKey: String,
    databaseUrl: String? = null,
    gaTrackingId: String? = null,
    storageBucket: String? = null,
    projectId: String? = null,
    gcmSenderId: String? = null,
    authDomain: String? = null,
): FirebaseOptions
