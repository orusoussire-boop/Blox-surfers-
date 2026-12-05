package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameEngine(
    private val random: Random = Random.Default
) {
    companion object {
        const val HORIZON_Z = 82f
        const val DESPAWN_Z = -6f
        const val PLAYER_Z = 2.0f
        const val BASE_SPEED = 25f
        const val MAX_SPEED = 47f
        const val JUMP_VELOCITY = 11.2f
        const val GRAVITY = 28.5f
        const val JETPACK_FLY_HEIGHT = 2.6f
        const val SLIDE_DURATION = 0.68f
    }

    var phase: GamePhase = GamePhase.RUNNING
        private set

    var targetLane: Int = 1
        private set
    var playerLaneX: Float = 1f
        private set
    var playerY: Float = 0f
        private set
    var playerVelocityY: Float = 0f
        private set
    var slideTimer: Float = 0f
        private set
    val isSliding: Boolean
        get() = slideTimer > 0f && playerY <= 0.12f && !isJetpackActive

    var worldDistance: Float = 0f
        private set
    var scoreAccumulator: Float = 0f
        private set
    var coinsCollected: Int = 0
        private set
    var powerUpsCollected: Int = 0
        private set
    var currentSpeed: Float = BASE_SPEED
        private set

    var magnetRemaining: Float = 0f
        private set
    var jetpackRemaining: Float = 0f
        private set
    var multiplierRemaining: Float = 0f
        private set
    var landingGraceTimer: Float = 0f
        private set

    val isMagnetActive: Boolean get() = magnetRemaining > 0f
    val isJetpackActive: Boolean get() = jetpackRemaining > 0f
    val isMultiplierActive: Boolean get() = multiplierRemaining > 0f
    val scoreMultiplier: Int get() = if (isMultiplierActive) 2 else 1

    var runAnimTime: Float = 0f
        private set
    var screenShake: Float = 0f
        private set

    val obstacles = mutableListOf<Obstacle>()
    val coins = mutableListOf<CoinItem>()
    val powerUps = mutableListOf<PowerUpItem>()
    val particles = mutableListOf<Particle>()
    val popups = mutableListOf<FloatingPopup>()

    private var nextEntityId = 1L
    private var nextWaveZ = 28f
    private var nextAerialCoinZ = 22f
    private var wavesSincePowerUp = 0

    init {
        reset()
    }

    fun reset() {
        phase = GamePhase.RUNNING
        targetLane = 1
        playerLaneX = 1f
        playerY = 0f
        playerVelocityY = 0f
        slideTimer = 0f
        worldDistance = 0f
        scoreAccumulator = 0f
        coinsCollected = 0
        powerUpsCollected = 0
        currentSpeed = BASE_SPEED
        magnetRemaining = 0f
        jetpackRemaining = 0f
        multiplierRemaining = 0f
        landingGraceTimer = 0f
        runAnimTime = 0f
        screenShake = 0f
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        particles.clear()
        popups.clear()
        nextWaveZ = 26f
        nextAerialCoinZ = 22f
        wavesSincePowerUp = 1
        spawnCoinLine(lane = 1, startZ = 14f, count = 4, y = 0.45f)
    }

    fun pause() {
        if (phase == GamePhase.RUNNING) {
            phase = GamePhase.PAUSED
        }
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.RUNNING
        }
    }

    fun onSwipeLeft(): GameEvent? {
        if (phase != GamePhase.RUNNING) return null
        if (targetLane > 0) {
            targetLane--
            return GameEvent.LANE_SWITCH
        }
        return null
    }

    fun onSwipeRight(): GameEvent? {
        if (phase != GamePhase.RUNNING) return null
        if (targetLane < 2) {
            targetLane++
            return GameEvent.LANE_SWITCH
        }
        return null
    }

    fun onSwipeUp(): GameEvent? {
        if (phase != GamePhase.RUNNING || isJetpackActive) return null
        if (playerY <= 0.08f) {
            slideTimer = 0f
            playerVelocityY = JUMP_VELOCITY
            return GameEvent.JUMP
        }
        return null
    }

    fun onSwipeDown(): GameEvent? {
        if (phase != GamePhase.RUNNING || isJetpackActive) return null
        if (playerY > 0.15f) {
            playerVelocityY = min(playerVelocityY, -18f)
        }
        slideTimer = SLIDE_DURATION
        return GameEvent.SLIDE
    }

    fun activatePowerUp(type: PowerUpType) {
        powerUpsCollected++
        when (type) {
            PowerUpType.MAGNET -> magnetRemaining = type.durationSeconds
            PowerUpType.JETPACK -> {
                jetpackRemaining = type.durationSeconds
                slideTimer = 0f
                playerVelocityY = 0f
                nextAerialCoinZ = 24f
                spawnAerialCoinWave(startZ = 20f)
            }
            PowerUpType.SCORE_MULTIPLIER -> multiplierRemaining = type.durationSeconds
        }
    }

    fun step(rawDtSeconds: Float): List<GameEvent> {
        val dt = rawDtSeconds.coerceIn(0f, 0.05f)
        val events = mutableListOf<GameEvent>()

        updateParticlesAndPopups(dt)
        if (screenShake > 0f) {
            screenShake = max(0f, screenShake - dt * 3.2f)
        }

        if (phase != GamePhase.RUNNING) {
            return events
        }

        runAnimTime += dt
        val distanceDelta = currentSpeed * dt
        worldDistance += distanceDelta
        scoreAccumulator += distanceDelta * 1.4f * scoreMultiplier
        currentSpeed = (BASE_SPEED + worldDistance * 0.014f).coerceAtMost(MAX_SPEED)

        // Smooth lane movement
        val laneDiff = targetLane - playerLaneX
        playerLaneX += laneDiff * min(1f, dt * 15f)

        // Slide timer
        if (slideTimer > 0f) {
            slideTimer = max(0f, slideTimer - dt)
        }

        // Power-up countdowns
        val wasJetpackActive = isJetpackActive
        if (magnetRemaining > 0f) {
            magnetRemaining = max(0f, magnetRemaining - dt)
        }
        if (jetpackRemaining > 0f) {
            jetpackRemaining = max(0f, jetpackRemaining - dt)
            if (jetpackRemaining == 0f && wasJetpackActive) {
                landingGraceTimer = 1.0f
            }
        }
        if (multiplierRemaining > 0f) {
            multiplierRemaining = max(0f, multiplierRemaining - dt)
        }
        if (landingGraceTimer > 0f) {
            landingGraceTimer = max(0f, landingGraceTimer - dt)
        }

        // Vertical physics (Jetpack vs normal jump/gravity)
        if (isJetpackActive) {
            val targetFlyY = JETPACK_FLY_HEIGHT
            playerY += (targetFlyY - playerY) * min(1f, dt * 8f)
            playerVelocityY = 0f
            spawnJetpackFlameParticle()
        } else if (playerY > 0f || playerVelocityY > 0f) {
            playerY += playerVelocityY * dt
            playerVelocityY -= GRAVITY * dt
            if (playerY <= 0f) {
                playerY = 0f
                playerVelocityY = 0f
            }
        }

        // Move world entities toward player
        val iterObs = obstacles.iterator()
        while (iterObs.hasNext()) {
            val obs = iterObs.next()
            obs.z -= distanceDelta
            if (obs.z + obs.lengthZ < DESPAWN_Z) {
                iterObs.remove()
            }
        }

        val iterCoins = coins.iterator()
        while (iterCoins.hasNext()) {
            val coin = iterCoins.next()
            coin.z -= distanceDelta

            // Magnet attraction across all 3 lanes!
            if (isMagnetActive && !coin.collected && coin.z in (PLAYER_Z - 1.2f)..24f) {
                val pull = min(1f, dt * 11.5f)
                coin.laneX += (playerLaneX - coin.laneX) * pull
                coin.y += ((playerY + 0.55f) - coin.y) * pull
                coin.z += (PLAYER_Z - coin.z) * (pull * 0.45f)
            }

            if (coin.collected || coin.z < DESPAWN_Z) {
                iterCoins.remove()
            }
        }

        val iterPower = powerUps.iterator()
        while (iterPower.hasNext()) {
            val item = iterPower.next()
            item.z -= distanceDelta
            if (item.collected || item.z < DESPAWN_Z) {
                iterPower.remove()
            }
        }

        // Spawn new waves
        nextWaveZ -= distanceDelta
        if (nextWaveZ <= 0f) {
            spawnTrackWave(HORIZON_Z)
            val gap = (22f - (currentSpeed - BASE_SPEED) * 0.22f).coerceIn(13.5f, 22f)
            nextWaveZ = gap
        }

        if (isJetpackActive) {
            nextAerialCoinZ -= distanceDelta
            if (nextAerialCoinZ <= 0f) {
                spawnAerialCoinWave(HORIZON_Z)
                nextAerialCoinZ = 14f
            }
        }

        // Check coin pickups
        for (coin in coins) {
            if (!coin.collected) {
                val dz = abs(coin.z - PLAYER_Z)
                val dx = abs(coin.laneX - playerLaneX)
                val dy = abs(coin.y - (playerY + 0.55f))
                val pickupRadiusX = if (isMagnetActive) 0.85f else 0.52f
                val pickupRadiusZ = if (isMagnetActive) 1.7f else 1.25f
                if (dz < pickupRadiusZ && dx < pickupRadiusX && dy < 1.15f) {
                    coin.collected = true
                    coinsCollected++
                    scoreAccumulator += 10f * scoreMultiplier
                    events.add(GameEvent.COIN)
                    spawnBurst(
                        xNorm = laneToScreenXNorm(coin.laneX),
                        yNorm = 0.72f - (coin.y * 0.08f),
                        color = ArcadeGold,
                        count = 5
                    )
                    popups.add(
                        FloatingPopup(
                            text = if (isMultiplierActive) "+20" else "+1",
                            xNorm = laneToScreenXNorm(coin.laneX),
                            yNorm = 0.66f - (coin.y * 0.07f),
                            life = 0.65f,
                            maxLife = 0.65f,
                            color = ArcadeGold
                        )
                    )
                }
            }
        }

        // Check power-up pickups
        for (item in powerUps) {
            if (!item.collected) {
                val dz = abs(item.z - PLAYER_Z)
                val dx = abs(item.lane - playerLaneX)
                val dy = abs(item.y - (playerY + 0.6f))
                if (dz < 1.4f && dx < 0.55f && dy < 1.35f) {
                    item.collected = true
                    activatePowerUp(item.type)
                    events.add(GameEvent.POWERUP)
                    spawnBurst(
                        xNorm = laneToScreenXNorm(item.lane.toFloat()),
                        yNorm = 0.70f,
                        color = item.type.accentColor,
                        count = 14
                    )
                    val label = when (item.type) {
                        PowerUpType.MAGNET -> "AIMANT !"
                        PowerUpType.JETPACK -> "JETPACK 5s !"
                        PowerUpType.SCORE_MULTIPLIER -> "SCORE x2 !"
                    }
                    popups.add(
                        FloatingPopup(
                            text = label,
                            xNorm = 0.5f,
                            yNorm = 0.45f,
                            life = 1.1f,
                            maxLife = 1.1f,
                            color = item.type.accentColor
                        )
                    )
                }
            }
        }

        // Check obstacle collisions (immune while Jetpack active or brief landing grace)
        if (!isJetpackActive && landingGraceTimer <= 0f) {
            for (obs in obstacles) {
                val obsFront = obs.z
                val obsBack = obs.z + obs.lengthZ
                val inZ = PLAYER_Z in (obsFront - 0.55f)..(obsBack - 0.35f)
                val inLane = abs(obs.lane - playerLaneX) < 0.42f
                if (inZ && inLane) {
                    val hit = when (obs.type) {
                        ObstacleType.LOW_BARRIER -> playerY < 0.62f
                        ObstacleType.HIGH_GATE -> !isSliding && playerY < 1.95f
                        ObstacleType.TRAIN -> playerY < 1.85f
                    }
                    if (hit) {
                        phase = GamePhase.CRASHED
                        screenShake = 1.0f
                        events.add(GameEvent.CRASH)
                        spawnBurst(
                            xNorm = laneToScreenXNorm(playerLaneX),
                            yNorm = 0.74f,
                            color = CrimsonAlert,
                            count = 22
                        )
                        break
                    }
                }
            }
        }

        // Keep world lists depth-sorted in-place (far -> near) to avoid renderer allocations
        obstacles.sortByDescending { it.z }
        coins.sortByDescending { it.z }
        powerUps.sortByDescending { it.z }

        return events
    }

    private fun updateParticlesAndPopups(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.xNorm += p.vx * dt
            p.yNorm += p.vy * dt
            p.vy += 0.45f * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        val popIter = popups.iterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            pop.yNorm -= 0.14f * dt
            pop.life -= dt
            if (pop.life <= 0f) popIter.remove()
        }
    }

    private fun spawnJetpackFlameParticle() {
        if (particles.size > 70) return
        val x = laneToScreenXNorm(playerLaneX) + (random.nextFloat() - 0.5f) * 0.03f
        val color = if (random.nextBoolean()) ArcadeAmber else NeonMagenta
        particles.add(
            Particle(
                xNorm = x,
                yNorm = 0.56f,
                vx = (random.nextFloat() - 0.5f) * 0.08f,
                vy = 0.25f + random.nextFloat() * 0.18f,
                life = 0.28f,
                maxLife = 0.28f,
                color = color,
                radiusDp = 5f + random.nextFloat() * 4f
            )
        )
    }

    private fun spawnBurst(xNorm: Float, yNorm: Float, color: Color, count: Int) {
        if (particles.size > 90) return
        repeat(count) {
            val angle = random.nextFloat() * (Math.PI * 2.0)
            val speed = 0.18f + random.nextFloat() * 0.34f
            particles.add(
                Particle(
                    xNorm = xNorm,
                    yNorm = yNorm,
                    vx = (kotlin.math.cos(angle) * speed).toFloat(),
                    vy = (kotlin.math.sin(angle) * speed).toFloat() - 0.1f,
                    life = 0.45f + random.nextFloat() * 0.25f,
                    maxLife = 0.65f,
                    color = color,
                    radiusDp = 3.5f + random.nextFloat() * 4f
                )
            )
        }
    }

    private fun spawnTrackWave(zStart: Float) {
        wavesSincePowerUp++
        // Always keep at least 1 lane completely safe or jumpable/slideable
        val safeLane = random.nextInt(3)
        val blockedLanes = listOf(0, 1, 2).filter { it != safeLane }

        // Spawn 1 or 2 obstacles in non-safe lanes
        val obstacleCount = if (worldDistance < 120f) 1 else if (random.nextFloat() < 0.65f) 2 else 1
        val chosenObstacleLanes = blockedLanes.shuffled(random).take(obstacleCount)

        for (lane in chosenObstacleLanes) {
            val roll = random.nextFloat()
            val obsType = when {
                roll < 0.40f -> ObstacleType.TRAIN
                roll < 0.72f -> ObstacleType.LOW_BARRIER
                else -> ObstacleType.HIGH_GATE
            }
            obstacles.add(
                Obstacle(
                    id = nextEntityId++,
                    lane = lane,
                    z = zStart,
                    type = obsType,
                    accentVariant = random.nextInt(3)
                )
            )
            // Occasionally put an arc of coins over a low barrier
            if (obsType == ObstacleType.LOW_BARRIER && random.nextFloat() < 0.45f) {
                coins.add(CoinItem(nextEntityId++, lane.toFloat(), zStart - 1.5f, y = 0.85f))
                coins.add(CoinItem(nextEntityId++, lane.toFloat(), zStart, y = 1.35f))
                coins.add(CoinItem(nextEntityId++, lane.toFloat(), zStart + 1.5f, y = 0.85f))
            }
        }

        // Occasionally place a jumpable/slideable obstacle on safeLane too, OR keep it open with coins
        val coinLane = if (random.nextFloat() < 0.75f) safeLane else random.nextInt(3)
        val hasTrainInCoinLane = chosenObstacleLanes.contains(coinLane)
        if (!hasTrainInCoinLane) {
            spawnCoinLine(lane = coinLane, startZ = zStart - 2f, count = 4, y = 0.45f)
        }

        // Spawn one of the 3 PowerUps periodically in the safe lane
        if (wavesSincePowerUp >= 4) {
            wavesSincePowerUp = 0
            val types = PowerUpType.entries
            val chosenType = types[random.nextInt(types.size)]
            powerUps.add(
                PowerUpItem(
                    id = nextEntityId++,
                    lane = safeLane,
                    z = zStart + 5.5f,
                    type = chosenType,
                    y = 0.75f
                )
            )
        }
    }

    private fun spawnCoinLine(lane: Int, startZ: Float, count: Int, y: Float) {
        for (i in 0 until count) {
            coins.add(
                CoinItem(
                    id = nextEntityId++,
                    laneX = lane.toFloat(),
                    z = startZ + i * 2.2f,
                    y = y
                )
            )
        }
    }

    private fun spawnAerialCoinWave(startZ: Float) {
        val lane = random.nextInt(3)
        for (i in 0 until 5) {
            coins.add(
                CoinItem(
                    id = nextEntityId++,
                    laneX = lane.toFloat(),
                    z = startZ + i * 2.2f,
                    y = JETPACK_FLY_HEIGHT
                )
            )
        }
    }

    private fun laneToScreenXNorm(laneX: Float): Float {
        return 0.5f + (laneX - 1f) * 0.24f
    }

    fun snapshot(): HudSnapshot {
        return HudSnapshot(
            score = scoreAccumulator.toInt(),
            coins = coinsCollected,
            distanceMeters = (worldDistance * 0.5f).toInt(),
            powerUpsCollected = powerUpsCollected,
            speedMultiplier = currentSpeed / BASE_SPEED,
            phase = phase,
            activePowerUps = ActivePowerUpsSnapshot(
                magnetRemaining = magnetRemaining,
                jetpackRemaining = jetpackRemaining,
                multiplierRemaining = multiplierRemaining
            )
        )
    }
}
