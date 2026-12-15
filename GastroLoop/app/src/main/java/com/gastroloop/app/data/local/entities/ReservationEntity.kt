package com.gastroloop.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reservations")
data class ReservationEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val customerEmail: String,
    val customerName: String,
    val total: Int,
    val paymentMethod: String,
    val date: String,
    val status: String = "PENDING"
)