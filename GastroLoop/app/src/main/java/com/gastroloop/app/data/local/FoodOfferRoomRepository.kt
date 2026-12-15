package com.gastroloop.app.data.local

import com.gastroloop.app.data.local.entities.toDomain
import com.gastroloop.app.data.local.entities.toEntity
import com.gastroloop.app.domain.model.FoodOffer
import com.gastroloop.app.domain.repository.IFoodOfferRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FoodOfferRoomRepository(
    private val foodOfferDao: FoodOfferDao
) : IFoodOfferRepository {

    override fun getOffers(): Flow<List<FoodOffer>> {

        return foodOfferDao.getAllOffers().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: Int): FoodOffer? {

        return foodOfferDao.getOfferById(id)?.toDomain()
    }

    override suspend fun addOffer(offer: FoodOffer) {

        foodOfferDao.insertOffer(offer.toEntity())
    }

    override suspend fun updateOffer(offer: FoodOffer) {

        val updatedRows = foodOfferDao.updateOffer(
            offer.toEntity()
        )

        check(updatedRows > 0) {
            "Offer not found"
        }
    }

    override suspend fun deleteOffer(id: Int) {

        val deletedRows = foodOfferDao.deleteOfferById(id)

        check(deletedRows > 0) {
            "Offer not found"
        }
    }
}