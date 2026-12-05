package com.jainvihar.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * App language. Reading [code] inside a composable makes the screen update when it changes.
 * Supported: "en" (English), "hi" (Hindi), "gu" (Gujarati).
 */
object Lang {
    var code by mutableStateOf("en")

    val options = listOf("en" to "English", "hi" to "हिन्दी", "gu" to "ગુજરાતી")
}

/** Translates an English UI string. Falls back to English when no translation exists. */
fun tr(en: String): String = when (Lang.code) {
    "hi" -> HiStrings[en] ?: en
    "gu" -> GuStrings[en] ?: en
    else -> en
}
