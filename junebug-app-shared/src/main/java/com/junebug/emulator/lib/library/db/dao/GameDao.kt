/*
 * GameDao.kt
 *
 * Copyright (C) 2017 Retrograde Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.junebug.emulator.lib.library.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY systemId ASC, fileName ASC")
    suspend fun selectAll(): List<Game>

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun selectById(id: Int): Game?

    @Query("SELECT * FROM games WHERE fileUri = :fileUri")
    fun selectByFileUri(fileUri: String): Game?

    @Query("SELECT * FROM games WHERE lastIndexedAt < :lastIndexedAt")
    fun selectByLastIndexedAtLessThan(lastIndexedAt: Long): List<Game>

    @Query("SELECT * FROM games WHERE isFavorite = 1 ORDER BY COALESCE(customName, title) ASC")
    fun selectFavorites(): PagingSource<Int, Game>

    @Query(
        """
        SELECT * FROM games WHERE lastPlayedAt IS NOT NULL AND isFavorite = 0 ORDER BY lastPlayedAt DESC LIMIT :limit
        """,
    )
    fun selectFirstUnfavoriteRecents(limit: Int): Flow<List<Game>>

    @Query("SELECT * FROM games WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun selectFirstFavoritesRecents(limit: Int): Flow<List<Game>>

    @Query("SELECT * FROM games WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT :limit")
    suspend fun asyncSelectFirstRecents(limit: Int): List<Game>

    @Query("SELECT * FROM games WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun selectFirstFavorites(limit: Int): Flow<List<Game>>

    @Query("SELECT * FROM games WHERE lastPlayedAt IS NULL LIMIT :limit")
    fun selectFirstNotPlayed(limit: Int): Flow<List<Game>>

    @Query("SELECT * FROM games WHERE systemId = :systemId ORDER BY COALESCE(customName, title) ASC, id DESC")
    fun selectBySystem(systemId: String): PagingSource<Int, Game>

    @Query("SELECT * FROM games WHERE systemId IN (:systemIds) ORDER BY COALESCE(customName, title) ASC, id DESC")
    fun selectBySystems(systemIds: List<String>): PagingSource<Int, Game>

    @Query(
        """
        SELECT * FROM games
        WHERE systemId IN (:systemIds)
          AND (:favoritesOnly = 0 OR isFavorite = 1)
          AND (:missingArtworkOnly = 0 OR COALESCE(customCoverUri, coverFrontUrl) IS NULL)
        ORDER BY
          CASE WHEN :recentFirst = 1 AND lastPlayedAt IS NULL THEN 1 ELSE 0 END,
          CASE WHEN :recentFirst = 1 THEN lastPlayedAt END DESC,
          COALESCE(customName, title) COLLATE NOCASE ASC,
          id DESC
        """,
    )
    fun selectBySystemsOrganized(
        systemIds: List<String>,
        favoritesOnly: Boolean,
        missingArtworkOnly: Boolean,
        recentFirst: Boolean,
    ): PagingSource<Int, Game>

    @Query("SELECT DISTINCT systemId FROM games ORDER BY systemId ASC")
    suspend fun selectSystems(): List<String>

    @Query(
        """
        SELECT COUNT(*) AS gameCount,
               COUNT(DISTINCT systemId) AS systemCount,
               COALESCE(
                   SUM(CASE WHEN customCoverUri IS NULL AND coverFrontUrl IS NULL THEN 1 ELSE 0 END),
                   0
               ) AS missingArtworkCount
        FROM games
        """,
    )
    fun observeLibraryHealth(): Flow<LibraryHealthCounts>

    @Query("SELECT count(*) count, systemId systemId FROM games GROUP BY systemId")
    fun selectSystemsWithCount(): Flow<List<SystemCount>>

    @Insert
    fun insert(games: List<Game>): List<Long>

    @Delete
    fun delete(games: List<Game>)

    @Update
    suspend fun update(game: Game)

    @Query("UPDATE games SET isFavorite = :isFavorite WHERE id = :gameId")
    suspend fun updateFavorite(
        gameId: Int,
        isFavorite: Boolean,
    )

    @Query("UPDATE games SET customName = :customName WHERE id = :gameId")
    suspend fun updateCustomName(
        gameId: Int,
        customName: String?,
    )

    @Query("UPDATE games SET customCoverUri = :customCoverUri WHERE id = :gameId")
    suspend fun updateCustomCoverUri(
        gameId: Int,
        customCoverUri: String?,
    )

    @Update
    fun update(games: List<Game>)
}

data class SystemCount(val systemId: String, val count: Int)

data class LibraryHealthCounts(
    val gameCount: Int,
    val systemCount: Int,
    val missingArtworkCount: Int,
)
