package com.cleanfolder.app.write

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.EditText

/** The keyboard corrects words, but never code. It learns nothing from what is written here. */
internal fun EditText.setKeyboard(isCode: Boolean) {
    val corrects = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
    val help = if (isCode) InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS else corrects
    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or help
    imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN or
        EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
}
