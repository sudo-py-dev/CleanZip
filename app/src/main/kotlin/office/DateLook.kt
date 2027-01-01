package com.cleanfolder.app.office

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

/** Writes the days since 1900 as a date, and a part of a day as the time. */
internal class DateLook(
    private val section: Section,
) {
    private val times = section.marks.filterIsInstance<Mark.Time>().map { it.mark }

    /** So many digits behind the seconds. */
    private val places = times.firstOrNull { it.startsWith(".") }?.let { it.length - 1 } ?: 0

    /** Null: there is no such day. */
    fun format(
        days: Double,
        isFrom1904: Boolean,
    ): String? {
        if (days < 0 || days >= LAST) return null
        val unit = 10.0.pow(places).toLong()
        val ticks = (days * DAY * unit).roundToLong()
        val seconds = Math.floorDiv(ticks, unit)
        val first =
            when {
                isFrom1904 -> LocalDate.of(1904, 1, 1)
                // Excel believes that there was a 29 February in 1900
                days < WRONG_DAY -> LocalDate.of(1899, 12, 31)
                else -> LocalDate.of(1899, 12, 30)
            }
        val moment = first.atStartOfDay().plusSeconds(seconds)
        val order = section.marks.runningFold(-1) { at, mark -> if (mark is Mark.Time) at + 1 else at }.drop(1)
        return section.marks.zip(order).joinToString("") { (mark, at) ->
            when {
                mark is Mark.Words -> mark.text
                mark !is Mark.Time -> ""
                mark.mark.startsWith("[") -> since(mark.mark, seconds)
                mark.mark.startsWith(".") -> "." + Math.floorMod(ticks, unit).toString().padStart(places, '0')
                else -> piece(mark.mark, at, moment)
            }
        }
    }

    /** [h] goes on after 24. */
    private fun since(
        mark: String,
        seconds: Long,
    ): String {
        val unit =
            if (mark[1] == 'h') {
                3_600
            } else if (mark[1] == 'm') {
                60
            } else {
                1
            }
        return (seconds / unit).toString().padStart(mark.length - 2, '0')
    }

    private fun piece(
        mark: String,
        at: Int,
        moment: LocalDateTime,
    ): String {
        val length = mark.length
        val hour = if (times.any { '/' in it }) (moment.hour + 11) % 12 + 1 else moment.hour
        return when {
            '/' in mark -> (if (moment.hour < 12) "AM" else "PM").take(if (length > 3) 2 else 1)
            mark[0] == 'y' -> if (length <= 2) two(moment.year % 100, 2) else moment.year.toString()
            mark[0] == 'd' && length <= 2 -> two(moment.dayOfMonth, length)
            mark[0] == 'd' -> moment.dayOfWeek.getDisplayName(styleOf(length), section.locale)
            mark[0] == 'h' -> two(hour, length)
            mark[0] == 's' -> two(moment.second, length)
            isMinute(at) -> two(moment.minute, length)
            length <= 2 -> two(moment.monthValue, length)
            length == 5 -> moment.month.getDisplayName(TextStyle.FULL, section.locale).take(1)
            else -> moment.month.getDisplayName(styleOf(length), section.locale)
        }
    }

    private fun styleOf(length: Int) = if (length == 3) TextStyle.SHORT else TextStyle.FULL

    private fun two(
        number: Int,
        length: Int,
    ) = number.toString().padStart(if (length > 1) 2 else 1, '0')

    /** An m right after the hours or right before the seconds. All others are months. */
    private fun isMinute(at: Int) =
        times[at].length <= 2 &&
            (
                times.getOrNull(at - 1)?.trim('[')?.startsWith("h") == true ||
                    times.getOrNull(at + 1)?.trim('[')?.startsWith("s") == true
            )

    companion object {
        private const val DAY = 86_400
        private const val WRONG_DAY = 60

        /** The day after the last one of the year 9999. */
        private const val LAST = 2_958_466

        /** The short date of this country, with the whole year. */
        fun usual(locale: Locale): String {
            val pattern =
                DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                    FormatStyle.SHORT,
                    null,
                    IsoChronology.INSTANCE,
                    locale,
                )
            val sign = pattern.firstOrNull { it in "./-" } ?: '/'
            return when {
                pattern.indexOf('y') < pattern.indexOf('M') -> "yyyy${sign}mm${sign}dd"
                pattern.indexOf('d') < pattern.indexOf('M') -> "dd${sign}mm${sign}yyyy"
                else -> "m${sign}d${sign}yyyy"
            }
        }
    }
}
