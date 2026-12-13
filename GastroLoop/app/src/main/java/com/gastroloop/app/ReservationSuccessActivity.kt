package com.gastroloop.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.text.NumberFormat
import java.util.Locale

class ReservationSuccessActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            openHome()
            return
        }

        val reservationId = intent.getStringExtra(
            "reservationId"
        ) ?: ""

        val reservation =
            ReservationRepository.findById(
                reservationId
            )

        if (reservation == null) {
            openHome()
            return
        }

        setContentView(R.layout.activity_reservation_success)

        findViewById<TextView>(
            R.id.successReservationId
        ).text = reservation.id

        findViewById<TextView>(
            R.id.successReservationStatus
        ).text = "Status: ${reservation.status}"

        findViewById<TextView>(
            R.id.successReservationTotal
        ).text = "Total: ${formatPrice(reservation.total)}"

        findViewById<Button>(
            R.id.successReservationsButton
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ReservationsActivity::class.java
                )
            )
        }

        findViewById<Button>(
            R.id.successHomeButton
        ).setOnClickListener {
            openHome()
        }
    }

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

    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

        return "₡${formatter.format(price)}"
    }
}