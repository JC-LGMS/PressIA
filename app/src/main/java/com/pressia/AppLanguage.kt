// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import android.annotation.SuppressLint
import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

/**
 * Langue de l'application. Android 13+ garde le choix côté système (`LocaleManager`) ; les
 * versions précédentes le relisent dans un miroir SharedPreferences, appliqué par
 * `attachBaseContext` avant la première vue. `""` = langue du système.
 *
 * Le miroir est volontairement séparé de DataStore : `attachBaseContext` doit répondre sans
 * suspendre, avant que les préférences ne soient chargées.
 */
object AppLanguage {
    const val SYSTEM = ""
    private const val PREFS = "pressia_language"
    private const val KEY = "tag"
    @Volatile
    var current: String = SYSTEM
        private set

    @Volatile
    private var appCtx: Context? = null

    @Volatile
    private var cachedTag: String = "\u0000"

    @Volatile
    private var cachedCtx: Context? = null

    @Volatile
    private var cachedConfiguration: Int = 0

    fun load(ctx: Context) {
        // `applicationContext` est **nul** pendant `Application.attachBaseContext` (le framework
        // n'affecte `mApplication` qu'après) : sans ce repli, `stringOr`/`locale()` restaient au
        // français dans un processus démarré sans activité (worker de synchronisation).
        appCtx = ctx.applicationContext ?: ctx
        val tag = if (Build.VERSION.SDK_INT >= 33) {
            // La source de vérité est le réglage système de l'application : il peut avoir changé
            // depuis les Réglages système, sans passer par notre écran.
            val locales = ctx.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) SYSTEM else locales[0].language
        } else {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, SYSTEM).orEmpty()
        }
        val normalized = normalizeLanguage(tag)
        if (normalized != current) cachedCtx = null
        current = normalized
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY, SYSTEM) != current) {
            prefs.edit().putString(KEY, current).apply()
        }
    }

    /** Ramène un code inconnu à « système » : même règle que les puces de Réglages. */
    internal fun normalizeLanguage(tag: String): String =
        if (tag.isBlank()) SYSTEM else if (tag in SUPPORTED_LANGUAGES) tag else SYSTEM

    /**
     * Locale de l'application : celle du choix, sinon celle du **système quand elle est
     * traduite**, sinon le français — c'est-à-dire la langue que les ressources affichent
     * réellement. Rendre `Locale.getDefault()` sur un téléphone italien formatait les dates en
     * italien sous des textes français. Hors contexte (tests JVM), le français.
     */
    fun locale(): Locale {
        val tag = current
        if (tag.isNotBlank()) return Locale.forLanguageTag(tag)
        if (appCtx == null) return Locale.FRENCH
        val system = LocaleList.getDefault()
        for (i in 0 until system.size()) {
            if (system[i].language in SUPPORTED_LANGUAGES) return system[i]
        }
        return Locale.FRENCH
    }

    private fun save(ctx: Context, tag: String) {
        current = normalizeLanguage(tag)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, current).apply()
    }

    /**
     * Contexte dont les ressources suivent la langue choisie (celui d'origine pour « système »).
     * Synchronisé : le cache est lu et réécrit depuis le fil principal (changement de langue) et
     * depuis les fils de synchronisation (`appString`) ; trois champs `@Volatile` ne font pas une
     * écriture atomique, et un entrelacement rendait l'ancienne langue.
     */
    @Synchronized
    fun wrap(ctx: Context): Context {
        val tag = current
        if (tag.isBlank()) return ctx
        if (ctx === ctx.applicationContext) {
            // La configuration entre dans la clé : un changement de langue système ou de
            // thème système change les ressources non surchargées (formats de date).
            val hash = ctx.resources.configuration.hashCode()
            val cached = cachedCtx
            if (cached != null && cachedTag == tag && cachedConfiguration == hash) return cached
            val wrapped = configurationContext(ctx, tag)
            cachedTag = tag
            cachedConfiguration = hash
            cachedCtx = wrapped
            return wrapped
        }
        return configurationContext(ctx, tag)
    }

    private fun configurationContext(ctx: Context, tag: String): Context {
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(ctx.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return ctx.createConfigurationContext(config)
    }

    /**
     * Chaîne localisée hors composition, avec repli français quand aucun contexte n'est chargé.
     *
     * shortcut: le repli français des messages de données est une copie non vérifiée des
     * ressources (les tests JVM n'ont pas de contexte) — reformuler `strings.xml` sans toucher le
     * littéral de l'appelant n'est détecté par aucun test ; à remplacer par un faux `Context`
     * dans les tests quand la couche données aura un point d'injection.
     */
    fun stringOr(@StringRes id: Int, fallback: String, vararg args: Any): String {
        val ctx = appCtx ?: return fallback
        return ctx.appString(id, *args)
    }

    /** Applique le choix : recrée l'activité sur Android 13+, ou le système le fait pour nous. */
    @SuppressLint("NewApi")
    fun apply(ctx: Context, tag: String) {
        save(ctx, tag)
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = if (current.isBlank()) LocaleList.getEmptyLocaleList()
            else LocaleList.forLanguageTags(current)
            ctx.getSystemService(LocaleManager::class.java).applicationLocales = locales
        } else {
            activityOf(ctx)?.recreate()
        }
    }

    /** L'activité sous un `ContextThemeWrapper` / `ContextWrapper` (Réglages), pour `recreate()`. */
    private fun activityOf(ctx: Context): Activity? {
        var c: Context? = ctx
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return c as? Activity
    }
}

/** `getString` dans la langue de l'application, même depuis un `applicationContext`. */
fun Context.appString(@StringRes id: Int, vararg args: Any): String {
    val localized = AppLanguage.wrap(this)
    return if (args.isEmpty()) localized.getString(id) else localized.getString(id, *args)
}
