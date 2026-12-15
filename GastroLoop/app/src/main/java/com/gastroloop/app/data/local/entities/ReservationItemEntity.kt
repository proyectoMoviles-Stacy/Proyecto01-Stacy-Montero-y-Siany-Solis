package com.gastroloop.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "reservation_items",
    primaryKeys = ["reservationId", "offerId"],
    foreignKeys = [
        ForeignKey(
            entity = ReservationEntity::class,
            parentColumns = ["id"],
            childColumns = ["reservationId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReservationItemEntity(

    val reservationId: Int,
    val offerId: Int,
    val name: String,
    val restaurant: String,
    val price: Int,
    val quantity: Int
)