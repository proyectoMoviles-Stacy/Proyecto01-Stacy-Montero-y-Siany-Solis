package com.gastroloop.app

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.gastroloop.app.domain.model.FoodOffer
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class OffersActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var allOffers: List<FoodOffer>? = null

    private lateinit var restaurantsContainer: LinearLayout
    private lateinit var searchInput: EditText

    private val expandedRestaurants = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_offers)

        restaurantsContainer = findViewById(
            R.id.restaurantsContainer
        )

        searchInput = findViewById(
            R.id.restaurantSearchInput
        )

        setupSearch()
        setupNavigation()
        setupMapButton()
        observeOffers()
    }

    override fun onResume() {
        super.onResume()

        if (::restaurantsContainer.isInitialized) {
            displayRestaurants()
        }
    }

    // Open the offers map
    private fun setupMapButton() {

        findViewById<Button>(
            R.id.openMapButton
        ).setOnClickListener {

            val intent = Intent(
                this,
                OffersMapActivity::class.java
            )

            startActivity(intent)
        }
    }

    // Search restaurants and offers
    private fun setupSearch() {

        searchInput.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    displayRestaurants()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    // Observe the shared Room catalog
    private fun observeOffers() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .catalogOffers.collect { offers ->

                        if (offers != null) {
                            allOffers = offers
                            displayRestaurants()
                        }
                    }
            }
        }
    }

    // Display restaurants with available offers
    private fun displayRestaurants() {

        val storedOffers = allOffers ?: return

        val query = searchInput.text
            .toString()
            .trim()

        val availableOffers = storedOffers.filter {

            it.isAvailable &&
                    it.quantityAvailable > 0
        }

        val filteredOffers =
            availableOffers.filter { offer ->

                val restaurantName =
                    RepositoryProvider.getRestaurantName(
                        offer.restaurantId
                    )

                val categoryName =
                    RepositoryProvider.getCategoryName(
                        offer.categoryId
                    )

                restaurantName.contains(
                    query,
                    ignoreCase = true
                ) ||

                        offer.name.contains(
                            query,
                            ignoreCase = true
                        ) ||

                        offer.description.contains(
                            query,
                            ignoreCase = true
                        ) ||

                        categoryName.contains(
                            query,
                            ignoreCase = true
                        )
            }

        val groupedOffers = filteredOffers.groupBy {
            it.restaurantId
        }

        restaurantsContainer.removeAllViews()

        findViewById<TextView>(
            R.id.restaurantsCount
        ).text =
            "Available restaurants (${groupedOffers.size})"

        val emptyText = findViewById<View>(
            R.id.emptyRestaurantsText
        )

        if (groupedOffers.isEmpty()) {

            emptyText.visibility = View.VISIBLE

        } else {

            emptyText.visibility = View.GONE
        }

        for ((restaurantId, offers) in groupedOffers) {

            displayRestaurant(
                restaurantId,
                offers
            )
        }
    }

    // Create a restaurant card
    private fun displayRestaurant(
        restaurantId: Int,
        offers: List<FoodOffer>
    ) {

        val restaurant = repository.getRestaurantById(
            restaurantId
        )

        val restaurantName =
            RepositoryProvider.getRestaurantName(
                restaurantId
            )

        val restaurantView = layoutInflater.inflate(
            R.layout.item_restaurant,
            restaurantsContainer,
            false
        )

        restaurantView.findViewById<TextView>(
            R.id.restaurantCardName
        ).text = restaurantName

        val descriptionText =
            restaurantView.findViewById<TextView>(
                R.id.restaurantCardDescription
            )

        val description =
            restaurant?.description.orEmpty()

        if (description.isBlank()) {

            descriptionText.visibility = View.GONE

        } else {

            descriptionText.visibility = View.VISIBLE
            descriptionText.text = description
        }

        val totalUnits = offers.sumOf {
            it.quantityAvailable
        }

        restaurantView.findViewById<TextView>(
            R.id.restaurantCardOfferCount
        ).text =
            "${offers.size} offers · $totalUnits available units"

        val offersContainer =
            restaurantView.findViewById<LinearLayout>(
                R.id.restaurantOffersContainer
            )

        val showOffersButton =
            restaurantView.findViewById<Button>(
                R.id.restaurantShowOffersButton
            )

        for (offer in offers) {

            addOfferCard(
                offersContainer,
                offer
            )
        }

        if (restaurantId in expandedRestaurants) {

            offersContainer.visibility = View.VISIBLE
            showOffersButton.text = "Hide offers"

        } else {

            offersContainer.visibility = View.GONE
            showOffersButton.text = "View offers"
        }

        showOffersButton.setOnClickListener {

            if (offersContainer.visibility == View.VISIBLE) {

                offersContainer.visibility = View.GONE

                showOffersButton.text = "View offers"

                expandedRestaurants.remove(
                    restaurantId
                )

            } else {

                offersContainer.visibility = View.VISIBLE

                showOffersButton.text = "Hide offers"

                expandedRestaurants.add(
                    restaurantId
                )
            }
        }

        restaurantsContainer.addView(
            restaurantView
        )
    }

    // Create an offer card
    private fun addOfferCard(
        container: LinearLayout,
        offer: FoodOffer
    ) {

        val itemView = layoutInflater.inflate(
            R.layout.item_food_offer,
            container,
            false
        )

        itemView.findViewById<TextView>(
            R.id.catalogOfferName
        ).text = offer.name

        itemView.findViewById<TextView>(
            R.id.catalogOfferRestaurant
        ).text =
            RepositoryProvider.getRestaurantName(
                offer.restaurantId
            )

        val originalPriceText =
            itemView.findViewById<TextView>(
                R.id.catalogOfferOriginalPrice
            )

        originalPriceText.text =
            formatPrice(offer.originalPrice)

        originalPriceText.paintFlags =
            originalPriceText.paintFlags or
                    Paint.STRIKE_THRU_TEXT_FLAG

        itemView.findViewById<TextView>(
            R.id.catalogOfferPrice
        ).text =
            formatPrice(offer.discountedPrice)

        val discount = if (offer.originalPrice > 0) {

            (
                    (offer.originalPrice -
                            offer.discountedPrice) /
                            offer.originalPrice * 100
                    ).roundToInt()

        } else {

            0
        }

        itemView.findViewById<TextView>(
            R.id.catalogOfferDiscount
        ).text = getString(
            R.string.discount_savings,
            discount
        )

        itemView.findViewById<TextView>(
            R.id.catalogOfferStock
        ).text =
            "Available units: ${offer.quantityAvailable}"

        itemView.setOnClickListener {

            val intent = Intent(
                this,
                FoodDetailActivity::class.java
            )

            intent.putExtra(
                "offerId",
                offer.id
            )

            startActivity(intent)
        }

        container.addView(itemView)
    }

    // Bottom navigation
    private fun setupNavigation() {

        findViewById<View>(
            R.id.restaurantsNavHome
        ).setOnClickListener {

            openHome()
        }

        findViewById<View>(
            R.id.restaurantsNavRestaurants
        ).setOnClickListener {

            searchInput.text.clear()

            displayRestaurants()
        }

        findViewById<View>(
            R.id.restaurantsNavCart
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    CartActivity::class.java
                )
            )
        }

        findViewById<View>(
            R.id.restaurantsNavProfile
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )
        }
    }

    private fun openHome() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        )

        startActivity(intent)

        finish()
    }

    // Format prices
    private fun formatPrice(price: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale.forLanguageTag("es-CR")
            )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }
}