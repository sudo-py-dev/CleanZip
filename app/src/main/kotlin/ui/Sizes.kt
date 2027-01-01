package com.cleanfolder.app.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.cleanfolder.app.R
import java.text.NumberFormat

private const val THOUSAND = 1_000.0

/** 14.2 GB, counted in thousands as Android's own settings do. It stays on one line, and in Hebrew from left to right. */
fun Resources.sizeText(bytes: Long): String {
    val units = listOf(R.string.bytes, R.string.kilobytes, R.string.megabytes, R.string.gigabytes)
    val steps = generateSequence(bytes.toDouble()) { it / THOUSAND }.take(units.size).toList()
    // 999.96 would be written as 1,000
    val level = steps.indexOfFirst { it < THOUSAND - 0.5 }.takeIf { it >= 0 } ?: units.lastIndex
    val number = NumberFormat.getInstance(configuration.locales[0])
    number.maximumFractionDigits = if (level < 2 || steps[level] >= 100) 0 else 1
    return together(getString(units[level], number.format(steps[level])).replace(' ', '\u00A0'))
}

/** A number, a name or a way through folders inside a sentence. Without it, it jumps to the wrong side in Hebrew. */
fun together(text: String) = "\u2068${text.filterNot { it in turning }}\u2069"

/** Signs that turn the letters behind them around. With them "photo gpj.apk" looks like "photo kpa.jpg". */
private val turning = ('\u202A'..'\u202E') + ('\u2066'..'\u2069')

/** 12/29/26 5:56 PM, in the way that the person chose in Android. Empty when nobody knows it. */
@Composable
fun dateText(time: Long): String {
    val context = LocalContext.current
    return remember(time, context) {
        if (time <= 0) return@remember ""
        val day = DateFormat.getDateFormat(context).format(time)
        together("$day ${DateFormat.getTimeFormat(context).format(time)}")
    }
}

/** 18.4, and from 100 on 212. In the way of the language. */
@Composable
fun numberText(
    number: Float,
    isWhole: Boolean,
): String {
    val language = LocalResources.current.configuration.locales[0]
    val format = remember(language) { NumberFormat.getInstance(language) }
    val digits = if (isWhole || number >= 100) 0 else 1
    format.maximumFractionDigits = digits
    format.minimumFractionDigits = digits
    return format.format(number)
}

@Composable
fun sizeText(bytes: Long): String = LocalResources.current.sizeText(bytes)
