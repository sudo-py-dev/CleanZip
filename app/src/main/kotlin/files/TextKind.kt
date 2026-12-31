package com.cleanzip.app.files

/** What a text is, as far as its name says. */
enum class TextKind(
    private val endings: String,
    /** How a remark begins that a machine does not read. */
    val remark: String? = null,
) {
    PLAIN("txt text log csv tsv srt vtt nfo diz"),
    MARKDOWN("md markdown mdown"),
    WEB("html htm xhtml svg"),
    MARKUP("xml xsd xsl plist"),
    DATA("json jsonc json5 webmanifest ipynb", "//"),
    CODE(
        "kt kts java js mjs ts tsx jsx c h cc cpp hpp cs go rs php css scss swift dart gradle groovy scala m mm vue",
        "//",
    ),
    SCRIPT("py sh bash zsh rb pl r cmake mk gitignore gitattributes", "#"),
    CHOICES("yaml yml toml ini cfg conf properties env editorconfig", "#"),
    QUERY("sql lua hs", "--"),
    ;

    /** It has a clean page to read. */
    val hasReading get() = this == MARKDOWN || this == WEB

    /** For a machine: its lines are not turned around in Hebrew, and its first letters are not made big. */
    val isCode get() = this != PLAIN && this != MARKDOWN

    companion object {
        private val byEnding =
            entries.flatMap { kind -> kind.endings.split(' ').map { it to kind } }.toMap()

        /** Null when the name does not say that it is a text. */
        fun of(name: String): TextKind? = byEnding[name.substringAfterLast('.', "").lowercase()]
    }
}
