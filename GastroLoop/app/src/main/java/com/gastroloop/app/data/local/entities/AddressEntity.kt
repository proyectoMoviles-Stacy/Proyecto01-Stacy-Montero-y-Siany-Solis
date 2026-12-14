package com.gastroloop.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "addresses")
data class AddressEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val email: String,
    val name: String,
    val province: String,
    val canton: String,
    val description: String
)