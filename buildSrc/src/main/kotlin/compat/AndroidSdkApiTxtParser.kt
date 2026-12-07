package compat

/**
 * Parses Metalava signature files (`// Signature format: 3.0`) as published in the firebase-android-sdk repository
 * (`<module>/api.txt`). Only public and protected members are kept.
 */
object AndroidSdkApiTxtParser {

    private val classHeader = Regex(
        """^\s*(?:@[\w.]+(?:\([^)]*\))?\s+)*(public|protected|private)?\s*((?:(?:abstract|final|static|sealed|open|default)\s+)*)(class|interface|enum|@interface|annotation)\s+([\w.]+)(?:<.*?>)?(.*)\{\s*$""",
    )
    private val annotation = Regex("""@[\w.]+(?:\([^)]*\))?\s*""")

    fun parse(text: String): List<ApiClass> {
        val classes = mutableListOf<ApiClass>()
        var currentPackage = ""
        var currentClass: String? = null
        var currentDeprecated = false
        var currentTypeVariables = emptyMap<String, String>()
        var members = mutableListOf<ApiMember>()

        fun flush() {
            // a Kotlin `property` line and the explicit getter `method` line describe the same member
            currentClass?.let { classes += ApiClass(it, members.distinctBy { Triple(it.kind, it.name, it.parameters) }, currentDeprecated) }
            currentClass = null
            members = mutableListOf()
        }

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("//")) continue
            if (line.startsWith("package ")) {
                currentPackage = line.removePrefix("package ").substringBefore(' ').substringBefore('{').trim()
                continue
            }
            val header = classHeader.find(line)
            if (header != null && !line.startsWith("method") && !line.startsWith("ctor") && !line.startsWith("field") && !line.startsWith("property")) {
                flush()
                val visibility = header.groupValues[1]
                if (visibility == "private") continue
                val name = header.groupValues[4]
                currentClass = "$currentPackage." + name.replace('.', '$')
                currentDeprecated = line.contains("@Deprecated")
                currentTypeVariables = Regex("""\b(?:class|interface|enum|@interface|annotation)\s+${Regex.escape(name)}""").find(line)
                    ?.let { parseTypeVariables(line.substring(it.range.last + 1).trim()) }.orEmpty()
                continue
            }
            if (line == "}") {
                if (currentClass != null) flush()
                continue
            }
            val className = currentClass ?: continue
            parseMember(line, className, currentTypeVariables)?.let { members += it }
        }
        flush()
        return classes
    }

    private fun parseMember(line: String, className: String, classTypeVariables: Map<String, String>): ApiMember? {
        val deprecated = line.contains("@Deprecated")
        val kind = line.substringBefore(' ')
        var rest = line.substringAfter(' ').removeSuffix(";").trim()
        rest = annotation.replace(rest, "")
        val words = rest.split(Regex("\\s+"), limit = 2)
        val visibility = words[0]
        if (visibility != "public" && visibility != "protected") return null
        rest = words.getOrElse(1) { "" }
        var isStatic = false
        var isFinal = false
        var isSuspend = false
        while (true) {
            val modifier = rest.substringBefore(' ')
            if (modifier in setOf("static", "final", "abstract", "default", "synchronized", "native", "open", "inline", "operator", "infix", "suspend")) {
                if (modifier == "static") isStatic = true
                if (modifier == "final") isFinal = true
                if (modifier == "suspend") isSuspend = true
                rest = rest.substringAfter(' ').trim()
            } else {
                break
            }
        }
        // generic method type parameters, e.g. "<T> T foo(...)"
        var typeVariables = classTypeVariables
        if (rest.startsWith("<")) {
            val length = TypeNames.stripGenericsPrefixLength(rest)
            typeVariables = typeVariables + parseTypeVariables(rest.substring(0, length), typeVariables)
            rest = rest.substring(length).trim()
        }
        return when (kind) {
            "ctor" -> {
                val params = parseParameters(rest.substringAfter('(').substringBeforeLast(')'))
                ApiMember(ApiMember.Kind.CONSTRUCTOR, "<init>", params, null, false, deprecated, typeVariableBounds = typeVariables)
            }
            "method" -> {
                val beforeParen = rest.substringBefore('(')
                val name = beforeParen.substringAfterLast(' ')
                val type = TypeNames.fromApiTxt(beforeParen.substringBeforeLast(' '))
                val params = parseParameters(rest.substringAfter('(').substringBeforeLast(')'))
                ApiMember(ApiMember.Kind.METHOD, name, params, type, isStatic, deprecated, isSuspend = isSuspend, typeVariableBounds = typeVariables)
            }
            "field", "enum_constant" -> {
                val declaration = rest.substringBefore('=').trim()
                val name = declaration.substringAfterLast(' ')
                if (name == "Companion") return null // Kotlin companion holder, not part of the API surface
                val type = TypeNames.fromApiTxt(declaration.substringBeforeLast(' '))
                ApiMember(ApiMember.Kind.FIELD, name, emptyList(), type, isStatic || kind == "enum_constant", deprecated, isFinal = isFinal || kind == "enum_constant", typeVariableBounds = typeVariables)
            }
            "property" -> {
                // Kotlin property: represented by its getter, which the BCV dump also shows.
                val declaration = rest.trim()
                val name = declaration.substringAfterLast(' ')
                val type = TypeNames.fromApiTxt(declaration.substringBeforeLast(' '))
                val getter = if (type == "boolean" && name.startsWith("is")) name else "get" + name.replaceFirstChar { it.uppercase() }
                ApiMember(ApiMember.Kind.METHOD, getter, emptyList(), type, isStatic, deprecated, typeVariableBounds = typeVariables)
            }
            else -> null
        }
    }

    /**
     * The type variables declared by `<T extends Bound<T>, U>` (the text may continue past the closing `>`), each with
     * the erasure the BCV dump shows for it: the first bound, or Object when there is none. A bound that is itself a type
     * variable, of this declaration or of the enclosing class ([outer]), erases to that variable's erasure.
     */
    private fun parseTypeVariables(text: String, outer: Map<String, String> = emptyMap()): Map<String, String> {
        if (!text.startsWith("<")) return emptyMap()
        val declarations = text.substring(1, TypeNames.stripGenericsPrefixLength(text) - 1)
        val bounds = splitTopLevel(declarations).associate { declaration ->
            val name = declaration.substringBefore(' ')
            val bound = declaration.substringAfter(" extends ", "").substringBefore(" & ").trim()
            name to if (bound.isEmpty()) "java.lang.Object" else TypeNames.fromApiTxt(bound)
        }
        fun erasure(bound: String, seen: Set<String>): String = when {
            bound in seen -> "java.lang.Object"
            bound in bounds -> erasure(bounds.getValue(bound), seen + bound)
            bound in outer -> outer.getValue(bound)
            else -> bound
        }
        return bounds.mapValues { (name, bound) -> erasure(bound, setOf(name)) }
    }

    /** Splits on the commas outside angle brackets. */
    private fun splitTopLevel(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val parts = mutableListOf<String>()
        var depth = 0
        val current = StringBuilder()
        for (c in text) {
            when {
                c == '<' -> { depth++; current.append(c) }
                c == '>' -> { depth--; current.append(c) }
                c == ',' && depth == 0 -> { parts += current.toString().trim(); current.clear() }
                else -> current.append(c)
            }
        }
        parts += current.toString().trim()
        return parts
    }

    private fun parseParameters(text: String): List<String> {
        return splitTopLevel(text).map { param ->
            // "Type name", "Type" or "Type name = default" (metalava includes the names, and the defaults, of Kotlin parameters)
            val cleaned = annotation.replace(param.trim(), "").substringBefore(" = ").trim()
            val type = cleaned.split(Regex("\\s+")).let { if (it.size > 1 && !cleaned.endsWith("...") && !cleaned.endsWith("]")) it.dropLast(1).joinToString(" ") else if (it.size > 1 && it.last().none { ch -> ch == '[' || ch == '.' }) it.dropLast(1).joinToString(" ") else cleaned }
            TypeNames.fromApiTxt(type)
        }
    }
}

private fun TypeNames.stripGenericsPrefixLength(text: String): Int {
    var depth = 0
    for ((i, c) in text.withIndex()) {
        if (c == '<') depth++
        if (c == '>') {
            depth--
            if (depth == 0) return i + 1
        }
    }
    return 0
}
