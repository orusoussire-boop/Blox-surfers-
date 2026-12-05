package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

sealed interface PurchaseResult {
    data class Success(val skinName: String) : PurchaseResult
    data class InsufficientCoins(val missingCoins: Int) : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data object SkinNotFound : PurchaseResult
}

@Dao
interface GameDao {

    @Query("SELECT * FROM skins ORDER BY sortOrder ASC")
    fun observeAllSkins(): Flow<List<SkinEntity>>

    @Query("SELECT * FROM skins WHERE isEquipped = 1 LIMIT 1")
    fun observeEquippedSkin(): Flow<SkinEntity?>

    @Query("SELECT * FROM player_profile WHERE id = ${PlayerProfileEntity.SINGLE_PLAYER_ID} LIMIT 1")
    fun observePlayerProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT COUNT(*) FROM skins")
    suspend fun getSkinCount(): Int

    @Query("SELECT * FROM skins WHERE id = :skinId LIMIT 1")
    suspend fun getSkinById(skinId: String): SkinEntity?

    @Query("SELECT * FROM player_profile WHERE id = ${PlayerProfileEntity.SINGLE_PLAYER_ID} LIMIT 1")
    suspend fun getPlayerProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSkinsIgnore(skins: List<SkinEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIgnore(profile: PlayerProfileEntity)

    @Query("UPDATE skins SET isEquipped = 0")
    suspend fun clearAllEquipped()

    @Query("UPDATE skins SET isEquipped = 1 WHERE id = :skinId AND isOwned = 1")
    suspend fun markSkinEquipped(skinId: String)

    @Query("UPDATE skins SET isOwned = 1, isEquipped = 1 WHERE id = :skinId")
    suspend fun markSkinOwnedAndEquipped(skinId: String)

    @Query("UPDATE player_profile SET coins = :newCoins WHERE id = ${PlayerProfileEntity.SINGLE_PLAYER_ID}")
    suspend fun updateCoins(newCoins: Int)

    @Query(
        "UPDATE player_profile SET coins = coins + :coinsEarned, " +
            "totalCoinsCollected = totalCoinsCollected + :coinsEarned, " +
            "totalRuns = totalRuns + 1, " +
            "highScore = CASE WHEN :score > highScore THEN :score ELSE highScore END " +
            "WHERE id = ${PlayerProfileEntity.SINGLE_PLAYER_ID}"
    )
    suspend fun updateAfterRun(score: Int, coinsEarned: Int)

    @Transaction
    suspend fun ensureSeeded() {
        if (getSkinCount() == 0) {
            insertSkinsIgnore(DefaultSkinCatalog.initialSkins)
        }
        if (getPlayerProfile() == null) {
            insertProfileIgnore(PlayerProfileEntity())
        }
    }

    @Transaction
    suspend fun purchaseAndEquipSkin(skinId: String): PurchaseResult {
        ensureSeeded()
        val skin = getSkinById(skinId) ?: return PurchaseResult.SkinNotFound
        if (skin.isOwned) {
            clearAllEquipped()
            markSkinEquipped(skinId)
            return PurchaseResult.AlreadyOwned
        }
        val profile = getPlayerProfile() ?: PlayerProfileEntity()
        if (profile.coins < skin.price) {
            return PurchaseResult.InsufficientCoins(missingCoins = skin.price - profile.coins)
        }
        updateCoins(profile.coins - skin.price)
        clearAllEquipped()
        markSkinOwnedAndEquipped(skinId)
        return PurchaseResult.Success(skin.name)
    }

    @Transaction
    suspend fun equipOwnedSkin(skinId: String): Boolean {
        val skin = getSkinById(skinId) ?: return false
        if (!skin.isOwned) return false
        clearAllEquipped()
        markSkinEquipped(skinId)
        return true
    }

    @Transaction
    suspend fun recordRun(score: Int, coinsEarned: Int) {
        ensureSeeded()
        updateAfterRun(score = score.coerceAtLeast(0), coinsEarned = coinsEarned.coerceAtLeast(0))
    }
}
