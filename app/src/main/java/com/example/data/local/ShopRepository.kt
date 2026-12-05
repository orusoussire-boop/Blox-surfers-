package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ShopRepository(private val gameDao: GameDao) {

    val skinsFlow: Flow<List<SkinEntity>> = gameDao.observeAllSkins()

    val equippedSkinFlow: Flow<SkinEntity> = gameDao.observeEquippedSkin()
        .map { it ?: DefaultSkinCatalog.initialSkins.first() }

    val profileFlow: Flow<PlayerProfileEntity> = gameDao.observePlayerProfile()
        .map { it ?: PlayerProfileEntity() }

    suspend fun ensureInitialized() {
        gameDao.ensureSeeded()
    }

    suspend fun purchaseSkin(skinId: String): PurchaseResult {
        return gameDao.purchaseAndEquipSkin(skinId)
    }

    suspend fun equipSkin(skinId: String): Boolean {
        return gameDao.equipOwnedSkin(skinId)
    }

    suspend fun recordRunResult(score: Int, coinsEarned: Int) {
        gameDao.recordRun(score = score, coinsEarned = coinsEarned)
    }
}
