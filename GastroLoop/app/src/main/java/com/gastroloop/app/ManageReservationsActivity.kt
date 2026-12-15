package com.gastroloop.app

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class ManageReservationsActivity : ComponentActivity() {

    private lateinit var reservationsContainer: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var statusFilter: Spinner

    private var isUpdating = false

    private val statuses = listOf(
        "All statuses",
        "PENDING",
        "READY",
        "COMPLETED",
        "CANCELLED"
    )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        if (!SessionManager.isAdmin()) {

            finish()

            return
        }

        setContentView(
            R.layout.activity_manage_reservations
        )

        reservationsContainer = findViewById(
            R.id.adminReservationsContainer
        )

        searchInput = findViewById(
            R.id.adminReservationSearch
        )

        statusFilter = findViewById(
            R.id.adminReservationFilter
        )

        findViewById<View>(
            R.id.manageReservationsBackButton
        ).setOnClickListener {

            if (!isUpdating) {

                finish()
            }
        }

        setupFilter()
        setupSearch()
        loadReservations()
        observeReservations()
    }

    override fun onResume() {

        super.onResume()

        if (!SessionManager.isAdmin()) {

            finish()

            return
        }

        if (::reservationsContainer.isInitialized) {

            loadReservations()
        }
    }

    // Observe Room initialization
    private fun observeReservations() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .reservationsReady.collect {

                        loadReservations()
                    }
            }
        }
    }

    // Configure status filter
    private fun setupFilter() {

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statuses
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        statusFilter.adapter = adapter

        statusFilter.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    loadReservations()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }
    }

    // Configure reservation search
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

                    loadReservations()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    // Load and filter reservations
    private fun loadReservations() {

        reservationsContainer.removeAllViews()

        if (!ReservationRepository.isReady) {

            findViewById<TextView>(
                R.id.adminTotalReservations
            ).text = "-"

            findViewById<TextView>(
                R.id.adminPendingReservations
            ).text = "-"

            findViewById<View>(
                R.id.adminEmptyReservations
            ).visibility = View.GONE

            addText(
                reservationsContainer,
                "Loading reservations...",
                14f,
                "#45281F"
            )

            return
        }

        val allReservations =
            ReservationRepository.getAllReservations()

        val query = searchInput.text
            .toString()
            .trim()

        val selectedStatus =
            statusFilter.selectedItem?.toString()
                ?: "All statuses"

        val filteredReservations =
            allReservations.filter { reservation ->

                val matchesSearch =
                    reservation.id.contains(
                        query,
                        ignoreCase = true
                    ) ||

                            reservation.customerName.contains(
                                query,
                                ignoreCase = true
                            ) ||

                            reservation.customerEmail.contains(
                                query,
                                ignoreCase = true
                            )

                val matchesStatus =
                    selectedStatus == "All statuses" ||
                            reservation.status == selectedStatus

                matchesSearch && matchesStatus
            }

        findViewById<TextView>(
            R.id.adminTotalReservations
        ).text = allReservations.size.toString()

        findViewById<TextView>(
            R.id.adminPendingReservations
        ).text = allReservations.count {

            it.status == "PENDING"

        }.toString()

        findViewById<View>(
            R.id.adminEmptyReservations
        ).visibility =
            if (filteredReservations.isEmpty()) {

                View.VISIBLE

            } else {

                View.GONE
            }

        for (reservation in filteredReservations) {

            val card = createReservationCard(
                reservation
            )

            reservationsContainer.addView(card)
        }
    }

    // Create reservation card
    private fun createReservationCard(
        reservation: Reservation
    ): LinearLayout {

        val card = LinearLayout(this)

        card.orientation = LinearLayout.VERTICAL

        card.background = createBackground(
            "#FFFFFF",
            16
        )

        card.setPadding(
            dp(16),
            dp(16),
            dp(16),
            dp(16)
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = dp(14)

        card.layoutParams = params

        // Reservation identification
        addText(
            card,
            "Reservation ${reservation.id}",
            18f,
            "#45281F",
            true
        )

        addText(
            card,
            reservation.date,
            12f,
            "#8B7B73"
        )

        // Reservation status
        val statusText = addText(
            card,
            reservation.status,
            13f,
            getStatusColor(reservation.status),
            true
        )

        statusText.setPadding(
            dp(10),
            dp(8),
            dp(10),
            dp(8)
        )

        statusText.background = createBackground(
            getStatusBackground(reservation.status),
            8
        )

        addDivider(card)

        // Customer information
        addText(
            card,
            "Customer",
            15f,
            "#45281F",
            true
        )

        addText(
            card,
            reservation.customerName,
            14f,
            "#45281F"
        )

        addText(
            card,
            reservation.customerEmail,
            13f,
            "#8B7B73"
        )

        addDivider(card)

        // Reserved products
        addText(
            card,
            "Reserved products",
            15f,
            "#45281F",
            true
        )

        for (item in reservation.items) {

            addText(
                card,
                "${item.name} x${item.quantity}",
                14f,
                "#45281F",
                true
            )

            addText(
                card,
                item.restaurant,
                12f,
                "#8B7B73"
            )

            addText(
                card,
                formatPrice(
                    item.price * item.quantity
                ),
                13f,
                "#C45C42"
            )
        }

        addDivider(card)

        addText(
            card,
            "Payment: ${
                getPaymentName(
                    reservation.paymentMethod
                )
            }",
            13f,
            "#8B7B73"
        )

        addText(
            card,
            "Total: ${formatPrice(reservation.total)}",
            19f,
            "#C45C42",
            true
        )

        // Available actions
        when (reservation.status) {

            "PENDING" -> {

                addActionButton(
                    card,
                    "Mark as ready",
                    "#438451",
                    "#FFFFFF"
                ) {

                    confirmStatusChange(
                        reservation,
                        "READY"
                    )
                }

                addCancelButton(
                    card,
                    reservation
                )
            }

            "READY" -> {

                addActionButton(
                    card,
                    "Mark as completed",
                    "#438451",
                    "#FFFFFF"
                ) {

                    confirmStatusChange(
                        reservation,
                        "COMPLETED"
                    )
                }

                addCancelButton(
                    card,
                    reservation
                )
            }

            "COMPLETED" -> {

                addText(
                    card,
                    "This reservation has been completed.",
                    13f,
                    "#438451"
                )
            }

            "CANCELLED" -> {

                addText(
                    card,
                    "This reservation has been cancelled.",
                    13f,
                    "#B33A3A"
                )
            }
        }

        return card
    }

    // Add cancellation button
    private fun addCancelButton(
        container: LinearLayout,
        reservation: Reservation
    ) {

        addActionButton(
            container,
            "Cancel reservation",
            "#FCE0E0",
            "#B33A3A"
        ) {

            confirmStatusChange(
                reservation,
                "CANCELLED"
            )
        }
    }

    // Confirm status update
    private fun confirmStatusChange(
        reservation: Reservation,
        newStatus: String
    ) {

        if (isUpdating) return

        val message = when (newStatus) {

            "READY" ->
                "Mark this reservation as ready for pickup?"

            "COMPLETED" ->
                "Confirm that the customer received the order?"

            "CANCELLED" ->
                "Cancel this reservation? Products from existing offers will be returned to inventory."

            else ->
                "Update this reservation?"
        }

        AlertDialog.Builder(this)
            .setTitle("Confirm status change")
            .setMessage(message)
            .setNegativeButton("Go back", null)
            .setPositiveButton("Confirm") { _, _ ->

                updateReservation(
                    reservation,
                    newStatus
                )
            }
            .show()
    }

    // Update reservation in Room
    private fun updateReservation(
        reservation: Reservation,
        newStatus: String
    ) {

        if (isUpdating) return

        isUpdating = true

        loadReservations()

        lifecycleScope.launch {

            try {

                val updated =
                    ReservationRepository.updateStatus(
                        reservation.id,
                        newStatus
                    )

                if (updated) {

                    showMessage(
                        "Reservation updated successfully"
                    )

                } else {

                    showMessage(
                        "Unable to update reservation"
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage(
                    "Unable to update reservation"
                )

            } finally {

                isUpdating = false

                loadReservations()
            }
        }
    }

    // Create text view
    private fun addText(
        container: LinearLayout,
        value: String,
        size: Float,
        color: String,
        bold: Boolean = false
    ): TextView {

        val textView = TextView(this)

        textView.text = value

        textView.textSize = size

        textView.setTextColor(
            Color.parseColor(color)
        )

        if (bold) {

            textView.setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = dp(5)

        container.addView(
            textView,
            params
        )

        return textView
    }

    // Create action button
    private fun addActionButton(
        container: LinearLayout,
        title: String,
        backgroundColor: String,
        textColor: String,
        action: () -> Unit
    ) {

        val button = Button(this)

        button.isEnabled = !isUpdating

        button.text = title
        button.isAllCaps = false
        button.textSize = 14f

        button.setTextColor(
            Color.parseColor(textColor)
        )

        button.background = createBackground(
            backgroundColor,
            12
        )

        button.backgroundTintList =
            ColorStateList.valueOf(
                Color.parseColor(backgroundColor)
            )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(48)
        )

        params.topMargin = dp(10)

        button.setOnClickListener {

            action()
        }

        container.addView(button, params)
    }

    // Create divider
    private fun addDivider(
        container: LinearLayout
    ) {

        val divider = View(this)

        divider.setBackgroundColor(
            Color.parseColor("#EADFD8")
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(1)
        )

        params.topMargin = dp(10)
        params.bottomMargin = dp(12)

        container.addView(
            divider,
            params
        )
    }

    // Create rounded background
    private fun createBackground(
        color: String,
        radius: Int
    ): GradientDrawable {

        val background = GradientDrawable()

        background.setColor(
            Color.parseColor(color)
        )

        background.cornerRadius =
            dp(radius).toFloat()

        return background
    }

    // Get status text color
    private fun getStatusColor(
        status: String
    ): String {

        return when (status) {

            "PENDING" -> "#A66D13"
            "READY" -> "#2563A6"
            "COMPLETED" -> "#438451"
            "CANCELLED" -> "#B33A3A"

            else -> "#8B7B73"
        }
    }

    // Get status background color
    private fun getStatusBackground(
        status: String
    ): String {

        return when (status) {

            "PENDING" -> "#FFF0CD"
            "READY" -> "#E0EDFF"
            "COMPLETED" -> "#E2F2E4"
            "CANCELLED" -> "#FCE0E0"

            else -> "#F2E7DE"
        }
    }

    // Get payment method name
    private fun getPaymentName(
        method: String
    ): String {

        return when (method) {

            "PICKUP" -> "Pay at pickup"
            "SINPE" -> "SINPE Mobile"
            "CARD" -> "Credit or debit card"

            else -> method
        }
    }

    // Format prices
    private fun formatPrice(
        price: Int
    ): String {

        val formatter =
            NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("es-CR")
            )

        return "\u20A1${formatter.format(price)}"
    }

    // Convert dp to pixels
    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    // Display messages
    private fun showMessage(
        message: String
    ) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}