package com.gastroloop.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.gastroloop.app.domain.model.FoodOffer

@Entity(tableName = "food_offers")
data class FoodOfferEntity(

    @PrimaryKey(autoGenerate = true) val id: Int,
    val restaurantId: Int,
    val categoryId: Int,
    val name: String,
    val description: String,
    val originalPrice: Double,
    val discountedPrice: Double,
    val quantityAvailable: Int,
    val imageUrl: String,
    val pickupStartTime: String,
    val pickupEndTime: String,
    val isAvailable: Boolean = true
)

// Convert database entity to domain model
fun FoodOfferEntity.toDomain(): FoodOffer {

    return FoodOffer(
        id = id,
        restaurantId = restaurantId,
        categoryId = categoryId,
        name = name,
        description = description,
        originalPrice = originalPrice,
        discountedPrice = discountedPrice,
        quantityAvailable = quantityAvailable,
        imageUrl = imageUrl,
        pickupStartTime = pickupStartTime,
        pickupEndTime = pickupEndTime,
        isAvailable = isAvailable
    )
}

// Convert domain model to database entity
fun FoodOffer.toEntity(): FoodOfferEntity {

    return FoodOfferEntity(
        id = id,
        restaurantId = restaurantId,
        categoryId = categoryId,
        name = name,
        description = description,
        originalPrice = originalPrice,
        discountedPrice = discountedPrice,
        quantityAvailable = quantityAvailable,
        imageUrl = imageUrl,
        pickupStartTime = pickupStartTime,
        pickupEndTime = pickupEndTime,
        isAvailable = isAvailable
    )
}