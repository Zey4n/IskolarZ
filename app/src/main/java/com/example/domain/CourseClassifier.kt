package com.example.domain

/**
 * Pure-Kotlin course classification and natural-sort helpers without substring false positives.
 */
object CourseClassifier {

    private val NSTP_REGEX = Regex("""^(NSTP|CWTS|LTS|ROTC)([\s\-]|\d|$)""", RegexOption.IGNORE_CASE)
    private val PE_REGEX = Regex("""^(PE|P\.E\.?|PATH\s*FIT)([\s\-]|\d|$)""", RegexOption.IGNORE_CASE)
    private val GE_SLOT_REGEX = Regex("""^GE([\s\-]|\d|$)""", RegexOption.IGNORE_CASE)
    private val CMSC_REGEX = Regex("""^(CMSC|CMCS)([\s\-]|\d|$)""", RegexOption.IGNORE_CASE)
    private val MATH_10_REGEX = Regex("""^MATH\s*10($|\s)""", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val PREFIX_REGEX = Regex("""^([A-Za-z.]+(?:\s+[A-Za-z.]+)*)""")
    private val NUMBER_PAIR_REGEX = Regex("""(\d+)(?:\.(\d+))?""")

    private val GE_PREFIXES = setOf(
        "WIKA", "COMM", "KAS", "ETHICS", "STS", "PHILARTS",
        "SAS", "SCIENCE", "NATSCI", "NATURAL", "ARTS", "PI"
    )

    fun normalizeCode(code: String): String = code.trim().uppercase()

    fun coursePrefix(courseCode: String): String {
        val norm = normalizeCode(courseCode)
        val match = PREFIX_REGEX.find(norm)
        val rawPrefix = match?.groupValues?.get(1)?.trim() ?: norm
        return rawPrefix.replace(".", "").replace(MULTI_SPACE_REGEX, " ")
    }

    /**
     * Parses numeric course parts as (major, minor) so e.g. 128.2 sorts before 128.10.
     * Supports basic Roman numerals (I..IV) when no Arabic digits are present.
     */
    fun courseNumberKey(courseCode: String): Pair<Int, Int> {
        val norm = normalizeCode(courseCode)
        val match = NUMBER_PAIR_REGEX.find(norm)
        if (match != null) {
            val major = match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
            val minor = match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: -1
            return major to minor
        }
        val lastToken = norm.split(MULTI_SPACE_REGEX).lastOrNull().orEmpty()
        val roman = when (lastToken) {
            "I" -> 1
            "II" -> 2
            "III" -> 3
            "IV" -> 4
            "V" -> 5
            else -> Int.MAX_VALUE
        }
        return roman to -1
    }

    fun courseNumber(courseCode: String): Double {
        val (major, minor) = courseNumberKey(courseCode)
        if (major == Int.MAX_VALUE) return Double.MAX_VALUE
        return if (minor >= 0) major + minor / 100.0 else major.toDouble()
    }

    fun canonicalGeCode(code: String): String {
        val norm = normalizeCode(code)
            .replace(".", "")
            .replace(MULTI_SPACE_REGEX, " ")
        return when (norm) {
            "NATSCI II", "NAT SCI II", "NATSCI 2", "NAT SCI 2", "NATURAL SCIENCE 2" ->
                "NATURAL SCIENCE II"
            "NATSCI I", "NAT SCI I", "NATSCI 1", "NAT SCI 1", "NATURAL SCIENCE 1" ->
                "NATURAL SCIENCE I"
            else -> norm
        }
    }

    fun isNstpCourse(courseCode: String): Boolean =
        NSTP_REGEX.containsMatchIn(courseCode.trim())

    fun isPeCourse(courseCode: String): Boolean =
        PE_REGEX.containsMatchIn(courseCode.trim())

    fun isPeOrNstpCourse(courseCode: String): Boolean =
        isPeCourse(courseCode) || isNstpCourse(courseCode)

    fun isGeCourse(courseCode: String, knownGeCodes: Set<String> = emptySet()): Boolean {
        val trimmed = courseCode.trim()
        if (GE_SLOT_REGEX.containsMatchIn(trimmed)) return true
        val canonical = canonicalGeCode(trimmed)
        if (canonical in knownGeCodes) return true
        return knownGeCodes.any { canonicalGeCode(it) == canonical }
    }

    /**
     * Semestral table priority:
     * 1. CMSC majors
     * 2. Other majors (Math, Stat, Chem, Physics, HI, electives, etc.)
     * 3. GEs & PI 100
     * 4. PE
     * 5. NSTP
     */
    fun getSortCategory(
        courseCode: String,
        isPEorNSTP: Boolean = false,
        isGE: Boolean = false
    ): Int {
        val code = normalizeCode(courseCode)
        return when {
            CMSC_REGEX.containsMatchIn(code) -> 1
            isNstpCourse(code) -> 5
            isPeCourse(code) -> 4
            isPEorNSTP -> 4
            isGE -> 3
            MATH_10_REGEX.containsMatchIn(code) || GE_SLOT_REGEX.containsMatchIn(code) -> 3
            GE_PREFIXES.any { prefix ->
                code == prefix || code.startsWith("$prefix ") || code.startsWith("$prefix-") || code.startsWith("$prefix\t")
            } -> 3
            else -> 2
        }
    }
}
