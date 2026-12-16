package com.junebug.emulator.lib.library.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.junebug.emulator.lib.library.db.entity.DataFile

@Dao
interface DataFileDao {
    @Query("SELECT * FROM datafiles where gameId = :gameId")
    fun selectDataFilesForGame(gameId: Int): List<DataFile>

    @Query("SELECT * FROM datafiles WHERE lastIndexedAt < :lastIndexedAt")
    fun selectByLastIndexedAtLessThan(lastIndexedAt: Long): List<DataFile>

    @Insert
    fun insert(dataFile: DataFile)

    @Insert
    fun insert(dataFiles: List<DataFile>)

    @Query("DELETE FROM datafiles WHERE gameId IN (:gameIds)")
    suspend fun deleteForGames(gameIds: List<Int>)

    @Transaction
    suspend fun replaceForGames(
        gameIds: List<Int>,
        dataFiles: List<DataFile>,
    ) {
        if (gameIds.isEmpty()) return

        deleteForGames(gameIds)
        if (dataFiles.isNotEmpty()) insert(dataFiles)
    }

    @Delete
    fun delete(dataFiles: List<DataFile>)
}
