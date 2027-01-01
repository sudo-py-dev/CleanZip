package com.cleanfolder.app.files

/** What a text is, as far as its name says. */
enum class TextKind(
    private val endings: String,
    /** How a remark begins that a machine does not read. */
    val remark: String? = null,
) {
    PLAIN("txt text log csv tsv srt vtt ass ssa lrc nfo diz me rst adoc org tex bib strings"),
    MARKDOWN("md markdown mdown mkd mdx rmd qmd"),
    WEB("html htm xhtml svg"),
    MARKUP("xml xsd xsl xslt plist xaml resx csproj rss atom opml"),
    DATA("json jsonc json5 jsonl ndjson geojson webmanifest ipynb har map", "//"),
    CODE(
        "kt kts java js mjs ts tsx jsx c h cc cpp hpp cs go rs php css scss swift dart gradle groovy scala m mm vue " +
            "svelte astro less sass styl sol zig fs fsx cjs cts proto graphql gql v glsl hlsl d",
        "//",
    ),
    SCRIPT(
        "py sh bash zsh rb pl r cmake mk gitignore gitattributes gitmodules dockerignore " +
            "fish ps1 psm1 jl nim ex exs tcl awk sed nix tf hcl",
        "#",
    ),
    CHOICES("yaml yml toml ini cfg conf properties env editorconfig desktop service lock npmrc cnf", "#"),
    QUERY("sql lua hs elm adb ads vhdl", "--"),
    PATCH("diff patch bat cmd vb vbs asm s f90 pas clj lisp el erl"),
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
