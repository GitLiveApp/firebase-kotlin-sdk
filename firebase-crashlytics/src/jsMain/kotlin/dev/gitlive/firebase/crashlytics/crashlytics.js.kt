/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package dev.gitlive.firebase.crashlytics

import dev.gitlive.firebase.crashlytics.externals.Crashlytics as JsCrashlytics

/** The underlying Firebase JS SDK object. */
public val FirebaseCrashlytics.js: JsCrashlytics get() = compat.js
