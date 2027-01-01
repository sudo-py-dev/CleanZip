package com.cleanfolder.app.office

/** The words of a shape. What they do not say themselves, their shape says, then the layout, and then the master. */
internal class SlideWords(
    private val layers: SlideLayers,
    private val fills: SlideFills,
    private val links: Map<String, Parcel.Link>,
) {
    fun of(
        body: Tag,
        shape: Tag,
        under: List<Tag>,
        /** On the cells of a table this comes before the usual color. */
        color: Int? = null,
        isBold: Boolean? = null,
    ): Writing? {
        val frames = (listOf(body) + under.mapNotNull { it.at("txBody") }).mapNotNull { it.at("bodyPr") }
        val near = body.at("lstStyle")
        val far =
            under.mapNotNull { it.at("txBody", "lstStyle") } + listOfNotNull(layers.styleFor(shape), layers.usual)
        val smaller = frames.first().at("normAutofit")
        val own = Own(color ?: fills.color(shape.at("style", "fontRef")), isBold)
        val reader = Lines(near, far, own, (smaller?.number("fontScale") ?: WHOLE) / WHOLE)
        val lines = body.all("p").map(reader::read)
        if (lines.all { line -> line.bits.all { it.text.isBlank() } }) return null
        val space = { name: String, usual: Float ->
            frames.firstNotNullOfOrNull { it.number(name) }?.div(WordReader.EMU) ?: usual
        }
        val stands = frames.firstNotNullOfOrNull { it["anchor"] }
        return Writing(
            lines,
            if (stands == "ctr") {
                Side.CENTER
            } else if (stands == "b") {
                Side.END
            } else {
                Side.START
            },
            Writing.Space(space("lIns", 7.2f), space("tIns", 3.6f), space("rIns", 7.2f), space("bIns", 3.6f)),
            frames.firstNotNullOfOrNull { it["wrap"] } != "none",
        )
    }

    private class Own(
        val color: Int?,
        val isBold: Boolean?,
    )

    private inner class Lines(
        private val near: Tag?,
        private val far: List<Tag>,
        private val own: Own,
        private val smaller: Float,
    ) {
        private val counts = IntArray(LEVELS)

        fun read(line: Tag): SlideLine {
            val facts = line.at("pPr")
            val level = (facts?.whole("lvl") ?: 0).coerceIn(0, LEVELS - 1)
            val name = "lvl${level + 1}pPr"
            val nearer = listOfNotNull(facts, near?.at(name))
            val all = nearer + far.mapNotNull { it.at(name) }
            val inks = Inks(nearer.mapNotNull { it.at("defRPr") }, all.drop(nearer.size).mapNotNull { it.at("defRPr") })
            val bits = line.inside.mapNotNull { bit(it, inks) }
            val isEmpty = bits.all { it.text.isBlank() }
            val mark = if (isEmpty) null else mark(all, level)
            val size = bits.firstOrNull()?.ink?.size ?: inks.of(line.at("endParaRPr")).size
            val points = { fact: String -> (all.firstNotNullOfOrNull { it.number(fact) } ?: 0f) / WordReader.EMU }
            return SlideLine(
                // An empty line is as high as its letters would be
                if (bits.isEmpty()) listOf(Bit("", Ink(size = size))) else joined(bits),
                mark,
                points("marL"),
                points("indent"),
                SIDES[all.firstNotNullOfOrNull { it["algn"] }] ?: Side.START,
                all.firstOrNull { it["rtl"] != null }?.isOn("rtl"),
                space(all.firstNotNullOfOrNull { it.at("spcBef") }, size),
                all.firstNotNullOfOrNull { it.at("lnSpc", "spcPct") }?.number("val")?.div(WHOLE) ?: 1f,
            )
        }

        private fun space(
            tag: Tag?,
            size: Float,
        ) = tag?.at("spcPts")?.number("val")?.div(HUNDRED)
            ?: tag?.at("spcPct")?.number("val")?.let { it / WHOLE * size }
            ?: 0f

        private fun mark(
            all: List<Tag>,
            level: Int,
        ): String? {
            val tag = all.firstNotNullOfOrNull { one -> one.inside.firstOrNull { it.name in MARKS } }
            if (tag?.name != "buAutoNum") counts.fill(0, level)
            return when (tag?.name) {
                "buChar" -> WordNumbers.bulletOf(tag["char"].orEmpty())
                "buBlip" -> WordNumbers.BULLET
                "buAutoNum" -> {
                    counts[level] = if (counts[level] == 0) tag.whole("startAt") ?: 1 else counts[level] + 1
                    val type = tag["type"].orEmpty()
                    val format = FORMATS.entries.firstOrNull { type.startsWith(it.key) }?.value
                    val number = WordNumbers.numberAs(format, counts[level])
                    if (type.endsWith("ParenBoth")) {
                        "($number)"
                    } else if (type.endsWith("ParenR")) {
                        "$number)"
                    } else {
                        "$number."
                    }
                }
                else -> null
            }
        }

        private fun bit(
            tag: Tag,
            inks: Inks,
        ): Bit? {
            val text =
                when {
                    tag.name == "br" -> "\n"
                    tag["type"] == "slidenum" -> "${layers.number}"
                    tag.name in RUNS -> tag.at("t")?.words
                    else -> null
                }
            return text?.let { Bit(it, inks.of(tag.at("rPr"))) }
        }

        private inner class Inks(
            private val near: List<Tag>,
            private val far: List<Tag>,
        ) {
            fun of(run: Tag?): Ink {
                val first = listOfNotNull(run) + near
                val all = first + far
                val yes = { fact: String -> all.firstOrNull { it[fact] != null }?.isOn(fact) ?: false }
                val link =
                    run
                        ?.at("hlinkClick")
                        ?.get("r:id")
                        ?.let(links::get)
                        ?.takeIf { it.isOutside }
                        ?.way
                val color =
                    first.firstNotNullOfOrNull { fills.color(it.at("solidFill")) }
                        ?: own.color
                        ?: far.firstNotNullOfOrNull { fills.color(it.at("solidFill")) }
                val raise = all.firstNotNullOfOrNull { it.number("baseline") } ?: 0f
                return Ink(
                    first.firstOrNull { it["b"] != null }?.isOn("b") ?: own.isBold ?: yes("b"),
                    yes("i"),
                    yes("u") || link != null,
                    all.firstNotNullOfOrNull { it["strike"] }.let { it != null && it != "noStrike" },
                    (all.firstNotNullOfOrNull { it.number("sz") } ?: USUAL) / HUNDRED * smaller,
                    if (link != null) layers.tones.named("hlink") else color,
                    raise =
                        if (raise > 0) {
                            1
                        } else if (raise < 0) {
                            -1
                        } else {
                            0
                        },
                    link = link,
                )
            }
        }
    }

    private companion object {
        const val LEVELS = 9
        const val WHOLE = 100_000f
        const val HUNDRED = 100f

        /** 18 points. */
        const val USUAL = 1_800f
        val RUNS = setOf("r", "fld")
        val MARKS = setOf("buNone", "buChar", "buAutoNum", "buBlip")
        val SIDES = mapOf("ctr" to Side.CENTER, "r" to Side.END, "just" to Side.BOTH)
        val FORMATS =
            mapOf(
                "alphaLc" to "lowerLetter",
                "alphaUc" to "upperLetter",
                "romanLc" to "lowerRoman",
                "romanUc" to "upperRoman",
                "hebrew" to "hebrew1",
            )
    }
}
