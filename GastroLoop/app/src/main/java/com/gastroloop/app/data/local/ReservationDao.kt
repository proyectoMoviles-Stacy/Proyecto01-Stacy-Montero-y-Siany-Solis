package com.gastroloop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.gastroloop.app.data.local.entities.ReservationEntity
import com.gastroloop.app.data.local.entities.ReservationItemEntity

@Dao
interface ReservationDao {

    // Get all reservations
    @Query("SELECT * FROM reservations ORDER BY id ASC")
    suspend fun getAllReservations(): List<ReservationEntity>

    // Get a reservation by ID
    @Query("SELECT * FROM reservations WHERE id = :id")
    suspend fun getReservationById(
        id: Int
    ): ReservationEntity?

    // Get reservation products
    @Query(
        "SELECT * FROM reservation_items WHERE reservationId = :id"
    )
    suspend fun getReservationItems(
        id: Int
    ): List<ReservationItemEntity>

    // Insert reservation
    @Insert
    suspend fun insertReservation(
        reservation: ReservationEntity
    ): Long

    // Insert reservation products
    @Insert
    suspend fun insertItems(
        items: List<ReservationItemEntity>
    )

    // Update reservation status
    @Query(
        "UPDATE reservations SET status = :status WHERE id = :id"
    )
    suspend fun updateStatus(
        id: Int,
        status: String
    ): Int
}