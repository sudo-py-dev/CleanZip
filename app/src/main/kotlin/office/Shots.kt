package com.cleanfolder.app.office

/** The pictures inside a file, which are read only when a person comes to them. */
fun interface Shots {
    /** Null: there is none under this name, or it is too big. */
    fun bytes(way: String): ByteArray?

    companion object {
        val NONE = Shots { null }
    }
}
