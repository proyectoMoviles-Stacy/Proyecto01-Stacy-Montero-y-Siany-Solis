package com.gastroloop.app

import androidx.room.withTransaction
import com.gastroloop.app.data.local.AppDatabase
import com.gastroloop.app.data.local.entities.ReservationEntity
import com.gastroloop.app.data.local.entities.ReservationItemEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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

    private lateinit var database: AppDatabase

    private val reservations = mutableListOf<Reservation>()

    private val mutex = Mutex()

    var isReady = false
        private set

    // Load reservations from Room
    suspend fun initialize(db: AppDatabase) {

        if (isReady) return

        database = db

        val stored = database.withTransaction {

            database.reservationDao()
                .getAllReservations()
                .map { entity ->

                    toReservation(
                        entity,
                        database.reservationDao()
                            .getReservationItems(entity.id)
                    )
                }
        }

        reservations.clear()
        reservations.addAll(stored)

        isReady = true
    }

    // Save reservation, stock and cart in one transaction
    suspend fun createReservation(
        paymentMethod: String,
        reviewedItems: List<CartItem>
    ): Reservation? = mutex.withLock {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return@withLock null
        }

        if (paymentMethod !in listOf("PICKUP", "SINPE", "CARD")) {
            return@withLock null
        }

        val customer = UserRepository.findByEmail(
            SessionManager.email
        ) ?: return@withLock null

        val email = customer.email.trim().lowercase()

        val reservation = CartRepository.checkout(email) {

            database.withTransaction {

                val cart = database.cartDao()
                    .getItemsByEmail(email)

                if (cart.isEmpty()) {
                    return@withTransaction null
                }

                val items = mutableListOf<CartItem>()

                // Validate every product
                for (item in cart) {

                    val offer = database.foodOfferDao()
                        .getOfferById(item.offerId)
                        ?: return@withTransaction null

                    if (!offer.isAvailable ||
                        item.quantity <= 0 ||
                        item.quantity > offer.quantityAvailable
                    ) {
                        return@withTransaction null
                    }

                    items.add(
                        CartItem(
                            offer.id,
                            offer.name,
                            RepositoryProvider.getRestaurantName(
                                offer.restaurantId
                            ),
                            offer.discountedPrice.roundToInt(),
                            item.quantity
                        )
                    )
                }

                // Verify the customer reviewed the same products
                if (items.sortedBy { it.offerId } !=
                    reviewedItems.sortedBy { it.offerId }
                ) {
                    return@withTransaction null
                }

                val entity = ReservationEntity(
                    customerEmail = email,
                    customerName = customer.fullName,
                    total = items.sumOf {
                        it.price * it.quantity
                    },
                    paymentMethod = paymentMethod,
                    date = SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.getDefault()
                    ).format(Date())
                )

                val id = database.reservationDao()
                    .insertReservation(entity)
                    .toInt()

                val products = items.map {

                    ReservationItemEntity(
                        id,
                        it.offerId,
                        it.name,
                        it.restaurant,
                        it.price,
                        it.quantity
                    )
                }

                database.reservationDao()
                    .insertItems(products)

                // Update inventory
                for (item in items) {

                    val offer = checkNotNull(
                        database.foodOfferDao()
                            .getOfferById(item.offerId)
                    )

                    val remaining =
                        offer.quantityAvailable - item.quantity

                    check(
                        database.foodOfferDao().updateOffer(
                            offer.copy(
                                quantityAvailable = remaining,
                                isAvailable = remaining > 0
                            )
                        ) == 1
                    )
                }

                // Clear the cart after saving the reservation
                database.cartDao().clearCart(email)

                toReservation(
                    entity.copy(id = id),
                    products
                )
            }

        } ?: return@withLock null

        reservations.add(reservation)

        reservation
    }

    // Get customer reservations
    fun getCustomerReservations(): List<Reservation> {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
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

    // Get all reservations for administrators
    fun getAllReservations(): List<Reservation> {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
            !SessionManager.isAdmin()
        ) {
            return emptyList()
        }

        return reservations.reversed()
    }

    // Find a reservation by ID
    fun findById(id: String): Reservation? {

        if (!isReady ||
            !SessionManager.isLoggedIn()
        ) {
            return null
        }

        return reservations.find {

            it.id == id &&
                    (
                            SessionManager.isAdmin() ||
                                    it.customerEmail.equals(
                                        SessionManager.email,
                                        ignoreCase = true
                                    )
                            )
        }
    }

    // Update reservation status
    suspend fun updateStatus(
        id: String,
        newStatus: String
    ): Boolean = mutex.withLock {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
            !SessionManager.isAdmin()
        ) {
            return@withLock false
        }

        val number = id.removePrefix("GL-")
            .toIntOrNull()
            ?: return@withLock false

        val updated = database.withTransaction {

            val entity = database.reservationDao()
                .getReservationById(number)
                ?: return@withTransaction false

            val valid = when (entity.status) {

                "PENDING" ->
                    newStatus == "READY" ||
                            newStatus == "CANCELLED"

                "READY" ->
                    newStatus == "COMPLETED" ||
                            newStatus == "CANCELLED"

                else -> false
            }

            if (!valid) {
                return@withTransaction false
            }

            // Restore inventory when cancelled
            if (newStatus == "CANCELLED") {

                val items = database.reservationDao()
                    .getReservationItems(number)

                for (item in items) {

                    val offer = database.foodOfferDao()
                        .getOfferById(item.offerId)
                        ?: continue

                    val restored =
                        offer.quantityAvailable + item.quantity

                    check(
                        database.foodOfferDao().updateOffer(
                            offer.copy(
                                quantityAvailable = restored,
                                isAvailable = restored > 0
                            )
                        ) == 1
                    )
                }
            }

            check(
                database.reservationDao().updateStatus(
                    number,
                    newStatus
                ) == 1
            )

            true
        }

        if (updated) {

            reservations.find {
                it.id == id
            }?.status = newStatus
        }

        updated
    }

    // Convert Room entities to a reservation
    private fun toReservation(
        entity: ReservationEntity,
        products: List<ReservationItemEntity>
    ): Reservation {

        return Reservation(

            id = String.format(
                Locale.US,
                "GL-%04d",
                entity.id
            ),

            customerEmail = entity.customerEmail,
            customerName = entity.customerName,

            items = products.map {

                CartItem(
                    it.offerId,
                    it.name,
                    it.restaurant,
                    it.price,
                    it.quantity
                )
            },

            total = entity.total,
            paymentMethod = entity.paymentMethod,
            date = entity.date,
            status = entity.status
        )
    }
}