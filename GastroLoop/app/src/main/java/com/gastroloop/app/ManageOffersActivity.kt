package com.gastroloop.app

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.gastroloop.app.domain.model.FoodOffer
import java.text.NumberFormat
import java.util.Locale

class ManageOffersActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private lateinit var offersContainer: LinearLayout
    private lateinit var searchInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isAdmin()) {
            finish()
            return
        }

        setContentView(R.layout.activity_manage_offers)

        offersContainer = findViewById(R.id.offersContainer)
        searchInput = findViewById(R.id.searchOfferInput)

        setupButtons()
        setupSearch()
        loadOffers()
    }

    override fun onResume() {
        super.onResume()

        if (!SessionManager.isAdmin()) {
            finish()
            return
        }

        if (::offersContainer.isInitialized) {
            loadOffers()
        }
    }

    private fun setupButtons() {

        findViewById<View>(
            R.id.manageOffersBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<Button>(
            R.id.addOfferButton
        ).setOnClickListener {
            showOfferForm()
        }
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
                    loadOffers()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    private fun loadOffers() {

        val allOffers = repository.getFoodOffers()

        val searchText = searchInput.text
            .toString()
            .trim()

        val filteredOffers = allOffers.filter {

            it.name.contains(
                searchText,
                ignoreCase = true
            ) ||

                    it.description.contains(
                        searchText,
                        ignoreCase = true
                    )
        }

        findViewById<TextView>(
            R.id.totalOffersText
        ).text = allOffers.size.toString()

        findViewById<TextView>(
            R.id.totalUnitsText
        ).text = allOffers.filter {
            it.isAvailable
        }.sumOf {
            it.quantityAvailable
        }.toString()

        offersContainer.removeAllViews()

        findViewById<View>(
            R.id.emptyOffersText
        ).visibility = if (filteredOffers.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }

        for (offer in filteredOffers) {

            val itemView = layoutInflater.inflate(
                R.layout.item_admin_offer,
                offersContainer,
                false
            )

            itemView.findViewById<TextView>(
                R.id.adminOfferName
            ).text = offer.name

            itemView.findViewById<TextView>(
                R.id.adminOfferDescription
            ).text = offer.description

            itemView.findViewById<TextView>(
                R.id.adminOfferPrice
            ).text = formatPrice(
                offer.discountedPrice
            )

            val originalPriceText =
                itemView.findViewById<TextView>(
                    R.id.adminOfferOriginalPrice
                )

            originalPriceText.text =
                formatPrice(offer.originalPrice)

            originalPriceText.paintFlags =
                originalPriceText.paintFlags or
                        Paint.STRIKE_THRU_TEXT_FLAG

            val discount = calculateDiscount(offer)

            itemView.findViewById<TextView>(
                R.id.adminOfferDiscount
            ).text = "-${"%.0f".format(discount)}%"

            itemView.findViewById<TextView>(
                R.id.adminOfferQuantity
            ).text =
                "Available units: ${offer.quantityAvailable}"

            itemView.findViewById<TextView>(
                R.id.adminOfferPickup
            ).text =
                "Pickup: ${offer.pickupStartTime} - " +
                        offer.pickupEndTime

            itemView.findViewById<Button>(
                R.id.adminEditOfferButton
            ).setOnClickListener {
                showOfferForm(offer)
            }

            itemView.findViewById<Button>(
                R.id.adminDeleteOfferButton
            ).setOnClickListener {
                showDeleteDialog(offer)
            }

            offersContainer.addView(itemView)
        }
    }

    private fun showOfferForm(
        existingOffer: FoodOffer? = null
    ) {

        if (!SessionManager.isAdmin()) {
            return
        }

        val form = LinearLayout(this)

        form.orientation = LinearLayout.VERTICAL

        form.setPadding(
            dp(20),
            dp(8),
            dp(20),
            dp(16)
        )

        val nameInput = createInput(
            form,
            "Offer name",
            InputType.TYPE_CLASS_TEXT
        )

        val descriptionInput = createInput(
            form,
            "Description",
            InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE
        )

        val priceInput = createInput(
            form,
            "Original price",
            InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
        )

        val discountInput = createInput(
            form,
            "Discount percentage (%)",
            InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
        )

        val quantityInput = createInput(
            form,
            "Available quantity",
            InputType.TYPE_CLASS_NUMBER
        )

        val pickupStartInput = createInput(
            form,
            "Pickup start time (HH:mm)",
            InputType.TYPE_CLASS_TEXT
        )

        val pickupEndInput = createInput(
            form,
            "Pickup end time (HH:mm)",
            InputType.TYPE_CLASS_TEXT
        )

        if (existingOffer != null) {

            nameInput.setText(existingOffer.name)

            descriptionInput.setText(
                existingOffer.description
            )

            priceInput.setText(
                existingOffer.originalPrice.toString()
            )

            discountInput.setText(
                String.format(
                    Locale.US,
                    "%.2f",
                    calculateDiscount(existingOffer)
                )
            )

            quantityInput.setText(
                existingOffer.quantityAvailable.toString()
            )

            pickupStartInput.setText(
                existingOffer.pickupStartTime
            )

            pickupEndInput.setText(
                existingOffer.pickupEndTime
            )
        }

        val scrollView = ScrollView(this)

        scrollView.addView(form)

        val dialog = AlertDialog.Builder(this)
            .setTitle(
                if (existingOffer == null) {
                    "Create new offer"
                } else {
                    "Edit offer"
                }
            )
            .setView(scrollView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(
                if (existingOffer == null) {
                    "Create"
                } else {
                    "Update"
                },
                null
            )
            .create()

        dialog.setOnShowListener {

            dialog.window?.clearFlags(
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
            )

            dialog.window?.setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                        android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )

            nameInput.requestFocus()

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val name = nameInput.text
                    .toString().trim()

                val description = descriptionInput.text
                    .toString().trim()

                val price = priceInput.text
                    .toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                val discount = discountInput.text
                    .toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                val quantity = quantityInput.text
                    .toString()
                    .toIntOrNull()

                val pickupStart = pickupStartInput.text
                    .toString().trim()

                val pickupEnd = pickupEndInput.text
                    .toString().trim()

                if (name.isEmpty()) {
                    nameInput.error = "Enter the offer name"
                    return@setOnClickListener
                }

                if (description.isEmpty()) {
                    descriptionInput.error =
                        "Enter a description"

                    return@setOnClickListener
                }

                if (price == null ||
                    !price.isFinite() ||
                    price <= 0
                ) {
                    priceInput.error = "Enter a valid price"
                    return@setOnClickListener
                }

                if (discount == null ||
                    !discount.isFinite() ||
                    discount < 0 ||
                    discount >= 100
                ) {
                    discountInput.error =
                        "Enter a discount between 0 and 99.99"

                    return@setOnClickListener
                }

                if (quantity == null || quantity < 0) {
                    quantityInput.error =
                        "Enter a valid quantity"

                    return@setOnClickListener
                }

                val timePattern = Regex(
                    "([01][0-9]|2[0-3]):[0-5][0-9]"
                )

                if (!timePattern.matches(pickupStart)) {
                    pickupStartInput.error =
                        "Use HH:mm format"

                    return@setOnClickListener
                }

                if (!timePattern.matches(pickupEnd)) {
                    pickupEndInput.error =
                        "Use HH:mm format"

                    return@setOnClickListener
                }

                if (pickupEnd <= pickupStart) {
                    pickupEndInput.error =
                        "End time must be after start time"

                    return@setOnClickListener
                }

                val discountedPrice =
                    price * (1 - discount / 100)

                if (existingOffer == null) {

                    val newOffer = FoodOffer(
                        id = RepositoryProvider.generateOfferId(),
                        restaurantId = 1,
                        categoryId = 1,
                        name = name,
                        description = description,
                        originalPrice = price,
                        discountedPrice = discountedPrice,
                        quantityAvailable = quantity,
                        imageUrl = "",
                        pickupStartTime = pickupStart,
                        pickupEndTime = pickupEnd,
                        isAvailable = quantity > 0
                    )

                    if (!SessionManager.isAdmin()) {
                        dialog.dismiss()
                        finish()
                        return@setOnClickListener
                    }

                    repository.addFoodOffer(newOffer)

                    searchInput.text.clear()

                    showMessage(
                        "Offer created successfully"
                    )

                    dialog.dismiss()
                    loadOffers()

                } else {

                    val updatedOffer = existingOffer.copy(
                        name = name,
                        description = description,
                        originalPrice = price,
                        discountedPrice = discountedPrice,
                        quantityAvailable = quantity,
                        pickupStartTime = pickupStart,
                        pickupEndTime = pickupEnd,
                        isAvailable = quantity > 0
                    )

                    AlertDialog.Builder(this)
                        .setTitle("Confirm update")
                        .setMessage(
                            "Are you sure you want to update this offer?"
                        )
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Update") { _, _ ->

                            if (SessionManager.isAdmin()) {

                                repository.updateFoodOffer(
                                    updatedOffer
                                )

                                showMessage(
                                    "Offer updated successfully"
                                )

                                dialog.dismiss()
                                loadOffers()
                            }
                        }
                        .show()
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteDialog(offer: FoodOffer) {

        AlertDialog.Builder(this)
            .setTitle("Delete offer")
            .setMessage(
                "Are you sure you want to delete ${offer.name}?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                if (SessionManager.isAdmin()) {

                    repository.deleteFoodOffer(offer.id)

                    showMessage(
                        "Offer deleted successfully"
                    )

                    loadOffers()
                }
            }
            .show()
    }

    private fun createInput(
        container: LinearLayout,
        label: String,
        type: Int
    ): EditText {

        val title = TextView(this)

        title.text = label
        title.textSize = 13f

        title.setTextColor(
            Color.parseColor("#45281F")
        )

        title.setPadding(
            0,
            dp(12),
            0,
            dp(4)
        )

        container.addView(title)

        val input = EditText(this)

        input.hint = label
        input.inputType = type
        input.textSize = 14f

        input.isEnabled = true
        input.isFocusable = true
        input.isFocusableInTouchMode = true
        input.isClickable = true
        input.isCursorVisible = true
        input.showSoftInputOnFocus = true

        input.setTextColor(
            Color.parseColor("#45281F")
        )

        container.addView(
            input,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        return input
    }

    private fun calculateDiscount(
        offer: FoodOffer
    ): Double {

        if (offer.originalPrice <= 0) {
            return 0.0
        }

        return (
                (offer.originalPrice - offer.discountedPrice) /
                        offer.originalPrice
                ) * 100
    }

    private fun formatPrice(price: Double): String {

        val formatter = NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CR")
        )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}