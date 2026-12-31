package com.cleanzip.app.compress

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Level
import com.cleanzip.app.engine.Recipe
import com.cleanzip.app.engine.SafeName
import java.io.File

internal const val WHOLE = 0L
internal const val OTHER = -1L
internal const val MOST_DIGITS = 6
private const val MEGABYTE = 1_000_000L

/** For a mail, for a chat, and the last one for a memory card that takes no more than 4 GB. */
internal val PART_SIZES = listOf(25 * MEGABYTE, 100 * MEGABYTE, 1_000 * MEGABYTE, 4_000 * MEGABYTE)
internal val DIGITS = KeyboardOptions(keyboardType = KeyboardType.Number)

/** What a person chose until now. It outlives a turn of the phone. */
class Draft(
    name: String,
    format: Format = Format.ZIP,
) {
    // why: Compose keeps what is chosen in here
    var name by mutableStateOf(name)
    var format by mutableStateOf(format)
    var level by mutableStateOf(Level.NORMAL)
    var hidesNames by mutableStateOf(false)
    var part by mutableLongStateOf(WHOLE)
    var otherPart by mutableStateOf("")
    var deletesSources by mutableStateOf(false)

    /** It is never saved with the screen, so it has to be typed again when Android closed the app. */
    val password = TextFieldState()

    val isPasswordGood get() = !format.canLock || format.takes(password.text.toString())
    val isGood get() = name.isNotBlank() && isPasswordGood && (part != OTHER || partSize() != null)

    fun fullName() = SafeName.of("${name.trim()}.${format.ending}")

    /** With a number when the name exists. */
    fun target(sources: List<File>): File = SafeName.freeArchive(sources.first().resolveSibling(fullName()))

    private fun partSize(): Long? =
        when (part) {
            WHOLE -> null
            OTHER -> otherPart.toLongOrNull()?.takeIf { it > 0 }?.let { it * MEGABYTE }
            else -> part
        }

    fun recipe(sources: List<File>) =
        Recipe(
            sources,
            target(sources),
            format,
            level,
            password.text.toString().takeIf { it.isNotEmpty() && format.canLock },
            hidesNames && format == Format.SEVEN_ZIP,
            partSize(),
            deletesSources,
        )

    companion object {
        internal val saver: Saver<Draft, Any> =
            listSaver(
                { listOf(it.name, it.format, it.level, it.hidesNames, it.part, it.otherPart, it.deletesSources) },
                { saved ->
                    Draft(saved[0] as String).apply {
                        format = saved[1] as Format
                        level = saved[2] as Level
                        hidesNames = saved[3] as Boolean
                        part = saved[4] as Long
                        otherPart = saved[5] as String
                        deletesSources = saved[6] as Boolean
                    }
                },
            )
    }
}

/** One file gives its name to the archive, several the one of their folder. */
internal fun nameFor(sources: List<File>): String {
    val one =
        sources.singleOrNull() ?: return sources
            .first()
            .parentFile
            ?.name
            .orEmpty()
    return if (one.isDirectory) one.name else one.nameWithoutExtension.ifEmpty { one.name }
}

@Composable
fun rememberDraft(
    sources: List<File>,
    format: Format = Format.ZIP,
): Draft = rememberSaveable(saver = Draft.saver) { Draft(nameFor(sources), format) }
