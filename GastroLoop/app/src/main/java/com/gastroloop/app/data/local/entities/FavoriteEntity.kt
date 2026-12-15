package com.gastroloop.app.data.local.entities

import androidx.room.Entity

@Entity(
    tableName = "favorites",
    primaryKeys = ["userEmail", "offerId"]
)
data class FavoriteEntity(

    val userEmail: String,
    val offerId: Int,
    val createdAt: Long
)