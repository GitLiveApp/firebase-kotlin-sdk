/*
 * Copyright (c) 2020 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

// The facade name of the former androidMain file, kept for binary compatibility. Android-only, like the session package:
// firebase-java-sdk keeps no performance sessions, so the JVM source set excludes this file (see the build file).
@file:JvmName("TraceKt")
@file:JvmMultifileClass

package dev.gitlive.firebase.perf.metrics

import dev.gitlive.firebase.perf.session.PerfSession

/** Android-only: associates this trace with a [PerfSession]. */
public fun Trace.updateSession(session: PerfSession) {
    compat.updateSession(session.android)
}
