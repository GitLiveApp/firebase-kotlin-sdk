package utils

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.bundling.Jar
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ConstantDynamic
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.Handle
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper
import java.io.File
import java.util.zip.ZipFile

/**
 * "Header stubs" are the Android/JVM `actual` declarations of the `com.google.*` compatibility layer. They only exist so
 * that common code compiles against the Firebase Android SDK API; on Android and the JVM the real SDK (and Play Services'
 * `Task`) provides these classes, so the stubs must not be shipped.
 *
 * They are compiled like any other source and then deleted from the compilation output, so the AAR/JAR, project
 * consumers, D8 and every test runtime classpath bind to the real classes instead. Before deletion, every public member
 * of a stub is checked against the real class in the reference jars (the compile classpath) so the stubs cannot drift,
 * and a BCV-style dump of the stubs is written to `build/header-stubs/<compilation>.api` for the source-compatibility report.
 * The exception is a member deprecated with `DeprecationLevel.ERROR` (or `HIDDEN`): it exists so that common code using
 * an Android-only member gets a compile error naming the replacement, cannot be called, and so need not match the real
 * class; the dump records its message so the report can count the member as provided. A whole class so deprecated is
 * likewise not verified: it stands in for a JVM-only type (`java.util.Date`) so that the SDK members taking it can be
 * declared, deprecated, in common code, and nothing in the reference jars corresponds to it. A stand-in that is real
 * code elsewhere (`android.content.Context`, `java.net.URL`) is verified like any stub, against `android.jar` on Android
 * and firebase-java-sdk or the running JDK on the JVM.
 *
 * A declaration that is identical on every platform (listener interfaces, a trivial exception subclass) does not need
 * expect/actual at all: plain common code under these packages is compiled, verified and stripped on Android/JVM the
 * same way, and is real code on the other platforms.
 *
 * Rules for code in this module: the stubs' companion members compile to calls through the `Companion` object, which the
 * real classes do not have, so this module's own code must reach static SDK members through the SDK's Kotlin extensions
 * (real static facade methods) or a Java helper; consumers are unaffected because they compile against the real classes.
 */
fun Project.stripHeaderStubs(
    packageDirs: List<String>,
    androidReferenceJars: FileCollection,
    jvmReferenceJars: FileCollection,
    /**
     * Class files under [packageDirs] (e.g. `com/google/firebase/FirebaseInitializeKt.class`), or whole directories
     * (`com/google/firebase/analytics/`), that are real code and are shipped.
     */
    keepClasses: List<String> = emptyList(),
    /** Directories under [packageDirs] (e.g. `com/google/firebase/serialization`) whose classes are all real code and are shipped. */
    keepPackageDirs: List<String> = emptyList(),
    /**
     * Members of the Android SDK that `firebase-java-sdk` (the JVM target's reference) does not have or keeps non-public,
     * as `internal/class/Name.member(descriptor)` (a field: `internal/class/Name.field`; a whole class: `internal/class/Name`).
     * They are verified against the Android SDK only; JVM code using them fails to compile against the java SDK, as it
     * would without this layer.
     */
    jvmMissingMembers: List<String> = emptyList(),
    /** A file listing further [jvmMissingMembers], one per line; `//` starts a comment. */
    jvmMissingMembersFile: File? = null,
    /**
     * Classes under [packageDirs] that the Android SDK has but `firebase-java-sdk` does not, so that this module's own
     * code needs them on the JVM: stripped from the Android compilation, and shipped (not verified) by the JVM one.
     */
    jvmKeepClasses: List<String> = emptyList(),
    /**
     * `false` when `firebase-java-sdk` does not provide the module at all: the JVM actuals under [packageDirs] are then
     * real implementations that are shipped, and only the Android compilations are stubs.
     */
    jvmStubs: Boolean = true,
    /**
     * Directories outside [packageDirs] (e.g. `dev/gitlive/firebase/firestore/internal/pipeline`) whose classes only the
     * stubs use: real code on the other platforms, so stripped with the stubs on Android/JVM without verification. Shipped
     * code that uses them fails the build, as it would fail at runtime.
     */
    stubOnlyDirs: List<String> = emptyList(),
) {
    /** Whether the class at [path] is real code to ship: on the JVM also the classes firebase-java-sdk lacks. */
    fun isKept(path: String, jvm: Boolean) =
        path in keepClasses || keepPackageDirs.any { path.startsWith("$it/") } || (jvm && jvmKeepClasses.covers(path))
    tasks.withType(KotlinCompile::class.java).configureEach {
        if (!name.startsWith("compile") || name.contains("Test")) return@configureEach
        val android = name.contains("Android")
        if (!android && (name != "compileKotlinJvm" || !jvmStubs)) return@configureEach
        val references = if (android) androidReferenceJars else jvmReferenceJars
        val kept = if (android) keepClasses else keepClasses + jvmKeepClasses
        inputs.files(references).withPropertyName("headerStubReferenceJars").optional()
        jvmMissingMembersFile?.let { inputs.file(it).withPropertyName("jvmMissingMembersFile").optional() }
        // Not declared as a task output: the Kotlin compile task pre-creates declared outputs as directories.
        val dump = project.layout.buildDirectory.file("header-stubs/$name.api")
        doLast {
            val destination = destinationDirectory.get().asFile
            val stubDirs = packageDirs.map { destination.resolve(it) }.filter { it.exists() }
            val stubs = stubDirs.flatMap { dir -> dir.walkTopDown().filter { it.isFile && it.extension == "class" }.toList() }
                .filter { !isKept(it.relativeTo(destination).invariantSeparatorsPath, jvm = !android) }
            val stubOnlyDirsFound = stubOnlyDirs.map { destination.resolve(it) }.filter { it.exists() }
            val stubOnly = stubOnlyDirsFound.flatMap { dir -> dir.walkTopDown().filter { it.isFile && it.extension == "class" }.toList() }
            val classes = stubs.map { readMembers(it.readBytes()) }
            for (holder in classes) holder.defaultImplsOf?.let { owner -> classes.firstOrNull { it.name == owner }?.applyPropertyDeprecations(holder.propertyDeprecations) }
            val tolerated = if (android) emptySet() else (jvmMissingMembers + jvmMissingMembersFile.entries()).toSet()
            verifyHeaderStubs(classes, references.files.filter { it.isFile }, tolerated)
            val stripped = (stubs + stubOnly).toSet()
            val shipped = destination.walkTopDown().filter { it.isFile && it.extension == "class" && it !in stripped }.toList()
            val strippedNames = classes.map { it.name }.toSet() + stubOnly.map { it.relativeTo(destination).invariantSeparatorsPath.removeSuffix(".class") }
            verifyShippedReferences(shipped, destination, strippedNames, references.files.filter { it.isFile }, tolerated)
            dump.get().asFile.also { it.parentFile.mkdirs() }.writeText(dumpStubs(classes))
            stripped.forEach { it.delete() }
            (stubDirs + stubOnlyDirsFound).forEach { dir -> dir.walkBottomUp().filter { it.isDirectory && it.listFiles().isNullOrEmpty() }.forEach { it.delete() } }
            logger.info("Removed header stubs ${packageDirs} from $destination")
        }
    }
    tasks.withType(Jar::class.java).configureEach {
        if (!jvmStubs && name.startsWith("jvm")) return@configureEach
        exclude { element ->
            !element.isDirectory && (
                (packageDirs.any { element.path.startsWith("$it/") } && !isKept(element.path, jvm = name.startsWith("jvm"))) ||
                    stubOnlyDirs.any { element.path.startsWith("$it/") }
                )
        }
    }
}

/** Whether a kept entry names [path]: a class file, or a directory (an entry ending with `/`) containing it. */
private fun List<String>.covers(path: String): Boolean = any { if (it.endsWith("/")) path.startsWith(it) else it == path }

private fun File?.entries(): List<String> = this?.takeIf { it.exists() }?.readLines().orEmpty().map { it.substringBefore("//").trim() }.filter { it.isNotEmpty() }

private class Member(val name: String, val descriptor: String, val access: Int) {
    val isStatic get() = access and Opcodes.ACC_STATIC != 0
    val isSynthetic get() = access and Opcodes.ACC_SYNTHETIC != 0
    val signature get() = "$name$descriptor"

    /** The message of a `@kotlin.Deprecated` annotation with level `ERROR` or `HIDDEN`; such a member cannot be called. */
    var deprecation: String? = null
}

/** Reads a `@kotlin.Deprecated` annotation and passes its message to [onUncallable] when the level makes the declaration uncallable. */
private fun deprecationVisitor(descriptor: String, onUncallable: (String) -> Unit): AnnotationVisitor? {
    if (descriptor != "Lkotlin/Deprecated;") return null
    return object : AnnotationVisitor(Opcodes.ASM9) {
        var message = ""
        var uncallable = false
        override fun visit(name: String?, value: Any?) {
            if (name == "message") message = value.toString()
        }
        override fun visitEnum(name: String?, descriptor: String?, value: String?) {
            if (name == "level") uncallable = value == "ERROR" || value == "HIDDEN"
        }
        override fun visitEnd() {
            if (uncallable) onUncallable(message)
        }
    }
}

private class ClassMembers : ClassVisitor(Opcodes.ASM9) {
    lateinit var name: String
    var access = 0
    var superName: String? = null
    var interfaces: List<String> = emptyList()
    val methods = mutableListOf<Member>()
    val fields = mutableListOf<Member>()

    /** Public synthetic methods that are inline functions with reified type parameters (see [visitMethod]). */
    val reifiedInlineMethods = mutableListOf<Member>()
    /** The message of a `@kotlin.Deprecated` annotation with level `ERROR` or `HIDDEN` on the class itself; such a class cannot be used. */
    var deprecation: String? = null

    /** Names of the class's own non-public fields: they shadow an inherited public constant of the same name. */
    val hiddenFields = mutableSetOf<String>()

    /**
     * Whether the class has a default-arguments constructor (a synthetic one with a bit mask and a trailing marker), i.e.
     * a constructor with default values; Kotlin callers of such a constructor go through it, never through the no-arg
     * convenience constructor the compiler emits for Java callers when every parameter has a default (see [verifyHeaderStubs]).
     */
    var hasDefaultArgumentsConstructor = false

    /**
     * The uncallable deprecations of the class's properties, keyed by getter name: Kotlin keeps a property's annotations
     * on a synthetic `getFoo${'$'}annotations` method (in the `${'$'}DefaultImpls` class for an interface), not on the accessors.
     */
    val propertyDeprecations = mutableMapOf<String, String>()

    override fun visit(version: Int, access: Int, name: String, signature: String?, superName: String?, interfaces: Array<out String>?) {
        this.name = name
        this.access = access
        this.superName = superName
        this.interfaces = interfaces?.toList().orEmpty()
    }

    override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? = deprecationVisitor(descriptor) { deprecation = it }

    override fun visitMethod(access: Int, name: String, descriptor: String, signature: String?, exceptions: Array<out String>?): MethodVisitor? {
        if (access and (Opcodes.ACC_PUBLIC or Opcodes.ACC_PROTECTED) == 0 || name == "<clinit>") return null
        if (access and Opcodes.ACC_SYNTHETIC != 0) {
            if (name.endsWith("\$annotations")) {
                val getter = name.removeSuffix("\$annotations")
                return object : MethodVisitor(Opcodes.ASM9) {
                    override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? = deprecationVisitor(descriptor) { propertyDeprecations[getter] = it }
                }
            }
            // An inline function with a reified type parameter is synthetic (Java cannot call it) but is real Kotlin API:
            // it is dumped for the source-compatibility report, and not verified as it is inlined into its callers.
            if (access and Opcodes.ACC_BRIDGE == 0 && !name.contains('$') && name != "<init>") reifiedInlineMethods += Member(name, descriptor, access)
            // A constructor with an inline value class parameter (kotlin.time.Duration) is synthetic too, with a trailing
            // marker parameter (unlike the default-arguments constructor, whose marker follows the bit mask): real API,
            // kept for verification and the dump. The accessor of a private constructor has the same shape; the verifier
            // drops it when the real class has no such constructor (see [verifyHeaderStubs]).
            if (name == "<init>" && descriptor.isDefaultArgumentsConstructor) hasDefaultArgumentsConstructor = true
            if (name != "<init>" || !descriptor.isInlineClassConstructor) return null
        }
        val member = Member(name, descriptor, access).also { methods += it }
        return object : MethodVisitor(Opcodes.ASM9) {
            override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? = deprecationVisitor(descriptor) { member.deprecation = it }
        }
    }

    override fun visitField(access: Int, name: String, descriptor: String, signature: String?, value: Any?): FieldVisitor? {
        if (access and Opcodes.ACC_SYNTHETIC != 0) return null
        if (access and Opcodes.ACC_PUBLIC == 0) {
            hiddenFields += name
            return null
        }
        val member = Member(name, descriptor, access).also { fields += it }
        return object : FieldVisitor(Opcodes.ASM9) {
            override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? = deprecationVisitor(descriptor) { member.deprecation = it }
        }
    }

    override fun visitEnd() = applyPropertyDeprecations(propertyDeprecations)

    /** Marks the accessors of the properties in [deprecations] (getter name to message) as uncallable, as the property is. */
    fun applyPropertyDeprecations(deprecations: Map<String, String>) {
        for ((getter, message) in deprecations) {
            val setter = "set" + getter.removePrefix("get").removePrefix("is")
            for (method in methods) if ((method.name == getter || method.name == setter) && method.deprecation == null) method.deprecation = message
        }
    }

    /** The interface whose annotated properties this `${'$'}DefaultImpls` class holds, or null. */
    val defaultImplsOf: String? get() = name.removeSuffix("\$DefaultImpls").takeIf { it != name }

    /**
     * Kotlin-only classes and members that have no counterpart on the real (Java) class and are never reached at runtime,
     * including the non-public classes of plain common code (private implementations, lambdas), which only its own
     * stripped code uses, and the synthetic parts of a multifile facade (`Facade__PartKt`), whose members the facade
     * itself declares.
     */
    val isKotlinOnly get() = name.endsWith("\$Companion") || name.contains("\$WhenMappings") || name.contains("\$EntriesMappings") || access and Opcodes.ACC_PUBLIC == 0 || access and Opcodes.ACC_SYNTHETIC != 0 || isAnonymous ||
        (defaultImplsOf != null && methods.isEmpty() && fields.isEmpty()) // an interface's annotation holder, with no default implementations

    /** An anonymous object or lambda class (`Outer$fn$1`), an implementation detail of plain common code. */
    val isAnonymous get() = anonymousClass.containsMatchIn(name)
}

/**
 * A JDK class (`java.net.URL`, `java.util.Date`), the real class behind a `java.*` stand-in on the JVM, where the JDK is not
 * a jar on the compile classpath: read from the running JDK, which is what the JVM target compiles against.
 */
private fun jdkClass(name: String): ClassMembers? =
    if (!name.startsWith("java/")) null else ClassLoader.getPlatformClassLoader().getResourceAsStream("$name.class")?.use { readMembers(it.readBytes()) }

private fun readMembers(bytes: ByteArray): ClassMembers = ClassMembers().also { ClassReader(bytes).accept(it, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES) }

private val kotlinOnlyMethods = setOf("getEntries")
private val anonymousClass = Regex("""\$\d+(\$|$)""")

/** The descriptor of a constructor with an inline value class parameter: it ends with a marker that no bit mask precedes. */
private val String.isInlineClassConstructor: Boolean
    get() = endsWith("Lkotlin/jvm/internal/DefaultConstructorMarker;)V") && !isDefaultArgumentsConstructor

/** The descriptor of the synthetic constructor Kotlin calls when default arguments are used: a bit mask, then the marker. */
private val String.isDefaultArgumentsConstructor: Boolean get() = endsWith("ILkotlin/jvm/internal/DefaultConstructorMarker;)V")

/** Kotlin-generated names (`getX$module` of an internal member, `foo$default`, `access$bar`) that never exist on a Java class. */
private val String.isKotlinMangled: Boolean get() = contains('$')

/**
 * A Kotlin `var` in a stub compiles to a `void` setter, while the SDK's builders return themselves from their setters.
 * Kotlin code compiled against the real class assigns such a property through the fluent setter (a synthetic property
 * accepts any return type), so the stub's setter is matched by the real setter with the same parameters. This module's
 * own shipped code must use the fluent function form, which the stubs also declare.
 */
private fun Member.isFluentSetterOf(setter: Member): Boolean =
    setter.name.startsWith("set") && setter.descriptor.endsWith(")V") && name == setter.name && !isStatic &&
        descriptor.substringBefore(')') == setter.descriptor.substringBefore(')') && !descriptor.endsWith(")V")

private fun verifyHeaderStubs(stubs: List<ClassMembers>, referenceJars: List<File>, tolerated: Set<String>) {
    val problems = mutableListOf<String>()
    val zips = referenceJars.map { ZipFile(it) }
    val cache = mutableMapOf<String, ClassMembers?>()
    fun realClass(name: String): ClassMembers? = cache.getOrPut(name) {
        zips.firstNotNullOfOrNull { zip -> zip.getEntry("$name.class")?.let { zip.getInputStream(it).use { s -> readMembers(s.readBytes()) } } }
            ?: jdkClass(name)
    }

    /** The public members of a real class including those inherited from its superclasses and interfaces (Java constants live on interfaces). */
    fun inherited(real: ClassMembers, seen: MutableSet<String> = mutableSetOf()): List<ClassMembers> =
        if (!seen.add(real.name)) emptyList() else listOf(real) + (listOfNotNull(real.superName) + real.interfaces).mapNotNull { realClass(it) }.flatMap { inherited(it, seen) }

    /** A Kotlin file facade whose name is not in the reference jars is verified against every facade of its package: the facade name is a compilation detail. */
    fun packageFacades(stub: ClassMembers): List<ClassMembers> {
        val dir = stub.name.substringBeforeLast('/') + "/"
        return zips.flatMap { zip -> zip.entries().asSequence().filter { it.name.startsWith(dir) && it.name.endsWith("Kt.class") && !it.name.substring(dir.length).contains('/') }.toList() }
            .mapNotNull { realClass(it.name.removeSuffix(".class")) }
    }
    try {
        for (stub in stubs) {
            if (stub.isKotlinOnly || stub.deprecation != null || stub.name in tolerated) continue
            val real = realClass(stub.name)
            val reals = when {
                real != null -> inherited(real)
                stub.name.endsWith("Kt") -> packageFacades(stub).takeIf { it.isNotEmpty() }
                else -> null
            }
            if (reals == null) {
                problems += "${stub.name}: no such class on the compile classpath"
                continue
            }
            val privateConstructorAccessors = mutableListOf<Member>()
            for (member in stub.methods) {
                if (member.name in kotlinOnlyMethods || member.name.isKotlinMangled || member.deprecation != null || "${stub.name}.${member.signature}" in tolerated) continue
                val match = reals.firstNotNullOfOrNull { candidate -> candidate.methods.firstOrNull { it.signature == member.signature } }
                    ?: reals.firstNotNullOfOrNull { candidate -> candidate.methods.firstOrNull { it.isFluentSetterOf(member) } }
                when {
                    // Since Kotlin 2.4 a class whose constructor parameters all have defaults gets a no-arg constructor for
                    // Java callers; an SDK compiled with an older Kotlin lacks it, and Kotlin callers never bind to it.
                    match == null && member.signature == "<init>()V" && stub.hasDefaultArgumentsConstructor -> Unit
                    // A synthetic constructor with a trailing marker is either an inline value class constructor, which the
                    // real class has too, or the accessor of a private constructor (`private constructor()` of a stand-in),
                    // which only this class's own code calls: not an API member, so left out of the dump. A stale inline
                    // class constructor is caught by the source-compatibility report, where its member goes missing.
                    match == null && member.isSynthetic -> privateConstructorAccessors += member
                    match == null -> problems += "${stub.name}.${member.signature} does not exist on the real class"
                    match.isStatic != member.isStatic -> problems += "${stub.name}.${member.signature} is ${if (match.isStatic) "static" else "not static"} on the real class"
                }
            }
            for (field in stub.fields) {
                if (field.name == "Companion" || field.deprecation != null || "${stub.name}.${field.name}" in tolerated) continue
                val match = reals.firstNotNullOfOrNull { candidate -> candidate.fields.firstOrNull { it.signature == field.signature } }
                when {
                    match == null || match.isStatic != field.isStatic -> problems += "${stub.name}.${field.name} does not exist on the real class"
                    field.name in reals.first().hiddenFields -> problems += "${stub.name}.${field.name} is shadowed by a non-public field of the real class"
                }
            }
            stub.methods -= privateConstructorAccessors
        }
    } finally {
        zips.forEach { it.close() }
    }
    if (problems.isNotEmpty()) {
        throw GradleException("Header stubs do not match the real Firebase Android SDK classes:\n" + problems.joinToString("\n") { "  $it" })
    }
}

/** A class of a reference jar as the JVM links against it: every non-private member, synthetic ones included. */
private class LinkTarget(val name: String, val superName: String?, val interfaces: List<String>, val members: Set<String>)

private fun readLinkTarget(bytes: ByteArray): LinkTarget {
    var name = ""
    var superName: String? = null
    var interfaces = emptyList<String>()
    val members = mutableSetOf<String>()
    ClassReader(bytes).accept(
        object : ClassVisitor(Opcodes.ASM9) {
            override fun visit(version: Int, access: Int, className: String, signature: String?, superClass: String?, superInterfaces: Array<out String>?) {
                name = className
                superName = superClass
                interfaces = superInterfaces?.toList().orEmpty()
            }

            override fun visitMethod(access: Int, methodName: String, descriptor: String, signature: String?, exceptions: Array<out String>?): MethodVisitor? {
                if (access and Opcodes.ACC_PRIVATE == 0) members += "$methodName$descriptor"
                return null
            }

            override fun visitField(access: Int, fieldName: String, descriptor: String, signature: String?, value: Any?): FieldVisitor? {
                if (access and Opcodes.ACC_PRIVATE == 0) members += "$fieldName:$descriptor"
                return null
            }
        },
        ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
    )
    return LinkTarget(name, superName, interfaces, members)
}

/**
 * Checks that the code this module ships links against the real SDK once the stubs are gone: every field and method it
 * references on a stub class must exist on the real class (or a supertype). [verifyHeaderStubs] checks the stubs' public
 * API, but shipped code compiled against a stub can also reach what the real class lacks, such as a stub's `Companion`
 * object (a Kotlin call to a companion member goes through it even when the member is `@JvmStatic`), an `internal`
 * member, or a default-arguments constructor; that fails only at runtime in an app, or in its R8 build.
 */
private fun verifyShippedReferences(shipped: List<File>, root: File, stubNames: Set<String>, referenceJars: List<File>, tolerated: Set<String>) {
    val problems = sortedSetOf<String>()
    val zips = referenceJars.map { ZipFile(it) }
    val cache = mutableMapOf<String, LinkTarget?>()
    fun target(name: String): LinkTarget? = cache.getOrPut(name) {
        zips.firstNotNullOfOrNull { zip -> zip.getEntry("$name.class")?.let { zip.getInputStream(it).use { s -> readLinkTarget(s.readBytes()) } } }
            ?: if (name.startsWith("java/")) ClassLoader.getPlatformClassLoader().getResourceAsStream("$name.class")?.use { readLinkTarget(it.readBytes()) } else null
    }

    fun resolves(owner: String, member: String, seen: MutableSet<String> = mutableSetOf()): Boolean {
        if (!seen.add(owner)) return false
        val real = target(owner) ?: return false
        if (member in real.members) return true
        // Constructors are not inherited: a missing one must not resolve to a supertype's (java.lang.Object.<init>()V)
        return !member.startsWith("<init>") && (listOfNotNull(real.superName) + real.interfaces).any { resolves(it, member, seen) }
    }
    try {
        for (file in shipped) {
            val user = file.relativeTo(root).invariantSeparatorsPath.removeSuffix(".class")
            fun check(owner: String, member: String, shown: String) {
                if (owner !in stubNames || owner in tolerated || "$owner.$shown" in tolerated) return
                if (!resolves(owner, member)) problems += "$user uses ${owner.replace('/', '.')}.$shown, which the real class does not have"
            }
            // Every class the shipped class names, in descriptors, signatures, casts, class constants, annotations and handles
            // as well as in instructions: a stripped class with no real counterpart (a stand-in's internals) must not be one of them.
            val referenced = mutableSetOf<String>()
            // A method handle names its member as an instruction does: in a lambda or function reference (invokedynamic) and in a
            // MethodHandle constant, possibly the only reference to that member.
            fun checkConstant(value: Any?) {
                when (value) {
                    is Handle -> if (value.tag <= Opcodes.H_PUTSTATIC) {
                        check(value.owner, "${value.name}:${value.desc}", value.name)
                    } else {
                        check(value.owner, "${value.name}${value.desc}", "${value.name}${value.desc}")
                    }
                    is ConstantDynamic -> {
                        checkConstant(value.bootstrapMethod)
                        repeat(value.bootstrapMethodArgumentCount) { checkConstant(value.getBootstrapMethodArgument(it)) }
                    }
                }
            }
            val members = object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(access: Int, name: String, descriptor: String, signature: String?, exceptions: Array<out String>?): MethodVisitor =
                    object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitFieldInsn(opcode: Int, owner: String, fieldName: String, fieldDescriptor: String) =
                            check(owner, "$fieldName:$fieldDescriptor", fieldName)

                        override fun visitMethodInsn(opcode: Int, owner: String, methodName: String, methodDescriptor: String, isInterface: Boolean) =
                            check(owner, "$methodName$methodDescriptor", "$methodName$methodDescriptor")

                        override fun visitInvokeDynamicInsn(indyName: String, indyDescriptor: String, bootstrap: Handle, vararg bootstrapArguments: Any?) {
                            checkConstant(bootstrap)
                            bootstrapArguments.forEach(::checkConstant)
                        }

                        override fun visitLdcInsn(value: Any?) = checkConstant(value)
                    }
            }
            ClassReader(file.readBytes()).accept(
                ClassRemapper(
                    members,
                    object : Remapper() {
                        override fun map(internalName: String): String = internalName.also { referenced += it }
                    },
                ),
                ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
            )
            for (name in referenced) {
                if (name in stubNames && name !in tolerated && target(name) == null) {
                    problems += "$user references ${name.replace('/', '.')}, which the real SDK does not have"
                }
            }
        }
    } finally {
        zips.forEach { it.close() }
    }
    if (problems.isNotEmpty()) {
        throw GradleException(
            "Shipped code uses header stub classes or members that the real Firebase Android SDK does not have, so it would fail at runtime " +
                "(reach static SDK members through a member the real class has, see the rules above stripHeaderStubs):\n" +
                problems.joinToString("\n") { "  $it" },
        )
    }
}

/**
 * Writes the stubs in the binary-compatibility-validator dump format so the source-compatibility report can read them.
 * Companion objects are included (the Android SDK's Kotlin classes have them too); the mapping classes are not. A member
 * that is deprecated with an error carries its message as a trailing `// deprecated: ...` comment.
 */
private fun dumpStubs(stubs: List<ClassMembers>): String = buildString {
    for (stub in stubs.sortedBy { it.name }) {
        if (stub.name.contains("\$WhenMappings") || stub.name.contains("\$EntriesMappings") || stub.access and Opcodes.ACC_PUBLIC == 0 || stub.isAnonymous) continue
        val modifiers = buildList {
            if (stub.access and Opcodes.ACC_ABSTRACT != 0 && stub.access and Opcodes.ACC_INTERFACE == 0) add("abstract")
            if (stub.access and Opcodes.ACC_FINAL != 0) add("final")
        }.joinToString(" ") { "$it " }
        val kind = when {
            stub.access and Opcodes.ACC_ANNOTATION != 0 -> "abstract interface annotation class"
            stub.access and Opcodes.ACC_INTERFACE != 0 -> "abstract interface class"
            else -> "class"
        }
        val superTypes = listOfNotNull(stub.superName?.takeIf { it != "java/lang/Object" }) + stub.interfaces
        val superClause = superTypes.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = " : ").orEmpty()
        appendLine("public $modifiers$kind ${stub.name}$superClause {")
        for (field in stub.fields.sortedBy { it.name }) {
            if (field.name == "Companion") continue
            val fieldModifiers = buildList {
                if (field.isStatic) add("static")
                if (field.access and Opcodes.ACC_FINAL != 0) add("final")
                if (field.access and Opcodes.ACC_ENUM != 0) add("enum")
            }.joinToString(" ") { "$it " }
            appendLine("\tpublic ${fieldModifiers}field ${field.name} ${field.descriptor}${field.deprecationComment()}")
        }
        for (method in (stub.methods + stub.reifiedInlineMethods).sortedWith(compareBy({ it.name }, { it.descriptor }))) {
            if (method.name in kotlinOnlyMethods) continue
            val methodModifiers = buildList {
                if (method.isStatic) add("static")
                if (method.access and Opcodes.ACC_FINAL != 0) add("final")
                if (method.access and Opcodes.ACC_ABSTRACT != 0) add("abstract")
                if (method.access and Opcodes.ACC_SYNTHETIC != 0) add("synthetic")
            }.joinToString(" ") { "$it " }
            appendLine("\tpublic ${methodModifiers}fun ${method.name} ${method.descriptor}${method.deprecationComment()}")
        }
        appendLine("}")
        appendLine()
    }
}

private fun Member.deprecationComment(): String = deprecation?.let { "  // deprecated: ${it.replace('\n', ' ')}" }.orEmpty()
