/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import dev.gitlive.firebase.externals.deleteApp as jsDeleteApp

/** Completes once the promise of the JS SDK's `deleteApp` settles. */
public actual fun FirebaseApp.deleteApp(): Task<Nothing?> {
    val source = TaskCompletionSource<Nothing?>()
    jsDeleteApp(js).then(
        onFulfilled = {
            source.setResult(null)
            null
        },
        onRejected = {
            source.setException(FirebaseException("The Firebase app could not be deleted: $it"))
            null
        },
    )
    return source.task
}

public actual fun FirebaseOptions(
    applicationId: String,
    apiKey: String,
    databaseUrl: String?,
    gaTrackingId: String?,
    storageBucket: String?,
    projectId: String?,
    gcmSenderId: String?,
    authDomain: String?,
): FirebaseOptions = optionsBuilder(applicationId, apiKey, databaseUrl, gaTrackingId, storageBucket, projectId, gcmSenderId).setAuthDomain(authDomain).build()
