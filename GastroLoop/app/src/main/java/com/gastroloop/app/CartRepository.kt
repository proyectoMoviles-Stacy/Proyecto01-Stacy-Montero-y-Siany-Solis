package com.gastroloop.app

import com.gastroloop.app.data.local.AppDatabase
import com.gastroloop.app.data.local.entities.CartItemEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.room.withTransaction
import kotlin.math.roundToInt

data class CartItem(
    val offerId: Int,
    val name: String,
    val restaurant: String,
    val price: Int,
    var quantity: Int = 1
)

object CartRepository {

    private val repository = RepositoryProvider.repository

    private lateinit var database: AppDatabase

    private val carts =
        mutableMapOf<String, MutableList<CartItem>>()

    private val mutex = Mutex()

    var isReady = false
        private set

    // Initialize saved carts
    suspend fun initialize(db: AppDatabase) {

        if (isReady) return

        database = db

        reloadCartCache()

        isReady = true
    }

    private suspend fun reloadCartCache() {

        val stored = database.cartDao().getAllItems()

        carts.clear()

        for (item in stored) {

            getCart(item.userEmail).add(
                CartItem(
                    item.offerId,
                    item.name,
                    item.restaurant,
                    item.price,
                    item.quantity
                )
            )
        }
    }

    private fun hasCustomerSession(): Boolean {

        return SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin()
    }

    private fun currentEmail(): String {

        return SessionManager.email.trim().lowercase()
    }

    private fun getCart(email: String): MutableList<CartItem> {

        return carts.getOrPut(email) {
            mutableListOf()
        }
    }

    // Synchronize cart products with current offers
    suspend fun synchronizeOffers() = mutex.withLock {

        if (!isReady) return@withLock

        database.withTransaction {

            for (item in database.cartDao().getAllItems()) {

                val offer = database.foodOfferDao()
                    .getOfferById(item.offerId)

                if (offer == null ||
                    !offer.isAvailable ||
                    offer.quantityAvailable <= 0 ||
                    item.quantity <= 0
                ) {

                    database.cartDao().deleteItem(
                        item.userEmail,
                        item.offerId
                    )

                } else {

                    val updated = item.copy(

                        name = offer.name,

                        restaurant =
                            RepositoryProvider.getRestaurantName(
                                offer.restaurantId
                            ),

                        price = offer.discountedPrice.roundToInt(),

                        quantity = minOf(
                            item.quantity,
                            offer.quantityAvailable
                        )
                    )

                    if (updated != item) {

                        database.cartDao().saveItem(updated)
                    }
                }
            }
        }

        reloadCartCache()
    }

    // Add product
    suspend fun addItem(
        offerId: Int,
        name: String,
        restaurant: String,
        price: Int
    ): Boolean = mutex.withLock {

        if (!isReady || !hasCustomerSession()) {
            return@withLock false
        }

        val email = currentEmail()

        val offer = database.foodOfferDao()
            .getOfferById(offerId)
            ?: return@withLock false

        val quantity = getCart(email).find {
            it.offerId == offerId
        }?.quantity ?: 0

        if (!offer.isAvailable ||
            quantity >= offer.quantityAvailable
        ) {
            return@withLock false
        }

        saveItem(
            email,
            CartItem(
                offer.id,
                offer.name,
                RepositoryProvider.getRestaurantName(
                    offer.restaurantId
                ),
                offer.discountedPrice.roundToInt(),
                quantity + 1
            )
        )

        true
    }

    // Save item in Room
    private suspend fun saveItem(
        email: String,
        item: CartItem
    ) {

        database.cartDao().saveItem(
            CartItemEntity(
                email,
                item.offerId,
                item.name,
                item.restaurant,
                item.price,
                item.quantity
            )
        )

        val items = getCart(email)

        val index = items.indexOfFirst {
            it.offerId == item.offerId
        }

        if (index == -1) {

            items.add(item)

        } else {

            items[index] = item
        }
    }

    // Get customer cart
    fun getItems(): List<CartItem> {

        if (!isReady || !hasCustomerSession()) {
            return emptyList()
        }

        return getCart(currentEmail()).mapNotNull { item ->

            val offer = repository.getFoodOfferById(
                item.offerId
            ) ?: return@mapNotNull null

            if (!offer.isAvailable ||
                offer.quantityAvailable <= 0
            ) {
                return@mapNotNull null
            }

            item.copy(

                name = offer.name,

                restaurant =
                    RepositoryProvider.getRestaurantName(
                        offer.restaurantId
                    ),

                price = offer.discountedPrice.roundToInt(),

                quantity = minOf(
                    item.quantity,
                    offer.quantityAvailable
                )
            )
        }
    }

    // Increase quantity
    suspend fun increaseQuantity(
        offerId: Int
    ): Boolean = mutex.withLock {

        if (!isReady || !hasCustomerSession()) {
            return@withLock false
        }

        val email = currentEmail()

        val offer = database.foodOfferDao()
            .getOfferById(offerId)
            ?: return@withLock false

        val item = getCart(email).find {
            it.offerId == offerId
        } ?: return@withLock false

        if (!offer.isAvailable ||
            item.quantity >= offer.quantityAvailable
        ) {
            return@withLock false
        }

        saveItem(
            email,
            item.copy(
                quantity = item.quantity + 1
            )
        )

        true
    }

    // Decrease quantity
    suspend fun decreaseQuantity(
        offerId: Int
    ): Boolean = mutex.withLock {

        if (!isReady || !hasCustomerSession()) {
            return@withLock false
        }

        val email = currentEmail()

        val item = getItems().find {
            it.offerId == offerId
        } ?: return@withLock false

        if (item.quantity > 1) {

            saveItem(
                email,
                item.copy(
                    quantity = item.quantity - 1
                )
            )

        } else {

            database.cartDao().deleteItem(
                email,
                offerId
            )

            getCart(email).removeAll {
                it.offerId == offerId
            }
        }

        true
    }

    // Remove item
    suspend fun removeItem(
        offerId: Int
    ): Boolean = mutex.withLock {

        if (!isReady || !hasCustomerSession()) {
            return@withLock false
        }

        val email = currentEmail()

        database.cartDao().deleteItem(
            email,
            offerId
        )

        getCart(email).removeAll {
            it.offerId == offerId
        }

        true
    }

    fun getTotal(): Int {

        return getItems().sumOf {
            it.price * it.quantity
        }
    }

    fun getItemCount(): Int {

        return getItems().sumOf {
            it.quantity
        }
    }

    // Clear cart
    suspend fun clear() = mutex.withLock {

        if (isReady && hasCustomerSession()) {

            val email = currentEmail()

            database.cartDao().clearCart(email)

            getCart(email).clear()
        }
    }

    // Prevent cart changes during checkout
    suspend fun checkout(
        email: String,
        operation: suspend () -> Reservation?
    ): Reservation? = mutex.withLock {

        if (!isReady ||
            !hasCustomerSession() ||
            currentEmail() != email
        ) {
            return@withLock null
        }

        val reservation = operation()

        if (reservation != null) {

            getCart(email).clear()
        }

        reservation
    }
}