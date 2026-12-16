// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.content.Context
import androidx.room.Room
import com.pressia.data.local.ARTICLE_FTS_CALLBACK
import com.pressia.data.local.PressDatabase

fun buildDatabase(ctx: Context): PressDatabase =
    Room.databaseBuilder(ctx, PressDatabase::class.java, "pressia.db")
        .addMigrations(*PressDatabase.ALL_MIGRATIONS)
        // Table virtuelle FTS4 + triggers : Room ne les connaît pas (voir `createArticleFts`).
        .addCallback(com.pressia.data.local.ARTICLE_FTS_CALLBACK)
        .build()
