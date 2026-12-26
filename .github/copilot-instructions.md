# GitHub Copilot Instructions — firebase-kotlin-sdk

## Project Overview

This is a **Kotlin-first, multiplatform SDK for Firebase**. It wraps the official Firebase platform SDKs (Android, iOS, JS, JVM) behind a unified Kotlin common API, enabling Firebase to be used directly from shared Kotlin Multiplatform (KMP) source sets targeting **Android**, **iOS**, **Desktop (JVM)**, and **Web (JS and Wasm)**.

All modules are published under the `dev.gitlive` group ID (e.g. `dev.gitlive:firebase-firestore`).

---

## Architecture

### Module Structure

Each Firebase product is a separate Gradle module (e.g. `firebase-auth`, `firebase-firestore`, `firebase-database`). Inside each module the source is split by KMP targets:

```
src/
  commonMain/   ← shared public API (Kotlin)
  androidMain/  ← wraps Firebase Android SDK (and is also used as the physical dir for `jvmMain` in some modules, e.g. firebase-firestore)
  appleMain/    ← shared Apple targets (iOS/tvOS/macOS) wrapping Firebase iOS SDK via Kotlin/Native
  jsMain/       ← wraps Firebase JS SDK
  wasmJsMain/   ← wraps Firebase JS SDK for the wasmJs target (hand-mirrored from jsMain, see CLAUDE.md)
  jvmMain/      ← JVM desktop/server target (may map to src/androidMain/kotlin in some modules)
  nonJsMain/    ← android + jvm + apple (the SDKs that exchange Kotlin collections), only in modules using utils.applyFirebaseHierarchy()
  nonJvmMain/   ← js + wasmJs + apple, only in modules using utils.applyFirebaseHierarchy()
  commonTest/   ← shared tests
  androidTest/
  appleTest/
  jsTest/
  wasmJsTest/
  jvmTest/
```

The `commonMain` source set defines the **public API**. Platform-specific source sets contain the `actual` implementations that delegate to the respective native SDK.

### Shared modules

- `firebase-app` — `FirebaseApp` and `Firebase` object
- `firebase-common` — shared types, serialization helpers, `FirebaseEncoder`/`FirebaseDecoder`
- `firebase-common-internal` — internal utilities not part of the public API

---

## Kotlin-First Design Principles

These principles **must** be followed in all new and modified code.

### 1. Suspend functions instead of callbacks or Tasks

Async operations that return a single value use `suspend fun`. Never use callbacks, `Task`, `Promise`, or listener patterns in the `dev.gitlive.firebase` API in `commonMain` (the `com.google.firebase` source-compatibility layer described under "API Compatibility Goal" is the exception: it mirrors the Android SDK's `Task` and listeners exactly).

```kotlin
// ✅ Correct
suspend fun signInWithEmailAndPassword(email: String, password: String): AuthResult

// ❌ Wrong
fun signInWithEmailAndPassword(email: String, password: String, callback: (AuthResult) -> Unit)
```

### 2. `Flow` instead of listeners

Streams of values use `kotlinx.coroutines.flow.Flow`. The flow should be cold — a new listener is registered on collection and removed on cancellation/completion.

```kotlin
// ✅ Correct
val snapshots: Flow<DocumentSnapshot>

// ❌ Wrong
fun addSnapshotListener(listener: (DocumentSnapshot) -> Unit): ListenerRegistration
```

### 3. Default arguments instead of the Builder pattern

Prefer Kotlin default arguments over builder classes. When the upstream Android SDK uses a Builder, provide a Kotlin-idiomatic overload with default arguments **in addition to** accepting the built object (for API compatibility).

```kotlin
// ✅ Correct
suspend fun updateProfile(displayName: String? = null, photoURL: String? = null)

// ❌ Avoid as the sole API
suspend fun updateProfile(request: UserProfileChangeRequest)
```

### 4. Infix notation for query operators

Firestore and Database query operators use infix functions inside a `where { }` builder lambda.

```kotlin
citiesRef.where { "state" equalTo "CA" }
citiesRef.where { "regions" contains "west_coast" }
citiesRef.where {
    all(
        "state" equalTo "CA",
        any("capital" equalTo true, "population" greaterThanOrEqualTo 1_000_000)
    )
}
```

### 5. Operator overloading where natural

Use operator overloading where semantics are obvious (e.g. callable HTTP Functions via `invoke`).

---

## Serialization

The SDK uses **`kotlinx.serialization`** throughout. Never use platform-specific serialization mechanisms in `commonMain`.

- Custom classes passed to/from Firebase must be annotated with `@Serializable`.
- Always accept an explicit `SerializationStrategy`/`DeserializationStrategy` parameter alongside a reified/inferred overload.
- `encodeDefaults` defaults to `true`; allow it to be overridden via a `buildSettings` lambda.
- Support `serializersModule` for contextual and polymorphic serialization.
- Use `@FirebaseClassDiscriminator` (defined in `firebase-common`) on sealed classes to control the type discriminator field name.
- Special sentinel values (`ServerValue.TIMESTAMP`, `Timestamp.ServerTimestamp`, `FieldValue.serverTimestamp`) must remain serializable.
- For Firestore update operations, provide an `updateFields` builder that allows per-field serializer overrides.

---

## API Compatibility Goal

The SDK has two public API layers per module:

1. **`com.google.firebase.*` (source-compatibility layer)** — `expect` declarations in `commonMain` that mirror the
   [Firebase Android SDK API](https://firebase.google.com/docs/reference/kotlin/packages) exactly: same package, class, member and
   parameter names *and shapes*, including `com.google.android.gms.tasks.Task` return types and listener interfaces. Code written
   against the Android SDK must compile unchanged (no import changes) on every platform. On Apple the `actual`s wrap the iOS SDK,
   on JS and wasmJs the modular JS SDK (hand-mirrored in `jsMain` and `wasmJsMain`, see "Mirrored source sets" in CLAUDE.md), and
   the non-JVM platforms (Apple, JS, wasmJs) share a Kotlin `Task` implementation (`firebase-app/src/nonJvmMain`). On
   Android/JVM the `actual`s are **header stubs**: signature-identical declarations that are compiled against, verified against
   the real classes and then removed from the output (`utils.stripHeaderStubs`), so the real Firebase Android SDK binds at runtime.
   A declaration that is identical on every platform (the `Task` listener interfaces, `FidListener`) is plain common code
   rather than expect/actual: it is compiled, verified and stripped on Android/JVM like a stub and is real code elsewhere.
   Consequences: an expect may only declare members the real class has with the same JVM signature, enum constants keep the
   SDK's order, and this module's own code must not call a stub's companion members (they compile to `Companion` calls): use
   the SDK's Kotlin extensions (`Firebase.app`, `Firebase.installations`, whose stubs are named into the SDK's own facade
   class, e.g. `FirebaseKt`) or a package-private Java helper (`firebase-app/src/androidMain/java`). A platform type in an SDK
   signature gets a **stand-in class** in firebase-app's `commonMain` under the type's own package, a header stub on Android/JVM
   like the rest (verified against `android.jar`, firebase-java-sdk or the running JDK), in one of two shapes:
   - **Usable**, when an app's code only carries the value to the SDK: `android.content.Context` is a constructible placeholder
     (platform code without a context passes `Context()`), `java.net.URL` and `android.net.Uri` hold the string they are
     created from. The SDK members keep their exact signatures and are callable from common code (`FirebaseApp.initializeApp(Context)`,
     `getHttpsCallableFromUrl(URL)`, `putFile(Uri)`), and Android code creating these inline compiles unchanged.
   - **Error-deprecated and memberless**, when the type is used for its own API or has no meaning on a platform: `java.util.Date`,
     `java.time.Instant`, `java.util.concurrent.TimeUnit`, `java.io.File`, `java.io.InputStream`, `java.nio.ByteBuffer`. The SDK
     members taking them (`Timestamp(Date)`, `toDate()`, `setTimeout(Long, TimeUnit)`, `getFile(File)`, `getDate(String)`, `loadBundle(InputStream)`, `putStream(InputStream)`, `loadBundle(ByteBuffer)`) keep their exact signatures but are `@Deprecated(level = ERROR)`
     too, with a message naming the multiplatform counterpart (messages live in
     `firebase-app/src/commonMain/kotlin/dev/gitlive/firebase/AndroidOnlyApi.kt`): common code using them fails to compile with
     that message, Android code still binds to the real member, and the verifier skips both the class and the members since
     they cannot be called. The counterparts are shipped top-level functions with the Kotlin type (`Timestamp(kotlin.time.Instant)`,
     `Timestamp.toKotlinInstant` in `TimestampInstant.kt`, `setTimeout(Duration)`, and for the JDK streams the kotlinx-io forms
     `FirebaseFirestore.loadBundle(RawSource)` in `Bundles.kt` and `StorageReference.putStream(RawSource)` and `getFile(kotlinx.io.files.Path)` in `StorageSources.kt`, whose
     Android/JVM actuals hand the SDK `source.asInputStream()` while the other platforms stream through kotlinx-io's `asNSInputStream()`
     or a `ReadableStream`, or read the source to its end where the SDK uploads whole buffers; `kotlin.time.ExperimentalTime` is opted in at
     the build level). Such counterparts and their platform actuals are shipped through `keepClasses`.
   A module facade that must reach an SDK member taking an error-deprecated stand-in (the `Duration` timeout forms calling
   `setTimeout(Long, TimeUnit)`) does so through a package-private Java helper of its own (`FunctionsJvmApi.java`), which
   compiles after the stubs are stripped. Members the Android SDK has but `firebase-java-sdk` lacks or keeps non-public are
   listed in `jvmMissingMembers` and verified against Android only.
   - An Android API that cannot be mapped onto a platform and has no replacement to point at is **omitted** on purpose so
     callers get a compile error and adapt.
   - An API that maps onto Android, JVM and Apple but not JS/wasmJs is still declared in common; its JS and wasmJs actuals do nothing (or fail where they must return a value) and carry `@dev.gitlive.firebase.UnsupportedOnJs`, an opt-in marker that warns at call sites compiled for JS only.
   - Coverage is measured, not assumed: `./gradlew :<module>:androidSourceCompatDump` compares `api/android/<module>.api` with the
     vendored Android SDK `api/android-sdk/*.api.txt` and writes `api/android-sdk-compat.txt` (committed, checked by `check`); its
     percentage is the module's README badge. Parameter types must match the Android SDK's exactly (the stand-ins make that
     possible); only a different return type, a public field provided as a Kotlin property or an error deprecation is
     reported as `MAP`, and a member deprecated with an error on our side counts as provided with its message shown. `api/android-sdk/exclusions.txt` lists members deliberately not mirrored: they count as
     unavailable unless the comment says `@hide` (hidden in the Android SDK) or `@platform` (the signature involves an
     Android/JVM-only type with no replacement, such as `Parcel`), which drops them from the count; a single overload
     is selected with `Class#member(Type, Type)`.
2. **`dev.gitlive.firebase.*` (Kotlin-first layer)** — the existing API, implemented in `commonMain` *on top of* the
   `com.google.firebase` layer (suspend functions instead of `Task`, `Flow` instead of listeners, default arguments instead of
   builders). New modules are migrated to this structure one at a time; `firebase-app`, `firebase-installations`, `firebase-crashlytics`, `firebase-config`, `firebase-functions`, `firebase-perf`, `firebase-messaging`, `firebase-storage`, `firebase-database`, `firebase-firestore` and `firebase-dataconnect` are the reference.
   `firebase-analytics` shows a closed-source Android module (its `api/android-sdk/*.api.txt` is generated from the published
   classes by `generateAndroidSdkApi*`), an `expect` class whose platform actuals share an internal `NativeAnalytics` expect
   (so the JS and wasmJs actuals can carry `@UnsupportedOnJs` on the session members the JS SDK lacks) and a header stub for a platform class (`android.os.Bundle`),
   verified against `android.jar` on Android and firebase-java-sdk on the JVM.
   `firebase-auth` shows a closed-source Android module (its `api/android-sdk/*.api.txt` is generated from the published classes by
   `generateAndroidSdkApi*`) and a JVM SDK without the Kotlin facade (`jvmKeepClasses` in `stripHeaderStubs` ships this module's `AuthKt`).
   `firebase-database` shows custom-class mapping through `com.google.firebase.serialization.FirebaseFormat` (in firebase-app) as
   the single mapper on every platform, Android included: the shipped `setData`/`updateData` extensions call the SDK members
   with the data mapped by the format (`convertToPlainValue` on Android and the JVM, where the member would map by reflection;
   the other actuals map every value they write through the format themselves) and the reified `getValue<T>()`/`values<T>()`
   read through `format.decodeFromPlainValue`, so a `@Serializable` class maps the same everywhere. They live in
   `com.google.firebase.serialization` (`DatabaseMapping.kt`, shipped through `keepPackageDirs`): the reads keep the SDK's names,
   and in the SDK's own package a call would resolve to the SDK's `DatabaseKt` facade on Android and the JVM (this module's is a
   stripped stub), whose inline bodies map by reflection. The SDK's reflective members are deprecated with an error towards them
   on the common declarations and every actual (`setValue(Any?)`, `updateChildren(Map)`, `MutableData.value`'s setter, the
   facade's `getValue<T>()` and `values<T>()`; the `Class`/`GenericTypeIndicator` reads only exist in the Android stubs), with the
   messages in `dev.gitlive.firebase.database.AndroidOnlyApi.kt`; a deprecation only on an Android stub never reaches app code,
   which compiles against the SDK's own classes once the stubs are stripped. The report counts them as `MAP`; the format
   (`FormatKt`) is listed in `keepClasses`, and the wrapper's already-encoded writes call the deprecated members under
   `@Suppress("DEPRECATION_ERROR")`. The format reads kotlinx.serialization's `@SerialName` and
   `@Transient` and its own `@SerialInfo` annotations in `com.google.firebase.serialization` (firebase-app); the SDK's
   `@PropertyName`, `@Exclude`, `@IgnoreExtraProperties` and `@ThrowOnExtraProperties` are header stubs deprecated towards
   them, as kotlinx.serialization cannot record the SDK's annotation classes, which app code compiles against on Android.
   `firebase-firestore` shows custom-class mapping through `com.google.firebase.serialization.FirebaseFormat` (in firebase-app) as
   the single mapper on every platform, Android included: the shipped `setData`/`updateData`/`addData` extensions call the
   SDK members with the data mapped by the format (the reified `setData`/`addData` with its static type, so generic classes map;
   on Android and the JVM the member receives the mapped data itself, where it would map by reflection, and the other actuals,
   which map every value they write through the format, receive it as a `PlainValue` the format passes through) and the reified `toObject`,
   `toObjects`, `getField` and `dataObjects` read through `format.decodeFromPlainValue`, with the module's `FirestoreBindings` (the value types passed
   through, `@DocumentId` and `@ServerTimestamp` support, and `toSdkValue`/`fromSdkValue` converting the layer's `Timestamp`,
   `GeoPoint`, `Blob`, `VectorValue`, `DocumentReference`, `FieldValue` and `FieldPath` to the platform SDK's own classes; the identity on Android
   and the JVM). They live in `com.google.firebase.serialization` (`FirestoreMapping.kt`, shipped through `keepPackageDirs`): the
   reads keep the SDK's names, and in the SDK's own package a call would resolve to the SDK's `FirestoreKt` facade on Android and
   the JVM (this module's is a stripped stub), whose inline bodies map by reflection. The SDK's reflective members are deprecated
   with an error towards them on the common declarations and every actual (`set(Any)`, `update(Map)`, `add(Any)`, the facade's
   reified reads; the `Class`-taking reads only exist in the Android stubs), with the messages in
   `dev.gitlive.firebase.firestore.AndroidOnlyApi.kt`; a deprecation only on an Android stub never reaches app code, which
   compiles against the SDK's own classes once the stubs are stripped. The report counts them as `MAP`; the format and its
   bindings (`FormatKt`, `FirestoreBindings`) are listed in `keepClasses`, and the wrapper's already-encoded writes call the
   deprecated members under `@Suppress("DEPRECATION_ERROR")`. The format reads kotlinx.serialization's `@SerialName` and
   `@Transient` and its own `@SerialInfo` annotations in `com.google.firebase.serialization` (firebase-app); the SDK's
   `@PropertyName`, `@Exclude`, `@DocumentId`, `@ServerTimestamp`, `@IgnoreExtraProperties` and `@ThrowOnExtraProperties` are
   header stubs deprecated towards them, as kotlinx.serialization cannot record the SDK's annotation classes, which app code
   compiles against on Android. On wasmJs the `dev.gitlive` wrapper's special-value serializers convert the JS SDK's classes
   themselves (`toCompatSpecialValue`), as a Kotlin value cannot be stored in the JS tree the decoders read.
   `firebase-dataconnect` shows a module whose Android SDK API is already coroutine- and kotlinx-serialization-based, so it is
   used as is from common code with almost no `dev.gitlive` layer: the `com.google.firebase.dataconnect` interfaces, value
   types and serializers are plain common code (verified against the Android SDK and stripped on Android), and `nonAndroidMain`
   implements them over an `expect class NativeDataConnect` that exchanges JSON with the platform SDK: the JS SDK's
   `firebase/data-connect` on JS, and on Apple the Swift-only iOS SDK through the Objective-C wrapper Swift package in
   `firebase-dataconnect/apple` (imported with `localSwiftPackage`). There is no JVM target (the Java SDK has no Data
   Connect). Its `test/dataconnect` project runs in the Data Connect emulator.

The `com.google.firebase` layer is the primary API. The `dev.gitlive` entry points (`Firebase.firestore`, `Firebase.app`,
`Firebase.initialize`, ...), the wrapper classes that only delegate to a `com.google.firebase` counterpart, and the Firestore and
Realtime Database wrapper classes that read and write data through the older `dev.gitlive` serializer are deprecated (warning)
with a `ReplaceWith` naming the counterpart where one exists, spelling the `com.google.firebase.Firebase` object fully
qualified (both layers have a `Firebase` object), and are removed in 4.0. Files that implement or exercise them carry
`@file:Suppress("DEPRECATION")`. Members reached through a wrapper instance are not deprecated individually. An Android SDK
member that behaves differently on another platform is deprecated in common code with a multiplatform replacement
(`FirebaseApp.delete()` → `deleteApp()`). Multiplatform additions to the `com.google.firebase` layer that the Android SDK lacks
(`deleteApp()`, `FirebaseOptions(...)`) live in files that are shipped on Android and the JVM (`keepClasses`).

When adding to the `dev.gitlive` layer, keep matching class, function and parameter names from the Android SDK; the
`com.google.firebase` layer takes the exact Android shape, the `dev.gitlive` layer the Kotlin-idiomatic one.

---

## Accessing the Underlying Platform SDK

Each wrapper class exposes the underlying native SDK object via extension properties:

- `.android` — Firebase Android SDK object (also used for JVM via `firebase-java-sdk`)
- `.ios` — Firebase iOS SDK object (Kotlin/Native)
- `.js` — Firebase JS SDK object

These are only accessible from the respective platform source sets. Do **not** use them in `commonMain`.
Migrated modules additionally expose `.compat`, the `com.google.firebase` object a `dev.gitlive` wrapper is built on, from `commonMain`.

---

## Platform-Specific Notes

### Android
- Some modules (e.g. `firebase-config`) require **Core library desugaring** for `minSdk < 26`.
- Access the underlying Android object via the `.android` extension property in `androidMain`.

### iOS
- The Firebase iOS SDK is **not** bundled into the published klibs. Each module publishes its `firebase-ios-sdk` SwiftPM dependency as Maven metadata, so a consuming KMP app inherits it transitively and does not re-declare it. Because of that metadata, the Kotlin Gradle plugin fails consumers that use the Kotlin CocoaPods plugin, or direct integration without the generated linkage package in their Xcode project; they have to migrate to SwiftPM integration (see `documentation/ios-firebase-linking.md`).
- The Apple targets consume Firebase via the `swiftPMDependencies` block in each module's `build.gradle.kts` (Kotlin 2.4+); this also links Firebase for iOS/macOS/tvOS tests.

### JVM / Desktop
- Uses [`firebase-java-sdk`](https://github.com/GitLiveApp/firebase-java-sdk), which mirrors the Android SDK API.
- Requires additional initialization compared to mobile targets (see `firebase-java-sdk` docs).
- Accessed via the `.android` extension property (same as Android).

---

## Documentation

- Every **public** class, function, and property must have **KDoc**.
- Use [`@param`](https://kotlinlang.org/docs/kotlin-doc.html#param-name), [`@return`](https://kotlinlang.org/docs/kotlin-doc.html#return), and [`@throws`](https://kotlinlang.org/docs/kotlin-doc.html#throws-exception) tags where applicable.
- Published docs live at [gitliveapp.github.io/firebase-kotlin-sdk](https://gitliveapp.github.io/firebase-kotlin-sdk/).

---

## Code Style

- Follow the **IntelliJ Kotlin code style**.
- Run `./gradlew formatKotlin` to auto-format before committing.
- Run `./gradlew lintKotlin` to validate style.
- No `GlobalScope` usage (except in comments/examples showing what *not* to do).

---

## Binary API Validation

This library tracks its public binary API. After any public API change:

```bash
./gradlew apiDump
```

Commit the updated `.api` files alongside your code changes.

---

## Testing

Tests live in `commonTest` (shared) and platform-specific test source sets. A Firebase emulator must be running for integration tests:

```bash
# Inside the /test directory
firebase emulators:start
```

The Firestore emulator runs in the Enterprise edition (`test/firebase.json`), which the pipeline tests need; use firebase-tools 15.14 or a later 15.x (firebase-tools 16 requires Java 25, and CI runs Java 21).

Run tests per platform:

```bash
./gradlew connectedAndroidTest        # requires running emulator
./gradlew iosSimulatorArm64Test       # Apple Silicon
./gradlew iosX64Test                  # Intel Mac
./gradlew jsNodeTest
./gradlew jvmTest
```

---

## What Copilot Should Avoid

- Do **not** generate Java-style callback APIs in `commonMain`.
- Do **not** use `runBlocking` in production SDK code.
- Do **not** add platform-specific imports to `commonMain` source files.
- Do **not** use `GlobalScope` — callers manage coroutine scope.
- Do **not** skip KDoc on public API members.
- Do **not** use `lateinit var` for public API properties; prefer `val` or nullable types with proper initialization.
- Do **not** hardcode serializers when a reified/inferred overload is possible.
