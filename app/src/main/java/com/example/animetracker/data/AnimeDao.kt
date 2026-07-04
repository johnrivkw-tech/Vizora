package com.example.animetracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimeDao {

    // Flow means the UI automatically re-renders whenever the table changes.
    // No ORDER BY here on purpose: the ViewModel re-sorts based on the
    // user's chosen sort option (title, rating, recently updated, progress),
    // so a fixed order at the query level would just get thrown away anyway.
    @Query("SELECT * FROM anime_table")
    fun getAllAnime(): Flow<List<Anime>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(anime: Anime)

    @Update
    suspend fun update(anime: Anime)

    @Delete
    suspend fun delete(anime: Anime)
}
