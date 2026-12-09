// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.local

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import coil.ImageLoader
import coil.decode.DecodeResult
import coil.decode.Decoder
import coil.fetch.SourceResult
import coil.request.Options
import java.nio.ByteBuffer

/** Le corps est-il un AVIF ? Boîte `ftyp` (octets 4-8) et marque `avif`/`avis` (8-12) — le
 *  format que le système ne décode qu'à partir d'Android 12. Pure, testée. */
fun isAvifImage(bytes: ByteArray): Boolean =
    bytes.size >= 12 &&
        String(bytes, 4, 4, Charsets.ISO_8859_1) == "ftyp" &&
        String(bytes, 8, 4, Charsets.ISO_8859_1) in setOf("avif", "avis")

/**
 * Décode un AVIF au gabarit demandé (dimension négative ou nulle : taille d'origine).
 *
 * `BitmapFactory` ne suffit pas : sur une grande image, il rend les dimensions puis refuse le
 * décodage — sous-échantillonné comme entier. `ImageDecoder` réduit l'AVIF à la taille visée.
 * Il n'existe qu'à partir d'Android 12, d'où `null` avant (le format n'est pas connu du
 * système).
 *
 * Allocateur logiciel obligatoire : la transparence se lit par `getPixels`, refusé sur un
 * bitmap matériel.
 *
 * shortcut: le décodeur AV1 de l'émulateur refuse les trames de plus de 4 000 px de large
 * (5000×3713 mesuré : « getPixels failed with error invalid input », quel que soit le gabarit) ;
 * à revoir si des appareils réels font de même.
 */
fun decodeAvif(bytes: ByteArray, maxW: Int, maxH: Int): Bitmap? {
    if (Build.VERSION.SDK_INT < 31) return null
    return runCatching { decodeAvifS(bytes, maxW, maxH) }.getOrNull()
}

@RequiresApi(Build.VERSION_CODES.S)
private fun decodeAvifS(bytes: ByteArray, maxW: Int, maxH: Int): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        if (maxW > 0 && maxH > 0) {
            val (w, h) = ThumbStore.fitSize(info.size.width, info.size.height, maxW, maxH)
            decoder.setTargetSize(w, h)
        }
    }

/**
 * Décodeur Coil des AVIF (corps d'article, aperçus) : sans lui, `BitmapFactory` rend une image
 * vide sur les grandes AVIF. Coil consulte ses décodeurs ajoutés **avant** celui de base.
 */
class AvifDecoder(private val source: SourceResult, private val options: Options) : Decoder {
    override suspend fun decode(): DecodeResult {
        val bytes = source.source.source().use { it.readByteArray() }
        val bitmap = decodeAvif(bytes, options.size.width.px(), options.size.height.px())
            ?: throw IllegalStateException("AVIF illisible")
        return DecodeResult(BitmapDrawable(options.context.resources, bitmap), isSampled = true)
    }

    /** Taille visée par Coil ; absente (`Dimension.Undefined`) : taille d'origine. */
    private fun coil.size.Dimension.px(): Int = (this as? coil.size.Dimension.Pixels)?.px ?: 0

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            // Le flux se laisse relire (`peek`) : un autre décodeur doit pouvoir s'en saisir.
            val head = runCatching {
                result.source.source().peek().use { it.readByteArray(12L) }
            }.getOrNull() ?: return null
            return if (isAvifImage(head)) AvifDecoder(result, options) else null
        }
    }
}
