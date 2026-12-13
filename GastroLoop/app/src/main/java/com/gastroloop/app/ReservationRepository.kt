package com.gastroloop.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Reservation(
    val id: String,
    val customerEmail: String,
    val customerName: String,
    val items: List<CartItem>,
    val total: Int,
    val paymentMethod: String,
    val date: String,
    var status: String = "PENDING"
)

object ReservationRepository {

    private val repository = RepositoryProvider.repository

    private val reservations = mutableListOf<Reservation>()

    private var nextId = 1

    fun createReservation(
        paymentMethod: String
    ): Reservation? {

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return null
        }

        val customer = UserRepository.findByEmail(
            SessionManager.email
        ) ?: return null

        val items = CartRepository.getItems()

        if (items.isEmpty()) {
            return null
        }

        // Validate the availability of every product
        for (item in items) {

            val offer = repository.getFoodOfferById(
                item.offerId
            ) ?: return null

            if (!offer.isAvailable ||
                item.quantity <= 0 ||
                item.quantity > offer.quantityAvailable
            ) {
                return null
            }
        }

        val total = items.sumOf {
            it.price * it.quantity
        }

        val reservationId = String.format(
            Locale.US,
            "GL-%04d",
            nextId
        )

        val dateFormatter = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        )

        val reservation = Reservation(
            id = reservationId,
            customerEmail = customer.email,
            customerName = customer.fullName,
            items = items.map { it.copy() },
            total = total,
            paymentMethod = paymentMethod,
            date = dateFormatter.format(Date()),
            status = "PENDING"
        )

        // Update inventory after validating all products
        for (item in items) {

            val offer = repository.getFoodOfferById(
                item.offerId
            ) ?: return null

            val remainingQuantity =
                offer.quantityAvailable - item.quantity

            val updatedOffer = offer.copy(
                quantityAvailable = remainingQuantity,
                isAvailable = remainingQuantity > 0
            )

            repository.updateFoodOffer(
                updatedOffer
            )
        }

        reservations.add(reservation)

        nextId++

        CartRepository.clear()

        return reservation
    }

    fun getCustomerReservations(): List<Reservation> {

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return emptyList()
        }

        return reservations.filter {

            it.customerEmail.equals(
                SessionManager.email,
                ignoreCase = true
            )

        }.reversed()
    }

    fun getAllReservations(): List<Reservation> {

        if (!SessionManager.isAdmin()) {
            return emptyList()
        }

        return reservations.reversed()
    }

    fun findById(id: String): Reservation? {

        if (!SessionManager.isLoggedIn()) {
            return null
        }

        val reservation = reservations.find {
            it.id == id
        } ?: return null

        if (SessionManager.isAdmin()) {
            return reservation
        }

        return if (
            reservation.customerEmail.equals(
                SessionManager.email,
                ignoreCase = true
            )
        ) {
            reservation
        } else {
            null
        }
    }

    fun updateStatus(
        id: String,
        newStatus: String
    ): Boolean {

        if (!SessionManager.isAdmin()) {
            return false
        }

        val reservation = reservations.find {
            it.id == id
        } ?: return false

        val validTransition = when (
            reservation.status
        ) {

            "PENDING" ->
                newStatus == "READY" ||
                        newStatus == "CANCELLED"

            "READY" ->
                newStatus == "COMPLETED" ||
                        newStatus == "CANCELLED"

            else -> false
        }

        if (!validTransition) {
            return false
        }

        // Return products to inventory if cancelled
        if (newStatus == "CANCELLED") {

            restoreInventory(reservation)
        }

        reservation.status = newStatus

        return true
    }

    private fun restoreInventory(
        reservation: Reservation
    ) {

        for (item in reservation.items) {

            val offer = repository.getFoodOfferById(
                item.offerId
            ) ?: continue

            val restoredQuantity =
                offer.quantityAvailable + item.quantity

            val updatedOffer = offer.copy(
                quantityAvailable = restoredQuantity,
                isAvailable = restoredQuantity > 0
            )

            repository.updateFoodOffer(
                updatedOffer
            )
        }
    }
}