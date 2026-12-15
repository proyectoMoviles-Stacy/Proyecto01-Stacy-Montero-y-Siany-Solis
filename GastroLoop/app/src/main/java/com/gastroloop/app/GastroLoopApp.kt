package com.gastroloop.app

import android.app.Application
import android.util.Log
import com.gastroloop.app.data.local.AppDatabase
import com.gastroloop.app.data.local.FoodOfferRoomRepository
import com.gastroloop.app.domain.model.FoodOffer
import com.gastroloop.app.domain.repository.IFoodOfferRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class GastroLoopApp : Application() {

    val database: AppDatabase by lazy {

        AppDatabase.getDatabase(this)
    }

    val foodOfferRepository: IFoodOfferRepository by lazy {

        FoodOfferRoomRepository(database.foodOfferDao())
    }

    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    private val _catalogOffers =
        MutableStateFlow<List<FoodOffer>?>(null)

    val catalogOffers = _catalogOffers.asStateFlow()

    private val _usersReady = MutableStateFlow(false)

    val usersReady = _usersReady.asStateFlow()

    private val _favoritesReady = MutableStateFlow(false)

    val favoritesReady = _favoritesReady.asStateFlow()

    private val _addressesReady = MutableStateFlow(false)

    val addressesReady = _addressesReady.asStateFlow()

    private val _cartReady = MutableStateFlow(false)

    val cartReady = _cartReady.asStateFlow()

    private val _reservationsReady = MutableStateFlow(false)

    val reservationsReady = _reservationsReady.asStateFlow()

    override fun onCreate() {

        super.onCreate()

        RepositoryProvider.initialize(this)

        // Initialize users
        initialize("users") {

            UserRepository.initialize(
                database.userDao()
            )

            _usersReady.value = true
        }

        // Initialize favorites
        initialize("favorites") {

            FavoritesRepository.initialize(
                database.favoriteDao()
            )

            _favoritesReady.value = true
        }

        // Initialize addresses
        initialize("addresses") {

            AddressRepository.initialize(
                database.addressDao()
            )

            _addressesReady.value = true
        }

        // Initialize reservations
        initialize("reservations") {

            ReservationRepository.initialize(database)

            _reservationsReady.value = true
        }

        // Initialize cart and synchronize inventory
        initialize("cart and catalog") {

            CartRepository.initialize(database)

            foodOfferRepository.getOffers().collect { offers ->

                RepositoryProvider.repository
                    .replaceFoodOffers(offers)

                CartRepository.synchronizeOffers()

                _catalogOffers.value = offers

                _cartReady.value = true
            }
        }
    }

    // Initialize each repository
    private fun initialize(
        name: String,
        action: suspend () -> Unit
    ) {

        appScope.launch {

            try {

                action()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(
                    "GastroLoopApp",
                    "Could not load $name",
                    e
                )
            }
        }
    }
}