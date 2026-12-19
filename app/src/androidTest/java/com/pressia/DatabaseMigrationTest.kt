// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pressia.data.local.PressDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vérifie que la chaîne complète des migrations Room (v1 → v13) s'exécute et conserve les
 * données. Les tests ordinaires partent d'une base neuve : une faute SQL dans une migration ne
 * se voyait qu'à la mise à jour réelle d'un utilisateur.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    @Test
    fun la_chaine_des_migrations_conserve_les_articles_et_cree_le_schema_v13() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-v1-test.db"
        ctx.deleteDatabase(name)
        val file = ctx.getDatabasePath(name)
        file.parentFile?.mkdirs()

        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            // Schéma v1 : colonnes finales moins celles ajoutées par les migrations
            // (sortOrder, laterSaved, feedTitle, laterProvider, highlighted), et sans
            // extract_events ni index de recherche.
            raw.execSQL(
                "CREATE TABLE `categories` (`id` TEXT NOT NULL, `label` TEXT NOT NULL, " +
                    "`provider` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            raw.execSQL(
                "CREATE TABLE `subscriptions` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                    "`url` TEXT NOT NULL, `siteUrl` TEXT NOT NULL, `categoryId` TEXT, " +
                    "`iconUrl` TEXT, `unreadCount` INTEGER NOT NULL, `provider` TEXT NOT NULL, " +
                    "PRIMARY KEY(`id`), FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_subscriptions_categoryId` ON `subscriptions` (`categoryId`)")
            raw.execSQL(
                "CREATE TABLE `articles` (`id` TEXT NOT NULL, `feedId` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, `author` TEXT, `url` TEXT NOT NULL, `summary` TEXT, " +
                    "`content` TEXT, `imageUrl` TEXT, `published` INTEGER NOT NULL, " +
                    "`unread` INTEGER NOT NULL, `starred` INTEGER NOT NULL, " +
                    "`fullFetched` INTEGER NOT NULL, `imageCached` INTEGER NOT NULL, " +
                    "`titleHash` TEXT NOT NULL, `readAt` INTEGER, PRIMARY KEY(`id`))"
            )
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_feedId` ON `articles` (`feedId`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_published` ON `articles` (`published`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_unread` ON `articles` (`unread`)")
            raw.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_starred` ON `articles` (`starred`)")
            raw.execSQL(
                "CREATE TABLE `sync_queue` (`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`articleId` TEXT NOT NULL, `kind` TEXT NOT NULL, `feedId` TEXT, " +
                    "`createdAt` INTEGER NOT NULL, `tries` INTEGER NOT NULL)"
            )
            raw.execSQL(
                "CREATE TABLE `reading_events` (`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`articleId` TEXT NOT NULL, `feedId` TEXT NOT NULL, `openedAt` INTEGER NOT NULL, " +
                    "`durationSec` INTEGER NOT NULL, `completed` INTEGER NOT NULL)"
            )
            raw.execSQL("INSERT INTO `categories` (`id`,`label`,`provider`) VALUES ('c1','Tech','local')")
            raw.execSQL(
                "INSERT INTO `subscriptions` (`id`,`title`,`url`,`siteUrl`,`categoryId`,`iconUrl`," +
                    "`unreadCount`,`provider`) VALUES " +
                    "('f1','Mon flux','https://exemple.fr/rss','https://exemple.fr','c1',NULL,1,'local')"
            )
            raw.execSQL(
                "INSERT INTO `articles` (`id`,`feedId`,`title`,`author`,`url`,`summary`,`content`," +
                    "`imageUrl`,`published`,`unread`,`starred`,`fullFetched`,`imageCached`,`titleHash`," +
                    "`readAt`) VALUES ('a1','f1','Titre','Auteur','https://exemple.fr/a1','resume'," +
                    "'<p>bonjour</p>',NULL,1000,1,0,0,0,'hash',NULL)"
            )
            raw.execSQL(
                "INSERT INTO `reading_events` (`articleId`,`feedId`,`openedAt`,`durationSec`,`completed`) " +
                    "VALUES ('a1','f1',1000,5,0)"
            )
            raw.version = 1
        } finally {
            raw.close()
        }

        val db = Room.databaseBuilder(ctx, PressDatabase::class.java, name)
            .addMigrations(*PressDatabase.ALL_MIGRATIONS)
            .build()
        try {
            val sql = db.openHelper.readableDatabase
            sql.query(
                "SELECT `title`, `feedTitle`, `highlighted`, `unread` FROM `articles` WHERE `id` = 'a1'"
            ).use { c ->
                assertTrue("l'article doit survivre aux migrations", c.moveToFirst())
                assertEquals("Titre", c.getString(0))
                assertEquals("Mon flux", c.getString(1))
                assertEquals(0, c.getInt(2))
                assertEquals(1, c.getInt(3))
            }
            sql.query(
                "SELECT `categoryId`, `sortOrder` FROM `subscriptions` WHERE `id` = 'f1'"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("c1", c.getString(0))
                assertEquals(0, c.getInt(1))
            }
            sql.query(
                "SELECT `laterSaved`, `laterProvider` FROM `articles` WHERE `id` = 'a1'"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
                assertEquals("", c.getString(1))
            }
            sql.query(
                "SELECT `followers` FROM `subscriptions` WHERE `id` = 'f1'"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(0))
            }
            sql.query(
                "SELECT `sourceAccount` FROM `articles` WHERE `id` = 'a1'"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(0))
            }
            sql.query("SELECT COUNT(*) FROM `sync_queue`").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            sql.query("SELECT COUNT(*) FROM `reading_events` WHERE `articleId` = 'a1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            // L'index FTS créé par la migration 10→11 doit être utilisable.
            sql.query("SELECT COUNT(*) FROM `article_fts` WHERE `article_fts` MATCH 'Titre'").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.getInt(0) >= 1)
            }
        } finally {
            db.close()
            ctx.deleteDatabase(name)
        }
    }
}
