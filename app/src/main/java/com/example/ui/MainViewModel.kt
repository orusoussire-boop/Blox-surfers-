package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DefaultSkinCatalog
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.PurchaseResult
import com.example.data.local.ShopRepository
import com.example.data.local.SkinEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val skins: List<SkinEntity> = DefaultSkinCatalog.initialSkins,
    val equippedSkin: SkinEntity = DefaultSkinCatalog.initialSkins.first(),
    val isReady: Boolean = false
)

sealed interface ShopFeedback {
    data class Purchased(val skinName: String) : ShopFeedback
    data class Equipped(val skinName: String) : ShopFeedback
    data class InsufficientCoins(val missingCoins: Int) : ShopFeedback
}

class MainViewModel(
    private val repository: ShopRepository
) : ViewModel() {

    private val _feedback = MutableSharedFlow<ShopFeedback>()
    val feedback: SharedFlow<ShopFeedback> = _feedback.asSharedFlow()

    val uiState: StateFlow<AppUiState> = combine(
        repository.profileFlow,
        repository.skinsFlow,
        repository.equippedSkinFlow
    ) { profile, skins, equipped ->
        AppUiState(
            profile = profile,
            skins = if (skins.isEmpty()) DefaultSkinCatalog.initialSkins else skins,
            equippedSkin = equipped,
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun onSkinAction(skin: SkinEntity) {
        viewModelScope.launch {
            if (skin.isOwned) {
                if (!skin.isEquipped && repository.equipSkin(skin.id)) {
                    _feedback.emit(ShopFeedback.Equipped(skin.name))
                }
            } else {
                when (val result = repository.purchaseSkin(skin.id)) {
                    is PurchaseResult.Success -> {
                        _feedback.emit(ShopFeedback.Purchased(result.skinName))
                    }
                    is PurchaseResult.InsufficientCoins -> {
                        _feedback.emit(ShopFeedback.InsufficientCoins(result.missingCoins))
                    }
                    PurchaseResult.AlreadyOwned -> {
                        _feedback.emit(ShopFeedback.Equipped(skin.name))
                    }
                    PurchaseResult.SkinNotFound -> Unit
                }
            }
        }
    }

    fun recordRunResult(score: Int, coinsEarned: Int) {
        viewModelScope.launch {
            repository.recordRunResult(score = score, coinsEarned = coinsEarned)
        }
    }

    companion object {
        fun factory(repository: ShopRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository) as T
                }
            }
        }
    }
}
