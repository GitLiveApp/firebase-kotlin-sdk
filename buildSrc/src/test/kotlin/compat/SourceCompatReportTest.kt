package compat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SourceCompatReportTest {

    private val apiTxt = """
        // Signature format: 3.0
        package com.google.firebase.installations {

          public class FirebaseInstallations implements com.google.firebase.installations.FirebaseInstallationsApi {
            method public void clearFidCache();
            method public com.google.android.gms.tasks.Task<java.lang.Void!> delete();
            method public com.google.android.gms.tasks.Task<java.lang.String!> getId();
            method public static com.google.firebase.installations.FirebaseInstallations getInstance();
            method public static com.google.firebase.installations.FirebaseInstallations getInstance(com.google.firebase.FirebaseApp);
            method @Deprecated public void old(int...);
          }

          public static final class FirebaseInstallationsException.Status {
            enum_constant public static final com.google.firebase.installations.FirebaseInstallationsException.Status BAD_CONFIG;
          }

          public final class InstallationsKt {
            method public static com.google.firebase.installations.FirebaseInstallations getInstallations(com.google.firebase.Firebase);
            property public com.google.firebase.installations.FirebaseInstallations installations;
          }

          public final class FirebaseOptions.Builder {
            ctor public FirebaseOptions.Builder();
            method public com.google.firebase.installations.FirebaseOptions.Builder setApiKey(String);
            method public static com.google.firebase.FirebaseApp? initializeApp(android.content.Context);
            field public static final String DEFAULT_APP_NAME = "[DEFAULT]";
          }

          public final class Timestamp {
            method public long getSeconds();
            property public final long seconds;
            field public static final com.google.firebase.installations.Timestamp.Companion Companion;
          }

        }
    """.trimIndent()

    private val bcvDump = """
        public final class com/google/firebase/installations/FirebaseInstallations {
        	public static final field Companion Lcom/google/firebase/installations/FirebaseInstallations${'$'}Companion;
        	public final fun delete ()Lcom/google/android/gms/tasks/Task;
        	public final fun getId ()Lcom/google/android/gms/tasks/Task;
        	public static final fun getInstance ()Lcom/google/firebase/installations/FirebaseInstallations;
        	public static final fun getInstance (Lcom/google/firebase/FirebaseApp;)Lcom/google/firebase/installations/FirebaseInstallations;
        	public static synthetic fun getInstance${'$'}default (ILjava/lang/Object;)V
        }

        public final class com/google/firebase/installations/FirebaseInstallationsException${'$'}Status : java/lang/Enum {
        	public static final enum field BAD_CONFIG Lcom/google/firebase/installations/FirebaseInstallationsException${'$'}Status;
        }

        public final class com/google/firebase/installations/InstallationsCompatKt {
        	public static final fun getInstallations (Lcom/google/firebase/Firebase;)Lcom/google/firebase/installations/FirebaseInstallations;
        }

        public final class com/google/firebase/installations/FirebaseOptions${'$'}Builder {
        	public fun <init> ()V
        	public final fun setApiKey (Ljava/lang/String;)Lcom/google/firebase/installations/FirebaseOptions${'$'}Builder;
        	public static final fun initializeApp (Ljava/lang/Object;)Lcom/google/firebase/FirebaseApp;
        	public static final field DEFAULT_APP_NAME Ljava/lang/String;
        }
    """.trimIndent()

    @Test
    fun dropsKotlinDefaultValuesOfParameters() {
        val apiTxt = """
            // Signature format: 3.0
            package com.google.firebase.installations {
              public final class InstallationsKt {
                method public static kotlinx.coroutines.flow.Flow<java.lang.String> ids(com.google.firebase.installations.FirebaseInstallations, com.google.firebase.installations.Refresh refresh = com.google.firebase.installations.Refresh.NEVER);
              }
            }
        """.trimIndent()
        val member = AndroidSdkApiTxtParser.parse(apiTxt).single().members.single()
        assertEquals("ids", member.name)
        assertEquals(listOf("com.google.firebase.installations.FirebaseInstallations", "com.google.firebase.installations.Refresh"), member.parameters)
    }

    @Test
    fun parsesApiTxt() {
        val classes = AndroidSdkApiTxtParser.parse(apiTxt).associateBy { it.name }
        val installations = classes.getValue("com.google.firebase.installations.FirebaseInstallations")
        assertEquals(listOf("clearFidCache", "delete", "getId", "getInstance", "getInstance", "old"), installations.members.map { it.name })
        assertEquals(listOf("com.google.firebase.FirebaseApp"), installations.members[4].parameters)
        assertTrue(installations.members[4].isStatic)
        assertEquals("com.google.android.gms.tasks.Task", installations.members[1].type)
        assertTrue(installations.members[5].isDeprecated)
        assertEquals(listOf("int[]"), installations.members[5].parameters)
        val status = classes.getValue("com.google.firebase.installations.FirebaseInstallationsException\$Status")
        assertEquals(ApiMember.Kind.FIELD, status.members.single().kind)
        val kt = classes.getValue("com.google.firebase.installations.InstallationsKt")
        assertEquals(listOf("getInstallations", "getInstallations"), kt.members.map { it.name }) // a property line maps to its getter
        val builder = classes.getValue("com.google.firebase.installations.FirebaseOptions\$Builder")
        assertEquals("<init>", builder.members[0].name)
        assertEquals("com.google.firebase.installations.FirebaseOptions.Builder", builder.members[1].type)
        assertEquals("java.lang.String", builder.members[3].type)
        val timestamp = classes.getValue("com.google.firebase.installations.Timestamp")
        assertEquals(listOf("getSeconds"), timestamp.members.map { it.name }) // property + getter deduped, Companion ignored
    }

    @Test
    fun parsesBcvDump() {
        val classes = BcvApiParser.parse(bcvDump).associateBy { it.name }
        val installations = classes.getValue("com.google.firebase.installations.FirebaseInstallations")
        assertEquals(listOf("delete", "getId", "getInstance", "getInstance"), installations.members.map { it.name }) // Companion ignored
        assertTrue(installations.members[2].isStatic)
        assertEquals(listOf("com.google.firebase.FirebaseApp"), installations.members[3].parameters)
        val builder = classes.getValue("com.google.firebase.installations.FirebaseOptions\$Builder")
        assertEquals("com.google.firebase.installations.FirebaseOptions.Builder", builder.members[1].type)
        assertEquals(listOf("java.lang.Object"), builder.members[2].parameters)
    }

    @Test
    fun rendersSuspendFunctionsWithTheirModifier() {
        val apiTxt = """
            package com.google.firebase.dataconnect {
              public interface QueryRef<Data, Variables> {
                method public suspend Object? execute(kotlin.coroutines.Continuation<? super com.google.firebase.dataconnect.QueryResult<Data,Variables>>);
              }
            }
        """.trimIndent()
        val member = AndroidSdkApiTxtParser.parse(apiTxt).single().members.single()
        assertTrue(member.isSuspend)
        assertEquals("suspend Object execute(Continuation)", member.render("com.google.firebase.dataconnect.QueryRef"))
    }

    @Test
    fun undoesInlineClassMangling() {
        val dump = """
        public final class com/google/firebase/dataconnect/CacheSettings {
        	public synthetic fun <init> (Lcom/google/firebase/dataconnect/CacheSettings${'$'}Storage;JILkotlin/jvm/internal/DefaultConstructorMarker;)V
        	public synthetic fun <init> (Lcom/google/firebase/dataconnect/CacheSettings${'$'}Storage;JLkotlin/jvm/internal/DefaultConstructorMarker;)V
        	public final fun getMaxAge-UwyO8pc ()J
        }
        """.trimIndent()
        val members = BcvApiParser.parse(dump).single().members
        assertEquals(listOf("<init>", "getMaxAge"), members.map { it.name })
        assertEquals(listOf("com.google.firebase.dataconnect.CacheSettings.Storage", "long"), members[0].parameters)
    }

    @Test
    fun classifiesMembers() {
        val report = SourceCompatReport.generate(
            module = "test",
            ref = "main",
            androidSdk = AndroidSdkApiTxtParser.parse(apiTxt),
            ours = BcvApiParser.parse(bcvDump),
            exclusions = listOf(
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.FirebaseInstallations#clearFidCache"), uncountedStatus = "HIDE"),
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.FirebaseInstallations#getInstance\\(FirebaseApp\\)"), uncountedStatus = "PLAT"),
                // Written as in exclusions.txt, with the nested class in source form (the parser names it FirebaseOptions${'$'}Builder).
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.FirebaseOptions\\.Builder#initializeApp"), uncountedStatus = null),
            ),
        )
        assertTrue(report.contains("HIDE  void clearFidCache()"), report)
        assertTrue(report.contains("OK    static FirebaseInstallations getInstance()"), report)
        assertTrue(report.contains("PLAT  static FirebaseInstallations getInstance(FirebaseApp)"), report)
        assertTrue(report.contains("OMIT  static FirebaseApp initializeApp(Context)"), report)
        assertTrue(report.contains("OK    Task delete()"), report)
        assertTrue(report.contains("SKIP  void old(int[])"), report)
        assertTrue(report.contains("OK    static Status BAD_CONFIG"), report)
        assertTrue(report.contains("OK    Builder setApiKey(String)"), report)
        assertTrue(report.contains("OK    static String DEFAULT_APP_NAME"), report)
        assertTrue(report.contains("MISS  FirebaseInstallations getInstallations()"), report) // a Kotlin property without receiver in api.txt
        assertTrue(report.contains("OK    static FirebaseInstallations getInstallations(Firebase)"), report) // found in another file facade
        assertTrue(report.contains("MISS  long getSeconds()"), report)
        assertTrue(report.contains("# 72% of 11 public members available (8 identical, 0 mapped, 2 missing, 1 omitted)"), report)
    }

    @Test
    fun omitsExcludedClassesAndRejectsWidenedParameters() {
        val report = SourceCompatReport.generate(
            module = "test",
            ref = "main",
            androidSdk = AndroidSdkApiTxtParser.parse(apiTxt),
            ours = BcvApiParser.parse(bcvDump),
            exclusions = listOf(
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.InstallationsKt"), uncountedStatus = null),
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.FirebaseInstallationsException.*"), uncountedStatus = "HIDE"),
                Exclusion(Regex("com\\.google\\.firebase\\.installations\\.Timestamp"), uncountedStatus = "PLAT"),
            ),
        )
        assertTrue(report.contains("MISS  static FirebaseApp initializeApp(Context)"), report) // Object where the SDK takes a Context
        assertTrue(report.contains("InstallationsKt  (class omitted)"), report)
        assertTrue(report.contains("OMIT  FirebaseInstallations getInstallations()"), report)
        assertTrue(!report.contains("BAD_CONFIG"), report)
        assertTrue(!report.contains("getSeconds"), report)
        assertTrue(report.contains("# 63% of 11 public members available (7 identical, 0 mapped, 2 missing, 2 omitted)"), report)
    }

    @Test
    fun countsErrorDeprecatedMembersAsMapped() {
        val apiTxt = """
            package com.google.firebase {
              public class FirebaseApp {
                method public android.content.Context getApplicationContext();
                method public static com.google.firebase.FirebaseApp? initializeApp(android.content.Context);
              }
              public final class Timestamp {
                ctor public Timestamp(java.util.Date);
                ctor public Timestamp(java.time.Instant);
                method public java.util.Date toDate();
              }
            }
        """.trimIndent()
        val stubDump = """
            public final class com/google/firebase/FirebaseApp {
            	public final fun getApplicationContext ()Landroid/content/Context;  // deprecated: Android only
            	public static final fun initializeApp (Landroid/content/Context;)Lcom/google/firebase/FirebaseApp;  // deprecated: use Firebase.initialize(context), which ignores the context elsewhere
            }

            public final class com/google/firebase/Timestamp {
            	public fun <init> (Ljava/util/Date;)V  // deprecated: use Timestamp(seconds, nanoseconds)
            	public fun <init> (Ljava/time/Instant;)V  // deprecated: use Timestamp(seconds, nanoseconds)
            	public final fun toDate ()Ljava/lang/Object;
            }
        """.trimIndent()
        val ours = BcvApiParser.parse(stubDump)
        assertEquals("Android only", ours[0].members[0].deprecation)
        assertEquals(listOf("android.content.Context"), ours[0].members[1].parameters)
        assertEquals(null, ours[1].members[2].deprecation)
        val report = SourceCompatReport.generate("test", "main", AndroidSdkApiTxtParser.parse(apiTxt), ours, emptyList())
        assertTrue(report.contains("MAP   Context getApplicationContext()  [deprecated: Android only]"), report)
        assertTrue(report.contains("MAP   static FirebaseApp initializeApp(Context)  [deprecated: use Firebase.initialize(context), which ignores the context elsewhere]"), report)
        assertTrue(report.contains("MAP   Timestamp(Date)  [deprecated: use Timestamp(seconds, nanoseconds)]"), report)
        assertTrue(report.contains("MAP   Timestamp(Instant)  [deprecated: use Timestamp(seconds, nanoseconds)]"), report)
        assertTrue(report.contains("MAP   Date toDate()  [returns Object]"), report)
        assertTrue(report.contains("# 100% of 5 public members available (0 identical, 5 mapped, 0 missing, 0 omitted)"), report)
    }

    @Test
    fun mapsFieldsToPropertiesAndRequiresExactParameters() {
        val apiTxt = """
            package com.google.firebase.functions {
              public final class FirebaseFunctions {
                method public com.google.firebase.functions.HttpsCallableReference getHttpsCallable(String name);
                method public com.google.firebase.functions.HttpsCallableReference getHttpsCallableFromUrl(java.net.URL url);
                method public com.google.firebase.functions.HttpsCallableReference getHttpsCallableFromUrl(java.net.URL url, com.google.firebase.functions.HttpsCallableOptions options);
              }
              public final class HttpsCallableReference {
                method public long getTimeout();
                method public void setTimeout(long timeout, java.util.concurrent.TimeUnit units);
                property public final long timeout;
              }
              public final class HttpsCallableResult {
                method public Object? getData();
                field public final Object? data;
              }
              public static final class HttpsCallableOptions.Builder {
                method public boolean getLimitedUseAppCheckTokens();
                field public boolean limitedUseAppCheckTokens;
                field public boolean other;
              }
              public final class FunctionsKt {
                method public static com.google.firebase.functions.HttpsCallableReference getHttpsCallableFromUrl(com.google.firebase.functions.FirebaseFunctions, java.net.URL url, kotlin.jvm.functions.Function1<? super com.google.firebase.functions.HttpsCallableOptions.Builder,kotlin.Unit> init);
              }
            }
        """.trimIndent()
        val dump = """
            public final class com/google/firebase/functions/FirebaseFunctions {
            	public final fun getHttpsCallable (Ljava/lang/String;)Lcom/google/firebase/functions/HttpsCallableReference;
            	public final fun getHttpsCallableFromUrl (Ljava/net/URL;)Lcom/google/firebase/functions/HttpsCallableReference;
            	public final fun getHttpsCallableFromUrl (Ljava/lang/String;Lcom/google/firebase/functions/HttpsCallableOptions;)Lcom/google/firebase/functions/HttpsCallableReference;
            }

            public final class com/google/firebase/functions/FunctionsKt {
            	public static final fun getHttpsCallableFromUrl (Lcom/google/firebase/functions/FirebaseFunctions;Ljava/net/URL;Lkotlin/jvm/functions/Function1;)Lcom/google/firebase/functions/HttpsCallableReference;
            }

            public final class com/google/firebase/functions/HttpsCallableReference {
            	public final fun getTimeout ()J
            	public final fun setTimeout (JLjava/util/concurrent/TimeUnit;)V  // deprecated: use setTimeout(Duration)
            }

            public final class com/google/firebase/functions/HttpsCallableResult {
            	public final fun getData ()Ljava/lang/Object;
            }

            public final class com/google/firebase/functions/HttpsCallableOptions${'$'}Builder {
            	public final fun getLimitedUseAppCheckTokens ()Z
            	public final fun getOther ()Z
            	public final fun setLimitedUseAppCheckTokens (Z)Lcom/google/firebase/functions/HttpsCallableOptions${'$'}Builder;
            }
        """.trimIndent()
        val report = SourceCompatReport.generate("test", "main", AndroidSdkApiTxtParser.parse(apiTxt), BcvApiParser.parse(dump), emptyList())
        assertTrue(report.contains("OK    HttpsCallableReference getHttpsCallableFromUrl(URL)"), report)
        assertTrue(report.contains("MISS  HttpsCallableReference getHttpsCallableFromUrl(URL, HttpsCallableOptions)"), report) // String where the SDK takes a URL
        assertTrue(report.contains("OK    static HttpsCallableReference getHttpsCallableFromUrl(FirebaseFunctions, URL, Function1)"), report)
        assertTrue(report.contains("MAP   void setTimeout(long, TimeUnit)  [deprecated: use setTimeout(Duration)]"), report)
        assertTrue(report.contains("MAP   Object data  [property getData()]"), report)
        assertTrue(report.contains("MAP   boolean limitedUseAppCheckTokens  [property getLimitedUseAppCheckTokens()]"), report)
        assertTrue(report.contains("MISS  boolean other  [read-only property in this SDK]"), report)
        assertTrue(report.contains("# 81% of 11 public members available (6 identical, 3 mapped, 2 missing, 0 omitted)"), report)
    }

    @Test
    fun matchesTypeParametersByErasureAndLooksUpInheritedOverloads() {
        val apiTxt = """
            package com.google.firebase.test {
              public class Base {
                method public void foo(int value);
              }
              public final class Sub extends com.google.firebase.test.Base {
                method public void foo(int value);
                method public void foo(String value);
                method public <T> T get(String key);
                method public <T> void put(T value);
                method public <T> void set(T value);
              }
            }
        """.trimIndent()
        val dump = """
            public class com/google/firebase/test/Base {
            	public final fun foo (I)V
            }

            public final class com/google/firebase/test/Sub : com/google/firebase/test/Base {
            	public final fun foo (Ljava/lang/String;)V
            	public final fun get (Ljava/lang/String;)Ljava/lang/Object;
            	public final fun put (I)V
            	public final fun set (Ljava/lang/Object;)V
            }
        """.trimIndent()
        val report = SourceCompatReport.generate("test", "main", AndroidSdkApiTxtParser.parse(apiTxt), BcvApiParser.parse(dump), emptyList())
        assertTrue(report.contains("MAP   void foo(int)  [inherited]"), report) // declared by Base, which Sub extends, next to Sub's own foo(String)
        assertTrue(report.contains("OK    void foo(String)"), report)
        assertTrue(report.contains("OK    T get(String)"), report)
        assertTrue(report.contains("OK    void set(T)"), report) // T erases to Object
        assertTrue(report.contains("MISS  void put(T)"), report) // an int where the SDK takes any T
    }

    @Test
    fun erasesBoundedTypeVariablesToTheirBoundAndAcceptsUnresolvedTypes() {
        val apiTxt = """
            package com.google.firebase.test {
              public abstract class Options<T extends com.google.firebase.test.Options<T>> {
                method public final T with(String key, boolean value);
                method public <X extends java.lang.Throwable> T getResult(Class<X!>) throws X;
                method public <U> U get(String key);
                field public static final error.NonExistentClass COSINE;
              }
              public abstract class Task<ResultT extends com.google.firebase.test.Task.ProvideError> {
                method public ResultT getSnapshot();
                method public void set(ResultT value);
                method public void put(ResultT value);
              }
              public final class Box<U, T extends U> {
                method public T get();
                method public void put(T value);
                method public <V extends T> V pick();
              }
              public final class Chain<U extends com.google.firebase.test.Options<U>, T extends U> {
                method public T first();
                method public <V extends T> V pick();
              }
            }
        """.trimIndent()
        val dump = """
            public abstract class com/google/firebase/test/Options {
            	public final fun with (Ljava/lang/String;Z)Lcom/google/firebase/test/Options;
            	public final fun getResult (Ljava/lang/Class;)Lcom/google/firebase/test/Options;
            	public final fun get (Ljava/lang/String;)Ljava/lang/Object;
            	public static final field COSINE Lcom/google/firebase/test/Options${'$'}DistanceMeasure;
            }

            public abstract class com/google/firebase/test/Task {
            	public fun getSnapshot ()Lcom/google/firebase/test/Task${'$'}ProvideError;
            	public fun set (Lcom/google/firebase/test/Task${'$'}ProvideError;)V
            	public fun put (Ljava/lang/Object;)V
            }

            public final class com/google/firebase/test/Box {
            	public final fun get ()Ljava/lang/Object;
            	public final fun put (Ljava/lang/Object;)V
            	public final fun pick ()Ljava/lang/Object;
            }

            public final class com/google/firebase/test/Chain {
            	public final fun first ()Lcom/google/firebase/test/Options;
            	public final fun pick ()Lcom/google/firebase/test/Options;
            }
        """.trimIndent()
        val report = SourceCompatReport.generate("test", "main", AndroidSdkApiTxtParser.parse(apiTxt), BcvApiParser.parse(dump), emptyList())
        assertTrue(report.contains("OK    T with(String, boolean)"), report) // T erases to its bound, Options
        assertTrue(report.contains("OK    T getResult(Class)"), report) // the class's T, next to the method's own X
        assertTrue(report.contains("OK    U get(String)"), report) // an unbounded method type variable erases to Object
        assertTrue(report.contains("OK    static NonExistentClass COSINE"), report) // a type metalava could not resolve accepts any type
        assertTrue(report.contains("OK    ResultT getSnapshot()"), report)
        assertTrue(report.contains("OK    void set(ResultT)"), report)
        assertTrue(report.contains("MISS  void put(ResultT)"), report) // Object is not the erasure of a bounded type variable
        assertTrue(report.contains("OK    T get()"), report) // T extends U, which is unbounded: both erase to Object
        assertTrue(report.contains("OK    void put(T)"), report)
        assertTrue(report.contains("OK    V pick()"), report) // a method type variable bounded by a class type variable
        assertTrue(report.contains("OK    T first()"), report) // T extends U extends Options: erases to Options
        assertTrue(report.contains("Chain\n  OK    T first()\n  OK    V pick()"), report) // V extends T extends U extends Options
    }

    @Test
    fun showsTheDeprecationOfAnExcludedMemberTheLayerDeclares() {
        val apiTxt = """
            package com.google.firebase.test {
              public final class Messaging {
                method public boolean deliveryMetricsExportToBigQueryEnabled();
                method public void setDeliveryMetricsExportToBigQuery(boolean);
                method public com.google.android.gms.tasks.Task<Void!> register();
                method public String getToken();
              }
            }
        """.trimIndent()
        val dump = """
            public final class com/google/firebase/test/Messaging {
            	public final fun deliveryMetricsExportToBigQueryEnabled ()Z  // deprecated: Android-only; a call belongs in androidMain
            	public final fun setDeliveryMetricsExportToBigQuery (Z)V  // deprecated: Android-only; a call belongs in androidMain
            	public final fun register ()Lcom/google/android/gms/tasks/Task;  // deprecated: not available yet
            	public final fun getToken ()Ljava/lang/String;
            }
        """.trimIndent()
        val exclusions = listOf(
            Exclusion(Regex("com\\.google\\.firebase\\.test\\.Messaging#deliveryMetricsExportToBigQueryEnabled"), "UNAV"),
            Exclusion(Regex("com\\.google\\.firebase\\.test\\.Messaging#setDeliveryMetricsExportToBigQuery"), "UNAV"),
            Exclusion(Regex("com\\.google\\.firebase\\.test\\.Messaging#register"), null),
        )
        val report = SourceCompatReport.generate("test", "main", AndroidSdkApiTxtParser.parse(apiTxt), BcvApiParser.parse(dump), exclusions)
        assertTrue(report.contains("UNAV  boolean deliveryMetricsExportToBigQueryEnabled()  [deprecated: Android-only; a call belongs in androidMain]"), report)
        assertTrue(report.contains("UNAV  void setDeliveryMetricsExportToBigQuery(boolean)  [deprecated: Android-only; a call belongs in androidMain]"), report)
        assertTrue(report.contains("OMIT  Task register()  [deprecated: not available yet]"), report) // still counted as omitted
        assertTrue(report.contains("OK    String getToken()"), report)
        assertTrue(report.contains("# 50% of 2 public members available (1 identical, 0 mapped, 0 missing, 1 omitted)"), report)
    }

    @Test
    fun reportsMissingClasses() {
        val report = SourceCompatReport.generate(
            module = "test",
            ref = "main",
            androidSdk = AndroidSdkApiTxtParser.parse(apiTxt),
            ours = emptyList(),
            exclusions = emptyList(),
        )
        assertTrue(report.contains("FirebaseInstallations  (class missing)"), report)
        assertTrue(report.contains("MISS  Task delete()"), report)
        assertTrue(report.contains("# 0% of 13 public members available (0 identical, 0 mapped, 13 missing, 0 omitted)"), report)
    }
}
