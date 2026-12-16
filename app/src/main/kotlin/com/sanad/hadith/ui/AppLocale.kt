package com.sanad.hadith.ui

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * SANAD is Arabic-first: the interface is always Arabic and right-to-left in this
 * release, whatever the device language. (An English option can be added later by
 * making the locale a user preference.)
 */
object AppLocale {
    val ARABIC: Locale = Locale.forLanguageTag("ar")

    fun wrap(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(ARABIC)
        config.setLayoutDirection(ARABIC)
        return base.createConfigurationContext(config)
    }
}
