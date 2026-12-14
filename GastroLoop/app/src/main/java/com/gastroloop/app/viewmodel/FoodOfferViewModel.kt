package com.gastroloop.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gastroloop.app.domain.model.FoodOffer
import com.gastroloop.app.domain.repository.IFoodOfferRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FoodOfferViewModel(
    private val repository: IFoodOfferRepository
) : ViewModel() {

    val offers = repository.getOffers().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addOffer(
        offer: FoodOffer,
        onResult: (Boolean) -> Unit
    ) {

        viewModelScope.launch {

            try {

                repository.addOffer(offer)

                onResult(true)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                onResult(false)
            }
        }
    }

    fun updateOffer(
        offer: FoodOffer,
        onResult: (Boolean) -> Unit
    ) {

        viewModelScope.launch {

            try {

                repository.updateOffer(offer)

                onResult(true)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                onResult(false)
            }
        }
    }

    fun deleteOffer(
        id: Int,
        onResult: (Boolean) -> Unit
    ) {

        viewModelScope.launch {

            try {

                repository.deleteOffer(id)

                onResult(true)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                onResult(false)
            }
        }
    }
}

class FoodOfferViewModelFactory(
    private val repository: IFoodOfferRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(
                FoodOfferViewModel::class.java
            )
        ) {

            @Suppress("UNCHECKED_CAST")
            return FoodOfferViewModel(repository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}