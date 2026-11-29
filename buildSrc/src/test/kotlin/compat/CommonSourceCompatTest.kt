package compat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommonSourceCompatTest {

    private val dump = """
        // Klib ABI Dump
        // Targets: [iosArm64, js, wasmJs]
        // Rendering settings:
        // - Signature version: 2
        // - Show manifest properties: true
        // - Show declarations: true

        // Library unique name: <dev.gitlive:firebase-auth>
        abstract fun interface <#A: kotlin/Any?> com.google.android.gms.tasks/OnSuccessListener { // com.google.android.gms.tasks/OnSuccessListener|null[0]
            abstract fun onSuccess(#A): kotlin/Unit // com.google.android.gms.tasks/OnSuccessListener.onSuccess|onSuccess(1:0){}[0]
        }
        final class com.google.firebase.auth/ActionCodeSettings { // com.google.firebase.auth/ActionCodeSettings|null[0]
            final val iosBundle // com.google.firebase.auth/ActionCodeSettings.iosBundle|{}iosBundle[0]
                final fun <get-iosBundle>(): kotlin/String? // com.google.firebase.auth/ActionCodeSettings.iosBundle.<get-iosBundle>|<get-iosBundle>(){}[0]
            final val isActive // com.google.firebase.auth/ActionCodeSettings.isActive|{}isActive[0]
                final fun <get-isActive>(): kotlin/Boolean // com.google.firebase.auth/ActionCodeSettings.isActive.<get-isActive>|<get-isActive>(){}[0]
            final var url // com.google.firebase.auth/ActionCodeSettings.url|{}url[0]
                final fun <get-url>(): kotlin/String // com.google.firebase.auth/ActionCodeSettings.url.<get-url>|<get-url>(){}[0]
                final fun <set-url>(kotlin/String) // com.google.firebase.auth/ActionCodeSettings.url.<set-url>|<set-url>(kotlin.String){}[0]
            final class Builder { // com.google.firebase.auth/ActionCodeSettings.Builder|null[0]
                constructor <init>() // com.google.firebase.auth/ActionCodeSettings.Builder.<init>|<init>(){}[0]
                final fun build(): com.google.firebase.auth/ActionCodeSettings // com.google.firebase.auth/ActionCodeSettings.Builder.build|build(){}[0]
                final fun setAndroidPackageName(kotlin/String, kotlin/Boolean, kotlin/String?): com.google.firebase.auth/ActionCodeSettings.Builder // com.google.firebase.auth/ActionCodeSettings.Builder.setAndroidPackageName|setAndroidPackageName(kotlin.String;kotlin.Boolean;kotlin.String?){}[0]
            }
            final object Companion { // com.google.firebase.auth/ActionCodeSettings.Companion|null[0]
                final fun newBuilder(): com.google.firebase.auth/ActionCodeSettings.Builder // com.google.firebase.auth/ActionCodeSettings.Companion.newBuilder|newBuilder(){}[0]
            }
        }
        final enum class com.google.firebase.auth/Operation : kotlin/Enum<com.google.firebase.auth/Operation> { // com.google.firebase.auth/Operation|null[0]
            enum entry VERIFY_EMAIL // com.google.firebase.auth/Operation.VERIFY_EMAIL|null[0]
        }
        final class com.google.firebase.auth/SignInTask : com.google.android.gms.tasks/Task<com.google.firebase.auth/AuthResult> { // com.google.firebase.auth/SignInTask|null[0]
            constructor <init>() // com.google.firebase.auth/SignInTask.<init>|<init>(){}[0]
        }
        final typealias com.google.firebase.auth/AuthCredential = com.google.firebase.auth.internal/Credential // com.google.firebase.auth/AuthCredential|null[0]
        final fun (com.google.firebase/Firebase).com.google.firebase.auth/auth(com.google.firebase/FirebaseApp): com.google.firebase.auth/FirebaseAuth // com.google.firebase.auth/auth|auth@com.google.firebase.Firebase(com.google.firebase.FirebaseApp){}[0]
        final val com.google.firebase.auth/auth // com.google.firebase.auth/auth|@com.google.firebase.Firebase{}auth[0]
            final fun (com.google.firebase/Firebase).<get-auth>(): com.google.firebase.auth/FirebaseAuth // com.google.firebase.auth/auth.<get-auth>|<get-auth>@com.google.firebase.Firebase(){}[0]
        // Targets: [js]
        abstract interface dev.gitlive.firebase.auth.externals/Auth { // dev.gitlive.firebase.auth.externals/Auth|null[0]
            abstract val currentUser // dev.gitlive.firebase.auth.externals/Auth.currentUser|{}currentUser[0]
                abstract fun <get-currentUser>(): kotlin/Any? // dev.gitlive.firebase.auth.externals/Auth.currentUser.<get-currentUser>|<get-currentUser>(){}[0]
        }
        // Targets: [js]
        final val com.google.firebase.auth/jsOnly // com.google.firebase.auth/jsOnly|{}jsOnly[0]
            final fun <get-jsOnly>(): kotlin/String // com.google.firebase.auth/jsOnly.<get-jsOnly>|<get-jsOnly>(){}[0]
        final fun com.google.firebase.auth/afterRestricted(): kotlin/Unit // com.google.firebase.auth/afterRestricted|afterRestricted(){}[0]
        abstract interface <#A: kotlin/Any?> com.google.firebase.dataconnect/QueryRef { // com.google.firebase.dataconnect/QueryRef|null[0]
            abstract suspend fun execute(): #A // com.google.firebase.dataconnect/QueryRef.execute|execute(){}[0]
            abstract suspend fun execute(com.google.firebase.dataconnect/QueryRef.FetchPolicy): #A // com.google.firebase.dataconnect/QueryRef.execute|execute(com.google.firebase.dataconnect.QueryRef.FetchPolicy){}[0]
        }
        final fun (com.google.firebase.dataconnect/AnyValue.Companion).com.google.firebase.dataconnect/fromAny(kotlin/Any): com.google.firebase.dataconnect/AnyValue // com.google.firebase.dataconnect/fromAny|fromAny@com.google.firebase.dataconnect.AnyValue.Companion(kotlin.Any){}[0]
        final fun (com.google.firebase.dataconnect/AnyValue.Companion).com.google.firebase.dataconnect/fromAny(kotlin/Any?): com.google.firebase.dataconnect/AnyValue? // com.google.firebase.dataconnect/fromAny|fromAny@com.google.firebase.dataconnect.AnyValue.Companion(kotlin.Any?){}[0]
    """.trimIndent()

    private val api = KlibApiParser.parse(dump)

    @Test
    fun `parses the header targets, classes, members, companions, enum entries and top-level declarations`() {
        assertEquals(listOf("iosArm64", "js", "wasmJs"), api.targets)
        val settings = api.membersOf("com.google.firebase.auth/ActionCodeSettings")!!
        assertTrue("iosBundle" in settings && "getIosBundle" in settings)
        assertTrue("isActive" in settings)
        assertTrue("url" in settings && "getUrl" in settings && "setUrl" in settings)
        assertTrue("newBuilder/0" in settings, "companion members are reached through the outer class")
        val builder = api.membersOf("com.google.firebase.auth/ActionCodeSettings.Builder")!!
        assertTrue("<init>/0" in builder && "build/0" in builder && "setAndroidPackageName/3" in builder)
        assertTrue("VERIFY_EMAIL" in api.membersOf("com.google.firebase.auth/Operation")!!)
        assertTrue(api.isTypealias("com.google.firebase.auth/AuthCredential"))
        val topLevel = api.membersOf("com.google.firebase.auth/*")!!
        assertTrue("auth/1" in topLevel && "auth" in topLevel && "getAuth" in topLevel)
        assertTrue("afterRestricted/0" in topLevel, "parsing resumes after a target-restricted declaration")
        assertTrue(api.extends("com.google.firebase.auth/SignInTask", "com.google.android.gms.tasks/Task"))
        assertEquals(2, api.overloads("com.google.firebase.dataconnect/*", "fromAny/1"), "the two fromAny overloads a @JvmName tells apart on the JVM")
        assertEquals(1, api.overloads("com.google.firebase.auth/*", "auth/1"))
    }

    @Test
    fun `leaves out declarations restricted to some targets`() {
        assertEquals(null, api.membersOf("dev.gitlive.firebase.auth.externals/Auth"))
        assertFalse("jsOnly" in api.membersOf("com.google.firebase.auth/*")!!)
    }

    private val report = """
        # Android SDK source compatibility of firebase-auth
        # Android SDK api.txt ref: main
        # 100% of 13 public members available (13 identical, 0 mapped, 0 missing, 0 omitted)
        #
        com.google.firebase.auth.ActionCodeSettings
          OK    String getIOSBundle()
          OK    void setIOSBundle(String)
          OK    boolean isActive()
          OK    String getUrl()
          OK    void setUrl(String)
          OK    static ActionCodeSettings.Builder newBuilder()
          OK    String getMissing()
          HIDE  String hidden()
          MISS  String missing()
          PLAT  Task<Void> platformOnly(Executor)  [deprecated: Android only]
          PLAT  Task<Void> platformOnlyDeclared(Executor)
        com.google.firebase.auth.ActionCodeSettings.Builder
          OK    ActionCodeSettings.Builder()
          OK    ActionCodeSettings build()
          OK    ActionCodeSettings.Builder setAndroidPackageName(String, boolean, String)  [inherited]
          OK    ActionCodeSettings.Builder setAndroidPackageName(String)
        com.google.firebase.auth.Operation
          OK    static final Operation VERIFY_EMAIL
        com.google.firebase.auth.SignInTask
          OK    SignInTask()
          OK    boolean isComplete()
          OK    AuthResult getResult()
        com.google.firebase.auth.AuthCredential
          OK    String getProvider()
        com.google.firebase.auth.AuthKt
          OK    static FirebaseAuth getAuth(Firebase)
          OK    static FirebaseAuth auth(Firebase, FirebaseApp)
          OK    static String getJsOnly(Firebase)
        com.google.firebase.auth.Gone
          OK    Gone()
        com.google.firebase.dataconnect.QueryRef
          OK    suspend Object execute(Continuation)
          OK    suspend Object execute(FetchPolicy, Continuation)
          OK    Object executeBlocking(Continuation)
        com.google.firebase.dataconnect.AnyValueKt
          OK    static AnyValue fromAny(Companion, Object)
          OK    static AnyValue fromNullableAny(Companion, Object)
          OK    static AnyValue fromString(Companion, String)
    """.trimIndent()

    @Test
    fun `reports available or deprecated members the klib dump does not have`() {
        val missing = CommonSourceCompat.check(report, api).map { it.toString() }
        assertEquals(
            listOf(
                "OK  com.google.firebase.auth.ActionCodeSettings :: void setIOSBundle(String)",
                "OK  com.google.firebase.auth.ActionCodeSettings :: String getMissing()",
                "PLAT  com.google.firebase.auth.ActionCodeSettings :: Task<Void> platformOnly(Executor)",
                "OK  com.google.firebase.auth.ActionCodeSettings.Builder :: ActionCodeSettings.Builder setAndroidPackageName(String)",
                "OK  com.google.firebase.auth.AuthKt :: static String getJsOnly(Firebase)",
                "OK  com.google.firebase.auth.Gone :: Gone()  (class not in the klib dump)",
                "OK  com.google.firebase.dataconnect.QueryRef :: Object executeBlocking(Continuation)",
                "OK  com.google.firebase.dataconnect.AnyValueKt :: static AnyValue fromString(Companion, String)",
            ),
            missing,
        )
    }
}
