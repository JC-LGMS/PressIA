// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.content.Context
import androidx.room.Room
import com.pressia.data.local.ARTICLE_FTS_CALLBACK
import com.pressia.data.local.PressDatabase

fun buildDatabase(ctx: Context): PressDatabase =
    Room.databaseBuilder(ctx, PressDatabase::class.java, "pressia.db")
        .addMigrations(
            PressDatabase.MIGRATION_1_2, PressDatabase.MIGRATION_2_3,
            PressDatabase.MIGRATION_3_4, PressDatabase.MIGRATION_4_5, PressDatabase.MIGRATION_5_6,
            PressDatabase.MIGRATION_6_7, PressDatabase.MIGRATION_7_8, PressDatabase.MIGRATION_8_9,
            PressDatabase.MIGRATION_9_10, PressDatabase.MIGRATION_10_11,
            PressDatabase.MIGRATION_11_12
        )
        // Table virtuelle FTS4 + triggers : Room ne les connaît pas (voir `createArticleFts`).
        .addCallback(com.pressia.data.local.ARTICLE_FTS_CALLBACK)
        .build()
