/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource

/** Completes from the completion of `FIRApp.deleteApp`. */
public actual fun FirebaseApp.deleteApp(): Task<Nothing?> {
    val source = TaskCompletionSource<Nothing?>()
    ios.deleteApp { success ->
        if (success) source.setResult(null) else source.setException(FirebaseException("The Firebase app could not be deleted"))
    }
    return source.task
}

/** [authDomain] is ignored: the iOS SDK has no such option. */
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
