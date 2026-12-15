package com.gastroloop.app.domain.repository

import com.gastroloop.app.domain.model.FoodOffer
import kotlinx.coroutines.flow.Flow

interface IFoodOfferRepository {

    fun getOffers(): Flow<List<FoodOffer>>

    suspend fun getById(id: Int): FoodOffer?

    suspend fun addOffer(offer: FoodOffer)

    suspend fun updateOffer(offer: FoodOffer)

    suspend fun deleteOffer(id: Int)
}