package com.gastroloop.app

import com.gastroloop.app.data.local.FavoriteDao
import com.gastroloop.app.data.local.entities.FavoriteEntity
import com.gastroloop.app.domain.model.FoodOffer

object FavoritesRepository {

    private val repository = RepositoryProvider.repository

    private lateinit var favoriteDao: FavoriteDao

    private val favorites =
        mutableMapOf<String, MutableSet<Int>>()

    var isReady = false
        private set

    // Load favorites from Room
    suspend fun initialize(dao: FavoriteDao) {

        if (isReady) return

        favoriteDao = dao

        val storedFavorites = favoriteDao.getAllFavorites()

        favorites.clear()

        for (favorite in storedFavorites) {

            favorites.getOrPut(favorite.userEmail) {
                mutableSetOf()
            }.add(favorite.offerId)
        }

        isReady = true
    }

    private fun hasCustomerSession(): Boolean {

        return SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin()
    }

    private fun currentFavorites(): MutableSet<Int> {

        val email = SessionManager.email.trim().lowercase()

        return favorites.getOrPut(email) {
            mutableSetOf()
        }
    }

    // Check if an offer is saved
    fun isFavorite(offerId: Int): Boolean {

        if (!isReady || !hasCustomerSession()) {
            return false
        }

        return currentFavorites().contains(offerId)
    }

    // Add or remove a favorite
    suspend fun toggleFavorite(offerId: Int): Boolean {

        check(isReady && hasCustomerSession())

        val email = SessionManager.email.trim().lowercase()

        val offer = repository.getFoodOfferById(offerId)
            ?: error("Offer not found")

        val items = currentFavorites()

        return if (items.contains(offer.id)) {

            favoriteDao.deleteFavorite(
                email,
                offer.id
            )

            items.remove(offer.id)

            false

        } else {

            favoriteDao.insertFavorite(
                FavoriteEntity(
                    userEmail = email,
                    offerId = offer.id,
                    createdAt = System.currentTimeMillis()
                )
            )

            items.add(offer.id)

            true
        }
    }

    // Remove a saved offer
    suspend fun removeFavorite(offerId: Int) {

        check(isReady && hasCustomerSession())

        val email = SessionManager.email.trim().lowercase()

        val items = currentFavorites()

        favoriteDao.deleteFavorite(
            email,
            offerId
        )

        items.remove(offerId)
    }

    // Get customer favorites
    fun getFavorites(): List<FoodOffer> {

        if (!isReady || !hasCustomerSession()) {
            return emptyList()
        }

        return currentFavorites().mapNotNull {
            repository.getFoodOfferById(it)
        }.reversed()
    }

    fun getFavoritesCount(): Int {

        return getFavorites().size
    }
}