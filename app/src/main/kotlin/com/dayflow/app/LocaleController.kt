package com.dayflow.app

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.dayflow.i18n.DayflowLocale
import java.util.Locale

/**
 * Live language switching without the AppCompat dependency.
 *
 * On API 33+ the platform's per-app language service owns the locale, which is also what makes the
 * choice appear in the system settings. Below 33 the locale is applied through the activity's base
 * context, and a restart (the documented behaviour for a configuration change of this kind) applies
 * it everywhere, including widgets and the tile on their next update.
 */
public object LocaleController {

    public fun systemLocaleTags(context: Context): List<String> =
        context.resources.configuration.locales.let { locales ->
            (0 until locales.size()).map { locales.get(it).language }
        }

    /** Applies the locale to the base context; call from `attachBaseContext` of every activity. */
    public fun wrap(context: Context, locale: DayflowLocale): Context {
        val configuration = Configuration(context.resources.configuration)
        val javaLocale = Locale.forLanguageTag(locale.tag)
        configuration.setLocale(javaLocale)
        configuration.setLocales(LocaleList(javaLocale))
        configuration.setLayoutDirection(javaLocale)
        return context.createConfigurationContext(configuration)
    }

    public fun applyToSystem(context: Context, locale: DayflowLocale): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val manager = context.getSystemService(LocaleManager::class.java) ?: return false
        manager.applicationLocales = LocaleList.forLanguageTags(locale.tag)
        return true
    }

    public fun deviceLocales(context: Context): LocaleList =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales ?: LocaleList.getDefault()
        } else {
            LocaleList.getDefault()
        }
}
