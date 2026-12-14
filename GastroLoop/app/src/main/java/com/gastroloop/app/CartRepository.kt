package com.gastroloop.app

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

    private val carts =
        mutableMapOf<String, MutableList<CartItem>>()

    private fun hasCustomerSession(): Boolean {

        return SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin()
    }

    private fun currentCart(): MutableList<CartItem> {

        val email = SessionManager.email.lowercase()

        return carts.getOrPut(email) {
            mutableListOf()
        }
    }

    fun addItem(
        offerId: Int,
        name: String,
        restaurant: String,
        price: Int
    ) {

        if (!hasCustomerSession()) {
            return
        }

        val offer = repository.getFoodOfferById(offerId)
            ?: return

        if (!offer.isAvailable ||
            offer.quantityAvailable <= 0
        ) {
            return
        }

        synchronizeCart()

        val items = currentCart()

        val existingItem = items.find {
            it.offerId == offerId
        }

        if (existingItem != null) {

            if (existingItem.quantity <
                offer.quantityAvailable
            ) {
                existingItem.quantity++
            }

        } else {

            items.add(
                CartItem(
                    offerId = offerId,
                    name = offer.name,
                    restaurant =
                        RepositoryProvider.getRestaurantName(
                            offer.restaurantId
                        ),
                    price = offer.discountedPrice.roundToInt(),
                    quantity = 1
                )
            )
        }
    }

    private fun synchronizeCart() {

        if (!hasCustomerSession()) {
            return
        }

        val items = currentCart()

        val updatedItems = mutableListOf<CartItem>()

        for (item in items) {

            val offer = repository.getFoodOfferById(
                item.offerId
            ) ?: continue

            if (!offer.isAvailable ||
                offer.quantityAvailable <= 0
            ) {
                continue
            }

            updatedItems.add(
                CartItem(
                    offerId = offer.id,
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
            )
        }

        items.clear()
        items.addAll(updatedItems)
    }

    fun getItems(): List<CartItem> {

        if (!hasCustomerSession()) {
            return emptyList()
        }

        synchronizeCart()

        return currentCart().map {
            it.copy()
        }
    }

    fun increaseQuantity(offerId: Int) {

        if (!hasCustomerSession()) {
            return
        }

        synchronizeCart()

        val offer = repository.getFoodOfferById(
            offerId
        ) ?: return

        val item = currentCart().find {
            it.offerId == offerId
        } ?: return

        if (item.quantity < offer.quantityAvailable) {
            item.quantity++
        }
    }

    fun decreaseQuantity(offerId: Int) {

        if (!hasCustomerSession()) {
            return
        }

        val item = currentCart().find {
            it.offerId == offerId
        } ?: return

        if (item.quantity > 1) {
            item.quantity--
        } else {
            removeItem(offerId)
        }
    }

    fun removeItem(offerId: Int) {

        if (!hasCustomerSession()) {
            return
        }

        currentCart().removeAll {
            it.offerId == offerId
        }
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

    fun clear() {

        if (hasCustomerSession()) {
            currentCart().clear()
        }
    }
}