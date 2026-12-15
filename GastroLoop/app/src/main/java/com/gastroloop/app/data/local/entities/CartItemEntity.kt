package com.gastroloop.app.data.local.entities

import androidx.room.Entity

@Entity(
    tableName = "cart_items",
    primaryKeys = ["userEmail", "offerId"]
)
data class CartItemEntity(

    val userEmail: String,
    val offerId: Int,
    val name: String,
    val restaurant: String,
    val price: Int,
    val quantity: Int
)