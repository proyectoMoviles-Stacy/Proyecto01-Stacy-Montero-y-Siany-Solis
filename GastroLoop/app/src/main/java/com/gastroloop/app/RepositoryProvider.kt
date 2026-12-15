package com.gastroloop.app

import android.content.Context
import com.gastroloop.app.data.memory.MemoryDataRepository
import com.gastroloop.app.domain.model.FoodOffer
import com.gastroloop.app.domain.model.Restaurant
import com.gastroloop.app.domain.model.FoodCategory
import org.json.JSONObject

object RepositoryProvider {

    val repository = MemoryDataRepository()

    private var initialized = false
    private var lastOfferId = 0

    fun initialize(context: Context) {

        if (initialized) return

        // Load restaurant and category information only
        loadCatalog(
            context,
            repository,
            includeOffers = false
        )

        initialized = true
    }

    // Get original offers when Room creates the database
    fun getInitialOffers(context: Context): List<FoodOffer> {

        val initialRepository = MemoryDataRepository()

        loadCatalog(context, initialRepository)

        return initialRepository.getFoodOffers()
    }

    private fun loadCatalog(
        context: Context,
        target: MemoryDataRepository,
        includeOffers: Boolean = true
    ) {

        val language = if (
            context.resources.configuration.locales[0].language == "es"
        ) "es" else "en"

        val jsonText = context.assets.open("offers.json")
            .bufferedReader()
            .use { it.readText() }

        val offers = JSONObject(jsonText)
            .getJSONArray("offers")

        for (i in 0 until offers.length()) {

            val item = offers.getJSONObject(i)

            val offerId = item.getInt("id")
            val restaurantId = offerId + 100
            val categoryId = offerId + 100

            val restaurant = Restaurant(
                id = restaurantId,
                name = item.getString("restaurant"),
                description = "",
                address = item.getJSONObject("address")
                    .getString(language),
                latitude = 0.0,
                longitude = 0.0,
                phone = "",
                imageUrl = ""
            )

            val category = FoodCategory(
                id = categoryId,
                name = item.getJSONObject("category")
                    .getString(language),
                description = "",
                imageUrl = ""
            )

            if (target.getRestaurantById(restaurantId) == null) {
                target.addRestaurant(restaurant)
            }

            if (target.getCategories().none {
                    it.id == categoryId
                }
            ) {
                target.addCategory(category)
            }

            if (!includeOffers) continue

            val offer = FoodOffer(
                id = offerId,
                restaurantId = restaurantId,
                categoryId = categoryId,
                name = item.getJSONObject("name")
                    .getString(language),
                description = item.getJSONObject("description")
                    .getString(language),
                originalPrice = item.getDouble("originalPrice"),
                discountedPrice = item.getDouble("discountedPrice"),
                quantityAvailable = item.getInt("quantityAvailable"),
                imageUrl = "",
                pickupStartTime = "14:00",
                pickupEndTime = if (offerId == 1) {
                    "19:30"
                } else {
                    "20:00"
                },
                isAvailable = item.getInt("quantityAvailable") > 0
            )

            if (target.getFoodOfferById(offerId) == null) {
                target.addFoodOffer(offer)
            }
        }
    }

    // Kept for compatibility
    fun generateOfferId(): Int {

        val currentMaxId = repository.getFoodOffers()
            .maxOfOrNull { it.id } ?: 0

        lastOfferId = maxOf(
            lastOfferId,
            currentMaxId
        ) + 1

        return lastOfferId
    }

    fun getRestaurantName(restaurantId: Int): String {

        return repository.getRestaurantById(
            restaurantId
        )?.name ?: "GastroLoop"
    }

    fun getCategoryName(categoryId: Int): String {

        return repository.getCategories().find {
            it.id == categoryId
        }?.name ?: "Food"
    }
}