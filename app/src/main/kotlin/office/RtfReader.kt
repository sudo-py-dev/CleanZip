package com.cleanfolder.app.office

import com.cleanfolder.app.office.RtfOrders.CHARSETS
import com.cleanfolder.app.office.RtfOrders.Goal
import com.cleanfolder.app.office.RtfOrders.SHIFTS
import com.cleanfolder.app.office.RtfOrders.SIGNS
import com.cleanfolder.app.office.RtfOrders.goals
import com.cleanfolder.app.office.RtfOrders.lettersOf
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

/** Reads an RTF. Groups lie in each other, and each one gives back how the letters looked before it. */
internal class RtfReader(
    raw: ByteArray,
) {
    private val scan = RtfScan(raw)
    private val page = RtfPage()
    private val fonts = HashMap<Int, Charset>()
    private val colors = ArrayList<Int?>()
    private val shots = ArrayList<ByteArray>()
    private var usual = Charset.forName("windows-1252") // why: the file says it once

    private data class State(
        val goal: Goal = Goal.PAGE,
        val ink: Ink = Ink(),
        val font: Int = 0,
        /** So many letters stand for one with a number, for who does not know it. */
        val spare: Int = 1,
    )

    private val groups = ArrayDeque<State>()
    private var now = State() // why: each order changes it
    private var skips = 0 // why: it counts the letters that are left out
    private var rgb = 0 // why: a color comes in three orders
    private var hasColor = false // why: the first one is often empty, and means the usual one
    private val bytes = ByteArrayOutputStream()
    private val aside = StringBuilder()
    private val picture = StringBuilder()
    private var taken = 0 // why: all pictures together have a limit

    fun read(): Pair<Story, Shots> {
        scan.pieces().takeWhile { !page.isFull }.forEach { piece ->
            if (piece !is RtfScan.Piece.Letter) flush()
            when (piece) {
                RtfScan.Piece.Open -> if (groups.size < DEEPEST) groups.addLast(now)
                RtfScan.Piece.Close -> leave()
                is RtfScan.Piece.Letter -> letter(piece.byte)
                is RtfScan.Piece.Order -> order(piece.name, piece.number)
            }
        }
        flush()
        return page.end() to Shots { way -> way.toIntOrNull()?.let(shots::getOrNull) }
    }

    private fun leave() {
        val last = now
        now = groups.removeLastOrNull() ?: return
        if (last.goal == now.goal) return
        when (last.goal) {
            Goal.LINK -> page.link = LINK.find(aside)?.groupValues?.get(1)
            Goal.MARK ->
                page.mark =
                    aside
                        .toString()
                        .trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let(WordNumbers::bulletOf)
            Goal.PICTURE -> keepPicture()
            else -> Unit
        }
        aside.clear()
    }

    private fun letter(byte: Byte) {
        if (skips > 0) {
            skips--
            return
        }
        when (now.goal) {
            Goal.PICTURE -> if (picture.length < BIGGEST * 2) picture.append(byte.toInt().toChar())
            Goal.COLORS -> if (byte.toInt() == ';'.code) endColor()
            Goal.SKIPPED, Goal.FONTS -> Unit
            else -> bytes.write(byte.toInt())
        }
    }

    private fun flush() {
        if (bytes.size() == 0) return
        say(String(bytes.toByteArray(), fonts[now.font] ?: usual))
        bytes.reset()
    }

    private fun say(text: String) {
        when (now.goal) {
            Goal.PAGE -> page.add(text, now.ink)
            Goal.LINK, Goal.MARK -> aside.append(text)
            else -> Unit
        }
    }

    private fun endColor() {
        colors += if (hasColor) rgb or OPAQUE else null
        rgb = 0
        hasColor = false
    }

    private fun keepPicture() {
        val hex = picture.filter { it.isLetterOrDigit() }.chunked(2)
        picture.clear()
        if (hex.size < SMALLEST || taken + hex.size > BIGGEST) return
        val whole = ByteArray(hex.size) { (hex[it].toIntOrNull(16) ?: 0).toByte() }
        taken += whole.size
        shots += whole
        page.show("${shots.lastIndex}")
    }

    private fun order(
        name: String,
        number: Int?,
    ) {
        goals[name]?.let { now = now.copy(goal = if (now.goal == Goal.SKIPPED) Goal.SKIPPED else it) }
        when (name) {
            "*" -> now = now.copy(goal = Goal.SKIPPED)
            "fldinst", "shppict" -> back(if (name == "fldinst") Goal.LINK else Goal.PAGE)
            "bin" -> scan.skip(number ?: 0)
            "ansicpg" -> number?.let(::lettersOf)?.let { usual = it }
            "f" -> now = now.copy(font = number ?: 0)
            "fcharset" -> if (now.goal == Goal.FONTS) CHARSETS[number]?.let(::lettersOf)?.let { fonts[now.font] = it }
            "red", "green", "blue" -> {
                hasColor = true
                rgb = rgb or ((number ?: 0) shl SHIFTS.getValue(name))
            }
            "uc" -> now = now.copy(spare = number ?: 1)
            "u" -> {
                say((number ?: 0).toChar().toString())
                skips = now.spare
            }
            else -> if (now.goal == Goal.PAGE || now.goal == Goal.MARK) look(name, number)
        }
    }

    /** These may be read although a * says that not everybody knows them. */
    private fun back(goal: Goal) {
        if (groups.lastOrNull()?.goal != Goal.SKIPPED) now = now.copy(goal = goal)
    }

    private fun look(
        name: String,
        number: Int?,
    ) {
        val ink = now.ink
        val isOn = number != 0
        val new =
            when (name) {
                "b" -> ink.copy(isBold = isOn)
                "i" -> ink.copy(isItalic = isOn)
                "ul" -> ink.copy(isUnderlined = isOn)
                "ulnone" -> ink.copy(isUnderlined = false)
                "strike" -> ink.copy(isStruck = isOn)
                "super" -> ink.copy(raise = 1)
                "sub" -> ink.copy(raise = -1)
                "nosupersub" -> ink.copy(raise = 0)
                "fs" -> ink.copy(size = (number ?: USUAL) / USUAL.toFloat())
                "cf" -> ink.copy(color = colors.getOrNull(number ?: 0))
                "highlight", "cb" -> ink.copy(back = colors.getOrNull(number ?: 0))
                "plain" -> Ink()
                else -> null
            }
        if (new != null) {
            now = now.copy(ink = new)
        } else {
            SIGNS[name]?.let(::say) ?: if (now.goal == Goal.PAGE) page.order(name, number) else Unit
        }
    }

    private companion object {
        const val DEEPEST = 1_000
        const val USUAL = 24
        const val SMALLEST = 16
        const val BIGGEST = 30_000_000
        const val OPAQUE = 0xFF000000.toInt()
        val LINK = Regex("HYPERLINK\\s+\"([^\"]+)\"")
    }
}
