// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pressia.data.TokenVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Chiffrement des jetons de comptes par le Keystore : il faut un appareil (le magasin de clés
 * n'existe pas en JVM), d'où un test instrumenté.
 */
@RunWith(AndroidJUnit4::class)
class TokenVaultTest {

    private val registry = """[{"id":"feedly#0123","provider":"feedly","token":"secret-1234"}]"""

    @Test
    fun un_chiffrement_se_relit_sans_laisser_le_jeton_en_clair() {
        val sealed = TokenVault.seal(registry)
        assertTrue("la valeur doit être marquée chiffrée", sealed.startsWith("v1:"))
        assertFalse("le jeton ne doit pas rester lisible", sealed.contains("secret-1234"))
        assertEquals(registry, TokenVault.reveal(sealed))
        // Deux chiffrements du même texte diffèrent : l'IV est tiré à chaque fois.
        assertNotEquals(sealed, TokenVault.seal(registry))
    }

    @Test
    fun l_ancien_texte_en_clair_passe_et_le_chiffre_illisible_ne_rend_rien() {
        // Installation d'avant le chiffrement : la valeur est encore du JSON lisible, elle est
        // rendue telle quelle et sera réécrite chiffrée au prochain enregistrement.
        assertEquals(registry, TokenVault.reveal(registry))
        assertEquals("", TokenVault.seal(""))
        // Registre restauré depuis un autre appareil : la clé n'existe pas ici, on repart sans
        // compte plutôt que de planter.
        assertNull(TokenVault.reveal("v1:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"))
        val bad = TokenVault.revealResult("v1:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
        assertTrue(bad is TokenVault.Reveal.Unreadable && bad.permanent)
    }
}
