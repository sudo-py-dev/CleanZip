package com.cleanfolder.app.files

/** Files that belong together, wherever they are on the phone. */
enum class Group(
    private val stuffing: Stuffing?,
) {
    /** The newest ones, of every kind that a person knows. */
    RECENT(null),
    PICTURES(Stuffing.PICTURES),
    MOVIES(Stuffing.MOVIES),
    MUSIC(Stuffing.MUSIC),
    DOCUMENTS(Stuffing.DOCUMENTS),
    ARCHIVES(Stuffing.ARCHIVES),
    ;

    /** They are known by how they look, not by their name. */
    val isSeen get() = this == PICTURES || this == MOVIES

    fun holds(name: String) = if (stuffing == null) isOfPeople(name) else Stuffing.of(name) == stuffing

    /** Apps write the others all day long. */
    private fun isOfPeople(name: String) =
        Kind.of(name).let { it != Kind.OTHER && it != Kind.CODE } && !name.endsWith(".log", ignoreCase = true)

    companion object {
        fun of(stuffing: Stuffing) = entries.find { it.stuffing == stuffing }
    }
}
