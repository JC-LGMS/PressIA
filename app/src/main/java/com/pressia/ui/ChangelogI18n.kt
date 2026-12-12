// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Une entrée du journal traduite ; le français reste dans `Changelog.kt`. */
internal class ChangelogTranslation(val title: String, val detail: String)

/** Clé stable d'une entrée : date, heure et titre français (le titre ne change pas). */
internal fun changelogKey(date: String, time: String?, title: String): String =
    "$date|${time.orEmpty()}|$title"

/** Traduction de la langue demandée, `null` quand elle manque (repli français). */
internal fun changelogTranslation(key: String, lang: String): ChangelogTranslation? = when (lang) {
    "en" -> CHANGELOG_EN[key]
    "es" -> CHANGELOG_ES[key]
    "de" -> CHANGELOG_DE[key]
    "it" -> CHANGELOG_IT[key]
    "pt" -> CHANGELOG_PT[key]
    else -> null
}
