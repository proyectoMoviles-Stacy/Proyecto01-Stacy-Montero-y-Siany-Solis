package com.gastroloop.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity

class MyDataActivity : ComponentActivity() {

    private lateinit var nameInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var phoneInput: EditText

    private lateinit var currentPasswordInput: EditText
    private lateinit var newPasswordInput: EditText
    private lateinit var confirmPasswordInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            finish()
            return
        }

        setContentView(R.layout.activity_my_data)

        nameInput = findViewById(R.id.myDataNameInput)
        emailInput = findViewById(R.id.myDataEmailInput)
        phoneInput = findViewById(R.id.myDataPhoneInput)

        currentPasswordInput = findViewById(
            R.id.currentPasswordInput
        )

        newPasswordInput = findViewById(
            R.id.newPasswordInput
        )

        confirmPasswordInput = findViewById(
            R.id.confirmNewPasswordInput
        )

        loadData()

        findViewById<View>(
            R.id.myDataBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<Button>(
            R.id.saveMyDataButton
        ).setOnClickListener {
            saveData()
        }

        findViewById<Button>(
            R.id.changePasswordButton
        ).setOnClickListener {
            changePassword()
        }
    }

    private fun loadData() {

        val user = UserRepository.findByEmail(
            SessionManager.email
        )

        if (user != null) {

            nameInput.setText(user.fullName)
            emailInput.setText(user.email)
            phoneInput.setText(user.phone)

        } else {

            finish()
        }
    }

    private fun saveData() {

        val name = nameInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()

        if (name.isEmpty()) {
            nameInput.error = "Enter your full name"
            return
        }

        if (phone.length != 8 ||
            !phone.all { it in '0'..'9' }
        ) {
            phoneInput.error = "Enter a valid phone number"
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Save changes")
            .setMessage("Do you want to update your information?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->

                val updated = UserRepository.updateUser(
                    name,
                    phone
                )

                if (updated) {

                    showMessage(
                        "Information updated successfully"
                    )

                } else {

                    showMessage(
                        "Unable to update information"
                    )
                }
            }
            .show()
    }

    private fun changePassword() {

        val currentPassword =
            currentPasswordInput.text.toString()

        val newPassword =
            newPasswordInput.text.toString()

        val confirmPassword =
            confirmPasswordInput.text.toString()

        val user = UserRepository.findByEmail(
            SessionManager.email
        ) ?: return

        if (currentPassword != user.password) {

            currentPasswordInput.error =
                "Incorrect current password"

            return
        }

        if (newPassword.length < 8 ||
            newPassword.isBlank()
        ) {

            newPasswordInput.error =
                "Use at least 8 characters"

            return
        }

        if (newPassword == currentPassword) {

            newPasswordInput.error =
                "Choose a different password"

            return
        }

        if (newPassword != confirmPassword) {

            confirmPasswordInput.error =
                "Passwords do not match"

            return
        }

        AlertDialog.Builder(this)
            .setTitle("Change password")
            .setMessage("Are you sure you want to change your password?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Change") { _, _ ->

                val changed = UserRepository.changePassword(
                    currentPassword,
                    newPassword
                )

                if (changed) {

                    showMessage(
                        "Password changed successfully"
                    )

                    currentPasswordInput.text.clear()
                    newPasswordInput.text.clear()
                    confirmPasswordInput.text.clear()

                } else {

                    showMessage(
                        "Unable to change password"
                    )
                }
            }
            .show()
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}