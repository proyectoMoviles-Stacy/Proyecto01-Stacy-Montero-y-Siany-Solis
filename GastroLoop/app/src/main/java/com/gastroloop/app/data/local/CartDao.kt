package com.gastroloop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gastroloop.app.data.local.entities.CartItemEntity

@Dao
interface CartDao {

    // Get all cart items
    @Query("SELECT * FROM cart_items")
    suspend fun getAllItems(): List<CartItemEntity>

    // Get customer cart
    @Query(
        "SELECT * FROM cart_items WHERE userEmail = :email"
    )
    suspend fun getItemsByEmail(
        email: String
    ): List<CartItemEntity>

    // Add or update a cart item
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveItem(
        item: CartItemEntity
    )

    // Delete a cart item
    @Query(
        """
        DELETE FROM cart_items
        WHERE userEmail = :email AND offerId = :offerId
        """
    )
    suspend fun deleteItem(
        email: String,
        offerId: Int
    ): Int

    // Clear customer cart
    @Query(
        "DELETE FROM cart_items WHERE userEmail = :email"
    )
    suspend fun clearCart(
        email: String
    ): Int
}