// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.CloudAccount
import com.pressia.data.FolderService
import com.pressia.data.buildDatabase
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.StreamPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un abandon au milieu de la création d'un dossier Feedly ne doit pas laisser le flux déplacé. */
class FolderServiceTest : AppTest() {

    private class FakeFeedly(private val failSecondMove: Boolean) : FeedProvider {
        override val id = "feedly"
        var moves = 0
        var deletes = 0
        val movedTo = ArrayList<String?>()
        override suspend fun categories(token: String?) = emptyList<CategoryEntity>()
        override suspend fun subscriptions(token: String?) = emptyList<SubscriptionEntity>()
        override suspend fun stream(
            token: String?, feedId: String?, categoryId: String?, max: Int,
            continuation: String?, newerThanMs: Long?
        ) = StreamPage(emptyList())
        override suspend fun markRead(token: String?, articleIds: List<String>) {}
        override suspend fun markUnread(token: String?, articleIds: List<String>) {}
        override suspend fun markAllRead(token: String?, feedIds: List<String>) {}
        override suspend fun moveSubscription(
            token: String?, feedId: String, title: String?,
            fromCategoryId: String?, to: CategoryEntity?
        ) {
            moves++
            movedTo += to?.id
            if (failSecondMove && moves == 2) throw IllegalStateException("refus")
        }
        override suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {
            deletes++
        }
    }

    @Test
    fun creation_d_un_dossier_feedly_annulee_si_le_flux_ne_revient_pas() = runBlocking {
        val db = buildDatabase(ctx)
        try {
            val dao = db.dao()
            val accountId = "feedly#aa"
            dao.upsertSubscriptions(
                listOf(SubscriptionEntity("feed/x", "X", url = "https://x.invalid/rss", provider = accountId))
            )
            val fake = FakeFeedly(failSecondMove = true)
            val service = FolderService(
                dao,
                accounts = { listOf(CloudAccount(accountId, "feedly", "t", "Compte", "u1")) },
                provider = { fake }
            )
            service.createFolder("Vide", accountId)
            assertEquals("le dossier Feedly temporaire est supprimé", 1, fake.deletes)
            assertTrue("aucun dossier du compte n'est laissé", dao.categories().none { it.provider == accountId })
        } finally {
            db.close()
        }
    }
    @Test
    fun creation_d_un_dossier_feedly_remet_le_flux_dans_son_dossier_d_origine() = runBlocking {
        val db = buildDatabase(ctx)
        try {
            val dao = db.dao()
            val accountId = "feedly#aa"
            dao.upsertCategories(
                listOf(CategoryEntity(id = "cat-old", label = "Ancien", provider = accountId))
            )
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity(
                        "feed/x", "X", url = "https://x.invalid/rss",
                        provider = accountId, categoryId = "cat-old"
                    )
                )
            )
            val fake = FakeFeedly(failSecondMove = true)
            val service = FolderService(
                dao,
                accounts = { listOf(CloudAccount(accountId, "feedly", "t", "Compte", "u1")) },
                provider = { fake }
            )
            service.createFolder("Vide", accountId)
            assertEquals("le dossier Feedly temporaire est supprimé", 1, fake.deletes)
            assertEquals("trois déplacements : rangement, retour refusé, remise en place", 3, fake.movedTo.size)
            assertTrue(
                "le premier déplacement crée le dossier temporaire",
                fake.movedTo[0]?.startsWith("user/u1/category/") == true
            )
            assertEquals("le retour visait l'ancien dossier", "cat-old", fake.movedTo[1])
            assertEquals("le flux est renvoyé dans son dossier d'origine", "cat-old", fake.movedTo[2])
            assertEquals(
                "le dossier d'origine reste seul en base",
                listOf("cat-old"),
                dao.categories().map { it.id }
            )
        } finally {
            db.close()
        }
    }

}
