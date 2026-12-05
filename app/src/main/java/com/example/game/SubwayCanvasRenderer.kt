package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.RobloxAvatarRenderer.drawInGameRunner
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberIndigo
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object SubwayCanvasRenderer {

    private val scratchTrackPath = Path()
    private val scratchRoofPath = Path()
    private val scratchSidePath = Path()
    private val scratchStarPath = Path()

    private val laneDividers = floatArrayOf(-0.52f, 0.5f, 1.5f, 2.52f)

    private fun projectX(laneX: Float, worldZ: Float, width: Float): Float {
        val persp = 1f / (1f + worldZ.coerceAtLeast(-2f) * 0.088f)
        val laneSpacingAtCam = width * 0.265f
        return width * 0.5f + (laneX - 1f) * laneSpacingAtCam * persp
    }

    private fun projectY(worldY: Float, worldZ: Float, height: Float): Float {
        val horizonY = height * 0.29f
        val groundNearY = height * 0.90f
        val persp = 1f / (1f + worldZ.coerceAtLeast(-2f) * 0.088f)
        val groundY = horizonY + (groundNearY - horizonY) * persp
        return groundY - worldY * (height * 0.145f) * persp
    }

    private fun projectScale(worldZ: Float): Float {
        val depthNorm = (worldZ / GameEngine.HORIZON_Z).coerceIn(-0.08f, 1.05f)
        val persp = 1f / (1f + worldZ.coerceAtLeast(-2f) * 0.088f)
        return persp * (1f - depthNorm * 0.05f).coerceAtLeast(0.08f)
    }

    /**
     * Static sky, synth sun, skyscrapers, track bed, rails, and lane dividers.
     * Rendered once inside drawWithCache so per-frame GPU cost is near zero.
     */
    fun DrawScope.renderStaticBackdrop() {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.29f

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeepSpace,
                    CyberIndigo,
                    Color(0xFF311B6B),
                    Color(0xFF51247A)
                ),
                startY = 0f,
                endY = horizonY + 30f
            ),
            topLeft = Offset.Zero,
            size = Size(w, horizonY + 30f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ArcadeGold.copy(alpha = 0.5f), NeonMagenta.copy(alpha = 0.15f), Color.Transparent),
                center = Offset(w * 0.5f, horizonY - 12f),
                radius = w * 0.25f
            ),
            radius = w * 0.25f,
            center = Offset(w * 0.5f, horizonY - 12f)
        )

        val buildingCount = 11
        val bWidth = w / buildingCount
        for (i in 0 until buildingCount) {
            val heightSeed = ((i * 37 + 13) % 7) / 7f
            val bHeight = h * (0.08f + heightSeed * 0.14f)
            val bx = i * bWidth
            val by = horizonY - bHeight + 8f
            drawRect(
                color = Color(0xFF141132),
                topLeft = Offset(bx + 2f, by),
                size = Size(bWidth - 4f, bHeight)
            )
            val trimColor = if (i % 2 == 0) ElectricCyan else NeonMagenta
            drawRect(
                color = trimColor.copy(alpha = 0.55f),
                topLeft = Offset(bx + 2f, by),
                size = Size(bWidth - 4f, 3f)
            )
            val winSize = (bWidth * 0.16f).coerceAtLeast(4f)
            for (row in 0..2) {
                val wy = by + 12f + row * (winSize * 1.9f)
                if (wy + winSize < horizonY) {
                    drawRect(
                        color = ArcadeGold.copy(alpha = 0.45f),
                        topLeft = Offset(bx + bWidth * 0.25f, wy),
                        size = Size(winSize, winSize)
                    )
                    drawRect(
                        color = trimColor.copy(alpha = 0.35f),
                        topLeft = Offset(bx + bWidth * 0.6f, wy),
                        size = Size(winSize, winSize)
                    )
                }
            }
        }

        // Ground base below horizon
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF17143A), Color(0xFF0E0C24)),
                startY = horizonY,
                endY = h
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )

        // Static track bed trapezoid
        val farLx = projectX(-0.65f, GameEngine.HORIZON_Z, w)
        val farRx = projectX(2.65f, GameEngine.HORIZON_Z, w)
        val farY = projectY(0f, GameEngine.HORIZON_Z, h)
        val nearLx = projectX(-0.65f, -1f, w)
        val nearRx = projectX(2.65f, -1f, w)
        val nearY = projectY(0f, -1f, h)

        scratchTrackPath.reset()
        scratchTrackPath.moveTo(farLx, farY)
        scratchTrackPath.lineTo(farRx, farY)
        scratchTrackPath.lineTo(nearRx, nearY)
        scratchTrackPath.lineTo(nearLx, nearY)
        scratchTrackPath.close()

        drawPath(
            path = scratchTrackPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1F1C4A), Color(0xFF13112E)),
                startY = horizonY,
                endY = h
            )
        )

        // 3 lanes: static twin steel rails
        for (lane in 0..2) {
            val railOffset = 0.25f
            val fLx = projectX(lane - railOffset, GameEngine.HORIZON_Z, w)
            val nLx = projectX(lane - railOffset, -1f, w)
            val fRx = projectX(lane + railOffset, GameEngine.HORIZON_Z, w)
            val nRx = projectX(lane + railOffset, -1f, w)
            drawLine(Color(0xFF6B72B8), Offset(fLx, farY), Offset(nLx, nearY), strokeWidth = 3f)
            drawLine(Color(0xFF6B72B8), Offset(fRx, farY), Offset(nRx, nearY), strokeWidth = 3f)
        }

        // Static neon lane dividers
        for (idx in laneDividers.indices) {
            val divX = laneDividers[idx]
            val fx = projectX(divX, GameEngine.HORIZON_Z, w)
            val nx = projectX(divX, -1f, w)
            val color = if (idx == 0 || idx == 3) NeonMagenta else ElectricCyan
            drawLine(
                color = color.copy(alpha = 0.55f),
                start = Offset(fx, farY),
                end = Offset(nx, nearY),
                strokeWidth = if (idx == 0 || idx == 3) 4f else 2.2f
            )
        }
    }

    /**
     * Zero-allocation per-frame dynamic world pass (moving sleepers, gantries, entities, player, particles).
     */
    fun DrawScope.renderDynamicWorld(
        engine: GameEngine,
        skinId: String
    ) {
        val w = size.width
        val h = size.height

        val shakeX = if (engine.screenShake > 0f) {
            sin(engine.runAnimTime * 95f) * engine.screenShake * 16f
        } else 0f
        val shakeY = if (engine.screenShake > 0f) {
            cos(engine.runAnimTime * 80f) * engine.screenShake * 12f
        } else 0f

        withTransform({
            translate(left = shakeX, top = shakeY)
        }) {
            drawAnimatedSleepers(w, h, engine.worldDistance)
            drawOverheadGantries(w, h, engine.worldDistance)

            val obsList = engine.obstacles
            for (i in 0 until obsList.size) {
                val obs = obsList[i]
                if (obs.z >= GameEngine.PLAYER_Z) {
                    drawObstacle(obs, w, h)
                }
            }

            val coinList = engine.coins
            for (i in 0 until coinList.size) {
                val coin = coinList[i]
                if (!coin.collected) {
                    drawCoin(coin, w, h, engine.runAnimTime)
                }
            }

            val powerList = engine.powerUps
            for (i in 0 until powerList.size) {
                val item = powerList[i]
                if (!item.collected) {
                    drawPowerUp(item, w, h, engine.runAnimTime)
                }
            }

            val px = projectX(engine.playerLaneX, GameEngine.PLAYER_Z, w)
            val py = projectY(0f, GameEngine.PLAYER_Z, h)
            drawInGameRunner(
                skinId = skinId,
                centerX = px,
                groundY = py,
                playerY = engine.playerY,
                isSliding = engine.isSliding,
                isJetpackActive = engine.isJetpackActive,
                isMagnetActive = engine.isMagnetActive,
                isMultiplierActive = engine.isMultiplierActive,
                animTime = engine.runAnimTime,
                scale = (w / 400f).coerceIn(0.8f, 1.45f)
            )

            for (i in 0 until obsList.size) {
                val obs = obsList[i]
                if (obs.z < GameEngine.PLAYER_Z) {
                    drawObstacle(obs, w, h)
                }
            }

            if (engine.isJetpackActive || engine.currentSpeed > 32f) {
                drawSpeedLines(w, h, engine.runAnimTime, engine.isJetpackActive)
            }

            val particleList = engine.particles
            for (i in 0 until particleList.size) {
                val p = particleList[i]
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radiusDp * (w / 380f),
                    center = Offset(p.xNorm * w, p.yNorm * h)
                )
            }
        }
    }

    private fun DrawScope.drawAnimatedSleepers(w: Float, h: Float, worldDistance: Float) {
        val spacing = 4.2f
        val offset = worldDistance % spacing
        var z = GameEngine.HORIZON_Z - offset
        while (z >= -1f) {
            val s = projectScale(z)
            val lx = projectX(-0.45f, z, w)
            val rx = projectX(2.45f, z, w)
            val y = projectY(0f, z, h)
            drawLine(
                color = Color(0xFF393275).copy(alpha = (s * 1.3f).coerceIn(0.15f, 0.75f)),
                start = Offset(lx, y),
                end = Offset(rx, y),
                strokeWidth = (6f * s).coerceAtLeast(1.5f)
            )
            z -= spacing
        }
    }

    private fun DrawScope.drawOverheadGantries(w: Float, h: Float, worldDistance: Float) {
        val spacing = 26f
        val offset = worldDistance % spacing
        var z = GameEngine.HORIZON_Z - offset
        while (z >= 1f) {
            val s = projectScale(z)
            val lBaseX = projectX(-0.6f, z, w)
            val rBaseX = projectX(2.6f, z, w)
            val baseY = projectY(0f, z, h)
            val topY = projectY(3.3f, z, h)
            val alpha = (s * 1.1f).coerceIn(0.1f, 0.55f)
            val stroke = (6f * s).coerceAtLeast(1.5f)
            drawLine(Color(0xFF2D2763).copy(alpha = alpha), Offset(lBaseX, baseY), Offset(lBaseX, topY), stroke)
            drawLine(Color(0xFF2D2763).copy(alpha = alpha), Offset(rBaseX, baseY), Offset(rBaseX, topY), stroke)
            drawLine(ElectricCyan.copy(alpha = alpha * 0.7f), Offset(lBaseX, topY), Offset(rBaseX, topY), stroke * 0.75f)
            z -= spacing
        }
    }

    private fun DrawScope.drawObstacle(obs: Obstacle, w: Float, h: Float) {
        val laneF = obs.lane.toFloat()
        when (obs.type) {
            ObstacleType.LOW_BARRIER -> {
                val sx = projectX(laneF, obs.z, w)
                val by = projectY(0f, obs.z, h)
                val ty = projectY(0.75f, obs.z, h)
                val s = projectScale(obs.z)
                val bw = w * 0.21f * s
                val bh = (by - ty).coerceAtLeast(6f)
                val left = sx - bw / 2f

                drawRect(Color(0xFF1E293B), Offset(left + bw * 0.1f, ty), Size(bw * 0.12f, bh))
                drawRect(Color(0xFF1E293B), Offset(left + bw * 0.78f, ty), Size(bw * 0.12f, bh))
                val boardH = bh * 0.55f
                drawRoundRect(
                    color = ArcadeGold,
                    topLeft = Offset(left, ty),
                    size = Size(bw, boardH),
                    cornerRadius = CornerRadius(4f * s)
                )
                for (stripe in 0..2) {
                    drawRect(
                        color = CrimsonAlert,
                        topLeft = Offset(left + bw * (0.1f + stripe * 0.3f), ty + boardH * 0.15f),
                        size = Size(bw * 0.15f, boardH * 0.7f)
                    )
                }
            }

            ObstacleType.HIGH_GATE -> {
                val sx = projectX(laneF, obs.z, w)
                val by = projectY(0f, obs.z, h)
                val gby = projectY(0.85f, obs.z, h)
                val ty = projectY(2.0f, obs.z, h)
                val s = projectScale(obs.z)
                val bw = w * 0.22f * s
                val left = sx - bw / 2f

                drawRect(Color(0xFF334155), Offset(left, ty), Size(bw * 0.12f, by - ty))
                drawRect(Color(0xFF334155), Offset(left + bw * 0.88f, ty), Size(bw * 0.12f, by - ty))

                val gateH = (gby - ty).coerceAtLeast(8f)
                drawRoundRect(CrimsonAlert, Offset(left, ty), Size(bw, gateH), CornerRadius(5f * s))
                drawRoundRect(
                    color = NeonMagenta,
                    topLeft = Offset(left + bw * 0.08f, ty + gateH * 0.22f),
                    size = Size(bw * 0.84f, gateH * 0.56f),
                    cornerRadius = CornerRadius(4f * s),
                    style = Stroke(width = (3f * s).coerceAtLeast(1.5f))
                )
                val cy = ty + gateH * 0.5f
                val arrowSize = gateH * 0.24f
                drawLine(Color.White, Offset(sx, cy - arrowSize), Offset(sx, cy + arrowSize), strokeWidth = 2.5f * s)
                drawLine(Color.White, Offset(sx - arrowSize * 0.7f, cy), Offset(sx, cy + arrowSize), strokeWidth = 2.5f * s)
                drawLine(Color.White, Offset(sx + arrowSize * 0.7f, cy), Offset(sx, cy + arrowSize), strokeWidth = 2.5f * s)
            }

            ObstacleType.TRAIN -> {
                val frontZ = obs.z.coerceAtLeast(0.2f)
                val backZ = (obs.z + obs.lengthZ).coerceAtMost(GameEngine.HORIZON_Z)
                if (backZ <= frontZ) return

                val fx = projectX(laneF, frontZ, w)
                val fBy = projectY(0f, frontZ, h)
                val fTy = projectY(1.92f, frontZ, h)
                val fs = projectScale(frontZ)

                val bx = projectX(laneF, backZ, w)
                val bBy = projectY(0f, backZ, h)
                val bTy = projectY(1.92f, backZ, h)
                val bs = projectScale(backZ)

                val fw = w * 0.235f * fs
                val bw = w * 0.235f * bs

                val trainBodyColor = when (obs.accentVariant) {
                    0 -> Color(0xFF0077B6)
                    1 -> Color(0xFFB5179E)
                    else -> Color(0xFF2B2D42)
                }
                val stripeColor = when (obs.accentVariant) {
                    0 -> ElectricCyan
                    1 -> ArcadeGold
                    else -> NeonMagenta
                }

                scratchRoofPath.reset()
                scratchRoofPath.moveTo(bx - bw / 2f, bTy)
                scratchRoofPath.lineTo(bx + bw / 2f, bTy)
                scratchRoofPath.lineTo(fx + fw / 2f, fTy)
                scratchRoofPath.lineTo(fx - fw / 2f, fTy)
                scratchRoofPath.close()
                drawPath(scratchRoofPath, color = trainBodyColor.copy(alpha = 0.85f))

                if (obs.lane != 1) {
                    val isLeft = obs.lane < 1
                    val fEdgeX = if (isLeft) fx + fw / 2f else fx - fw / 2f
                    val bEdgeX = if (isLeft) bx + bw / 2f else bx - bw / 2f
                    scratchSidePath.reset()
                    scratchSidePath.moveTo(fEdgeX, fTy)
                    scratchSidePath.lineTo(bEdgeX, bTy)
                    scratchSidePath.lineTo(bEdgeX, bBy)
                    scratchSidePath.lineTo(fEdgeX, fBy)
                    scratchSidePath.close()
                    drawPath(scratchSidePath, color = Color(0xFF0F172A))
                }

                val fh = (fBy - fTy).coerceAtLeast(8f)
                val fLeft = fx - fw / 2f
                drawRoundRect(trainBodyColor, Offset(fLeft, fTy), Size(fw, fh), CornerRadius(8f * fs))
                drawRoundRect(
                    color = Color(0xFF0B132B),
                    topLeft = Offset(fLeft + fw * 0.12f, fTy + fh * 0.14f),
                    size = Size(fw * 0.76f, fh * 0.34f),
                    cornerRadius = CornerRadius(5f * fs)
                )
                drawRect(stripeColor, Offset(fLeft, fTy + fh * 0.56f), Size(fw, fh * 0.11f))

                val lightR = (fw * 0.085f).coerceAtLeast(2f)
                drawCircle(Color(0xFFFFF59D), lightR, Offset(fLeft + fw * 0.22f, fTy + fh * 0.78f))
                drawCircle(Color(0xFFFFF59D), lightR, Offset(fLeft + fw * 0.78f, fTy + fh * 0.78f))
            }
        }
    }

    private fun DrawScope.drawCoin(coin: CoinItem, w: Float, h: Float, animTime: Float) {
        val bob = sin(animTime * 6f + coin.id) * 0.07f
        val cx = projectX(coin.laneX, coin.z, w)
        val cy = projectY(coin.y + bob, coin.z, h)
        val s = projectScale(coin.z)
        val spinWidth = 0.35f + 0.65f * abs(cos(animTime * 5f + coin.id * 0.7f))
        val r = (15f * (w / 380f) * s).coerceAtLeast(3f)

        drawOval(
            color = ArcadeGold,
            topLeft = Offset(cx - r * spinWidth, cy - r),
            size = Size(r * 2f * spinWidth, r * 2f)
        )
        drawOval(
            color = Color(0xFFFFF59D),
            topLeft = Offset(cx - r * 0.65f * spinWidth, cy - r * 0.65f),
            size = Size(r * 1.3f * spinWidth, r * 1.3f),
            style = Stroke(width = (2f * s).coerceAtLeast(1f))
        )
    }

    private fun DrawScope.drawPowerUp(item: PowerUpItem, w: Float, h: Float, animTime: Float) {
        val bob = sin(animTime * 4.5f + item.id) * 0.12f
        val cx = projectX(item.lane.toFloat(), item.z, w)
        val cy = projectY(item.y + bob, item.z, h)
        val s = projectScale(item.z)
        val r = (24f * (w / 380f) * s).coerceAtLeast(5f)

        // Concentric soft glow rings (no per-frame Brush allocation)
        drawCircle(
            color = item.type.accentColor.copy(alpha = 0.22f),
            radius = r * 1.65f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF14133F),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = item.type.accentColor,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (3f * s).coerceAtLeast(1.5f))
        )

        when (item.type) {
            PowerUpType.MAGNET -> {
                drawArc(
                    color = NeonMagenta,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.5f, cy - r * 0.45f),
                    size = Size(r, r * 0.9f),
                    style = Stroke(width = (4.5f * s).coerceAtLeast(2f), cap = StrokeCap.Round)
                )
                drawCircle(ElectricCyan, radius = r * 0.14f, center = Offset(cx - r * 0.5f, cy + r * 0.2f))
                drawCircle(ElectricCyan, radius = r * 0.14f, center = Offset(cx + r * 0.5f, cy + r * 0.2f))
            }
            PowerUpType.JETPACK -> {
                drawRoundRect(
                    color = ArcadeAmber,
                    topLeft = Offset(cx - r * 0.44f, cy - r * 0.45f),
                    size = Size(r * 0.36f, r * 0.78f),
                    cornerRadius = CornerRadius(4f * s)
                )
                drawRoundRect(
                    color = ArcadeGold,
                    topLeft = Offset(cx + r * 0.08f, cy - r * 0.45f),
                    size = Size(r * 0.36f, r * 0.78f),
                    cornerRadius = CornerRadius(4f * s)
                )
                drawCircle(CrimsonAlert, radius = r * 0.16f, center = Offset(cx - r * 0.26f, cy + r * 0.44f))
                drawCircle(CrimsonAlert, radius = r * 0.16f, center = Offset(cx + r * 0.26f, cy + r * 0.44f))
            }
            PowerUpType.SCORE_MULTIPLIER -> {
                scratchStarPath.reset()
                scratchStarPath.moveTo(cx, cy - r * 0.62f)
                scratchStarPath.lineTo(cx + r * 0.22f, cy - r * 0.18f)
                scratchStarPath.lineTo(cx + r * 0.62f, cy)
                scratchStarPath.lineTo(cx + r * 0.22f, cy + r * 0.18f)
                scratchStarPath.lineTo(cx, cy + r * 0.62f)
                scratchStarPath.lineTo(cx - r * 0.22f, cy + r * 0.18f)
                scratchStarPath.lineTo(cx - r * 0.62f, cy)
                scratchStarPath.lineTo(cx - r * 0.22f, cy - r * 0.18f)
                scratchStarPath.close()
                drawPath(scratchStarPath, color = ArcadeGold)
                drawPath(scratchStarPath, color = Color.White, style = Stroke(width = 1.5f * s))
            }
        }
    }

    private fun DrawScope.drawSpeedLines(w: Float, h: Float, animTime: Float, isJetpack: Boolean) {
        val count = if (isJetpack) 12 else 7
        val color = if (isJetpack) ArcadeGold.copy(alpha = 0.35f) else ElectricCyan.copy(alpha = 0.22f)
        for (i in 0 until count) {
            val side = if (i % 2 == 0) 0.04f + (i * 0.03f) else 0.96f - (i * 0.03f)
            val x = w * side.coerceIn(0.03f, 0.97f)
            val yStart = ((animTime * 900f + i * 170f) % (h + 200f)) - 100f
            drawLine(
                color = color,
                start = Offset(x, yStart),
                end = Offset(x, yStart + 90f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}
