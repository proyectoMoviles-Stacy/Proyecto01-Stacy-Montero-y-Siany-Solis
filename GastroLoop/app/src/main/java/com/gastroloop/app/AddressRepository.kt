package com.gastroloop.app

data class Address(
    val id: Int,
    val email: String,
    val name: String,
    val province: String,
    val canton: String,
    val description: String
)

object AddressRepository {

    private val addresses = mutableListOf<Address>()

    private var nextId = 1

    // Get customer addresses
    fun getAddresses(email: String): List<Address> {

        return addresses.filter {
            it.email == email
        }
    }

    // Add a new address
    fun addAddress(
        email: String,
        name: String,
        province: String,
        canton: String,
        description: String
    ) {

        val address = Address(
            nextId,
            email,
            name,
            province,
            canton,
            description
        )

        addresses.add(address)

        nextId++
    }

    // Update an address
    fun updateAddress(
        id: Int,
        email: String,
        name: String,
        province: String,
        canton: String,
        description: String
    ) {

        val index = addresses.indexOfFirst {
            it.id == id && it.email == email
        }

        if (index != -1) {

            addresses[index] = Address(
                id,
                email,
                name,
                province,
                canton,
                description
            )
        }
    }

    // Delete an address
    fun deleteAddress(id: Int, email: String) {

        addresses.removeAll {
            it.id == id && it.email == email
        }
    }
}