package com.gastroloop.app

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

class FiltersActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private lateinit var searchInput: EditText
    private lateinit var categoryGroup: RadioGroup
    private lateinit var priceSeekBar: SeekBar
    private lateinit var discountSeekBar: SeekBar
    private lateinit var priceText: TextView
    private lateinit var discountText: TextView
    private lateinit var locationInput: EditText
    private lateinit var availableSwitch: Switch

    private var maximumPrice = 1000

    private val categoryButtons =
        mutableMapOf<Int, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_filters)

        searchInput = findViewById(
            R.id.filterSearchInput
        )

        categoryGroup = findViewById(
            R.id.filterCategoryGroup
        )

        priceSeekBar = findViewById(
            R.id.filterPriceSeekBar
        )

        discountSeekBar = findViewById(
            R.id.filterDiscountSeekBar
        )

        priceText = findViewById(
            R.id.filterPriceValues
        )

        discountText = findViewById(
            R.id.filterDiscountValue
        )

        locationInput = findViewById(
            R.id.filterLocationInput
        )

        availableSwitch = findViewById(
            R.id.filterAvailableSwitch
        )

        setupCategories()
        setupPriceRange()
        setupDiscountRange()
        setupButtons()
        restoreFilters()
    }

    private fun setupCategories() {

        categoryGroup.removeAllViews()
        categoryButtons.clear()

        addCategoryButton(
            -1,
            getString(R.string.filter_all)
        )

        val categories = repository.getCategories()
            .filter { it.isActive }

        for (category in categories) {

            addCategoryButton(
                category.id,
                category.name
            )
        }

        val allButton = categoryButtons.entries
            .find { it.value == -1 }?.key

        if (allButton != null) {
            categoryGroup.check(allButton)
        }
    }

    private fun addCategoryButton(
        categoryId: Int,
        name: String
    ) {

        val radioButton = RadioButton(this)

        radioButton.id = View.generateViewId()

        radioButton.text = name

        radioButton.textSize = 13f

        radioButton.setTextColor(
            Color.parseColor("#45281F")
        )

        radioButton.buttonTintList =
            ColorStateList.valueOf(
                Color.parseColor("#C45C42")
            )

        categoryButtons[radioButton.id] =
            categoryId

        categoryGroup.addView(radioButton)
    }

    private fun setupPriceRange() {

        val highestPrice =
            repository.getFoodOffers()
                .maxOfOrNull {
                    it.discountedPrice
                } ?: 1000.0

        maximumPrice = maxOf(
            1000,
            ceil(highestPrice / 500).toInt() * 500
        )

        priceSeekBar.max = 100

        priceSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    updatePriceText()
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )
    }

    private fun selectedPrice(): Int {

        return (
                maximumPrice *
                        priceSeekBar.progress / 100.0
                ).roundToInt()
    }

    private fun updatePriceText() {

        priceText.text =
            if (priceSeekBar.progress == 100) {

                "Any price"

            } else {

                "Up to ${formatPrice(selectedPrice())}"
            }
    }

    private fun setupDiscountRange() {

        discountSeekBar.max = 99

        discountSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    discountText.text = "$progress%"
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )
    }

    private fun restoreFilters() {

        searchInput.setText(
            FilterManager.searchText
        )

        locationInput.setText(
            FilterManager.location
        )

        availableSwitch.isChecked =
            FilterManager.availableOnly

        val selectedButton =
            categoryButtons.entries.find {

                it.value == FilterManager.categoryId

            }?.key

        if (selectedButton != null) {

            categoryGroup.check(selectedButton)
        }

        priceSeekBar.progress =
            if (FilterManager.maxPrice == Double.MAX_VALUE) {

                100

            } else {

                (
                        FilterManager.maxPrice /
                                maximumPrice * 100
                        ).roundToInt().coerceIn(0, 99)
            }

        discountSeekBar.progress =
            FilterManager.minDiscount

        updatePriceText()

        discountText.text =
            "${discountSeekBar.progress}%"
    }

    private fun setupButtons() {

        findViewById<View>(
            R.id.filterBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<Button>(
            R.id.applyFiltersButton
        ).setOnClickListener {

            applyFilters()
        }

        findViewById<Button>(
            R.id.clearFiltersButton
        ).setOnClickListener {

            clearForm()
        }
    }

    private fun applyFilters() {

        FilterManager.searchText =
            searchInput.text.toString().trim()

        FilterManager.location =
            locationInput.text.toString().trim()

        FilterManager.categoryId =
            categoryButtons[
                categoryGroup.checkedRadioButtonId
            ] ?: -1

        FilterManager.maxPrice =
            if (priceSeekBar.progress == 100) {

                Double.MAX_VALUE

            } else {

                selectedPrice().toDouble()
            }

        FilterManager.minDiscount =
            discountSeekBar.progress

        FilterManager.availableOnly =
            availableSwitch.isChecked

        setResult(RESULT_OK)

        finish()
    }

    private fun clearForm() {

        searchInput.text.clear()
        locationInput.text.clear()

        priceSeekBar.progress = 100
        discountSeekBar.progress = 0

        availableSwitch.isChecked = true

        val allButton = categoryButtons.entries
            .find { it.value == -1 }?.key

        if (allButton != null) {

            categoryGroup.check(allButton)
        }

        updatePriceText()

        discountText.text = "0%"
    }

    private fun formatPrice(price: Int): String {

        val formatter =
            NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("es-CR")
            )

        return "₡${formatter.format(price)}"
    }
}