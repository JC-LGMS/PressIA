// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Chiffrement au repos des jetons de comptes : le registre `Prefs.ACCOUNTS` contient les jetons
 * d'accès des services, et il vivait en clair dans le fichier de préférences (lisible sur un
 * appareil déverrouillé rooté, ou dans une copie de sauvegarde extraite).
 *
 * La clé vit dans le **Keystore Android** : elle ne sort pas du magasin de l'appareil et n'est
 * jamais sauvegardée. Conséquence assumée : une sauvegarde restaurée sur un autre appareil ne peut
 * pas les déchiffrer — l'application repart sans compte, à reconnecter.
 *
 * `v1:` marque une valeur chiffrée. Tout le reste est de l'ancien texte en clair, rendu tel quel :
 * il est réécrit chiffré au prochain enregistrement (`seal`).
 */
internal object TokenVault {
    private const val ALIAS = "pressia-tokens"
    private const val PREFIX = "v1:"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    /** Clé gardée en mémoire : ouvrir le Keystore à chaque lecture coûtait un aller-retour. */
    @Volatile private var cachedKey: SecretKey? = null

    @Synchronized
    private fun key(): SecretKey {
        cachedKey?.let { return it }
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey ?: run {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
            generator.generateKey()
        }
        cachedKey = key
        return key
    }

    /** Chiffre une valeur. Un échec du Keystore remonte : écrire le jeton en clair dans DataStore
     *  (sauvegardé par Google) serait pire que refuser l'enregistrement. */
    fun seal(plain: String): String {
        if (plain.isEmpty()) return plain
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.getEncoder().encodeToString(cipher.iv + body)
        } catch (e: Exception) {
            android.util.Log.e("PressIA", "TokenVault : chiffrement Keystore impossible", e)
            throw IllegalStateException("Keystore unavailable", e)
        }
    }

    /** Résultat d'une lecture scellée : permet de distinguer une absence d'un échec. */
    sealed interface Reveal {
        data class Ok(val value: String?) : Reveal
        /** [permanent] : clé perdue ou valeur abîmée ; sinon panne passagère du Keystore. */
        data class Unreadable(val permanent: Boolean) : Reveal
    }

    /**
     * Déchiffre une valeur en distinguant l'absence d'une valeur illisible. Un blob `v1:`
     * illisible de façon permanente (clé perdue, sauvegarde d'un autre appareil, valeur abîmée)
     * rend [Reveal.Unreadable.permanent] vrai ; une panne du Keystore reste réversible.
     */
    fun revealResult(stored: String?): Reveal {
        if (stored.isNullOrEmpty() || !stored.startsWith(PREFIX)) return Reveal.Ok(stored)
        return try {
            val bytes = Base64.getDecoder().decode(stored.removePrefix(PREFIX))
            if (bytes.size < IV_BYTES + TAG_BITS / 8) return Reveal.Unreadable(permanent = true)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, key(),
                GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES)
            )
            Reveal.Ok(String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8))
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "TokenVault : déchiffrement impossible", e)
            Reveal.Unreadable(isPermanentFailure(e))
        }
    }

    private fun isPermanentFailure(e: Exception): Boolean {
        if (e is javax.crypto.AEADBadTagException ||
            e is javax.crypto.BadPaddingException ||
            e is IllegalArgumentException ||
            e is android.security.keystore.KeyPermanentlyInvalidatedException
        ) return true
        // Android 13+ : une erreur du Keystore sait dire si elle est passagère (classe absente avant).
        if (e.javaClass.name == "android.security.KeyStoreException") {
            val transient = runCatching {
                e.javaClass.getMethod("isTransientFailure").invoke(e) as? Boolean
            }.getOrNull()
            return transient == false
        }
        return false
    }

    /** Déchiffre une valeur ; rend la valeur telle quelle si elle est encore en clair (ancienne
     *  installation), et `null` si le chiffrement échoue (clé perdue : sauvegarde restaurée sur un
     *  autre appareil) — l'appelant repart alors sans compte. */
    fun reveal(stored: String?): String? = (revealResult(stored) as? Reveal.Ok)?.value
}
