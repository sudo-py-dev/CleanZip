package com.cleanfolder.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Home
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Sight
import com.cleanfolder.app.files.Space
import com.cleanfolder.app.folders.FoldersActions
import com.cleanfolder.app.folders.FoldersScreen
import com.cleanfolder.app.folders.Way
import com.cleanfolder.app.home.Around
import com.cleanfolder.app.home.HistoryScreen
import com.cleanfolder.app.home.HomeActions
import com.cleanfolder.app.home.HomeMenu
import com.cleanfolder.app.home.HomeScreen
import com.cleanfolder.app.home.MenuLines
import com.cleanfolder.app.home.Storage
import com.cleanfolder.app.opening.Face
import com.cleanfolder.app.opening.Faces
import com.cleanfolder.app.opening.LocalFaces
import com.cleanfolder.app.ui.Look
import com.cleanfolder.app.ui.Pictures
import org.junit.Test
import java.io.File

/** The main screen, and the lists of all files of one kind. */
class HomePicturesTest(
    look: Look,
) : Pictures(look) {
    private val faces =
        object : Faces {
            override fun known(
                name: String,
                file: File,
            ) = null

            override suspend fun find(
                name: String,
                file: File,
                isBig: Boolean,
            ) = when (Kind.of(name)) {
                Kind.PICTURE, Kind.MOVIE -> Face(Scene.opened.pictures[name.length % 4].picture, true)
                else -> null
            }
        }
    private val recent = Scene.items.dropLast(2).reversed()
    private val sizes =
        mapOf(
            Group.PICTURES to 96_000_000_000,
            Group.MOVIES to 168_000_000_000,
            Group.MUSIC to 21_000_000_000,
            Group.DOCUMENTS to 3_200_000_000,
            Group.ARCHIVES to 14_600_000_000,
        )
    private val home = Home(Sight(sizes, 9_400_000_000, recent), 9_100_000_000, 124, 38_000_000_000)

    @Composable
    private fun around(hasMore: Boolean = true): Around {
        val space = Space(422_000_000_000, 478_000_000_000)
        val card = Space(9_000_000_000, 64_000_000_000)
        val phone = Storage(Scene.download, stringResource(R.string.phone), false, space)
        if (!hasMore) return Around(listOf(phone))
        return Around(
            listOf(phone, Storage(Scene.download, stringResource(R.string.memory_card), true, card)),
            listOf(Scene.download.resolve("Work") to Way("Work", "", above = Scene.way.path)),
            1_200_000_000,
        )
    }

    private fun draw(
        name: String,
        home: Home,
        notice: Notice? = null,
        hasMore: Boolean = true,
    ) = draw(name) {
        CompositionLocalProvider(LocalFaces provides faces) {
            HomeScreen(home, around(hasMore), notice, HomeActions())
        }
    }

    @Test fun home() = draw("home", home)

    @Test fun first() = draw("home-first", Home(), hasMore = false)

    @Test fun empty() = draw("home-empty", Home(Sight(), apps = 3), Notice.NoApp, hasMore = false)

    @Test fun more() =
        draw("home-more") {
            Surface(Modifier.safeDrawingPadding(), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.width(IntrinsicSize.Max)) { MenuLines(HomeMenu(onHistory = {})) { { } } }
            }
        }

    @Test fun history() =
        draw("history") {
            val all = listOf("Work", "Trip.rar", "Photos of the summer holiday").map { Scene.download.resolve(it) }
            HistoryScreen(all.map { it to Way(it.name, "", above = Scene.way.path) }, {}, {})
        }

    @Test fun noHistory() = draw("history-empty") { HistoryScreen(emptyList(), {}, {}) }

    private fun group(
        name: String,
        group: Group,
        items: List<Item>,
        picked: Set<File>? = null,
    ) = draw(name) {
        val way = Way(stringResource(if (group == Group.PICTURES) R.string.photos else R.string.documents), "")
        val state = DeskState(items = items, group = group, picked = picked)
        CompositionLocalProvider(LocalFaces provides faces) { FoldersScreen(way, state, FoldersActions(onBack = {})) }
    }

    private val photos =
        List(17) {
            val month = 1_798_000_000_000 - it / 7 * 2_700_000_000L
            Item(Scene.download.resolve("IMG_${"1".repeat(it % 5)}$it.jpg"), Kind.PICTURE, 4_200_000, month)
        }

    @Test fun photos() = group("group-photos", Group.PICTURES, photos)

    @Test fun picked() = group("group-picked", Group.PICTURES, photos, setOf(photos[1].file, photos[8].file))

    @Test fun documents() = group("group-documents", Group.DOCUMENTS, Scene.items.filter { it.kind == Kind.PDF })

    @Test fun none() = group("group-none", Group.DOCUMENTS, emptyList())
}
