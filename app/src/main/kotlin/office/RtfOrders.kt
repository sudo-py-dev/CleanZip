package com.cleanfolder.app.office

import java.nio.charset.Charset

/** What the orders of an RTF mean. */
internal object RtfOrders {
    /** What a group is for. */
    enum class Goal { PAGE, SKIPPED, FONTS, COLORS, LINK, MARK, PICTURE }

    fun lettersOf(page: Int): Charset? =
        listOf("windows-$page", "x-windows-$page", "ibm$page")
            .firstOrNull { Charset.isSupported(it) }
            ?.let(Charset::forName)

    val SHIFTS = mapOf("red" to 16, "green" to 8, "blue" to 0)
    val CHARSETS =
        mapOf(
            0 to 1252,
            128 to 932,
            129 to 949,
            134 to 936,
            136 to 950,
            161 to 1253,
            162 to 1254,
            177 to 1255,
            178 to 1256,
            186 to 1257,
            204 to 1251,
            222 to 874,
            238 to 1250,
        )
    val goals =
        mapOf("fonttbl" to Goal.FONTS, "colortbl" to Goal.COLORS, "pict" to Goal.PICTURE) +
            listOf("listtext", "pntext").map { it to Goal.MARK } +
            (
                "stylesheet info object header headerl headerr headerf footer footerl footerr footerf footnote " +
                    "annotation themedata colorschememapping latentstyles datastore generator filetbl revtbl " +
                    "rsidtbl listtable listoverridetable xmlnstbl mmathPr nonshppict"
            ).split(' ').map { it to Goal.SKIPPED }
    val SIGNS =
        mapOf(
            "tab" to "\t",
            "line" to "\n",
            "~" to "\u00A0",
            "_" to "-",
            "bullet" to "\u2022",
            "endash" to "\u2013",
            "emdash" to "\u2014",
            "lquote" to "\u2018",
            "rquote" to "\u2019",
            "ldblquote" to "\u201C",
            "rdblquote" to "\u201D",
        )
}
