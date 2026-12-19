// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.ImagePass
import com.pressia.data.buildDatabase
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.ThumbStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Passe images : une image en échec laisse l'article en attente, une miniature perdue est reprise. */
class ImagePassTest : AppTest() {

    @Test
    fun article_incomplet_reste_en_attente_et_miniature_perdue_est_reprise() = runBlocking {
        val good = startImageServer()
        val bad = "http://127.0.0.1:1/missing.png"
        val db = buildDatabase(ctx)
        try {
            val dao = db.dao()
            val now = System.currentTimeMillis()
            dao.upsertSubscriptions(listOf(com.pressia.data.local.SubscriptionEntity("f1", "Flux", provider = "local")))
            dao.upsertArticles(
                listOf(
                    ArticleEntity(id = "g1", feedId = "f1", title = "Bon", url = good, imageUrl = good, published = now),
                    ArticleEntity(id = "b1", feedId = "f1", title = "Mauvais", url = bad, imageUrl = bad, published = now - 1)
                )
            )
            val marked = ArrayList<String>()
            val pass = ImagePass(
                ctx = ctx,
                dao = dao,
                markCached = { ids ->
                    marked += ids
                    dao.markArticlesImagesCached(ids)
                },
                imagesAllowed = { true },
                logFailure = { _, _ -> }
            )
            pass.syncSafely()
            assertTrue("l'article complet est marqué", "g1" in marked)
            assertFalse("l'article avec une image en échec reste en attente", "b1" in marked)
            assertTrue("l'échec est rapporté", pass.failures.any { it.url == bad })

            // Miniature disparue du disque : la passe suivante la retélécharge.
            val file = ThumbStore.cachedFile(ctx, good)
            assertTrue("miniature présente après la première passe", file != null && file.exists())
            file!!.delete()
            pass.syncSafely()
            assertTrue("miniature reprise à la passe suivante", ThumbStore.cachedFile(ctx, good)?.exists() == true)
        } finally {
            db.close()
        }
    }
}
