package com.gastroloop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gastroloop.app.data.local.entities.FoodOfferEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodOfferDao {

    @Query("SELECT * FROM food_offers ORDER BY id ASC")
    fun getAllOffers(): Flow<List<FoodOfferEntity>>

    @Query("SELECT * FROM food_offers WHERE id = :offerId")
    suspend fun getOfferById(
        offerId: Int
    ): FoodOfferEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOffer(
        offer: FoodOfferEntity
    )

    @Update
    suspend fun updateOffer(
        offer: FoodOfferEntity
    ): Int

    @Query("DELETE FROM food_offers WHERE id = :offerId")
    suspend fun deleteOfferById(
        offerId: Int
    ): Int
}