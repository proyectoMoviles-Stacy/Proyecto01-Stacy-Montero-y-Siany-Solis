package com.gastroloop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gastroloop.app.data.local.entities.FavoriteEntity

@Dao
interface FavoriteDao {

    // Get all favorites
    @Query("SELECT * FROM favorites ORDER BY createdAt ASC")
    suspend fun getAllFavorites(): List<FavoriteEntity>

    // Get favorites by customer
    @Query(
        "SELECT * FROM favorites " +
                "WHERE userEmail = :email " +
                "ORDER BY createdAt DESC"
    )
    suspend fun getFavoritesByUser(
        email: String
    ): List<FavoriteEntity>

    // Add a favorite
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(
        favorite: FavoriteEntity
    ): Long

    // Remove a favorite
    @Query(
        "DELETE FROM favorites " +
                "WHERE userEmail = :email AND offerId = :offerId"
    )
    suspend fun deleteFavorite(
        email: String,
        offerId: Int
    ): Int
}