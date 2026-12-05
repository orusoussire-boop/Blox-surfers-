package com.example

import com.example.data.local.DefaultSkinCatalog
import com.example.data.local.GameDao
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.PurchaseResult
import com.example.data.local.ShopRepository
import com.example.data.local.SkinEntity
import com.example.data.local.SkinIds
import com.example.game.CoinItem
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.Obstacle
import com.example.game.ObstacleType
import com.example.game.PowerUpType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `magnet attracts coins from adjacent lanes`() {
        val engine = GameEngine()
        engine.coins.clear()
        engine.coins.add(CoinItem(id = 100L, laneX = 0f, z = 10f, y = 0.45f))
        engine.activatePowerUp(PowerUpType.MAGNET)

        assertTrue(engine.isMagnetActive)
        repeat(25) {
            engine.step(0.03f)
        }

        // Coin from lane 0 should have been pulled to center lane 1 and collected
        assertTrue(engine.coinsCollected >= 1)
    }

    @Test
    fun `jetpack flies above obstacles for 5 seconds`() {
        val engine = GameEngine()
        engine.activatePowerUp(PowerUpType.JETPACK)

        assertTrue(engine.isJetpackActive)
        assertEquals(5.0f, engine.jetpackRemaining, 0.01f)

        engine.obstacles.add(Obstacle(id = 999L, lane = 1, z = 4f, type = ObstacleType.TRAIN))
        repeat(50) {
            engine.step(0.05f)
        }

        assertEquals(GamePhase.RUNNING, engine.phase)
        assertTrue(engine.isJetpackActive)
        assertTrue(engine.playerY > 2.0f)

        repeat(52) {
            engine.step(0.05f)
        }
        assertFalse(engine.isJetpackActive)
    }

    @Test
    fun `score multiplier doubles score accumulation`() {
        val normalEngine = GameEngine()
        val boostedEngine = GameEngine()
        boostedEngine.activatePowerUp(PowerUpType.SCORE_MULTIPLIER)

        repeat(20) {
            normalEngine.step(0.04f)
            boostedEngine.step(0.04f)
        }

        assertTrue(boostedEngine.isMultiplierActive)
        assertEquals(2, boostedEngine.scoreMultiplier)
        assertEquals(normalEngine.scoreAccumulator * 2f, boostedEngine.scoreAccumulator, 1f)
    }

    @Test
    fun `shop repository purchases and persists ownership of three skins`() = runBlocking {
        val repo = ShopRepository(InMemoryGameDao())
        repo.ensureInitialized()

        val initialSkins = repo.skinsFlow.first()
        assertEquals(4, initialSkins.size)
        assertEquals(3, initialSkins.count { !it.isOwned })

        val failed = repo.purchaseSkin(SkinIds.CYBER_NINJA)
        assertTrue(failed is PurchaseResult.InsufficientCoins)

        repo.recordRunResult(score = 1200, coinsEarned = 1100)
        assertTrue(repo.purchaseSkin(SkinIds.CYBER_NINJA) is PurchaseResult.Success)
        assertTrue(repo.purchaseSkin(SkinIds.GOLDEN_DOMINUS) is PurchaseResult.Success)
        assertTrue(repo.purchaseSkin(SkinIds.GALAXY_DRAGON) is PurchaseResult.Success)

        val updatedSkins = repo.skinsFlow.first()
        assertTrue(updatedSkins.all { it.isOwned })
        assertEquals(SkinIds.GALAXY_DRAGON, repo.equippedSkinFlow.first().id)

        // Total spent = 150 + 350 + 600 = 1100, remaining = initial 50
        val profile = repo.profileFlow.first()
        assertEquals(50, profile.coins)
        assertEquals(1200, profile.highScore)
    }

    private class InMemoryGameDao : GameDao {
        private val skins = MutableStateFlow<List<SkinEntity>>(emptyList())
        private val profile = MutableStateFlow<PlayerProfileEntity?>(null)

        override fun observeAllSkins(): Flow<List<SkinEntity>> = skins
        override fun observeEquippedSkin(): Flow<SkinEntity?> =
            skins.map { list -> list.firstOrNull { it.isEquipped } }

        override fun observePlayerProfile(): Flow<PlayerProfileEntity?> = profile
        override suspend fun getSkinCount(): Int = skins.value.size
        override suspend fun getSkinById(skinId: String): SkinEntity? =
            skins.value.firstOrNull { it.id == skinId }

        override suspend fun getPlayerProfile(): PlayerProfileEntity? = profile.value

        override suspend fun insertSkinsIgnore(skins: List<SkinEntity>) {
            if (this.skins.value.isEmpty()) this.skins.value = skins
        }

        override suspend fun insertProfileIgnore(profile: PlayerProfileEntity) {
            if (this.profile.value == null) this.profile.value = profile
        }

        override suspend fun clearAllEquipped() {
            skins.value = skins.value.map { it.copy(isEquipped = false) }
        }

        override suspend fun markSkinEquipped(skinId: String) {
            skins.value = skins.value.map {
                if (it.id == skinId && it.isOwned) it.copy(isEquipped = true) else it
            }
        }

        override suspend fun markSkinOwnedAndEquipped(skinId: String) {
            skins.value = skins.value.map {
                if (it.id == skinId) it.copy(isOwned = true, isEquipped = true) else it
            }
        }

        override suspend fun updateCoins(newCoins: Int) {
            profile.value = (profile.value ?: PlayerProfileEntity()).copy(coins = newCoins)
        }

        override suspend fun updateAfterRun(score: Int, coinsEarned: Int) {
            val curr = profile.value ?: PlayerProfileEntity()
            profile.value = curr.copy(
                coins = curr.coins + coinsEarned,
                totalCoinsCollected = curr.totalCoinsCollected + coinsEarned,
                totalRuns = curr.totalRuns + 1,
                highScore = maxOf(curr.highScore, score)
            )
        }
    }
}
