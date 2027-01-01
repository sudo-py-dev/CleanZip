package com.cleanfolder.app.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.cleanfolder.app.BuildConfig
import java.util.Locale

/** Every language of the app, from the list in app/build.gradle.kts. */
val languages: List<String> = BuildConfig.LANGUAGES.split(",")

/** The language in its own words: English, עברית. */
fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
}

/** The chosen language, or empty for the one of the phone. */
fun Context.chosenLanguage(saved: String): String {
    val tag =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        } else {
            saved
        }
    val chosen = Locale.forLanguageTag(tag).language
    return languages.find { Locale.forLanguageTag(it).language == chosen }.orEmpty()
}

/** The screen starts again in the new language. What was open stays open. */
fun Activity.chooseLanguage(
    code: String,
    store: SettingsStore,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(code)
    } else {
        store.change { it.copy(language = code) }
        recreate()
    }
}

/** Before Android 13 the app puts its own language in. */
private fun Context.inLanguage(code: String): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || code.isEmpty()) return this
    val changed = Configuration(resources.configuration)
    changed.setLocales(LocaleList.forLanguageTags(code))
    return createConfigurationContext(changed)
}

/** For what is shown without a screen of the app, such as a notification. */
fun Context.inChosenLanguage(): Context = inLanguage(SettingsStore(this).state.value.language)
