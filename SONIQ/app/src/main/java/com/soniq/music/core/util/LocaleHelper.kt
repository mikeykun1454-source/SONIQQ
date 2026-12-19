package com.soniq.music.core.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.soniq.music.domain.model.AppLanguage

object LocaleHelper {

    fun applyLanguage(language: AppLanguage) {
        val localeList = when (language) {
            AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
            AppLanguage.BENGALI -> LocaleListCompat.forLanguageTags("bn")
        }
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    fun isBengaliActive(language: AppLanguage): Boolean {
        return when (language) {
            AppLanguage.BENGALI -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> {
                val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                if (tag.isNotBlank()) tag.startsWith("bn")
                else java.util.Locale.getDefault().language.startsWith("bn")
            }
        }
    }
}
