// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

/**
 * Langues proposées par l'application, hors « système ». Source unique : le choix de langue des Réglages (ordre alphabétique),
 * `AppLanguage` et `TranslationsTest` s'y réfèrent. `values-fr` n'existe pas : le français est
 * la ressource par défaut.
 */
val SUPPORTED_LANGUAGES = listOf("de", "en", "es", "fr", "it", "pt")
