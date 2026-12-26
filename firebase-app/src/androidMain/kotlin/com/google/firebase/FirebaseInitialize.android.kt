/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

@file:JvmName("FirebaseInitializeKt")

package com.google.firebase

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource

/** The Android SDK deletes the app synchronously, so the task is already complete. */
public actual fun FirebaseApp.deleteApp(): Task<Nothing?> {
    @Suppress("DEPRECATION")
    delete()
    return TaskCompletionSource<Nothing?>().apply { setResult(null) }.task
}

/** [authDomain] is ignored: the Android SDK has no such option. */
public actual fun FirebaseOptions(
    applicationId: String,
    apiKey: String,
    databaseUrl: String?,
    gaTrackingId: String?,
    storageBucket: String?,
    projectId: String?,
    gcmSenderId: String?,
    authDomain: String?,
): FirebaseOptions = optionsBuilder(applicationId, apiKey, databaseUrl, gaTrackingId, storageBucket, projectId, gcmSenderId).build()
