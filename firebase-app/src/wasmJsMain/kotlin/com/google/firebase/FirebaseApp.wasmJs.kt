/*
 * Copyright (c) 2026 GitLive Ltd.  Use of this source code is governed by the Apache 2.0 license.
 */

package com.google.firebase

import dev.gitlive.firebase.RECAPTCHA_SITE_KEY_DEPRECATED
import android.content.Context
import dev.gitlive.firebase.externals.jsObject
import dev.gitlive.firebase.externals.jsSet
import dev.gitlive.firebase.externals.toJs
import dev.gitlive.firebase.externals.toList
import dev.gitlive.firebase.externals.FirebaseApp as JsFirebaseApp
import dev.gitlive.firebase.externals.FirebaseOptions as JsFirebaseOptions
import dev.gitlive.firebase.externals.deleteApp as jsDeleteApp
import dev.gitlive.firebase.externals.getApp as jsGetApp
import dev.gitlive.firebase.externals.getApps as jsGetApps

public actual open class FirebaseException : Exception {
    public actual constructor(message: String) : super(message)
    public actual constructor(message: String, cause: Throwable?) : super(cause?.message?.let { "$message: $it" } ?: message, cause)
}

public actual class FirebaseNetworkException : FirebaseException {
    public actual constructor(message: String) : super(message)
}

public actual open class FirebaseTooManyRequestsException : FirebaseException {
    public actual constructor(message: String) : super(message)
}

public actual open class FirebaseApiNotAvailableException : FirebaseException {
    public actual constructor(message: String) : super(message)
}

/** @property js The underlying Firebase JS SDK object. */
public actual class FirebaseApp internal constructor(public val js: JsFirebaseApp) {

    public actual val name: String get() = js.name

    public actual val options: FirebaseOptions get() = FirebaseOptions(js.options)

    public actual fun delete() {
        jsDeleteApp(js)
    }

    /** No-op: automatic resource management is an Android-only behaviour. */
    public actual fun setAutomaticResourceManagementEnabled(enabled: Boolean) {}

    /** A placeholder: JS has no application context. */
    public actual fun getApplicationContext(): Context = Context()

    override fun equals(other: Any?): Boolean = other is FirebaseApp && other.js == js

    override fun hashCode(): Int = js.hashCode()

    override fun toString(): String = "FirebaseApp(name=$name)"

    public actual companion object {
        public actual val DEFAULT_APP_NAME: String = "[DEFAULT]"

        public actual fun getInstance(): FirebaseApp = FirebaseApp(jsGetApp())

        public actual fun getInstance(name: String): FirebaseApp = FirebaseApp(jsGetApp(name))

        public actual fun initializeApp(context: Context): FirebaseApp? = Firebase.initialize(context)

        public actual fun initializeApp(context: Context, options: FirebaseOptions): FirebaseApp = Firebase.initialize(context, options)

        public actual fun initializeApp(context: Context, options: FirebaseOptions, name: String): FirebaseApp = Firebase.initialize(context, options, name)

        /** All initialized apps; the [context] is a placeholder and is ignored. */
        public actual fun getApps(context: Context): List<FirebaseApp> = jsGetApps().toList().map { FirebaseApp(it) }
    }
}

/** @property authDomain The auth domain (JS only). */
// Built from a Builder rather than from eight strings, which would clash with the FirebaseOptions(...) function.
public actual class FirebaseOptions internal constructor(builder: Builder) {
    public actual val apiKey: String = requireNotNull(builder.apiKey) { "ApiKey must be set." }
    public actual val applicationId: String = requireNotNull(builder.applicationId) { "ApplicationId must be set." }
    public actual val databaseUrl: String? = builder.databaseUrl
    public actual val gcmSenderId: String? = builder.gcmSenderId
    public actual val projectId: String? = builder.projectId
    public actual val storageBucket: String? = builder.storageBucket
    public actual val gaTrackingId: String? = builder.gaTrackingId
    public val authDomain: String? = builder.authDomain

    internal constructor(js: JsFirebaseOptions) : this(
        Builder()
            .setApiKey(js.apiKey)
            .setApplicationId(js.appId)
            .setDatabaseUrl(js.databaseURL)
            .setGcmSenderId(js.messagingSenderId)
            .setProjectId(js.projectId)
            .setStorageBucket(js.storageBucket)
            .setGaTrackingId(js.gaTrackingId)
            .setAuthDomain(js.authDomain),
    )

    internal fun toJson(): JsAny {
        val json = jsObject()
        jsSet(json, "apiKey", apiKey.toJs())
        jsSet(json, "appId", applicationId.toJs())
        // `undefined` is unavailable in Kotlin/Wasm, so absent options are simply omitted rather
        // than written as an explicit `undefined`, which Firebase treats identically.
        databaseUrl?.let { jsSet(json, "databaseURL", it.toJs()) }
        storageBucket?.let { jsSet(json, "storageBucket", it.toJs()) }
        projectId?.let { jsSet(json, "projectId", it.toJs()) }
        gaTrackingId?.let { jsSet(json, "gaTrackingId", it.toJs()) }
        gcmSenderId?.let { jsSet(json, "messagingSenderId", it.toJs()) }
        authDomain?.let { jsSet(json, "authDomain", it.toJs()) }
        return json
    }

    override fun toString(): String = "FirebaseOptions(applicationId=$applicationId, projectId=$projectId)"

    public actual class Builder actual constructor() {
        internal var apiKey: String? = null
        internal var applicationId: String? = null
        internal var databaseUrl: String? = null
        internal var gcmSenderId: String? = null
        internal var projectId: String? = null
        internal var storageBucket: String? = null
        internal var gaTrackingId: String? = null
        internal var authDomain: String? = null

        public actual constructor(options: FirebaseOptions) : this() {
            apiKey = options.apiKey
            applicationId = options.applicationId
            databaseUrl = options.databaseUrl
            gcmSenderId = options.gcmSenderId
            projectId = options.projectId
            storageBucket = options.storageBucket
            gaTrackingId = options.gaTrackingId
            authDomain = options.authDomain
        }

        public actual fun setApiKey(apiKey: String): Builder = apply { this.apiKey = apiKey }
        public actual fun setApplicationId(applicationId: String): Builder = apply { this.applicationId = applicationId }
        public actual fun setDatabaseUrl(databaseUrl: String?): Builder = apply { this.databaseUrl = databaseUrl }
        public actual fun setGcmSenderId(gcmSenderId: String?): Builder = apply { this.gcmSenderId = gcmSenderId }
        public actual fun setProjectId(projectId: String?): Builder = apply { this.projectId = projectId }
        public actual fun setStorageBucket(storageBucket: String?): Builder = apply { this.storageBucket = storageBucket }
        public actual fun setGaTrackingId(gaTrackingId: String?): Builder = apply { this.gaTrackingId = gaTrackingId }

        /** Deprecated in the Android SDK, which no longer reads the key; kept for signature parity and ignored. */
        @Deprecated(RECAPTCHA_SITE_KEY_DEPRECATED)
        public actual fun setRecaptchaSiteKey(recaptchaSiteKey: String?): Builder = this

        /** Sets the auth domain (JS only). */
        public fun setAuthDomain(authDomain: String?): Builder = apply { this.authDomain = authDomain }

        public actual fun build(): FirebaseOptions = FirebaseOptions(this)
    }

    public actual companion object {
        /** Always null: JS has no default configuration to read options from. */
        public actual fun fromResource(context: Context): FirebaseOptions? = null
    }
}
