package com.motorcycletracker.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    INDONESIAN("id")
}

/**
 * Switches between English (default) and Indonesian using AndroidX AppCompat locales.
 */
object AppLanguageManager {
    fun currentLanguage(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        val firstTag = locales.get(0)?.language?.lowercase()
        return if (firstTag == "id" || firstTag == "in") {
            AppLanguage.INDONESIAN
        } else {
            AppLanguage.ENGLISH
        }
    }

    fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.tag)
        )
    }
}
