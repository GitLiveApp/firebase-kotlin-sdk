package compat

/**
 * Checks that every Android SDK member a module's `api/android-sdk-compat.txt` counts as available (`OK`, `MAP`) or declares
 * with a deprecation is visible to common code, that is, present in the module's klib ABI dump (`api/<module>.klib.api`, the
 * surface shared by every non-JVM target), under the same class or an inherited one.
 *
 * The report is produced from the Android compilation, which also sees the Android header stubs. A member only the Android
 * (and JVM) side declares would count as available there while a call from common code fails to resolve; this check is the
 * guard against that.
 */
object CommonSourceCompat {

    /** An available or deprecated member of [className] the klib dump does not have; [reason] is set when the class itself is absent. */
    data class Missing(val className: String, val status: String, val member: String, val reason: String = "") {
        override fun toString(): String = "$status  $className :: $member" + if (reason.isEmpty()) "" else "  ($reason)"
    }

    private const val TASK = "com.google.android.gms.tasks/Task"

    /** `Task` is a typealias of the JS SDK's promise-like type on some targets; its Java members come from the alias target. */
    private val taskMembers = setOf(
        "isComplete", "isSuccessful", "isCanceled", "getResult", "getException", "addOnSuccessListener", "addOnFailureListener",
        "addOnCompleteListener", "addOnCanceledListener", "continueWith", "continueWithTask", "onSuccessTask", "result", "exception",
    )
    private val reportMember = Regex("""^ {2}(OK|MAP|MISS|OMIT|SKIP|HIDE|PLAT|UNAV)\s+(.*)$""")
    private val renderedMember = Regex("""^(?:(\S+)\s+)?([\w$<>]+)(?:\((.*)\))?$""")
    private val deprecatedNote = "[deprecated:"

    fun check(report: String, api: KlibApiParser.KlibApi): List<Missing> {
        val missing = mutableListOf<Missing>()
        var className = ""
        for (line in report.lines()) {
            if (line.startsWith("#") || line.isBlank()) continue
            if (!line.startsWith(" ")) {
                className = line.trim().substringBefore(' ')
                continue
            }
            val (status, rendered) = reportMember.matchEntire(line)?.destructured ?: continue
            if (status == "MISS" || status == "HIDE") continue
            if (status != "OK" && status != "MAP" && deprecatedNote !in rendered) continue
            val member = rendered.replace(Regex("""\s+\[.*$"""), "")
            val (returnType, name, parameters) = renderedMember.matchEntire(member.replace("static ", ""))?.destructured ?: continue
            val isConstructor = returnType.isEmpty() && member.contains('(')
            val isField = !member.contains('(')
            val arity = if (isField || parameters.isBlank()) 0 else splitTopLevel(parameters).size
            var klibName = klibName(className)
            val facade = klibName.endsWith("Kt") && klibName !in api.classes
            if (facade) klibName = klibName.substringBefore('/') + "/*"
            val members = api.membersOf(klibName)
            if (members == null) {
                missing += Missing(className, status, member, "class not in the klib dump")
                continue
            }
            if (api.isTypealias(klibName)) continue
            val isTask = api.extends(klibName, TASK)
            val visible = when {
                isConstructor -> "<init>/$arity" in members
                isField -> name in members || "get${name.replaceFirstChar(Char::uppercaseChar)}" in members || name == "INSTANCE" || (isTask && name in taskMembers)
                else -> functionVisible(name, arity, members, facade, isTask)
            }
            if (!visible) missing += Missing(className, status, member)
        }
        return missing
    }

    private fun functionVisible(name: String, arity: Int, members: Set<String>, facade: Boolean, isTask: Boolean): Boolean {
        if ("$name/$arity" in members || (isTask && name in taskMembers)) return true
        // A top-level extension's receiver is the first parameter of the JVM facade's static method.
        if (facade && arity > 0 && "$name/${arity - 1}" in members) return true
        if (facade && arity == 1 && name.startsWith("get") && propertyNames(name.removePrefix("get")).any { it in members }) return true
        // Kotlin property accessors: getFoo()/isFoo() read a property, setFoo(x) writes one.
        if (arity == 0 && name.startsWith("get") && (propertyNames(name.removePrefix("get")).any { it in members } || name in members)) return true
        if (arity == 1 && name.startsWith("set") && propertyNames(name.removePrefix("set")).any { "set${it.replaceFirstChar(Char::uppercaseChar)}" in members }) return true
        // An annotation parameter, an `is` property or a property of the same name.
        return arity == 0 && name in members
    }

    /**
     * The Kotlin property names a Java accessor suffix can come from: `Name` -> `name`; `IOSBundle` -> `iOSBundle` (a
     * property with that exact name) or `iosBundle` (the name Kotlin gives a `getIOSBundle()` seen from Java).
     */
    private fun propertyNames(suffix: String): Set<String> {
        if (suffix.isEmpty()) return emptySet()
        val upper = suffix.takeWhile(Char::isUpperCase)
        val kotlinStyle = when {
            upper.length <= 1 -> suffix.replaceFirstChar(Char::lowercaseChar)
            upper.length == suffix.length -> suffix.lowercase()
            else -> suffix.substring(0, upper.length - 1).lowercase() + suffix.substring(upper.length - 1)
        }
        return setOf(suffix.replaceFirstChar(Char::lowercaseChar), kotlinStyle)
    }

    /** `com.google.firebase.firestore.Query.Direction` -> `com.google.firebase.firestore/Query.Direction`; the package is the lower-case prefix. */
    private fun klibName(javaName: String): String {
        val parts = javaName.split('.')
        val packageSize = parts.indexOfFirst { it.first().isUpperCase() }.takeIf { it >= 0 } ?: parts.size
        return parts.take(packageSize).joinToString(".") + "/" + parts.drop(packageSize).joinToString(".")
    }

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
        return parts.filter { it.isNotBlank() }
    }
}
