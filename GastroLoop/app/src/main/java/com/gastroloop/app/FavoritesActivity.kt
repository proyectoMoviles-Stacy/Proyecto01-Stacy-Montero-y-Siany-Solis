package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.gastroloop.app.domain.model.FoodOffer
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class FavoritesActivity : ComponentActivity() {

    private lateinit var favoritesContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            finish()
            return
        }

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_favorites)

        favoritesContainer = findViewById(
            R.id.favoritesContainer
        )

        setupButtons()
        displayFavorites()
    }

    override fun onResume() {
        super.onResume()

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            finish()
            return
        }

        if (::favoritesContainer.isInitialized) {
            displayFavorites()
        }
    }

    private fun setupButtons() {

        findViewById<View>(
            R.id.favoritesBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<View>(
            R.id.favoritesExploreButton
        ).setOnClickListener {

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
    }

    private fun displayFavorites() {

        val favorites =
            FavoritesRepository.getFavorites()

        favoritesContainer.removeAllViews()

        findViewById<TextView>(
            R.id.favoritesCount
        ).text = "Saved offers (${favorites.size})"

        findViewById<View>(
            R.id.emptyFavoritesContainer
        ).visibility = if (favorites.isEmpty()) {

            View.VISIBLE

        } else {

            View.GONE
        }

        findViewById<View>(
            R.id.favoritesScrollView
        ).visibility = if (favorites.isEmpty()) {

            View.GONE

        } else {

            View.VISIBLE
        }

        for (offer in favorites) {

            addFavoriteCard(offer)
        }
    }

    private fun addFavoriteCard(
        offer: FoodOffer
    ) {

        val itemView = layoutInflater.inflate(
            R.layout.item_food_offer,
            favoritesContainer,
            false
        )

        itemView.findViewById<TextView>(
            R.id.catalogOfferName
        ).text = offer.name

        itemView.findViewById<TextView>(
            R.id.catalogOfferRestaurant
        ).text = RepositoryProvider.getRestaurantName(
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
        ).text = formatPrice(
            offer.discountedPrice
        )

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

        favoritesContainer.addView(itemView)

        val removeButton = Button(this)

        removeButton.text = "Remove from favorites"
        removeButton.textSize = 12f
        removeButton.isAllCaps = false

        removeButton.setTextColor(
            Color.parseColor("#C45C42")
        )

        removeButton.setBackgroundColor(
            Color.TRANSPARENT
        )

        removeButton.setOnClickListener {

            confirmRemove(offer)
        }

        favoritesContainer.addView(
            removeButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun confirmRemove(
        offer: FoodOffer
    ) {

        AlertDialog.Builder(this)
            .setTitle("Remove favorite")
            .setMessage(
                "Remove ${offer.name} from your favorites?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->

                FavoritesRepository.removeFavorite(
                    offer.id
                )

                displayFavorites()
            }
            .show()
    }

    private fun formatPrice(price: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale.forLanguageTag("es-CR")
            )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }
}