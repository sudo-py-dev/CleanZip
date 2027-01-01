package com.cleanfolder.app.office

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/**
 * How Excel writes a number. In the file a date is 45291 and 15% is 0.15, and only this makes them readable. What it
 * does not understand stays the plain number, and is never a wrong one.
 */
class NumberLook(
    code: String,
) {
    private val sections = Section.read(code)

    /** [raw] is the number as it is in the file. */
    fun format(
        raw: String,
        isFrom1904: Boolean = false,
    ): String {
        val plain = plain(raw)
        val number = raw.trim().toBigDecimalOrNull() ?: return plain
        // Nobody can write 1E999999999 with all its digits
        if (number.signum() != 0 && number.precision() - number.scale() !in LENGTHS) return plain
        val isBelow = number.signum() < 0
        val section =
            when {
                isBelow && sections.size > 1 -> sections[1]
                number.signum() == 0 && sections.size > 2 -> sections[2]
                else -> sections[0]
            }
        if (!section.isKnown) return plain
        if (section.isDate) return DateLook(section).format(number.toDouble(), isFrom1904) ?: plain
        // The one for numbers below 0 has its own sign
        val hasSign = isBelow && sections.size > 1
        return written(section, if (hasSign) number.abs() else number, plain) ?: plain
    }

    private fun written(
        section: Section,
        value: BigDecimal,
        plain: String,
    ): String? {
        val places = section.marks.filterIsInstance<Mark.Digits>()
        // Digits with words between them, as in a phone number
        if (places.size > 1) return null
        val percents = section.marks.count { it is Mark.Percent }
        val digits =
            places.firstOrNull()?.let { digits(it.marks, value.abs().scaleByPowerOfTen(2 * percents)) ?: return null }
        val body =
            section.marks.joinToString("") {
                when (it) {
                    is Mark.Words -> it.text
                    is Mark.Digits -> digits.orEmpty()
                    is Mark.Time -> ""
                    Mark.Percent -> "%"
                    Mark.Raw -> plain.removePrefix("-")
                }
            }
        val isSomething = Mark.Raw in section.marks || digits.orEmpty().any { it in '1'..'9' }
        return if (value.signum() < 0 && isSomething) "-$body" else body
    }

    private fun digits(
        marks: String,
        value: BigDecimal,
    ): String? {
        val power = marks.indexOfFirst { it == 'E' || it == 'e' }
        if (power >= 0) return withPower(marks.take(power), marks.drop(power + 1), value)
        val whole = marks.substringBefore('.')
        val decimals = marks.substringAfter('.', "").filter { it != ',' }
        // Each comma after the last digit leaves three of them out
        val scaled = value.scaleByPowerOfTen(-3 * marks.takeLastWhile { it == ',' }.length)
        val text = scaled.setScale(decimals.length, RoundingMode.HALF_UP).toPlainString()
        val before = text.substringBefore('.').trimStart('0').padStart(whole.count { it == '0' }, '0')
        val left =
            if (',' in whole.trimEnd(',')) {
                before
                    .reversed()
                    .chunked(3)
                    .joinToString(",")
                    .reversed()
            } else {
                before
            }
        if ('.' !in marks) return left
        // A zero at the end stays only where the format wants it
        val after = text.substringAfter('.', "")
        return left + "." + after.take(after.indices.indexOfLast { after[it] != '0' || decimals[it] == '0' } + 1)
    }

    private fun withPower(
        marks: String,
        power: String,
        value: BigDecimal,
    ): String? {
        val places = marks.substringAfter('.', "").length
        if (marks.count { it in "0#?" } - places != 1) return null
        val rounded = value.round(MathContext(places + 1, RoundingMode.HALF_UP))
        val by = if (rounded.signum() == 0) 0 else rounded.precision() - rounded.scale() - 1
        val head = rounded.scaleByPowerOfTen(-by).setScale(places, RoundingMode.HALF_UP).toPlainString()
        val sign =
            if (by < 0) {
                "-"
            } else if (power.startsWith("+")) {
                "+"
            } else {
                ""
            }
        return head + "E" + sign + abs(by).toString().padStart(power.count { it == '0' }, '0')
    }

    companion object {
        private val LENGTHS = -320..310
        private val READABLE = -8..21

        /** More digits than this are only noise, as in 0.1 + 0.2. */
        private const val TRUE_DIGITS = 15

        /** Each file may use them without writing them down. */
        private val USUAL =
            mapOf(
                1 to "0",
                2 to "0.00",
                3 to "#,##0",
                4 to "#,##0.00",
                9 to "0%",
                10 to "0.00%",
                11 to "0.00E+00",
                15 to "d-mmm-yy",
                16 to "d-mmm",
                17 to "mmm-yy",
                18 to "h:mm AM/PM",
                19 to "h:mm:ss AM/PM",
                20 to "h:mm",
                21 to "h:mm:ss",
                37 to "#,##0;(#,##0)",
                38 to "#,##0;(#,##0)",
                39 to "#,##0.00;(#,##0.00)",
                40 to "#,##0.00;(#,##0.00)",
                45 to "mm:ss",
                46 to "[h]:mm:ss",
                47 to "mm:ss.0",
            )

        /** Null: the plain number. */
        fun of(
            id: Int,
            own: Map<Int, String>,
            locale: Locale = Locale.getDefault(),
        ): NumberLook? {
            val code =
                own[id] ?: when (id) {
                    // These two follow the country of the person
                    14 -> DateLook.usual(locale)
                    22 -> DateLook.usual(locale) + " h:mm"
                    else -> USUAL[id]
                }
            return code?.takeUnless { it.equals("General", ignoreCase = true) || it == "@" }?.let(::NumberLook)
        }

        fun plain(raw: String): String {
            val number = raw.trim().toBigDecimalOrNull() ?: return raw
            val rounded = number.round(MathContext(TRUE_DIGITS)).stripTrailingZeros()
            if (rounded.signum() == 0) return "0"
            val isReadable = rounded.precision() - rounded.scale() in READABLE
            return if (isReadable) rounded.toPlainString() else rounded.toString()
        }
    }
}
