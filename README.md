<h1 align="left">Firebase Kotlin SDK <img alt="GitHub last commit" src="https://img.shields.io/github/last-commit/gitliveapp/firebase-kotlin-sdk?style=flat-square"> <a href="https://git.live"><img src="https://img.shields.io/endpoint?style=flatsquare&url=https%3A%2F%2Fapp.git.live%2Fbadge%3Forg%3DGitLiveApp%26repo%3Dfirebase-kotlin-sdk"></a></h1>
<img align="left" width="75px" src="https://avatars2.githubusercontent.com/u/42865805?s=200&v=4"> 
  <b>Built and maintained with 🧡 by <a href="https://git.live">GitLive</a></b><br/>
  <i>Development teams merge faster with GitLive</i><br/>
<br/>
<br/>
The Firebase Kotlin SDK is a Kotlin Multiplatform SDK for Firebase, enabling you to use Firebase directly from your common source targeting 
<strong>iOS</strong>, <strong>Android</strong>, <strong>Desktop</strong> or <strong>Web</strong>, enabling the use of 
Firebase as a backend for <a href="https://www.jetbrains.com/lp/compose-multiplatform/">Compose Multiplatform</a>, for example.

## Available libraries

The following libraries are available for the various Firebase products.

| Service or Product	                                                             | Gradle Dependency                                                                                                              | API Coverage                                                                                                                                                             |
|---------------------------------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [Analytics](https://firebase.google.com/docs/analytics)                         | [`dev.gitlive:firebase-analytics:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-analytics/3.0.0-rc1/pom)                   | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-analytics/src/commonMain/kotlin/dev/gitlive/firebase/analytics/analytics.kt)             |
| [Authentication](https://firebase.google.com/docs/auth)                         | [`dev.gitlive:firebase-auth:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-auth/3.0.0-rc1/pom)                   | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-auth/src/commonMain/kotlin/dev/gitlive/firebase/auth/auth.kt)                            |
| [Realtime Database](https://firebase.google.com/docs/database)                  | [`dev.gitlive:firebase-database:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-database/3.0.0-rc1/pom)           | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-database/src/commonMain/kotlin/dev/gitlive/firebase/database/database.kt)               |
| [Cloud Firestore](https://firebase.google.com/docs/firestore)                   | [`dev.gitlive:firebase-firestore:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-firestore/3.0.0-rc1/pom)         | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-firestore/src/commonMain/kotlin/dev/gitlive/firebase/firestore/firestore.kt)            |
| [Cloud Functions](https://firebase.google.com/docs/functions)                   | [`dev.gitlive:firebase-functions:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-functions/3.0.0-rc1/pom)         | [![93%](https://img.shields.io/badge/-93%25-green?style=flat-square)](/firebase-functions/src/commonMain/kotlin/dev/gitlive/firebase/functions/functions.kt)             |
| [Cloud Messaging](https://firebase.google.com/docs/cloud-messaging)             | [`dev.gitlive:firebase-messaging:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-messaging/3.0.0-rc1/pom)         | [![96%](https://img.shields.io/badge/-96%25-green?style=flat-square)](/firebase-messaging/src/commonMain/kotlin/dev/gitlive/firebase/messaging/messaging.kt)           |
| [Data Connect](https://firebase.google.com/docs/data-connect)                   | [`dev.gitlive:firebase-dataconnect:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-dataconnect/3.0.0-rc1/pom)     | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-dataconnect/src/commonMain/kotlin/dev/gitlive/firebase/dataconnect/dataconnect.kt)             |
| [Cloud Storage](https://firebase.google.com/docs/storage)                       | [`dev.gitlive:firebase-storage:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-storage/3.0.0-rc1/pom)             | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-storage/src/commonMain/kotlin/dev/gitlive/firebase/storage/storage.kt)                  |
| [Installations](https://firebase.google.com/docs/projects/manage-installations) | [`dev.gitlive:firebase-installations:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-installations/3.0.0-rc1/pom) | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-installations/src/commonMain/kotlin/dev/gitlive/firebase/installations/installations.kt) |
| [Remote Config](https://firebase.google.com/docs/remote-config)                 | [`dev.gitlive:firebase-config:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-config/3.0.0-rc1/pom)               | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-config/src/commonMain/kotlin/dev/gitlive/firebase/remoteconfig/FirebaseRemoteConfig.kt) |
| [Performance](https://firebase.google.com/docs/perf-mon)                        | [`dev.gitlive:firebase-perf:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-perf/3.0.0-rc1/pom)                   | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-perf/src/commonMain/kotlin/dev/gitlive/firebase/perf/performance.kt)                      |
| [Crashlytics](https://firebase.google.com/docs/crashlytics)                     | [`dev.gitlive:firebase-crashlytics:3.0.0-rc1`](https://search.maven.org/artifact/dev.gitlive/firebase-crashlytics/3.0.0-rc1/pom)     | [![100%](https://img.shields.io/badge/-100%25-green?style=flat-square)](/firebase-crashlytics/src/commonMain/kotlin/dev/gitlive/firebase/crashlytics/crashlytics.kt)       |

Is the Firebase library or API you need missing? [Create an issue](https://github.com/GitLiveApp/firebase-kotlin-sdk/issues/new?labels=API+coverage&template=increase-api-coverage.md&title=Add+%5Bclass+name%5D.%5Bfunction+name%5D+to+%5Blibrary+name%5D+for+%5Bplatform+names%5D) to request additional API coverage or be awesome and [submit a PR](https://github.com/GitLiveApp/firebase-kotlin-sdk/fork)

## Multiplatform

The Firebase Kotlin SDK provides a common API to access Firebase for projects targeting *iOS*, *Android*, *JVM*, *JS* and *Wasm (wasmJs)* meaning you can use Firebase directly in your common code. Under the hood, the SDK achieves this by binding to the respective official Firebase SDK for each supported platform.

It uses the <a href="https://github.com/GitLiveApp/firebase-java-sdk">Firebase Java SDK</a> to support the JVM target. The library requires [additional initialization](https://github.com/GitLiveApp/firebase-java-sdk?tab=readme-ov-file#initializing-the-sdk) compared to the official Firebase SDKs.

Both the *JS* and *Wasm (wasmJs)* targets bind to the official Firebase JS SDK, so they support the same set of modules and are well suited to [Compose Multiplatform for Web](https://www.jetbrains.com/lp/compose-multiplatform/).

### Initialization

`Firebase.initialize` is the one entry point for every platform, but what it does, and whether you need to call it
at all, depends on how the underlying Firebase SDK is initialised:

| Platform | `context` argument | Without `options` | With `options` |
|----------|--------------------|-------------------|----------------|
| Android | required, an `android.content.Context` | reads the resources generated by the Google Services Gradle plugin from `google-services.json` | uses the given options |
| iOS | ignored | reads `GoogleService-Info.plist` (`FirebaseApp.configure()`) | uses the given options |
| JS and Wasm | ignored | not supported, throws `UnsupportedOperationException` | uses the given options (`authDomain` is JS and Wasm only) |
| JVM | required, an `android.app.Application` from the [Firebase Java SDK](https://github.com/GitLiveApp/firebase-java-sdk) | not supported | uses the given options |

On Android you usually need no call: with the Google Services Gradle plugin the official SDK initialises the default app itself
at startup (through a `ContentProvider` merged into your manifest) and `Firebase.app` is ready to use. On iOS the default app has
to be configured once at launch, either from Swift with `FirebaseApp.configure()` or from Kotlin as shown below, before any Firebase
API is used. On JS, Wasm and the JVM the options always have to be provided in code.

The recommended pattern is a common function that takes the options and an optional platform context, called from each
platform's entry point:

```kotlin
// commonMain
fun initializeFirebase(context: Any? = null): FirebaseApp = Firebase.apps(context).firstOrNull() ?: Firebase.initialize(
    context,
    FirebaseOptions(
        applicationId = "1:846484016111:web:abc123",
        apiKey = "AIza...",
        projectId = "fir-kotlin-sdk",
        databaseUrl = "https://fir-kotlin-sdk.firebaseio.com",
        storageBucket = "fir-kotlin-sdk.appspot.com",
        gcmSenderId = "846484016111",
        authDomain = "fir-kotlin-sdk.firebaseapp.com", // JS and Wasm only, ignored elsewhere
    ),
)
```

```kotlin
// androidMain, e.g. in Application.onCreate; only needed without the Google Services plugin
initializeFirebase(applicationContext)

// iosMain, e.g. from the app delegate or the SwiftUI App init; or pass no options to read GoogleService-Info.plist
initializeFirebase()

// jsMain and wasmJsMain, before any other Firebase call
initializeFirebase()
```

On the JVM the [Firebase Java SDK needs its platform hooks installed](https://github.com/GitLiveApp/firebase-java-sdk?tab=readme-ov-file#initializing-the-sdk)
before the app is created, and the `context` is the SDK's `Application` stand-in:

```kotlin
// jvmMain
FirebasePlatform.initializeFirebasePlatform(object : FirebasePlatform() {
    val storage = mutableMapOf<String, String>()
    override fun store(key: String, value: String) = storage.set(key, value)
    override fun retrieve(key: String) = storage[key]
    override fun clear(key: String) { storage.remove(key) }
    override fun log(msg: String) = println(msg)
})
initializeFirebase(Application())
```

`Firebase.initialize(context, options, name)` initialises an additional named app and `Firebase.app(name)` returns it;
`Firebase.apps(context)` lists the initialised apps and `FirebaseApp.delete()` removes one. The default app is named
`FirebaseApp.DEFAULT_APP_NAME` on every platform, even though the underlying SDKs use different names for it.

Code written against the Android SDK can keep using `com.google.firebase.Firebase.initialize(context, options)` and
`FirebaseApp.initializeApp(context, options)` with the Android SDK's own signatures: the `context` is an `android.content.Context`,
which the SDK provides as a placeholder class on the platforms that have none, so iOS, JS and Wasm code passes `Context()`.
The rules above apply per platform.



### Using the Firebase Android SDK API from common code

Alongside the Kotlin-first `dev.gitlive.firebase` API, the SDK ships the Firebase Android SDK API itself under its original
`com.google.firebase` packages, as `expect` declarations implemented on every platform. Code written against the Android SDK
(including `com.google.android.gms.tasks.Task` and its listeners) therefore compiles unchanged, without even changing imports,
in common code targeting Android, iOS, JVM, JS and Wasm (wasmJs):

```kotlin
import com.google.firebase.installations.FirebaseInstallations
import kotlinx.coroutines.tasks.await

FirebaseInstallations.getInstance().getId()
    .addOnSuccessListener { id -> println("Installation id: $id") }
    .addOnFailureListener { e -> println("Failed: ${e.message}") }

val token = FirebaseInstallations.getInstance().getToken(false).await().token
```

So far this layer covers `firebase-app` (`FirebaseApp`, `FirebaseOptions`, `Timestamp`, exceptions, `Task`, `Task.await()`),
`firebase-installations`, `firebase-crashlytics`, `firebase-config`, `firebase-functions`, `firebase-analytics`, `firebase-auth`, `firebase-perf`, `firebase-messaging`, `firebase-storage`, `firebase-database`, `firebase-firestore` and `firebase-dataconnect`;
the other modules are migrated one by one. The Firestore pipeline API (`FirebaseFirestore.pipeline()` and the `com.google.firebase.firestore.pipeline`
expressions, stages and options) is included, over the iOS SDK's pipeline bridge on Apple and the `firebase/firestore/pipelines` entry
point on JS and wasmJs. A member marked `@unavailable` in a module's `api/android-sdk/exclusions.txt` (such as
Play Games sign-in) does not exist in the pinned iOS or JS SDK and is left out of the coverage count; it is still declared, with an
error-level deprecation that says so, so a call from common code fails with that message rather than as an unresolved reference. The same goes for a
member marked `@platform`, whose signature involves an Android or JVM type (`Activity`, `Executor`, `Parcel`, `JSONObject`, `Class`, `Date`, ...): it is declared
through an error-deprecated stand-in for the type, so that nothing public in the Android SDK's `api.txt` is unresolved in common code except what the SDK hides from
apps (`@hide`). `firebase-analytics` also provides the subset of `android.os.Bundle` that events are built
from (`putString`, `putLong`, `putDouble`, nested bundles and the `items` array), so
`logEvent(FirebaseAnalytics.Event.PURCHASE) { param(FirebaseAnalytics.Param.VALUE, 9.99) }` and
`logEvent(name, Bundle().apply { putString(...) })` work in common code. On the JVM analytics is a no-op, as Google Analytics has no
client for the JVM and the [Firebase Java SDK](https://github.com/GitLiveApp/firebase-java-sdk)'s implementation drops what it receives; on JS and wasmJs the session timeout,
session ID and analytics data reset do nothing, as the JS SDK has no equivalent, and carry `@UnsupportedOnJs`. Crashlytics has no client for the JVM, JS or wasmJs
at all: `firebase-crashlytics` still publishes those targets, with the Firebase Java SDK's no-op on the JVM and the module's own no-op on JS and wasmJs, so a shared module
that uses it compiles everywhere and reports from Android and Apple; every `FirebaseCrashlytics` member carries `@UnsupportedOnJs`. For a step-by-step walkthrough of moving Android SDK code
into a shared module, including the compiler-guided replacement of the Android-only members, see
[Migrating from the Firebase Android SDK](documentation/migrate-from-android.md). Custom classes are mapped by
`com.google.firebase.serialization.FirebaseFormat` on every platform, Android included: a model class needs `@Serializable`
(and, for Cloud Firestore, `@Contextual` on `Timestamp`, `GeoPoint`, `VectorValue`, `DocumentReference` and `Blob` properties), and the format
applies the Android SDK's Realtime Database or Cloud Firestore rules (the number handling, and the format's own `@ServerTimestamp`,
`@DocumentId`, `@IgnoreExtraProperties` and `@ThrowOnExtraProperties` in `com.google.firebase.serialization`) through the class's
serializer, with kotlinx.serialization's `@SerialName` and `@Transient` naming and excluding properties. The Android SDK's
reflective members (`setValue(Any?)`, `updateChildren(Map)` and `MutableData.value`'s setter on the database, `set(Any)`,
`update(Map)` and `add(Any)` on Firestore, the reified `getValue<T>()`, `values<T>()`, `toObject<T>()`, `toObjects<T>()`,
`getField<T>()` and `dataObjects<T>()` in common code, and the `Class`- and `GenericTypeIndicator`-taking reads, declared through an
error-deprecated stand-in for `java.lang.Class`) are
deprecated with an error towards the `setData`/`updateData`/`addData` extensions and the reified reads of the same names in
`com.google.firebase.serialization`, which plain values and maps work through too; `setData` maps the value with its static type,
so a generic class maps as well, and the reads keep the SDK's names but need that import, as in the SDK's own package a call
resolves to the SDK's reflective extension on Android. The SDK's mapping annotations are deprecated towards the ones the format
reads (`@PropertyName` and `@Exclude` towards `@SerialName` and `@Transient`), as kotlinx.serialization cannot record the SDK's
own annotation classes on Android. The stored name is the property's serial name: a property the Android SDK stored under its
getter name (`isActive` as `active`) names it with `@SerialName("active")`.

`firebase-dataconnect` provides the whole `com.google.firebase.dataconnect` API of the Firebase Data Connect Android SDK
(the one Firebase SDK built on kotlinx.serialization: `query(operationName, variables, dataDeserializer, variablesSerializer)`,
`OptionalVariable`, `EnumValue`, `LocalDate`, `AnyValue` and the `serializers` package) on Android, iOS, tvOS and JS. On
Android the Android SDK runs; on JS the Firebase JS SDK's `firebase/data-connect` (`CacheSettings.Storage.PERSISTENT`
behaves like `MEMORY`, and `DataConnectSettings.host`/`sslEnabled` are ignored, as the JS SDK has no such settings); on
Apple the Firebase iOS Data Connect SDK, through the small Objective-C wrapper package under `firebase-dataconnect/apple`
that the Kotlin SwiftPM import builds (the SDK is Swift-only). There is no JVM target, as the Firebase Java SDK has no
Data Connect. The
`java.time.LocalDate` conversions, `JavaTimeLocalDateSerializer` and `UUIDSerializer` exist on Android only; common code
uses `kotlinx.datetime.LocalDate` with `KotlinxDatetimeLocalDateSerializer` and `kotlin.uuid.Uuid` with
`dev.gitlive.firebase.dataconnect.serializers.UuidSerializer`, which writes the same 32 hexadecimal digits.

Across the thirteen modules the `api/android-sdk-compat.txt` reports break the Android SDK's 3113 public members down as follows; 95.5% of them are
available in common code
(the reports are regenerated by `./gradlew :<module>:androidSourceCompatDump` and checked by `check`):

| Members of the Android SDK surface                                                                         | Count | Of all | Of the available |
|------------------------------------------------------------------------------------------------------------|------:|-------:|-------------:|
| Available with the same signature (`OK`)                                                                   |  2893 |  92.9% |        97.3% |
| &nbsp;&nbsp;of which the signature uses a shim or stand-in type (`Task`, `Context`, `Uri`, `Bundle`, `URL`) |   120 |   3.9% |         4.0% |
| &nbsp;&nbsp;of which compile everywhere but do nothing or fail on JS and Wasm (`@UnsupportedOnJs`)         |    41 |   1.3% |         1.4% |
| Available as a deprecated member with a replacement (`MAP`)                                                |    54 |   1.7% |         1.8% |
| Available through an inherited member or a property (`MAP`)                                                |    25 |   0.8% |         0.8% |
| Omitted (`OMIT`)                                                                                           |     6 |   0.2% |              |
| Excluded from the count: hidden, Android-only or unavailable in the iOS or JS SDK (`HIDE`, `PLAT`, `UNAV`, `SKIP`) |   135 |   4.3% |              |

The 41 `@UnsupportedOnJs` members are the whole `FirebaseCrashlytics` API (there is no Crashlytics JS SDK; the builders of its
custom keys work), the analytics session timeout, session ID and data reset, the auth custom domain, the
database persistence settings and `keepSynced`, the synchronous Firestore `Transaction.get`, the messaging topic subscriptions
and auto-init flag, the `URL`- and `String`-taking `newHttpMetric` on perf, and the storage download retry time and
file-path uploads and downloads; they compile in common code and carry an opt-in warning until the caller accepts that they
do nothing, or fail, on JS and Wasm.

### Accessing the underlying Firebase SDK

In some cases you might want to access the underlying official Firebase SDK in platform specific code, for example when the common API is missing the functionality you need. For this purpose each class in the SDK has `android`, `ios` and `js` extension properties that hold the equivalent object of the underlying official Firebase SDK. For *JVM*, as the `firebase-java-sdk` is a direct port of the Firebase Android SDK, is it also accessed via the `android` property. The *Wasm (wasmJs)* target binds to the same official Firebase JS SDK as the *JS* target and exposes it via the `js` property.

These properties are only accessible from the equivalent target's source set. For example to disable persistence in Cloud Firestore on Android you can write the following in your Android specific code (e.g. `androidMain` or `androidTest`):

```kotlin
  Firebase.firestore.android.firestoreSettings = FirebaseFirestoreSettings.Builder(Firebase.firestore.android.firestoreSettings)
          .setPersistenceEnabled(false)
          .build()
```

### Running on Android

On android, some modules (`config`) require you to enable [Core library desugaring](https://developer.android.com/studio/write/java8-support#library-desugaring) if you have a *minSDK lower than API 26*.

### Running on iOS

On iOS the SDK binds to the official [Firebase iOS SDK](https://github.com/firebase/firebase-ios-sdk). It is **not bundled** into the published klibs — instead, each module records the `firebase-ios-sdk` Swift Package Manager dependency it needs as metadata in its Maven publication, so **your KMP app inherits it transitively**. You do not declare or link Firebase yourself.

Requires a minimum deployment target of **iOS 15 / tvOS 15 / macOS 12**. iOS and tvOS come from `firebase-ios-sdk` 13; macOS 12 is the minimum Kotlin/Native builds for. The Apple targets are `iosArm64`, `iosX64`, `iosSimulatorArm64`, `macosArm64`, `tvosArm64` and `tvosSimulatorArm64`. There are no Intel `macosX64` or `tvosX64` targets, which Kotlin deprecated in 2.3.20 and removes in 2.5.20; apps that still build them need the 2.x releases.

**Recommended (Swift Package Manager, automatic).** Consume the SDK via Maven as usual (e.g. `implementation("dev.gitlive:firebase-auth:<version>")`) and integrate your shared framework into Xcode using [direct integration](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html) (the `embedAndSignAppleFrameworkForXcode` build phase). The Kotlin Gradle plugin resolves the inherited `firebase-ios-sdk` dependency, generates the Swift package, and links it for you (including for iOS/macOS/tvOS tests). Requires **Kotlin 2.4+** and **Xcode 26.2+**; Xcode 27 needs Kotlin 2.4.20+ in your build ([KT-87196](https://youtrack.jetbrains.com/issue/KT-87196)). Note: the [remote / SwiftPM-export](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-export.html) method (packaging your shared module as its own Swift package) needs Kotlin 2.4.20+ ([KT-84420](https://youtrack.jetbrains.com/issue/KT-84420)), is experimental, and hasn't been verified end to end with this SDK; see [documentation/ios-firebase-linking.md](documentation/ios-firebase-linking.md).

To add Firebase products this SDK doesn't use, or to require a newer `firebase-ios-sdk`, declare your own `swiftPMDependencies` in your shared module. The Kotlin Gradle plugin merges them with the inherited ones. The first argument is the package URL, and `from(...)` accepts that version up to the next major:

```kotlin
kotlin {
    swiftPMDependencies {
        swiftPackage(
            url = url("https://github.com/firebase/firebase-ios-sdk.git"),
            version = from("13.1.1"),
            products = listOf(product("FirebaseAppCheck")),
        )
    }
}
```

**CocoaPods, or linking Firebase yourself.** Because each module publishes its `firebase-ios-sdk` dependency, the Kotlin Gradle plugin fails the two integrations in which you added Firebase to Xcode yourself:

- The Kotlin CocoaPods plugin: `syncFramework` fails in `checkSwiftPMDependencies` with "You are using CocoaPods integration with SwiftPM dependencies".
- Direct integration when your Xcode project doesn't include the generated linkage package: the build fails with "SwiftPM linkage package not integrated into Xcode project".

Both errors print the command that switches your Xcode project over (the `integrateEmbedAndSign` and `integrateLinkagePackage` tasks); see Kotlin's [CocoaPods to SwiftPM migration guide](https://kotl.in/cocoapods-to-swiftpm-migration). Then remove the Firebase pods from your Podfile, because linking Firebase through both CocoaPods and SwiftPM duplicates its symbols.

See [documentation/ios-firebase-linking.md](documentation/ios-firebase-linking.md) for how the transitive metadata works and the product → Clang-module mapping.

#### Crashlytics on iOS

The Firebase iOS SDK has no API for recording a Kotlin exception, so on Apple targets `recordException` maps it onto what
the SDK does have, and a few things look different from Android in the Crashlytics console:

- **Issue title and stack trace.** The exception is recorded as a Crashlytics exception model, the way Kotlin/Native
  crash reporters such as CrashKiOS do: its class is the issue name, its message the reason, and its stack frames are the
  code addresses the Kotlin runtime captured. Crashlytics symbolicates those addresses from your Kotlin framework's dSYM,
  so upload it along with your app's, for example with the Crashlytics run script pointed at the framework's dSYM or
  with the `upload-symbols` tool from the SwiftPM checkout of `firebase-ios-sdk`
  (`Crashlytics/upload-symbols -gsp GoogleService-Info.plist -p ios shared.framework.dSYM`). Without the dSYM the frames
  show as addresses. Release builds of Kotlin frameworks keep enough debug information for function names; line numbers
  need a debug build.
- **First frame.** Kotlin/Native captures the stack trace inside the exception's constructor, so the frames through the
  thrown class's own `<init>` are dropped and the first frame is the line that created the exception, which is also the
  frame the console names the issue after once it is symbolicated.
- **Causes.** Each cause follows the main stack after a `Caused by: <cause>` frame, with the frames it shares with the
  stack above it trimmed, as a JVM stack trace prints them. The console shows one stack trace, not a chain of exceptions.
- **Per-event keys.** The iOS SDK attaches per-event keys only to an `NSError`, which records the native stack of the
  call that reported it rather than the Kotlin exception's frames. `recordException(exception, customKeys)` therefore
  writes each key as a `🔑 key = value` log line immediately before recording the exception, so the keys appear in the
  event's Logs tab instead of its Keys tab. Session-level keys set with `setCustomKey` and `setCustomKeys` work as on
  Android.
- **Uncaught exceptions.** This SDK does not install a Kotlin uncaught exception hook. An uncaught Kotlin exception
  terminates the app through the Kotlin runtime, and Crashlytics reports that as a native crash with the runtime's
  termination frames rather than the Kotlin stack trace; a crash reporter such as CrashKiOS fills that gap.

## Kotlin-first design

Unlike the Kotlin Extensions for the Firebase Android SDK this project does not extend a Java based SDK so we get the full power of Kotlin including coroutines and serialization!

<h3><a href="https://kotlinlang.org/docs/tutorials/coroutines/async-programming.html#coroutines">Suspending functions</a></h3>

Asynchronous operations that return a single or no value are represented by suspending functions in the SDK instead of callbacks, listeners or OS specific types such as [Task](https://developer.android.com/reference/com/google/android/play/core/tasks/Task), for example:

```kotlin
suspend fun signInWithCustomToken(token: String): AuthResult
```

It is important to remember that unlike a callback based API, waiting for suspending functions to complete is implicit and so if you don't want to wait for the result you can `launch` a new coroutine:

```kotlin
//TODO don't use GlobalScope
GlobalScope.launch {
  Firebase.auth.signOut()
}
```

<h3><a href="https://kotlinlang.org/docs/reference/coroutines/flow.html">Flows</a></h3>

Asynchronous streams of values are represented by Flows in the SDK instead of repeatedly invoked callbacks or listeners, for example:

```kotlin
val snapshots: Flow<DocumentSnapshot>
```

The flows are cold, which means a new listener is added every time a terminal operator is applied to the resulting flow. A buffer with the [default size](https://kotlin.github.io/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-channel/-b-u-f-f-e-r-e-d.html) is used to buffer values received from the listener, use the [`buffer` operator](https://kotlin.github.io/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/buffer.html) on the flow to specify a user-defined value and to control what happens when data is produced faster than consumed, i.e. to control the back-pressure behavior. Often you are only interested in the latest value received, in this case you can use the [`conflate` operator](https://kotlin.github.io/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/conflate.html) to disable buffering.

The listener is removed once the flow [completes](https://kotlinlang.org/docs/reference/coroutines/flow.html#flow-completion) or is [cancelled](https://kotlinlang.org/docs/reference/coroutines/flow.html#flow-cancellation).

<h3><a href="https://github.com/Kotlin/kotlinx.serialization">Serialization</a></h3>

The official Firebase SDKs use different platform-specific ways to support writing data with and without custom classes in [Cloud Firestore](https://firebase.google.com/docs/firestore/manage-data/add-data#custom_objects), [Realtime Database](https://firebase.google.com/docs/database/android/read-and-write#basic_write) and [Functions](https://firebase.google.com/docs/functions/callable).

The Firebase Kotlin SDK uses Kotlin serialization to read and write custom classes to Firebase. To use Kotlin serialization in your project add the plugin to your gradle file:

```groovy
plugins {
    kotlin("multiplatform") version "1.9.20" // or kotlin("jvm") or any other kotlin plugin
    kotlin("plugin.serialization") version "1.9.20"
}
```

Then mark your custom classes `@Serializable`:

```kotlin
@Serializable
data class City(val name: String)
```

Instances of these classes can now be passed [along with their serializer](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/serializers.md#introduction-to-serializers) to the SDK:

```kotlin
db.collection("cities").document("LA").set(City.serializer(), city) { encodeDefaults = true }
```

The `buildSettings` closure is optional and allows for configuring serialization behaviour. 

Setting the `encodeDefaults` parameter is optional and defaults to `true`, set this to false to omit writing optional properties if they are equal to theirs default values.
Using [@EncodeDefault](https://kotlinlang.org/api/kotlinx.serialization/kotlinx-serialization-core/kotlinx.serialization/-encode-default/) on properties is a recommended way to locally override the behavior set with `encodeDefaults`.

You can also omit the serializer if it can be inferred using `serializer<KType>()`. 
To support [contextual serialization](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/serializers.md#contextual-serialization) or [open polymorphism](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/polymorphism.md#open-polymorphism) the `serializersModule` can be overridden in the `buildSettings` closure:

```kotlin
@Serializable
abstract class AbstractCity {
    abstract val name: String
}

@Serializable
@SerialName("capital")
data class Capital(override val name: String, val isSeatOfGovernment: Boolean) : AbstractCity()

val module = SerializersModule {
    polymorphic(AbstractCity::class, AbstractCity.serializer()) {
        subclass(Capital::class, Capital.serializer())
    }
}

val city = Capital("London", true)
db.collection("cities").document("UK").set(AbstractCity.serializer(), city) { 
    encodeDefaults = true
    serializersModule = module
    
}
val storedCity = db.collection("cities").document("UK").get().data(AbstractCity.serializer()) {
    serializersModule = module
}
```

<h4><a href="https://firebase.google.com/docs/firestore/manage-data/add-data#server_timestamp">Server Timestamp</a></h3>

[Firestore](https://firebase.google.com/docs/reference/kotlin/com/google/firebase/firestore/FieldValue?hl=en#serverTimestamp()) and the [Realtime Database](https://firebase.google.com/docs/reference/android/com/google/firebase/database/ServerValue#TIMESTAMP) provide a sentinel value you can use to set a field in your document to a server timestamp. So you can use these values in custom classes:

In case using the Realtime Database:

```kotlin
@Serializable
data class Post(
    val timestamp: ServerValue = ServerValue.TIMESTAMP,
)
```

In case using Cloud Firestore:

```kotlin
@Serializable
data class Post(
    // `Timestamp.ServerTimestamp` is a `BaseTimestamp`, not a `Timestamp`, so declare the field as
    // `BaseTimestamp` for it to hold either the sentinel or a concrete `Timestamp` read back from
    // the server.
    val timestamp: BaseTimestamp = Timestamp.ServerTimestamp,
    // or
    val alternativeTimestamp: FieldValue = FieldValue.serverTimestamp,
    // or
    @Serializable(with = DoubleAsTimestampSerializer::class)
    val doubleTimestamp: Double = DoubleAsTimestampSerializer.SERVER_TIMESTAMP,
)
```

In addition `firebase-firestore` provides [GeoPoint] and [DocumentReference] classes which allow persisting
geo points and document references in a native way:

```kotlin
@Serializable
data class PointOfInterest(
    val reference: DocumentReference, 
    val location: GeoPoint
)
val document = PointOfInterest(
    reference = Firebase.firestore.collection("foo").document("bar"),
    location = GeoPoint(51.939, 4.506)
)
```

<h4>Polymorphic serialization (sealed classes)</h4>

This sdk will handle polymorphic serialization automatically if you have a sealed class and its children marked as `Serializable`. It will include a `type` property that will be used to discriminate which child class is the serialized.

You can change this `type` property by using the `@FirebaseClassDiscrminator` annotation in the parent sealed class:

```kotlin
@Serializable
@FirebaseClassDiscriminator("class")
sealed class Parent {
    @Serializable
    @SerialName("child")
    data class Child(
        val property: Boolean
    ) : Parent
}
```

In combination with a `SerialName` specified for the child class, you have full control over the serialized data. In this case it will be:

```json
{
  "class": "child",
  "property": true
}
```

<h4>Serialization of Updates</h4>
Firestore contains update methods that allow for multiple fields to be updated at the same time. 
This sdk offers special update methods that allow for applying custom serialization to each individual field though an update builder.
Where an `update` method exists, an `updateFields` method will also be available. In this, each value can have its serializer customized:

```kotlin
documentRef.updateFields {
    // Root level encode settings
    encodeDefaults = false
    serializersModule = module
    
    "field" to "value"
    // Set the value of otherField to "1" using a custom Serializer
    "otherField".to(IntAsStringSerializer(), 1)
    
    // Overwrite build settings. All fields added within this block will have these build settings applied
    withEncodeSettings {
        encodeDefaults = true
        serializersModule = otherModule
        "city" to abstractCity
    }
}
```

Similarly, the `Query` methods `startAt`/`startAfter`/`endAt`/`endBefore` have an alternative method in `startAtFieldValues`/`startAfterFieldValues`/`endAtFieldValues`/`endBeforeFieldValues`

```kotlin
query.orderBy("field", "otherField", "city").startAtFieldValues { // similar syntax for startAfter/endAt/endBefore
    // Root level encode settings
    encodeDefaults = false
    serializersModule = module
    
    add("Value")

    // Starts at "1" for the otherField value
    add(1, IntAsStringSerializer())

    // Overwrite build settings. All field values added within this block will have these build settings applied
    withEncodeSettings {
        encodeDefaults = true
        serializersModule = otherModule
        add(abstractCity)
    }
}
```

<h3><a href="https://kotlinlang.org/docs/reference/functions.html#default-arguments">Default arguments</a></h3>

To reduce boilerplate, default arguments are used in the places where the Firebase Android SDK employs the builder pattern:
```kotlin
UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
        .setDisplayName("Jane Q. User")
        .setPhotoUri(Uri.parse("https://example.com/jane-q-user/profile.jpg"))
        .build()

user.updateProfile(profileUpdates)
        .addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (task.isSuccessful()) {
                    Log.d(TAG, "User profile updated.")
                }
            }
        })

//...becomes...

user.updateProfile(displayName = "Jane Q. User", photoURL = "https://example.com/jane-q-user/profile.jpg")
```

<h3><a href="https://kotlinlang.org/docs/functions.html#infix-notation">Infix notation</a></h3>

To improve readability and reduce boilerplate for functions such as the Cloud Firestore query operators are built with infix notation:

```kotlin
citiesRef.whereEqualTo("state", "CA")
citiesRef.whereArrayContains("regions", "west_coast")
citiesRef.where(Filter.and(
    Filter.equalTo("state", "CA"),
    Filter.or(
        Filter.equalTo("capital", true),
        Filter.greaterThanOrEqualTo("population", 1000000)
    )
))

//...becomes...

citiesRef.where { "state" equalTo "CA" }
citiesRef.where { "regions" contains "west_coast" }
citiesRef.where {
    all(
        "state" equalTo "CA",
        any(
            "capital" equalTo true,
            "population" greaterThanOrEqualTo 1000000
        )
    )
}
```

<h3><a href="https://kotlinlang.org/docs/reference/operator-overloading.html">Operator overloading</a></h3>

In cases where it makes sense, such as Firebase Functions HTTPS Callable, operator overloading is used:

```kotlin
    val addMessage = functions.getHttpsCallable("addMessage")
    //In the official android Firebase SDK this would be addMessage.call(...)
    addMessage(mapOf("text" to text, "push" to true))
```

## Contributing
If you'd like to contribute to this project then you can fork this repository. 
You can build and test the project locally.
1. Open the project in IntelliJ IDEA.
2. Make sure Xcode 26.2+ is installed with the iOS/tvOS platforms (CI uses 26.4.1, the newest Xcode Kotlin 2.4 is tested with; the Apple targets use Kotlin's Swift Package Manager integration, which requires Kotlin 2.4+; no CocoaPods installation is needed).
3. Install the GitLive plugin into IntelliJ
4. After a gradle sync then run `publishToMavenLocal`

### Testing
To run the tests you can use the following gradle tasks:

`./gradlew connectedAndroidTest` (an emulator needs to be running)

`./gradlew iosSimulatorArm64Test` (On Apple Chip) `./gradlew iosX64Test` (On Intel Chip)

`./gradlew jsNodeTest`

`./gradlew jvmTest`

For some tests you need to have the firebase emulator suite running. After installing them you can run the following command inside the `test` directory:

`firebase emulators:start`

The Firestore emulator is configured in the Enterprise edition, which the pipeline tests need; that takes firebase-tools 15.14 or newer.

### Documentation
For every publicly available class or function there needs to be documentation written in the [KDoc syntax](https://kotlinlang.org/docs/kotlin-doc.html).
We publish a new version of the documentation after every release and can be found [here](https://gitliveapp.github.io/firebase-kotlin-sdk/)

### Validation
To ensure changes to the public API are well documented, this library validates its binary API. If you make changes to the API, make sure to run

`./gradlew apiDump`

### Code style
This library uses the [Intellij Kotlin code style](https://www.jetbrains.com/help/idea/code-style-kotlin.html). Run the linter to make sure you follow these styles.

`./gradlew formatKotlin` to format to the proper style
`./gradlew lintKotlin` to validate the correct style is used

### Compatibility with the official [Firebase Android SDK](https://github.com/firebase/firebase-android-sdk)

When this project began, the official Firebase Android SDK was a pure java library and the separate Kotlin extensions (KTX) module consisted of only a few extensions providing some syntactic sugar, for example `Firebase.firestore` instead of `Firebase.getInstance(),` which we naturally copied for the Firebase Kotlin SDK.

But with the majority of the Android SDK being designed for Java, the Kotlin SDK was primarily guided by our [Kotlin-first design](https://github.com/GitLiveApp/firebase-kotlin-sdk/?tab=readme-ov-file#kotlin-first-design) principles.

More recently, with the official SDK for Android providing better support for Kotlin and the inclusion of the new Kotlin-friendly features direct in the main modules, the API differences between the official SDK and this project are likely to start to blur. Therefore, in particular for developers porting android code to multiplatform, one of our goals going forward will be API compatibility with the Android SDK where possible.

For contributors this means following these points when adding new code to the public API of this project:
- **Match the [Android SDKs API](https://firebase.google.com/docs/reference/kotlin/packages).** When adding new API coverage use the Android SDK as the guide on what the public API should be in regard to naming, parameters etc. The goal here is *source compatibility*: the `com.google.firebase` layer (see [Using the Firebase Android SDK API from common code](#using-the-firebase-android-sdk-api-from-common-code)) takes the exact Android shape so code consuming the Android SDK compiles *as is*, and the `dev.gitlive` layer keeps the same names with Kotlin-first shapes. Run `./gradlew :<module>:androidSourceCompatDump` to see which Android SDK members a module still lacks.
- **Follow our [Kotlin-first design](https://github.com/GitLiveApp/firebase-kotlin-sdk/?tab=readme-ov-file#kotlin-first-design) principles when needed.** If the API you are adding coverage for is new, and it's Kotlin-first in the Android SDK, then you can simply just match the Android SDKs API as described in the first point, but if it's an older Java-first API then ideally we would include an identical API for API compatibility *plus* a Kotlin-first overload. A good example for this is where the Builder pattern is employed in the Android SDK, here we can follow [this Kotlin-first design principle](https://github.com/GitLiveApp/firebase-kotlin-sdk/?tab=readme-ov-file#default-arguments) and provide both methods, one taking the options created with the builder and an overload with default arguments to avoid the builder boilerplate for developers not porting an existing android code base.

And finally, please remember that this is an open source project, all the project maintainers are **volunteers**, they are **not paid to maintain** this project, and they have **their own jobs**, so please be **patient** when waiting for a response to your issue or PR. Any form of abuse or harassment will not be tolerated and will result in being reported to GitHub.
