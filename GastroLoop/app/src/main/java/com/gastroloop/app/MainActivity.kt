package com.gastroloop.app

import android.content.Intent
import android.graphics.Color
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
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private lateinit var catalogContainer: LinearLayout
    private lateinit var searchInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_main)

        if (SessionManager.isAdmin()) {

            startActivity(
                Intent(
                    this,
                    AdminDashboardActivity::class.java
                )
            )

            finish()
            return
        }

        searchInput = findViewById(
            R.id.searchInput
        )

        findViewById<View>(
            R.id.manageOffersButton
        ).visibility = View.GONE

        setupCatalog()
        setupNavigation()
        setupSearch()
        displayOffers()
    }

    override fun onResume() {
        super.onResume()

        if (::catalogContainer.isInitialized) {

            displayOffers()
        }
    }

    private fun setupCatalog() {

        val burgerCard = findViewById<View>(
            R.id.burgerCard
        )

        val pizzaCard = findViewById<View>(
            R.id.pizzaCard
        )

        val parent = burgerCard.parent as LinearLayout

        val position = parent.indexOfChild(
            burgerCard
        )

        parent.removeView(burgerCard)
        parent.removeView(pizzaCard)

        catalogContainer = LinearLayout(this)

        catalogContainer.orientation =
            LinearLayout.VERTICAL

        parent.addView(
            catalogContainer,
            position,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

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

                    displayOffers()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    private fun displayOffers() {

        val query = searchInput.text
            .toString()
            .trim()

        val offers = repository.getFoodOffers()
            .filter { offer ->

                val matchesSearch =
                    offer.name.contains(
                        query,
                        ignoreCase = true
                    ) ||

                            offer.description.contains(
                                query,
                                ignoreCase = true
                            ) ||

                            RepositoryProvider.getRestaurantName(
                                offer.restaurantId
                            ).contains(
                                query,
                                ignoreCase = true
                            ) ||

                            RepositoryProvider.getCategoryName(
                                offer.categoryId
                            ).contains(
                                query,
                                ignoreCase = true
                            )

                matchesSearch &&
                        FilterManager.matches(offer)
            }

        catalogContainer.removeAllViews()

        if (FilterManager.hasActiveFilters()) {

            addClearFiltersButton()
        }

        if (offers.isEmpty()) {

            val emptyText = TextView(this)

            emptyText.text =
                "No offers match your search"

            emptyText.textSize = 15f

            emptyText.setTextColor(
                Color.parseColor("#8B7B73")
            )

            emptyText.setPadding(
                10,
                30,
                10,
                30
            )

            catalogContainer.addView(emptyText)

            return
        }

        for (offer in offers) {

            val itemView = layoutInflater.inflate(
                R.layout.item_food_offer,
                catalogContainer,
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

            val discount = if (
                offer.originalPrice > 0
            ) {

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

            val stockText =
                itemView.findViewById<TextView>(
                    R.id.catalogOfferStock
                )

            if (offer.isAvailable &&
                offer.quantityAvailable > 0
            ) {

                stockText.text =
                    "Available units: ${offer.quantityAvailable}"

            } else {

                stockText.text = "Sold out"

                stockText.setTextColor(
                    Color.parseColor("#8B7B73")
                )
            }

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

            catalogContainer.addView(itemView)
        }
    }

    private fun addClearFiltersButton() {

        val clearButton = Button(this)

        clearButton.text = "Clear active filters"

        clearButton.isAllCaps = false

        clearButton.textSize = 13f

        clearButton.setTextColor(
            Color.parseColor("#C45C42")
        )

        clearButton.setBackgroundColor(
            Color.TRANSPARENT
        )

        clearButton.setOnClickListener {

            FilterManager.clear()

            searchInput.text.clear()

            displayOffers()
        }

        catalogContainer.addView(
            clearButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun setupNavigation() {

        findViewById<View>(
            R.id.navHome
        ).setOnClickListener {

            FilterManager.clear()

            searchInput.text.clear()

            displayOffers()
        }

        findViewById<View>(
            R.id.navRestaurants
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    OffersActivity::class.java
                )
            )
        }

        findViewById<View>(
            R.id.navCart
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    CartActivity::class.java
                )
            )
        }

        findViewById<View>(
            R.id.navProfile
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )
        }

        findViewById<View>(
            R.id.filterButton
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    FiltersActivity::class.java
                )
            )
        }
    }

    private fun formatPrice(
        price: Double
    ): String {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale.forLanguageTag("es-CR")
            )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }
}