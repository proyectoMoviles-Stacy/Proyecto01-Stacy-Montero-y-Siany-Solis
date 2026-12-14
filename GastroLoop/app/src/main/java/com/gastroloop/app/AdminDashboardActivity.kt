package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AdminDashboardActivity : ComponentActivity() {

    private var screenInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isAdmin()) {

            openHome()

            return
        }

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_admin_dashboard)

        setupProfile()
        setupButtons()

        screenInitialized = true

        findViewById<TextView>(
            R.id.dashboardOffersCount
        ).text = "..."

        updateReservationsCount()

        observeOffers()
    }

    override fun onResume() {
        super.onResume()

        if (!SessionManager.isAdmin()) {

            if (!isFinishing) {

                openHome()
            }

            return
        }

        if (screenInitialized && !isFinishing) {

            setupProfile()

            updateReservationsCount()
        }
    }

    // Observe the total number of offers in Room
    private fun observeOffers() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .catalogOffers.collect { offers ->

                        if (offers != null &&
                            SessionManager.isAdmin() &&
                            !isFinishing
                        ) {

                            findViewById<TextView>(
                                R.id.dashboardOffersCount
                            ).text = offers.size.toString()
                        }
                    }
            }
        }
    }

    // Display administrator information
    private fun setupProfile() {

        val admin = UserRepository.findByEmail(
            SessionManager.email
        )

        val adminName = admin?.fullName ?: "Administrator"

        findViewById<TextView>(
            R.id.adminWelcomeText
        ).text = "Welcome, $adminName"

        findViewById<TextView>(
            R.id.adminEmailText
        ).text = SessionManager.email
    }

    // Configure dashboard buttons
    private fun setupButtons() {

        // Open food offers management
        findViewById<View>(
            R.id.adminManageOffersButton
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ManageOffersActivity::class.java
                )
            )
        }

        // Open reservations management
        findViewById<View>(
            R.id.adminManageReservationsButton
        ).setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ManageReservationsActivity::class.java
                )
            )
        }

        // Sign out
        findViewById<View>(
            R.id.adminLogoutButton
        ).setOnClickListener {

            showLogoutDialog()
        }
    }

    // Update reservation statistics
    private fun updateReservationsCount() {

        val reservationsCount =
            ReservationRepository
                .getAllReservations().size

        findViewById<TextView>(
            R.id.dashboardReservationsCount
        ).text = reservationsCount.toString()
    }

    // Confirm sign out
    private fun showLogoutDialog() {

        AlertDialog.Builder(this)
            .setTitle("Sign out")
            .setMessage(
                "Are you sure you want to sign out?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Sign out") { _, _ ->

                SessionManager.logout()

                openHome()
            }
            .show()
    }

    // Return to the main screen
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
}