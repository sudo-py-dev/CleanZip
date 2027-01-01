package com.cleanfolder.app.office

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream

/** A piece of XML with all that is in it. Words have no [name], only a [text]. */
class Tag(
    val name: String,
    private val facts: Map<String, String> = emptyMap(),
    val text: String = "",
) {
    val inside = ArrayList<Tag>()

    /** r:id for what leads to another part of the file, and only id for all other facts. */
    operator fun get(fact: String) = facts[fact]

    /** The first one with each of these names, one in the other. */
    fun at(vararg way: String): Tag? =
        way.fold(this as Tag?) { tag, name -> tag?.inside?.firstOrNull { it.name == name } }

    fun all(name: String) = inside.filter { it.name == name }

    /** Itself, and everything in it, in order. */
    fun deep(): Sequence<Tag> = sequenceOf(this) + inside.asSequence().flatMap { it.deep() }

    val words: String get() = deep().joinToString("") { it.text }

    fun number(fact: String) = facts[fact]?.toFloatOrNull()

    fun whole(fact: String) = facts[fact]?.toIntOrNull()

    /** Word and PowerPoint say yes in some ways, and with no word at all. */
    fun isOn(fact: String = "val") = facts[fact] !in NO

    companion object {
        private val NO = setOf("0", "false", "off", "none")
        private const val LINKS = "/relationships"
        private const val MOST = 1_500_000
        private const val DEEPEST = 400

        /** It loads nothing from outside, because this parser does not know how. */
        fun read(stream: InputStream): Tag {
            val root = Tag("")
            val open = ArrayDeque(listOf(root))
            walk(stream, MOST) { xml, event ->
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (open.size > DEEPEST) throw IOException()
                        val tag = Tag(xml.name, facts(xml))
                        open.last().inside += tag
                        open.addLast(tag)
                    }
                    XmlPullParser.END_TAG -> open.removeLast()
                    XmlPullParser.TEXT -> xml.text?.let { open.last().inside += Tag("", text = it) }
                }
            }
            return root.inside.firstOrNull { it.name.isNotEmpty() } ?: throw IOException()
        }

        fun facts(xml: XmlPullParser): Map<String, String> =
            when (xml.attributeCount) {
                0 -> emptyMap()
                else -> (0 until xml.attributeCount).associate { factName(xml, it) to xml.getAttributeValue(it) }
            }

        private fun factName(
            xml: XmlPullParser,
            at: Int,
        ): String {
            val isLink = xml.getAttributeNamespace(at).orEmpty().endsWith(LINKS)
            return if (isLink) "r:" + xml.getAttributeName(at) else xml.getAttributeName(at)
        }

        /** One event after the other, for what is too long to keep. */
        fun walk(
            stream: InputStream,
            most: Int = Int.MAX_VALUE,
            onEvent: (XmlPullParser, Int) -> Unit,
        ) = try {
            val xml = Xml.newPullParser()
            xml.setInput(stream, null)
            generateSequence(xml.eventType) { xml.next() }
                .takeWhile { it != XmlPullParser.END_DOCUMENT }
                .forEachIndexed { count, event ->
                    if (count > most) throw IOException()
                    onEvent(xml, event)
                }
        } catch (problem: XmlPullParserException) {
            throw IOException(problem)
        }
    }
}
