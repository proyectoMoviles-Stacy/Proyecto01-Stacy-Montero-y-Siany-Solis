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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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

    override fun onCreate() {
        super.onCreate()

        RepositoryProvider.initialize(this)

        appScope.launch {

            foodOfferRepository.getOffers()
                .catch { error ->

                    Log.e(
                        "GastroLoopApp",
                        "Could not load offers",
                        error
                    )
                }
                .collect { offers ->

                    // Keep legacy readers synchronized with Room
                    RepositoryProvider.repository
                        .replaceFoodOffers(offers)

                    _catalogOffers.value = offers
                }
        }
    }
}