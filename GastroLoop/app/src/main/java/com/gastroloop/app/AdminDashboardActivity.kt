package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.ComponentActivity

class AdminDashboardActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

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
        updateStatistics()
    }

    override fun onResume() {
        super.onResume()

        if (!SessionManager.isAdmin()) {

            if (!isFinishing) {
                openHome()
            }

            return
        }

        if (!isFinishing) {
            updateStatistics()
        }
    }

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

    private fun updateStatistics() {

        val offersCount =
            repository.getFoodOffers().size

        val reservationsCount =
            ReservationRepository
                .getAllReservations().size

        findViewById<TextView>(
            R.id.dashboardOffersCount
        ).text = offersCount.toString()

        findViewById<TextView>(
            R.id.dashboardReservationsCount
        ).text = reservationsCount.toString()
    }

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