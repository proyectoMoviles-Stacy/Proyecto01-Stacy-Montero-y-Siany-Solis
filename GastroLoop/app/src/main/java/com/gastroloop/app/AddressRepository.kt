package com.gastroloop.app

import com.gastroloop.app.data.local.AddressDao
import com.gastroloop.app.data.local.entities.AddressEntity

data class Address(
    val id: Int,
    val email: String,
    val name: String,
    val province: String,
    val canton: String,
    val description: String
)

object AddressRepository {

    private lateinit var addressDao: AddressDao

    private val addresses = mutableListOf<Address>()

    var isReady = false
        private set

    // Load addresses from Room
    suspend fun initialize(dao: AddressDao) {

        if (isReady) return

        addressDao = dao

        val storedAddresses = addressDao.getAllAddresses()

        addresses.clear()

        addresses.addAll(
            storedAddresses.map { it.toAddress() }
        )

        isReady = true
    }

    // Validate customer session
    private fun hasCustomerSession(email: String): Boolean {

        return isReady &&
                SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin() &&
                SessionManager.email.equals(
                    email.trim(),
                    ignoreCase = true
                )
    }

    // Get customer addresses
    fun getAddresses(email: String): List<Address> {

        if (!hasCustomerSession(email)) {
            return emptyList()
        }

        return addresses.filter {
            it.email == email.trim().lowercase()
        }
    }

    // Add a new address
    suspend fun addAddress(
        email: String,
        name: String,
        province: String,
        canton: String,
        description: String
    ): Boolean {

        if (!hasCustomerSession(email)) {
            return false
        }

        val address = AddressEntity(
            email = email.trim().lowercase(),
            name = name.trim(),
            province = province,
            canton = canton,
            description = description.trim()
        )

        val id = addressDao.insertAddress(address)

        if (id <= 0) {
            return false
        }

        addresses.add(
            address.copy(
                id = id.toInt()
            ).toAddress()
        )

        return true
    }

    // Update an existing address
    suspend fun updateAddress(
        id: Int,
        email: String,
        name: String,
        province: String,
        canton: String,
        description: String
    ): Boolean {

        if (!hasCustomerSession(email)) {
            return false
        }

        val normalizedEmail = email.trim().lowercase()

        val result = addressDao.updateAddress(
            id,
            normalizedEmail,
            name.trim(),
            province,
            canton,
            description.trim()
        )

        if (result <= 0) {
            return false
        }

        val index = addresses.indexOfFirst {
            it.id == id && it.email == normalizedEmail
        }

        val updatedAddress = Address(
            id,
            normalizedEmail,
            name.trim(),
            province,
            canton,
            description.trim()
        )

        if (index != -1) {

            addresses[index] = updatedAddress

        } else {

            addresses.add(updatedAddress)
        }

        return true
    }

    // Delete an address
    suspend fun deleteAddress(
        id: Int,
        email: String
    ): Boolean {

        if (!hasCustomerSession(email)) {
            return false
        }

        val normalizedEmail = email.trim().lowercase()

        val result = addressDao.deleteAddress(
            id,
            normalizedEmail
        )

        if (result <= 0) {
            return false
        }

        addresses.removeAll {
            it.id == id && it.email == normalizedEmail
        }

        return true
    }

    // Convert database entity to address
    private fun AddressEntity.toAddress(): Address {

        return Address(
            id = id,
            email = email,
            name = name,
            province = province,
            canton = canton,
            description = description
        )
    }
}