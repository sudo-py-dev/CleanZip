package com.cleanfolder.app.office

/** Counts the lines of the lists in a Word file, because the file has no numbers in it, only how to count. */
class WordNumbers(
    tree: Tag?,
) {
    private val shapes = tree?.all("abstractNum").orEmpty().associateBy { it["abstractNumId"] }
    private val lists = tree?.all("num").orEmpty().associateBy { it["numId"] }
    private val counts = HashMap<String, IntArray>()

    /** What stands before the next line of this [list]. Null: it has no mark. */
    fun next(
        list: String,
        depth: Int,
    ): String? {
        val num = lists[list] ?: return null
        val shape = num.at("abstractNumId")?.get("val")
        val level = levelOf(shape, depth) ?: return null
        val kind = level.at("numFmt")?.get("val")
        if (kind == "none") return null
        val text = level.at("lvlText")?.get("val").orEmpty()
        if (kind == "bullet") return bulletOf(text)
        // Two lists with the same shape go on counting, until one says where it begins
        val own = num.all("lvlOverride").any { it.at("startOverride") != null }
        val count = counts.getOrPut(if (own) "own $list" else "of $shape") { IntArray(DEPTHS) }
        count[depth] = if (count[depth] == 0) level.at("start")?.whole("val") ?: 1 else count[depth] + 1
        count.fill(0, depth + 1)
        return PLACE
            .replace(text) { found ->
                val at = found.groupValues[1].toInt() - 1
                val format = levelOf(shape, at)?.at("numFmt")?.get("val")
                numberAs(format, count.getOrElse(at) { 1 }.coerceAtLeast(1))
            }.takeIf { it.isNotBlank() }
    }

    private fun levelOf(
        shape: String?,
        depth: Int,
    ): Tag? = shapes[shape]?.all("lvl")?.firstOrNull { it.whole("ilvl") == depth }

    companion object {
        const val DEPTHS = 9
        const val BULLET = "\u2022"
        private const val RING = "\u25E6"
        private const val LETTERS = 26
        private val PLACE = Regex("%([1-9])")
        private val ROMAN =
            listOf(
                1000 to "m",
                900 to "cm",
                500 to "d",
                400 to "cd",
                100 to "c",
                90 to "xc",
                50 to "l",
                40 to "xl",
                10 to "x",
                9 to "ix",
                5 to "v",
                4 to "iv",
                1 to "i",
            )
        private val HEBREW = listOf("", "א", "ב", "ג", "ד", "ה", "ו", "ז", "ח", "ט")
        private val TENS = listOf("", "י", "כ", "ל", "מ", "נ", "ס", "ע", "פ", "צ")

        /** Word takes it from fonts for signs, and no phone has them. */
        fun bulletOf(text: String): String {
            val sign = text.firstOrNull() ?: return BULLET
            return when {
                sign == 'o' -> RING
                sign.category == CharCategory.PRIVATE_USE -> BULLET
                else -> text
            }
        }

        fun numberAs(
            format: String?,
            number: Int,
        ): String =
            when (format) {
                "lowerLetter" -> letters(number)
                "upperLetter" -> letters(number).uppercase()
                "lowerRoman" -> roman(number)
                "upperRoman" -> roman(number).uppercase()
                "decimalZero" -> number.toString().padStart(2, '0')
                "hebrew1", "hebrew2" -> hebrew(number)
                else -> number.toString()
            }

        /** After z comes aa. */
        private fun letters(number: Int) =
            ('a' + (number - 1) % LETTERS).toString().repeat(((number - 1) / LETTERS + 1).coerceAtMost(LETTERS))

        private fun roman(number: Int): String {
            val (value, sign) = ROMAN.firstOrNull { it.first <= number } ?: return ""
            return if (number > 4_000) number.toString() else sign + roman(number - value)
        }

        private fun hebrew(number: Int) =
            when {
                number == 15 -> "טו"
                number == 16 -> "טז"
                number < 100 -> TENS[number / 10] + HEBREW[number % 10]
                else -> number.toString()
            }
    }
}
