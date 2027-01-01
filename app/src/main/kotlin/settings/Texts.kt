package com.cleanfolder.app.settings

import android.content.Context

const val REPOSITORY = "https://github.com/sudo-py-dev/CleanZip"

/** One version, and what is new in it. */
class News(
    val version: String,
    val points: List<String>,
)

/** The versions in CHANGELOG.md, the newest first. */
fun newsIn(changelog: String): List<News> =
    changelog.split(Regex("^## ", RegexOption.MULTILINE)).drop(1).map { part ->
        val lines = part.lines()
        News(
            lines.first().trim(),
            lines
                .drop(1)
                .filter {
                    it.isNotBlank()
                }.map { it.removePrefix("- ").replace("`", "").trim() },
        )
    }

/** A text that was put into the app when it was built. */
fun Context.textOf(name: String): String = assets.open("texts/$name").bufferedReader().use { it.readText() }

/** Licenses end their lines for a wide screen. Here a line ends where the phone does, but lists and drawings stay. */
fun paragraphsOf(license: String): List<String> =
    license.trim().split(Regex("\\R\\s*\\R")).map { part ->
        val lines = part.lines().map { it.trim() }
        lines.joinToString(if (lines.any { line -> DRAWN.any(line::startsWith) }) "\n" else " ")
    }

private val DRAWN = listOf("**", "~", "-")

/** What the app is made with. [file] holds the whole license. */
class Part(
    val name: String,
    val license: String,
    val file: String,
)

val parts =
    listOf(
        Part("CleanFolder", "MIT", "LICENSE"),
        Part("7-Zip", "LGPL 2.1", "7-Zip.txt"),
        Part("unRAR", "unRAR license", "unRAR.txt"),
        Part("7-Zip-JBinding", "LGPL 2.1", "LGPL-2.1.txt"),
        Part("Heebo", "OFL 1.1", "OFL-Heebo.txt"),
        Part("AndroidX, Jetpack Compose", "Apache 2.0", "Apache-2.0.txt"),
        Part("Kotlin", "Apache 2.0", "Apache-2.0.txt"),
        Part("Material Symbols", "Apache 2.0", "Apache-2.0.txt"),
    )
