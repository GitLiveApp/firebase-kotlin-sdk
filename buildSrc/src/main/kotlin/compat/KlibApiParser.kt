package compat

/**
 * Parses the klib ABI dumps written by the binary-compatibility-validator plugin (`api/<module>.klib.api`).
 *
 * The dump merges every non-JVM target: a declaration without a `// Targets: [...]` line of its own is in all of them, and
 * so visible to common code; one with such a line is restricted to the listed targets (a `jsMain` external, for example)
 * and is left out here, together with everything nested in it. Every declaration line ends in a comment with its
 * qualified name and signature (`com.google.firebase.auth/ActionCodeSettings.Builder.setIOSBundleId|setIOSBundleId(kotlin.String){}[0]`),
 * which is what the parser reads: the part before `|` places the declaration, the signature gives a function's arity.
 */
object KlibApiParser {

    /** A class, interface, object or typealias, keyed by its klib name (`com.google.firebase.firestore/Query.Direction`). */
    class KlibClass(val supertypes: List<String>, val isTypealias: Boolean = false) {

        /**
         * Member keys: `name/arity` for functions, `<init>/arity` for constructors, a property's name plus the Java-style
         * `getName`/`setName` of its accessors, and enum entries by name.
         */
        val members: MutableSet<String> = mutableSetOf()

        /** How many functions share a `name/arity` key: two or more have the same erased JVM signature, so a `@JvmName` tells them apart. */
        val overloads: MutableMap<String, Int> = mutableMapOf()
    }

    /** [targets] is the dump header's target list; [classes] has one entry per class, plus a pseudo-class per package (`<package>/` and an asterisk) for its top-level members. */
    class KlibApi(val targets: List<String>, val classes: Map<String, KlibClass>) {

        /** The members of [name] and of its supertypes; `null` when the dump has no such class. */
        fun membersOf(name: String): Set<String>? {
            if (name !in classes) return null
            val seen = mutableSetOf<String>()
            val result = mutableSetOf<String>()
            fun visit(current: String) {
                val klass = classes[current] ?: return
                if (!seen.add(current)) return
                result += klass.members
                klass.supertypes.forEach(::visit)
            }
            visit(name)
            return result
        }

        fun isTypealias(name: String): Boolean = classes[name]?.isTypealias == true

        /** The number of functions of [name] and its supertypes with the member key [member] (`fromAny/1`). */
        fun overloads(name: String, member: String): Int {
            val seen = mutableSetOf<String>()
            fun visit(current: String): Int {
                val klass = classes[current] ?: return 0
                if (!seen.add(current)) return 0
                return (klass.overloads[member] ?: 0) + klass.supertypes.sumOf(::visit)
            }
            return visit(name)
        }

        /** Whether some supertype of [name] (or the class itself) is [supertype], e.g. `com.google.android.gms.tasks/Task`. */
        fun extends(name: String, supertype: String): Boolean {
            val seen = mutableSetOf<String>()
            fun visit(current: String): Boolean {
                if (current == supertype) return true
                if (!seen.add(current)) return false
                return classes[current]?.supertypes?.any(::visit) == true
            }
            return visit(name)
        }
    }

    private const val COMPANION = ".Companion"
    private val targetsLine = Regex("""^// Targets: \[(.*)]$""")
    private val classKeyword = Regex("""(?:^|\s)(class|interface|object)\s""")
    private val typealiasKeyword = Regex("""(?:^|\s)typealias\s""")
    private val enumEntryKeyword = Regex("""(?:^|\s)enum entry\s""")
    private val functionKeyword = Regex("""(?:^|\s)fun\s""")
    private val constructorKeyword = Regex("""(?:^|\s)constructor\s""")
    private val propertyKeyword = Regex("""(?:^|\s)(?:val|var)\s""")

    fun parse(text: String): KlibApi {
        var targets = emptyList<String>()
        val classes = linkedMapOf<String, KlibClass>()
        var seenDeclaration = false
        var restrictionPending = false
        var skipDeeperThan = -1 // the indent of a target-restricted declaration whose nested lines are being skipped
        for (rawLine in text.lines()) {
            if (rawLine.isBlank()) continue
            val indent = rawLine.length - rawLine.trimStart().length
            val line = rawLine.trim()
            if (skipDeeperThan >= 0) {
                if (indent > skipDeeperThan) continue
                skipDeeperThan = -1
            }
            targetsLine.matchEntire(line)?.let { match ->
                val listed = match.groupValues[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (!seenDeclaration && targets.isEmpty()) targets = listed else restrictionPending = listed.toSet() != targets.toSet()
                return@let
            }
            if (line.startsWith("//")) continue
            val commentAt = line.lastIndexOf(" // ")
            if (commentAt < 0) continue // a closing brace
            seenDeclaration = true
            val declaration = line.substring(0, commentAt).trim()
            val signature = line.substring(commentAt + 4).trim()
            if (restrictionPending) {
                restrictionPending = false
                skipDeeperThan = indent
                continue
            }
            val qualifiedName = signature.substringBefore('|')
            when {
                typealiasKeyword.containsMatchIn(declaration) -> classes.getOrPut(qualifiedName) { KlibClass(emptyList(), isTypealias = true) }
                classKeyword.containsMatchIn(declaration) && !enumEntryKeyword.containsMatchIn(declaration) -> {
                    val supertypes = declaration.substringBefore('{').substringAfter(" : ", "").let(::splitTopLevel).map { it.substringBefore('<').trim() }.filter { it.isNotEmpty() }
                    classes.getOrPut(qualifiedName) { KlibClass(supertypes) }
                }
                enumEntryKeyword.containsMatchIn(declaration) -> owner(classes, qualifiedName).members += qualifiedName.substringAfterLast('.')
                constructorKeyword.containsMatchIn(declaration) -> owner(classes, qualifiedName).members += "<init>/${arity(signature)}"
                functionKeyword.containsMatchIn(declaration) -> {
                    val name = qualifiedName.substringAfterLast('.').substringAfterLast('/')
                    val property = qualifiedName.substringBeforeLast('.', "")
                    when {
                        name.startsWith("<get-") -> owner(classes, property).members += listOf(name.accessorName("get"), name.removeSurrounding("<get-", ">"))
                        name.startsWith("<set-") -> owner(classes, property).members += name.accessorName("set")
                        else -> owner(classes, qualifiedName).let { it.members += "$name/${arity(signature)}"; it.overloads.merge("$name/${arity(signature)}", 1, Int::plus) }
                    }
                }
                propertyKeyword.containsMatchIn(declaration) -> owner(classes, qualifiedName).members += qualifiedName.substringAfterLast('.').substringAfterLast('/')
            }
        }
        // A companion's members are reached through the outer class in Java (static methods and constants).
        classes.keys.filter { it.endsWith(COMPANION) }.forEach { companion ->
            classes[companion.removeSuffix(COMPANION)]?.let { outer ->
                outer.members.addAll(classes.getValue(companion).members)
                classes.getValue(companion).overloads.forEach { (member, count) -> outer.overloads.merge(member, count, Int::plus) }
            }
        }
        return KlibApi(targets, classes)
    }

    /** The class a member with [qualifiedName] belongs to; a top-level member belongs to its package's pseudo-class. */
    private fun owner(classes: MutableMap<String, KlibClass>, qualifiedName: String): KlibClass {
        val name = if ('.' in qualifiedName.substringAfter('/')) qualifiedName.substringBeforeLast('.') else qualifiedName.substringBefore('/') + "/*"
        return classes.getOrPut(name) { KlibClass(emptyList()) }
    }

    /** `<get-isActive>` -> `isActive` for a getter, `setActive` for a setter; `<get-name>` -> `getName`. */
    private fun String.accessorName(prefix: String): String {
        val property = substringAfter('-').removeSuffix(">")
        return when {
            prefix == "get" && property.startsWith("is") && property.getOrNull(2)?.isUpperCase() == true -> property
            property.startsWith("is") && property.getOrNull(2)?.isUpperCase() == true -> prefix + property.substring(2)
            else -> prefix + property.replaceFirstChar(Char::uppercaseChar)
        }
    }

    /** The parameter count of a function signature such as `logEvent@Receiver(kotlin.String;android.os.Bundle?){}[0]`. */
    private fun arity(signature: String): Int {
        val parameters = signature.substringAfter('|').substringAfter('(', "").substringBefore(')')
        return if (parameters.isBlank()) 0 else parameters.count { it == ';' } + 1
    }

    /** Splits at the commas outside angle brackets. */
    private fun splitTopLevel(text: String): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        val current = StringBuilder()
        for (char in text) {
            when (char) {
                '<' -> depth++
                '>' -> depth--
            }
            if (char == ',' && depth == 0) {
                parts += current.toString()
                current.clear()
            } else {
                current.append(char)
            }
        }
        parts += current.toString()
        return parts
    }
}
