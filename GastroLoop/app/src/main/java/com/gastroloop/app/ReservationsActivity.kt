package com.gastroloop.app

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class ReservationsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {

            finish()

            return
        }

        setContentView(R.layout.activity_reservations)

        setupButtons()

        observeReservations()
    }

    override fun onResume() {

        super.onResume()

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {

            finish()

            return
        }

        displayReservations()
    }

    // Observe reservation initialization
    private fun observeReservations() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .reservationsReady.collect {

                        displayReservations()
                    }
            }
        }
    }

    // Configure buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.reservationsBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<Button>(
            R.id.reservationsExploreButton
        ).setOnClickListener {

            openHome()
        }
    }

    // Display customer reservations
    private fun displayReservations() {

        val container = findViewById<LinearLayout>(
            R.id.reservationsContainer
        )

        val emptyContainer = findViewById<View>(
            R.id.emptyReservationsContainer
        )

        val countText = findViewById<TextView>(
            R.id.reservationsCount
        )

        container.removeAllViews()

        if (!ReservationRepository.isReady) {

            countText.text = "Loading reservations..."

            emptyContainer.visibility = View.GONE

            return
        }

        val reservations =
            ReservationRepository.getCustomerReservations()

        countText.text =
            "${reservations.size} reservations"

        if (reservations.isEmpty()) {

            emptyContainer.visibility = View.VISIBLE

            return
        }

        emptyContainer.visibility = View.GONE

        for (reservation in reservations) {

            val itemView = layoutInflater.inflate(
                R.layout.item_reservation,
                container,
                false
            )

            itemView.findViewById<TextView>(
                R.id.itemReservationId
            ).text = reservation.id

            itemView.findViewById<TextView>(
                R.id.itemReservationDate
            ).text = reservation.date

            itemView.findViewById<TextView>(
                R.id.itemReservationTotal
            ).text = formatPrice(reservation.total)

            val statusText =
                itemView.findViewById<TextView>(
                    R.id.itemReservationStatus
                )

            displayStatus(
                statusText,
                reservation.status
            )

            val paymentMethod = when (
                reservation.paymentMethod
            ) {

                "SINPE" -> "SINPE Mobile (simulation)"

                "CARD" -> "Card payment (simulation)"

                else -> "Pay on pickup"
            }

            itemView.findViewById<TextView>(
                R.id.itemReservationPayment
            ).text = "Payment: $paymentMethod"

            val productsContainer =
                itemView.findViewById<LinearLayout>(
                    R.id.itemReservationProducts
                )

            for (product in reservation.items) {

                val productText = TextView(this)

                productText.text =
                    "${product.name} x${product.quantity}\n" +
                            "${product.restaurant}\n" +
                            formatPrice(
                                product.price * product.quantity
                            )

                productText.textSize = 14f

                productText.setTextColor(
                    Color.parseColor("#45281F")
                )

                productText.setPadding(
                    0,
                    12,
                    0,
                    12
                )

                productsContainer.addView(
                    productText
                )
            }

            container.addView(itemView)
        }
    }

    // Display reservation status
    private fun displayStatus(
        textView: TextView,
        status: String
    ) {

        when (status) {

            "PENDING" -> {

                textView.text = "Pending"

                textView.setTextColor(
                    Color.parseColor("#A66B13")
                )

                textView.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor("#FFF0D6")
                    )
            }

            "READY" -> {

                textView.text = "Ready for pickup"

                textView.setTextColor(
                    Color.parseColor("#276749")
                )

                textView.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor("#DDF3E4")
                    )
            }

            "COMPLETED" -> {

                textView.text = "Completed"

                textView.setTextColor(
                    Color.parseColor("#438451")
                )

                textView.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor("#E2EEE1")
                    )
            }

            "CANCELLED" -> {

                textView.text = "Cancelled"

                textView.setTextColor(
                    Color.parseColor("#B33A3A")
                )

                textView.backgroundTintList =
                    ColorStateList.valueOf(
                        Color.parseColor("#FCE0E0")
                    )
            }

            else -> {

                textView.text = status
            }
        }
    }

    // Return to home
    private fun openHome() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    // Format prices
    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

        return "\u20A1${formatter.format(price)}"
    }
}