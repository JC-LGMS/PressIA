// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/**
 * Règles pures de `AppLanguage` : un code inconnu revient à « système » et la locale de repli
 * hors contexte (tests JVM) est le français, comme le repli des ressources.
 */
class AppLanguageTest {

    @Test fun `un code inconnu revient au systeme`() {
        assertEquals("", AppLanguage.normalizeLanguage(""))
        assertEquals("", AppLanguage.normalizeLanguage("  "))
        assertEquals("", AppLanguage.normalizeLanguage("xx"))
        assertEquals("", AppLanguage.normalizeLanguage("fr-CA"))
    }

    @Test fun `les langues proposees sont conservees`() {
        for (tag in SUPPORTED_LANGUAGES) assertEquals(tag, AppLanguage.normalizeLanguage(tag))
    }

    @Test fun `la locale de repli est le francais hors contexte`() {
        assertEquals(Locale.FRENCH, AppLanguage.locale())
    }
}
