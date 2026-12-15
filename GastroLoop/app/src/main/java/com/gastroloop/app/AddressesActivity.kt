package com.gastroloop.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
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

class AddressesActivity : ComponentActivity() {

    private lateinit var addressesContainer: LinearLayout
    private lateinit var addButton: Button

    private var isSaving = false

    private val provinces = arrayOf(
        "Select province",
        "San Jos\u00E9",
        "Alajuela",
        "Cartago",
        "Heredia",
        "Guanacaste",
        "Puntarenas",
        "Lim\u00F3n"
    )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {

            showMessage(
                "Please sign in with a customer account"
            )

            finish()
            return
        }

        setContentView(R.layout.activity_addresses)

        addressesContainer = findViewById(
            R.id.addressesContainer
        )

        addButton = findViewById(
            R.id.addAddressButton
        )

        findViewById<View>(
            R.id.addressesBackButton
        ).setOnClickListener {

            finish()
        }

        addButton.setOnClickListener {

            if (AddressRepository.isReady && !isSaving) {

                showAddressDialog()
            }
        }

        displayAddresses()
        observeAddresses()
    }

    // Observe address initialization
    private fun observeAddresses() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .addressesReady.collect {

                        displayAddresses()
                    }
            }
        }
    }

    // Display customer addresses
    private fun displayAddresses() {

        addressesContainer.removeAllViews()

        val countText = findViewById<TextView>(
            R.id.addressesCount
        )

        val emptyText = findViewById<TextView>(
            R.id.emptyAddressesText
        )

        addButton.isEnabled =
            AddressRepository.isReady && !isSaving

        if (!AddressRepository.isReady) {

            countText.text = "Loading addresses..."

            emptyText.visibility = View.GONE

            return
        }

        val addresses = AddressRepository.getAddresses(
            SessionManager.email
        )

        countText.text =
            "Saved addresses (${addresses.size})"

        emptyText.visibility = if (addresses.isEmpty()) {

            View.VISIBLE

        } else {

            View.GONE
        }

        for (address in addresses) {

            val addressView = layoutInflater.inflate(
                R.layout.item_address,
                addressesContainer,
                false
            )

            addressView.findViewById<TextView>(
                R.id.addressItemName
            ).text = address.name

            addressView.findViewById<TextView>(
                R.id.addressItemLocation
            ).text =
                "${address.canton}, ${address.province}"

            addressView.findViewById<TextView>(
                R.id.addressItemDescription
            ).text = address.description

            val editButton =
                addressView.findViewById<Button>(
                    R.id.editAddressButton
                )

            val deleteButton =
                addressView.findViewById<Button>(
                    R.id.deleteAddressButton
                )

            editButton.isEnabled = !isSaving

            deleteButton.isEnabled = !isSaving

            // Edit address
            editButton.setOnClickListener {

                if (!isSaving) {

                    showAddressDialog(address)
                }
            }

            // Delete address
            deleteButton.setOnClickListener {

                if (!isSaving) {

                    confirmDelete(address)
                }
            }

            addressesContainer.addView(addressView)
        }
    }

    // Add or edit an address
    private fun showAddressDialog(
        address: Address? = null
    ) {

        val dialogView = layoutInflater.inflate(
            R.layout.dialog_address,
            null
        )

        val nameInput = dialogView.findViewById<EditText>(
            R.id.addressNameInput
        )

        val provinceInput = dialogView.findViewById<Spinner>(
            R.id.addressProvinceInput
        )

        val cantonInput = dialogView.findViewById<EditText>(
            R.id.addressCantonInput
        )

        val descriptionInput =
            dialogView.findViewById<EditText>(
                R.id.addressDescriptionInput
            )

        // Load provinces
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            provinces
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        provinceInput.adapter = adapter

        // Load existing address
        if (address != null) {

            nameInput.setText(address.name)

            cantonInput.setText(address.canton)

            descriptionInput.setText(address.description)

            val position = provinces.indexOf(
                address.province
            )

            if (position >= 0) {

                provinceInput.setSelection(position)
            }
        }

        val title = if (address == null) {

            "Add address"

        } else {

            "Edit address"
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener {

            if (isSaving) {

                return@setOnClickListener
            }

            val name = nameInput.text
                .toString()
                .trim()

            val province = provinceInput
                .selectedItem
                .toString()

            val canton = cantonInput.text
                .toString()
                .trim()

            val description = descriptionInput.text
                .toString()
                .trim()

            // Validate name
            if (name.isEmpty()) {

                nameInput.error = "Enter a location name"

                nameInput.requestFocus()

                return@setOnClickListener
            }

            // Validate province
            if (provinceInput.selectedItemPosition == 0) {

                showMessage("Please select a province")

                return@setOnClickListener
            }

            // Validate canton
            if (canton.isEmpty()) {

                cantonInput.error = "Enter a canton"

                cantonInput.requestFocus()

                return@setOnClickListener
            }

            // Validate description
            if (description.isEmpty()) {

                descriptionInput.error =
                    "Enter an address description"

                descriptionInput.requestFocus()

                return@setOnClickListener
            }

            if (address == null) {

                saveAddress(
                    dialog,
                    null,
                    name,
                    province,
                    canton,
                    description
                )

            } else {

                // Confirm address update
                AlertDialog.Builder(this)
                    .setTitle("Confirm update")
                    .setMessage(
                        "Do you want to update this address?"
                    )
                    .setPositiveButton("Update") { _, _ ->

                        saveAddress(
                            dialog,
                            address,
                            name,
                            province,
                            canton,
                            description
                        )
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    // Save address in Room
    private fun saveAddress(
        dialog: AlertDialog,
        address: Address?,
        name: String,
        province: String,
        canton: String,
        description: String
    ) {

        if (isSaving) return

        isSaving = true

        val email = SessionManager.email

        dialog.setCancelable(false)

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).isEnabled = false

        dialog.getButton(
            AlertDialog.BUTTON_NEGATIVE
        ).isEnabled = false

        displayAddresses()

        lifecycleScope.launch {

            try {

                val saved = if (address == null) {

                    AddressRepository.addAddress(
                        email,
                        name,
                        province,
                        canton,
                        description
                    )

                } else {

                    AddressRepository.updateAddress(
                        address.id,
                        email,
                        name,
                        province,
                        canton,
                        description
                    )
                }

                if (saved) {

                    val message = if (address == null) {

                        "Address added successfully"

                    } else {

                        "Address updated successfully"
                    }

                    showMessage(message)

                    dialog.dismiss()

                } else {

                    showMessage("Unable to save address")
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage("Unable to save address")

            } finally {

                isSaving = false

                if (dialog.isShowing) {

                    dialog.setCancelable(true)

                    dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                    ).isEnabled = true

                    dialog.getButton(
                        AlertDialog.BUTTON_NEGATIVE
                    ).isEnabled = true
                }

                displayAddresses()
            }
        }
    }

    // Confirm address deletion
    private fun confirmDelete(address: Address) {

        if (isSaving) return

        AlertDialog.Builder(this)
            .setTitle("Delete address")
            .setMessage(
                "Do you want to delete ${address.name}?"
            )
            .setPositiveButton("Delete") { _, _ ->

                deleteAddress(address)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Delete address from Room
    private fun deleteAddress(address: Address) {

        if (isSaving) return

        isSaving = true

        val email = SessionManager.email

        displayAddresses()

        lifecycleScope.launch {

            try {

                val deleted = AddressRepository.deleteAddress(
                    address.id,
                    email
                )

                if (deleted) {

                    showMessage(
                        "Address deleted successfully"
                    )

                } else {

                    showMessage(
                        "Unable to delete address"
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage(
                    "Unable to delete address"
                )

            } finally {

                isSaving = false

                displayAddresses()
            }
        }
    }

    // Display messages
    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}