@file:JsModule("firebase/crashlytics")

package dev.gitlive.firebase.crashlytics.externals

import dev.gitlive.firebase.externals.FirebaseApp

public external fun getCrashlytics(app: FirebaseApp? = definedExternally, options: JsAny? = definedExternally): Crashlytics

public external fun recordError(crashlytics: Crashlytics, error: JsAny?, attributes: JsAny? = definedExternally)

public external fun log(crashlytics: Crashlytics, message: String, attributes: JsAny? = definedExternally)

public external interface Crashlytics : JsAny {
    public val app: FirebaseApp
}
