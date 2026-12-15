@file:JsModule("firebase/crashlytics")
@file:JsNonModule

package dev.gitlive.firebase.crashlytics.externals

import dev.gitlive.firebase.externals.FirebaseApp
import kotlin.js.Json

public external fun getCrashlytics(app: FirebaseApp? = definedExternally, options: Json? = definedExternally): Crashlytics

public external fun recordError(crashlytics: Crashlytics, error: Any?, attributes: Json? = definedExternally)

public external fun log(crashlytics: Crashlytics, message: String, attributes: Json? = definedExternally)

public external interface Crashlytics {
    public val app: FirebaseApp
}
