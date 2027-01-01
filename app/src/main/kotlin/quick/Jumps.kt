package com.cleanfolder.app.quick

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlin.reflect.KClass

/** A place in the app that a long press on the icon or a notification opens. [id] never changes after a release. */
data class Jump(
    val id: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
)

/** Goes to [jump] and to nothing else: the app looks the id up in its own list, see [jumpFrom]. */
fun jumpIntent(
    context: Context,
    screen: KClass<out Activity>,
    jump: Jump,
): Intent =
    Intent(context, screen.java)
        .setAction(ACTION + jump.id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** In onCreate, only without a saved state, and in onNewIntent. Any app can send an intent: unknown is null. */
fun List<Jump>.jumpFrom(intent: Intent?): Jump? = firstOrNull { intent?.action == ACTION + it.id }

/** For the long press on the icon. At each start, so the words follow the language. Up to 4, the most used first. */
fun showJumps(
    context: Context,
    screen: KClass<out Activity>,
    jumps: List<Jump>,
) {
    val shown =
        jumps.take(4).mapIndexed { rank, jump ->
            ShortcutInfoCompat
                .Builder(context, jump.id)
                .setShortLabel(context.getString(jump.label))
                .setIcon(IconCompat.createWithResource(context, jump.icon))
                .setIntent(jumpIntent(context, screen, jump))
                .setRank(rank)
                .build()
        }
    ShortcutManagerCompat.setDynamicShortcuts(context, shown)
}

private const val ACTION = "jump."
