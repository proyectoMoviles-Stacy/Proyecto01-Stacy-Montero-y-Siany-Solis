package com.gastroloop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.gastroloop.app.data.local.entities.AddressEntity

@Dao
interface AddressDao {

    // Get all addresses
    @Query("SELECT * FROM addresses ORDER BY id ASC")
    suspend fun getAllAddresses(): List<AddressEntity>

    // Get addresses by customer
    @Query("SELECT * FROM addresses WHERE email = :email ORDER BY id ASC")
    suspend fun getAddressesByEmail(
        email: String
    ): List<AddressEntity>

    // Add a new address
    @Insert
    suspend fun insertAddress(
        address: AddressEntity
    ): Long

    // Update an existing address
    @Query(
        """
        UPDATE addresses
        SET name = :name,
            province = :province,
            canton = :canton,
            description = :description
        WHERE id = :id AND email = :email
        """
    )
    suspend fun updateAddress(
        id: Int,
        email: String,
        name: String,
        province: String,
        canton: String,
        description: String
    ): Int

    // Delete an address
    @Query(
        "DELETE FROM addresses WHERE id = :id AND email = :email"
    )
    suspend fun deleteAddress(
        id: Int,
        email: String
    ): Int
}