package com.cleanzip.app.opening

import com.cleanzip.app.desk.canBeShown
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.TextKind

/** Photos, videos, texts and PDF files. An app that the person chose for them still goes first. */
internal fun opensHere(name: String): Boolean {
    val kind = Kind.of(name)
    return kind.canBeShown || kind == Kind.PDF || TextKind.of(name) != null
}
