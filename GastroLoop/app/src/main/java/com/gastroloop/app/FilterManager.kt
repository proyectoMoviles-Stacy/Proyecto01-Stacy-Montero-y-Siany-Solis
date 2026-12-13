package com.gastroloop.app

import com.gastroloop.app.domain.model.FoodOffer

object FilterManager {

    var searchText = ""
    var categoryId = -1
    var maxPrice = Double.MAX_VALUE
    var minDiscount = 0
    var location = ""
    var availableOnly = true

    fun matches(offer: FoodOffer): Boolean {

        val restaurant =
            RepositoryProvider.repository.getRestaurantById(
                offer.restaurantId
            )

        val category =
            RepositoryProvider.getCategoryName(
                offer.categoryId
            )

        val restaurantName =
            RepositoryProvider.getRestaurantName(
                offer.restaurantId
            )

        val matchesSearch =
            searchText.isBlank() ||
                    offer.name.contains(searchText, ignoreCase = true) ||
                    offer.description.contains(searchText, ignoreCase = true) ||
                    restaurantName.contains(searchText, ignoreCase = true) ||
                    category.contains(searchText, ignoreCase = true)

        val matchesCategory =
            categoryId == -1 ||
                    offer.categoryId == categoryId

        val matchesPrice =
            offer.discountedPrice <= maxPrice

        val discount = if (offer.originalPrice > 0) {

            (offer.originalPrice - offer.discountedPrice) /
                    offer.originalPrice * 100

        } else {
            0.0
        }

        val matchesDiscount =
            discount + 0.000001 >= minDiscount

        val matchesLocation =
            location.isBlank() ||
                    restaurant?.address.orEmpty().contains(
                        location,
                        ignoreCase = true
                    )

        val matchesAvailability =
            !availableOnly ||
                    (offer.isAvailable && offer.quantityAvailable > 0)

        return matchesSearch &&
                matchesCategory &&
                matchesPrice &&
                matchesDiscount &&
                matchesLocation &&
                matchesAvailability
    }

    fun clear() {

        searchText = ""
        categoryId = -1
        maxPrice = Double.MAX_VALUE
        minDiscount = 0
        location = ""
        availableOnly = true
    }

    fun hasActiveFilters(): Boolean {

        return searchText.isNotBlank() ||
                categoryId != -1 ||
                maxPrice != Double.MAX_VALUE ||
                minDiscount > 0 ||
                location.isNotBlank() ||
                !availableOnly
    }
}