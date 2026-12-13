package com.gastroloop.app

import com.gastroloop.app.domain.model.FoodOffer

object FavoritesRepository {

    private val repository = RepositoryProvider.repository

    private val favorites =
        mutableMapOf<String, MutableSet<Int>>()

    private fun hasCustomerSession(): Boolean {

        return SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin()
    }

    private fun currentFavorites(): MutableSet<Int> {

        val email = SessionManager.email.lowercase()

        return favorites.getOrPut(email) {
            mutableSetOf()
        }
    }

    fun isFavorite(offerId: Int): Boolean {

        if (!hasCustomerSession()) {
            return false
        }

        return currentFavorites().contains(offerId)
    }

    fun toggleFavorite(offerId: Int): Boolean {

        if (!hasCustomerSession()) {
            return false
        }

        val offer = repository.getFoodOfferById(
            offerId
        ) ?: return false

        val items = currentFavorites()

        return if (items.contains(offer.id)) {

            items.remove(offer.id)

            false

        } else {

            items.add(offer.id)

            true
        }
    }

    fun removeFavorite(offerId: Int) {

        if (!hasCustomerSession()) {
            return
        }

        currentFavorites().remove(offerId)
    }

    fun getFavorites(): List<FoodOffer> {

        if (!hasCustomerSession()) {
            return emptyList()
        }

        val items = currentFavorites()

        items.removeAll {
            repository.getFoodOfferById(it) == null
        }

        return items.mapNotNull {
            repository.getFoodOfferById(it)
        }.reversed()
    }

    fun getFavoritesCount(): Int {

        return getFavorites().size
    }
}