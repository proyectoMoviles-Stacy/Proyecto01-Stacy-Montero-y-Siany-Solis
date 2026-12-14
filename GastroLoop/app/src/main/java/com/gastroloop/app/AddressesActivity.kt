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

class AddressesActivity : ComponentActivity() {

    private lateinit var addressesContainer: LinearLayout

    private val provinces = arrayOf(
        "Select province",
        "San José",
        "Alajuela",
        "Cartago",
        "Heredia",
        "Guanacaste",
        "Puntarenas",
        "Limón"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {

            Toast.makeText(
                this,
                "Please sign in with a customer account",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        setContentView(R.layout.activity_addresses)

        addressesContainer = findViewById(
            R.id.addressesContainer
        )

        findViewById<View>(
            R.id.addressesBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<Button>(
            R.id.addAddressButton
        ).setOnClickListener {

            showAddressDialog()
        }

        displayAddresses()
    }

    // Display customer addresses
    private fun displayAddresses() {

        addressesContainer.removeAllViews()

        val addresses = AddressRepository.getAddresses(
            SessionManager.email
        )

        findViewById<TextView>(
            R.id.addressesCount
        ).text = "Saved addresses (${addresses.size})"

        val emptyText = findViewById<TextView>(
            R.id.emptyAddressesText
        )

        if (addresses.isEmpty()) {

            emptyText.visibility = View.VISIBLE

        } else {

            emptyText.visibility = View.GONE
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

            // Edit address
            addressView.findViewById<Button>(
                R.id.editAddressButton
            ).setOnClickListener {

                showAddressDialog(address)
            }

            // Delete address
            addressView.findViewById<Button>(
                R.id.deleteAddressButton
            ).setOnClickListener {

                confirmDelete(address)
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

                Toast.makeText(
                    this,
                    "Please select a province",
                    Toast.LENGTH_SHORT
                ).show()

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

            val email = SessionManager.email

            if (address == null) {

                AddressRepository.addAddress(
                    email,
                    name,
                    province,
                    canton,
                    description
                )

                Toast.makeText(
                    this,
                    "Address added successfully",
                    Toast.LENGTH_SHORT
                ).show()

                dialog.dismiss()

                displayAddresses()

            } else {

                // Confirm address update
                AlertDialog.Builder(this)
                    .setTitle("Confirm update")
                    .setMessage(
                        "Do you want to update this address?"
                    )
                    .setPositiveButton("Update") { _, _ ->

                        AddressRepository.updateAddress(
                            address.id,
                            email,
                            name,
                            province,
                            canton,
                            description
                        )

                        Toast.makeText(
                            this,
                            "Address updated successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()

                        displayAddresses()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    // Confirm address deletion
    private fun confirmDelete(address: Address) {

        AlertDialog.Builder(this)
            .setTitle("Delete address")
            .setMessage(
                "Do you want to delete ${address.name}?"
            )
            .setPositiveButton("Delete") { _, _ ->

                AddressRepository.deleteAddress(
                    address.id,
                    SessionManager.email
                )

                Toast.makeText(
                    this,
                    "Address deleted successfully",
                    Toast.LENGTH_SHORT
                ).show()

                displayAddresses()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}