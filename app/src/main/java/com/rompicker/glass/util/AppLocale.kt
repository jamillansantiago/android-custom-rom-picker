package com.rompicker.glass.util

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale

/** App language handling: English is the default, users can switch in Settings. */
object AppLocale {

    const val DEFAULT = "en"

    /** Codes supported by the app, in the order shown in Settings. */
    val supported = listOf("en", "es", "fr", "it", "zh", "pl", "pt", "nl")

    private const val PREFS = "rom_picker_prefs"
    private const val KEY = "app_language"

    fun currentTag(context: Context): String {
        val tag = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, DEFAULT)
        return if (tag != null && tag in supported) tag else DEFAULT
    }

    fun setLanguage(context: Context, tag: String) {
        val safe = if (tag in supported) tag else DEFAULT
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, safe)
            .apply()
    }

    /** Wraps a context so resources resolve against the selected language. */
    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(currentTag(context))
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    /** Resolves a string in the selected language from any context. */
    fun string(context: Context, @StringRes id: Int, vararg args: Any): String =
        wrap(context).getString(id, *args)
}
