package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta

enum class PowerUpType(
    val displayName: String,
    val durationSeconds: Float,
    val accentColor: Color,
    val secondaryColor: Color
) {
    MAGNET(
        displayName = "Aimant",
        durationSeconds = 8.0f,
        accentColor = ElectricCyan,
        secondaryColor = NeonMagenta
    ),
    JETPACK(
        displayName = "Jetpack",
        durationSeconds = 5.0f,
        accentColor = ArcadeAmber,
        secondaryColor = ArcadeGold
    ),
    SCORE_MULTIPLIER(
        displayName = "Score x2",
        durationSeconds = 10.0f,
        accentColor = ArcadeGold,
        secondaryColor = ElectricCyan
    )
}

enum class ObstacleType {
    LOW_BARRIER,
    HIGH_GATE,
    TRAIN
}

enum class GamePhase {
    RUNNING,
    PAUSED,
    CRASHED
}

enum class GameEvent {
    LANE_SWITCH,
    JUMP,
    SLIDE,
    COIN,
    POWERUP,
    CRASH
}

data class Obstacle(
    val id: Long,
    val lane: Int,
    var z: Float,
    val type: ObstacleType,
    val lengthZ: Float = if (type == ObstacleType.TRAIN) 9.5f else 1.2f,
    val accentVariant: Int = 0
)

data class CoinItem(
    val id: Long,
    var laneX: Float,
    var z: Float,
    var y: Float = 0.45f,
    var collected: Boolean = false
)

data class PowerUpItem(
    val id: Long,
    val lane: Int,
    var z: Float,
    val type: PowerUpType,
    val y: Float = 0.75f,
    var collected: Boolean = false
)

data class Particle(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val radiusDp: Float
)

data class FloatingPopup(
    val text: String,
    var xNorm: Float,
    var yNorm: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

data class ActivePowerUpsSnapshot(
    val magnetRemaining: Float = 0f,
    val magnetTotal: Float = PowerUpType.MAGNET.durationSeconds,
    val jetpackRemaining: Float = 0f,
    val jetpackTotal: Float = PowerUpType.JETPACK.durationSeconds,
    val multiplierRemaining: Float = 0f,
    val multiplierTotal: Float = PowerUpType.SCORE_MULTIPLIER.durationSeconds
) {
    val isMagnetActive: Boolean get() = magnetRemaining > 0f
    val isJetpackActive: Boolean get() = jetpackRemaining > 0f
    val isMultiplierActive: Boolean get() = multiplierRemaining > 0f
    val currentMultiplier: Int get() = if (isMultiplierActive) 2 else 1
}

data class HudSnapshot(
    val score: Int = 0,
    val coins: Int = 0,
    val distanceMeters: Int = 0,
    val powerUpsCollected: Int = 0,
    val speedMultiplier: Float = 1f,
    val phase: GamePhase = GamePhase.RUNNING,
    val activePowerUps: ActivePowerUpsSnapshot = ActivePowerUpsSnapshot()
)
