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
import com.example.data.local.SkinIds
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object RobloxAvatarRenderer {

    private val scratchCapePath = Path()
    private val scratchWingPath = Path()
    private val scratchFlamePath = Path()
    private val scratchDiamondPath = Path()
    private val scratchCrownPath = Path()
    private val scratchHornPath = Path()

    private val jetpackFlameBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFEA00), Color(0xFFFF5722), Color.Transparent)
    )

    private data class SkinPalette(
        val skinTone: Color,
        val torsoPrimary: Color,
        val torsoSecondary: Color,
        val pantsColor: Color,
        val shoeColor: Color,
        val accentGlow: Color,
        val headGearPrimary: Color,
        val headGearSecondary: Color
    )

    private fun paletteFor(skinId: String): SkinPalette = when (skinId) {
        SkinIds.CYBER_NINJA -> SkinPalette(
            skinTone = Color(0xFFFFD8A8),
            torsoPrimary = Color(0xFF171A2B),
            torsoSecondary = Color(0xFF00E5FF),
            pantsColor = Color(0xFF0E101C),
            shoeColor = Color(0xFF00E5FF),
            accentGlow = Color(0xFF00E5FF),
            headGearPrimary = Color(0xFF1A1D33),
            headGearSecondary = Color(0xFFFF2E63)
        )
        SkinIds.GOLDEN_DOMINUS -> SkinPalette(
            skinTone = Color(0xFFFFE099),
            torsoPrimary = Color(0xFFFFC107),
            torsoSecondary = Color(0xFF7B2CBF),
            pantsColor = Color(0xFF3C096C),
            shoeColor = Color(0xFFFFD700),
            accentGlow = Color(0xFFFFD700),
            headGearPrimary = Color(0xFF4A148C),
            headGearSecondary = Color(0xFFFFD700)
        )
        SkinIds.GALAXY_DRAGON -> SkinPalette(
            skinTone = Color(0xFFD8B4FE),
            torsoPrimary = Color(0xFF4C1D95),
            torsoSecondary = Color(0xFFFF3CAC),
            pantsColor = Color(0xFF240046),
            shoeColor = Color(0xFFE0AAFF),
            accentGlow = Color(0xFFFF3CAC),
            headGearPrimary = Color(0xFF3B0764),
            headGearSecondary = Color(0xFF00F5D4)
        )
        else -> SkinPalette(
            skinTone = Color(0xFFFFD95A),
            torsoPrimary = Color(0xFF0099FF),
            torsoSecondary = Color(0xFF00E5FF),
            pantsColor = Color(0xFF1F2937),
            shoeColor = Color(0xFF00E5FF),
            accentGlow = Color(0xFF00E5FF),
            headGearPrimary = Color(0xFF0077CC),
            headGearSecondary = Color(0xFF5A3218)
        )
    }

    /**
     * Draws a stylized front-facing 3D-blocky Roblox character for Lobby & Shop previews.
     */
    fun DrawScope.drawShowcaseAvatar(
        skinId: String,
        centerX: Float,
        bottomY: Float,
        scale: Float,
        animTime: Float
    ) {
        val p = paletteFor(skinId)
        val bob = sin(animTime * 3.2f) * 6f * scale
        val sway = sin(animTime * 1.6f) * 3.5f * scale
        val u = 22f * scale // base unit

        // Ground shadow & neon ring
        drawOval(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(centerX - u * 2.2f, bottomY - u * 0.4f),
            size = Size(u * 4.4f, u * 0.9f)
        )
        drawOval(
            color = p.accentGlow.copy(alpha = 0.35f + 0.15f * sin(animTime * 4f)),
            topLeft = Offset(centerX - u * 2.5f, bottomY - u * 0.55f),
            size = Size(u * 5.0f, u * 1.15f),
            style = Stroke(width = 3f * scale)
        )

        val baseCenterY = bottomY - u * 0.35f + bob

        // Back wings / cape / katana behind torso
        when (skinId) {
            SkinIds.GOLDEN_DOMINUS -> {
                val capePath = Path().apply {
                    moveTo(centerX - u * 1.15f + sway * 0.3f, baseCenterY - u * 3.5f)
                    lineTo(centerX + u * 1.15f + sway * 0.3f, baseCenterY - u * 3.5f)
                    lineTo(centerX + u * 1.7f - sway * 0.6f, baseCenterY - u * 0.6f)
                    lineTo(centerX - u * 1.7f - sway * 0.6f, baseCenterY - u * 0.6f)
                    close()
                }
                drawPath(
                    path = capePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF7B2CBF), Color(0xFF3C096C))
                    )
                )
                drawPath(
                    path = capePath,
                    color = p.headGearSecondary,
                    style = Stroke(width = 2.5f * scale)
                )
            }
            SkinIds.GALAXY_DRAGON -> {
                val wingFlap = sin(animTime * 4.5f) * u * 0.25f
                drawDragonWing(centerX - u * 0.7f, baseCenterY - u * 3.1f, -1f, u, wingFlap, p.accentGlow)
                drawDragonWing(centerX + u * 0.7f, baseCenterY - u * 3.1f, 1f, u, wingFlap, p.accentGlow)
            }
            SkinIds.CYBER_NINJA -> {
                // Katana diagonal behind back
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(centerX - u * 1.4f, baseCenterY - u * 4.2f),
                    end = Offset(centerX + u * 1.1f, baseCenterY - u * 1.6f),
                    strokeWidth = 5f * scale,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = p.accentGlow,
                    start = Offset(centerX - u * 1.5f, baseCenterY - u * 4.3f),
                    end = Offset(centerX - u * 1.0f, baseCenterY - u * 3.8f),
                    strokeWidth = 8f * scale,
                    cap = StrokeCap.Round
                )
            }
        }

        // Legs (blocky Roblox legs)
        val legW = u * 0.86f
        val legH = u * 1.55f
        val legY = baseCenterY - legH
        drawBlockyLimb(
            x = centerX - legW - u * 0.08f,
            y = legY,
            w = legW,
            h = legH,
            mainColor = p.pantsColor,
            shoeColor = p.shoeColor,
            scale = scale
        )
        drawBlockyLimb(
            x = centerX + u * 0.08f,
            y = legY,
            w = legW,
            h = legH,
            mainColor = p.pantsColor,
            shoeColor = p.shoeColor,
            scale = scale
        )

        // Torso
        val torsoW = u * 1.95f
        val torsoH = u * 1.85f
        val torsoX = centerX - torsoW / 2f + sway * 0.25f
        val torsoY = legY - torsoH + u * 0.05f

        // Torso shadow side for 3D depth
        drawRoundRect(
            color = p.torsoPrimary.darken(0.25f),
            topLeft = Offset(torsoX + 4f * scale, torsoY + 3f * scale),
            size = Size(torsoW, torsoH),
            cornerRadius = CornerRadius(6f * scale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(p.torsoPrimary, p.torsoPrimary.darken(0.18f))
            ),
            topLeft = Offset(torsoX, torsoY),
            size = Size(torsoW, torsoH),
            cornerRadius = CornerRadius(6f * scale)
        )

        // Torso emblem / streetwear graphics
        drawTorsoDetails(skinId, torsoX, torsoY, torsoW, torsoH, p, scale)

        // Arms
        val armW = u * 0.72f
        val armH = u * 1.65f
        val armSwing = sin(animTime * 3.2f) * 8f
        withTransform({
            rotate(armSwing, pivot = Offset(torsoX - armW * 0.4f, torsoY + u * 0.2f))
        }) {
            drawBlockyArm(
                x = torsoX - armW - u * 0.08f,
                y = torsoY + u * 0.05f,
                w = armW,
                h = armH,
                sleeveColor = p.torsoPrimary,
                handColor = p.skinTone,
                cuffColor = p.torsoSecondary,
                scale = scale
            )
        }
        withTransform({
            rotate(-armSwing, pivot = Offset(torsoX + torsoW + armW * 0.4f, torsoY + u * 0.2f))
        }) {
            drawBlockyArm(
                x = torsoX + torsoW + u * 0.08f,
                y = torsoY + u * 0.05f,
                w = armW,
                h = armH,
                sleeveColor = p.torsoPrimary,
                handColor = p.skinTone,
                cuffColor = p.torsoSecondary,
                scale = scale
            )
        }

        // Head (classic Roblox rounded cuboid)
        val headW = u * 1.58f
        val headH = u * 1.52f
        val headX = centerX - headW / 2f + sway * 0.35f
        val headY = torsoY - headH - u * 0.06f

        // Neck stud
        drawRect(
            color = p.skinTone.darken(0.2f),
            topLeft = Offset(centerX - u * 0.3f, torsoY - u * 0.14f),
            size = Size(u * 0.6f, u * 0.2f)
        )

        // Head base
        drawRoundRect(
            color = p.skinTone.darken(0.22f),
            topLeft = Offset(headX + 4f * scale, headY + 3f * scale),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(12f * scale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(p.skinTone.lighten(0.08f), p.skinTone)
            ),
            topLeft = Offset(headX, headY),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(12f * scale)
        )

        // Face & Headgear per skin
        drawShowcaseHeadGearAndFace(skinId, headX, headY, headW, headH, p, scale, animTime)

        // Floating sparkles for Epic/Legendary
        if (skinId == SkinIds.GOLDEN_DOMINUS || skinId == SkinIds.GALAXY_DRAGON) {
            for (i in 0..4) {
                val angle = animTime * 1.9f + i * 1.25f
                val sx = centerX + cos(angle) * u * 2.1f
                val sy = torsoY + sin(angle * 1.3f) * u * 1.6f
                val sparkleSize = (3f + sin(animTime * 5f + i) * 1.8f) * scale
                drawCircle(
                    color = p.accentGlow.copy(alpha = 0.85f),
                    radius = sparkleSize,
                    center = Offset(sx, sy)
                )
            }
        }
    }

    /**
     * Draws the articulated Roblox character in-game (from rear/3-quarter runner camera).
     */
    fun DrawScope.drawInGameRunner(
        skinId: String,
        centerX: Float,
        groundY: Float,
        playerY: Float,
        isSliding: Boolean,
        isJetpackActive: Boolean,
        isMagnetActive: Boolean,
        isMultiplierActive: Boolean,
        animTime: Float,
        scale: Float
    ) {
        val p = paletteFor(skinId)
        val u = 18f * scale
        val airLiftPx = playerY * 68f * scale

        // Shadow on track (shrinks as player goes higher)
        val shadowScale = (1f - (playerY * 0.2f)).coerceIn(0.35f, 1f)
        drawOval(
            color = Color.Black.copy(alpha = 0.45f * shadowScale),
            topLeft = Offset(centerX - u * 1.9f * shadowScale, groundY - u * 0.35f),
            size = Size(u * 3.8f * shadowScale, u * 0.72f * shadowScale)
        )

        // Active PowerUp Auras around runner
        val charCenterY = groundY - airLiftPx - (if (isSliding) u * 1.1f else u * 2.4f)
        if (isMultiplierActive) {
            val pulse = 1f + 0.1f * sin(animTime * 9f)
            drawCircle(
                color = Color(0xFFFFC933).copy(alpha = 0.22f),
                radius = u * 2.8f * pulse,
                center = Offset(centerX, charCenterY)
            )
            drawCircle(
                color = Color(0xFFFFC933).copy(alpha = 0.65f),
                radius = u * 2.6f * pulse,
                center = Offset(centerX, charCenterY),
                style = Stroke(width = 3f * scale)
            )
        }
        if (isMagnetActive) {
            val ringProgress = (animTime * 1.8f) % 1f
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = (1f - ringProgress) * 0.75f),
                radius = u * (1.8f + ringProgress * 2.2f),
                center = Offset(centerX, charCenterY),
                style = Stroke(width = 3.5f * scale)
            )
        }

        val slideTilt = if (isSliding) -28f else if (isJetpackActive) 14f else 0f
        val verticalOffset = if (isSliding) u * 1.35f else 0f
        val runBounce = if (playerY <= 0.05f && !isSliding) abs(sin(animTime * 16f)) * 7f * scale else 0f

        withTransform({
            translate(left = 0f, top = -airLiftPx + verticalOffset - runBounce)
            rotate(degrees = slideTilt, pivot = Offset(centerX, groundY - u * 1.5f))
        }) {
            val legPhase = if (isJetpackActive) 0.4f else if (playerY > 0.1f) 0.9f else sin(animTime * 16f)
            val legW = u * 0.82f
            val legH = u * 1.45f
            val legBaseY = groundY - legH

            // Left & right legs alternating
            val leftLegShift = legPhase * u * 0.45f
            val rightLegShift = -legPhase * u * 0.45f
            drawBlockyLimb(
                x = centerX - legW - u * 0.08f,
                y = legBaseY - maxOf(0f, leftLegShift),
                w = legW,
                h = legH - abs(leftLegShift) * 0.2f,
                mainColor = p.pantsColor,
                shoeColor = p.shoeColor,
                scale = scale
            )
            drawBlockyLimb(
                x = centerX + u * 0.08f,
                y = legBaseY - maxOf(0f, rightLegShift),
                w = legW,
                h = legH - abs(rightLegShift) * 0.2f,
                mainColor = p.pantsColor,
                shoeColor = p.shoeColor,
                scale = scale
            )

            // Torso (rear view)
            val torsoW = u * 1.92f
            val torsoH = u * 1.78f
            val torsoX = centerX - torsoW / 2f
            val torsoY = legBaseY - torsoH + u * 0.05f

            // Arms swinging in opposite phase
            val armW = u * 0.68f
            val armH = u * 1.52f
            val armAngle = if (isJetpackActive) -35f else legPhase * 32f
            withTransform({
                rotate(-armAngle, pivot = Offset(torsoX, torsoY + u * 0.2f))
            }) {
                drawBlockyArm(
                    x = torsoX - armW - u * 0.06f,
                    y = torsoY + u * 0.05f,
                    w = armW,
                    h = armH,
                    sleeveColor = p.torsoPrimary,
                    handColor = p.skinTone,
                    cuffColor = p.torsoSecondary,
                    scale = scale
                )
            }
            withTransform({
                rotate(armAngle, pivot = Offset(torsoX + torsoW, torsoY + u * 0.2f))
            }) {
                drawBlockyArm(
                    x = torsoX + torsoW + u * 0.06f,
                    y = torsoY + u * 0.05f,
                    w = armW,
                    h = armH,
                    sleeveColor = p.torsoPrimary,
                    handColor = p.skinTone,
                    cuffColor = p.torsoSecondary,
                    scale = scale
                )
            }

            // Torso body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(p.torsoPrimary, p.torsoPrimary.darken(0.22f))
                ),
                topLeft = Offset(torsoX, torsoY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(6f * scale)
            )
            // Back stripes / logo
            drawRoundRect(
                color = p.torsoSecondary,
                topLeft = Offset(centerX - u * 0.35f, torsoY + u * 0.35f),
                size = Size(u * 0.7f, u * 0.7f),
                cornerRadius = CornerRadius(4f * scale)
            )

            // Skin-specific back accessories
            when (skinId) {
                SkinIds.CYBER_NINJA -> {
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(torsoX - u * 0.2f, torsoY - u * 0.4f),
                        end = Offset(torsoX + torsoW + u * 0.2f, torsoY + torsoH + u * 0.1f),
                        strokeWidth = 5f * scale,
                        cap = StrokeCap.Round
                    )
                }
                SkinIds.GOLDEN_DOMINUS -> {
                    val capeFlutter = sin(animTime * 14f) * u * 0.18f
                    scratchCapePath.reset()
                    scratchCapePath.moveTo(torsoX + u * 0.1f, torsoY + u * 0.1f)
                    scratchCapePath.lineTo(torsoX + torsoW - u * 0.1f, torsoY + u * 0.1f)
                    scratchCapePath.lineTo(torsoX + torsoW + u * 0.35f + capeFlutter, torsoY + torsoH + u * 0.8f)
                    scratchCapePath.lineTo(torsoX - u * 0.35f + capeFlutter, torsoY + torsoH + u * 0.8f)
                    scratchCapePath.close()
                    drawPath(scratchCapePath, color = Color(0xFF6A1B9A))
                    drawPath(scratchCapePath, color = Color(0xFFFFD700), style = Stroke(width = 2.5f * scale))
                }
                SkinIds.GALAXY_DRAGON -> {
                    val flap = sin(animTime * 11f) * u * 0.22f
                    drawDragonWing(centerX - u * 0.6f, torsoY + u * 0.4f, -1f, u * 0.9f, flap, p.accentGlow)
                    drawDragonWing(centerX + u * 0.6f, torsoY + u * 0.4f, 1f, u * 0.9f, flap, p.accentGlow)
                }
            }

            // Jetpack Twin Rockets strapped to back when active!
            if (isJetpackActive) {
                val packW = u * 0.56f
                val packH = u * 1.35f
                val leftPackX = centerX - packW - u * 0.12f
                val rightPackX = centerX + u * 0.12f
                val packY = torsoY + u * 0.18f
                listOf(leftPackX, rightPackX).forEach { px ->
                    drawRoundRect(
                        color = Color(0xFFCBD5E1),
                        topLeft = Offset(px, packY),
                        size = Size(packW, packH),
                        cornerRadius = CornerRadius(6f * scale)
                    )
                    drawRoundRect(
                        color = Color(0xFFFF6D00),
                        topLeft = Offset(px, packY),
                        size = Size(packW, packH * 0.35f),
                        cornerRadius = CornerRadius(6f * scale)
                    )
                    // Exhaust flames
                    val flameLen = u * (0.9f + 0.35f * sin(animTime * 30f))
                    scratchFlamePath.reset()
                    scratchFlamePath.moveTo(px + packW * 0.15f, packY + packH)
                    scratchFlamePath.lineTo(px + packW * 0.85f, packY + packH)
                    scratchFlamePath.lineTo(px + packW * 0.5f, packY + packH + flameLen)
                    scratchFlamePath.close()
                    drawPath(path = scratchFlamePath, brush = jetpackFlameBrush)
                }
            }

            // Head (rear/top view)
            val headW = u * 1.52f
            val headH = u * 1.46f
            val headX = centerX - headW / 2f
            val headY = torsoY - headH - u * 0.04f

            drawRoundRect(
                color = p.skinTone,
                topLeft = Offset(headX, headY),
                size = Size(headW, headH),
                cornerRadius = CornerRadius(11f * scale)
            )
            // Back headgear (hood/hair/crown/horns)
            when (skinId) {
                SkinIds.CYBER_NINJA -> {
                    drawRoundRect(
                        color = p.headGearPrimary,
                        topLeft = Offset(headX - u * 0.05f, headY - u * 0.05f),
                        size = Size(headW + u * 0.1f, headH + u * 0.08f),
                        cornerRadius = CornerRadius(11f * scale)
                    )
                    // Red headband tails trailing
                    drawRect(
                        color = p.headGearSecondary,
                        topLeft = Offset(headX, headY + u * 0.32f),
                        size = Size(headW, u * 0.24f)
                    )
                }
                SkinIds.GOLDEN_DOMINUS -> {
                    drawRoundRect(
                        color = p.headGearPrimary,
                        topLeft = Offset(headX - u * 0.12f, headY - u * 0.1f),
                        size = Size(headW + u * 0.24f, headH + u * 0.15f),
                        cornerRadius = CornerRadius(12f * scale)
                    )
                    drawCrown(centerX, headY - u * 0.05f, u * 0.9f, p.headGearSecondary)
                }
                SkinIds.GALAXY_DRAGON -> {
                    drawRoundRect(
                        color = p.headGearPrimary,
                        topLeft = Offset(headX - u * 0.08f, headY - u * 0.05f),
                        size = Size(headW + u * 0.16f, headH + u * 0.08f),
                        cornerRadius = CornerRadius(12f * scale)
                    )
                    drawHorns(centerX, headY, headW, u, p.headGearSecondary)
                }
                else -> {
                    // Blue hoodie up + spiky hair tuft
                    drawRoundRect(
                        color = p.headGearPrimary,
                        topLeft = Offset(headX - u * 0.08f, headY + u * 0.12f),
                        size = Size(headW + u * 0.16f, headH * 0.92f),
                        cornerRadius = CornerRadius(11f * scale)
                    )
                    drawRoundRect(
                        color = p.headGearSecondary,
                        topLeft = Offset(headX + u * 0.12f, headY - u * 0.12f),
                        size = Size(headW - u * 0.24f, u * 0.48f),
                        cornerRadius = CornerRadius(8f * scale)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawBlockyLimb(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        mainColor: Color,
        shoeColor: Color,
        scale: Float
    ) {
        drawRoundRect(
            color = mainColor.darken(0.2f),
            topLeft = Offset(x + 3f * scale, y + 2f * scale),
            size = Size(w, h),
            cornerRadius = CornerRadius(4f * scale)
        )
        drawRoundRect(
            color = mainColor,
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = CornerRadius(4f * scale)
        )
        // Sneakers at bottom
        val shoeH = h * 0.28f
        drawRoundRect(
            color = shoeColor,
            topLeft = Offset(x - 1f * scale, y + h - shoeH),
            size = Size(w + 2f * scale, shoeH),
            cornerRadius = CornerRadius(4f * scale)
        )
        drawRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(x - 1f * scale, y + h - 4f * scale),
            size = Size(w + 2f * scale, 4f * scale)
        )
    }

    private fun DrawScope.drawBlockyArm(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        sleeveColor: Color,
        handColor: Color,
        cuffColor: Color,
        scale: Float
    ) {
        val sleeveH = h * 0.72f
        drawRoundRect(
            color = sleeveColor,
            topLeft = Offset(x, y),
            size = Size(w, sleeveH),
            cornerRadius = CornerRadius(5f * scale)
        )
        drawRect(
            color = cuffColor,
            topLeft = Offset(x, y + sleeveH - 4f * scale),
            size = Size(w, 4f * scale)
        )
        drawRoundRect(
            color = handColor,
            topLeft = Offset(x + w * 0.08f, y + sleeveH),
            size = Size(w * 0.84f, h - sleeveH),
            cornerRadius = CornerRadius(4f * scale)
        )
    }

    private fun DrawScope.drawTorsoDetails(
        skinId: String,
        torsoX: Float,
        torsoY: Float,
        torsoW: Float,
        torsoH: Float,
        p: SkinPalette,
        scale: Float
    ) {
        when (skinId) {
            SkinIds.CYBER_NINJA -> {
                // Neon V-lines
                drawLine(
                    color = p.torsoSecondary,
                    start = Offset(torsoX + torsoW * 0.15f, torsoY + torsoH * 0.15f),
                    end = Offset(torsoX + torsoW * 0.5f, torsoY + torsoH * 0.65f),
                    strokeWidth = 3.5f * scale,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = p.torsoSecondary,
                    start = Offset(torsoX + torsoW * 0.85f, torsoY + torsoH * 0.15f),
                    end = Offset(torsoX + torsoW * 0.5f, torsoY + torsoH * 0.65f),
                    strokeWidth = 3.5f * scale,
                    cap = StrokeCap.Round
                )
            }
            SkinIds.GOLDEN_DOMINUS -> {
                // Royal diamond emblem
                val cx = torsoX + torsoW * 0.5f
                val cy = torsoY + torsoH * 0.45f
                val d = torsoW * 0.2f
                val diamond = Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                drawPath(diamond, color = p.torsoSecondary)
                drawPath(diamond, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 2f * scale))
            }
            SkinIds.GALAXY_DRAGON -> {
                // Glowing core + belt
                drawCircle(
                    color = p.torsoSecondary,
                    radius = torsoW * 0.18f,
                    center = Offset(torsoX + torsoW * 0.5f, torsoY + torsoH * 0.42f)
                )
                drawCircle(
                    color = Color(0xFF00F5D4),
                    radius = torsoW * 0.09f,
                    center = Offset(torsoX + torsoW * 0.5f, torsoY + torsoH * 0.42f)
                )
            }
            else -> {
                // Hoodie zipper & pocket
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(torsoX + torsoW * 0.5f, torsoY),
                    end = Offset(torsoX + torsoW * 0.5f, torsoY + torsoH),
                    strokeWidth = 2.5f * scale
                )
                drawRoundRect(
                    color = p.torsoSecondary.copy(alpha = 0.85f),
                    topLeft = Offset(torsoX + torsoW * 0.16f, torsoY + torsoH * 0.62f),
                    size = Size(torsoW * 0.68f, torsoH * 0.28f),
                    cornerRadius = CornerRadius(4f * scale)
                )
            }
        }
    }

    private fun DrawScope.drawShowcaseHeadGearAndFace(
        skinId: String,
        headX: Float,
        headY: Float,
        headW: Float,
        headH: Float,
        p: SkinPalette,
        scale: Float,
        animTime: Float
    ) {
        val cx = headX + headW / 2f
        val eyeY = headY + headH * 0.44f

        when (skinId) {
            SkinIds.CYBER_NINJA -> {
                // Mask + glowing neon visor
                drawRoundRect(
                    color = p.headGearPrimary,
                    topLeft = Offset(headX - 2f * scale, headY + headH * 0.52f),
                    size = Size(headW + 4f * scale, headH * 0.5f),
                    cornerRadius = CornerRadius(8f * scale)
                )
                // Ninja hood top
                drawRoundRect(
                    color = p.headGearPrimary,
                    topLeft = Offset(headX - 2f * scale, headY - 4f * scale),
                    size = Size(headW + 4f * scale, headH * 0.36f),
                    cornerRadius = CornerRadius(10f * scale)
                )
                // Glowing cyan visor bar
                drawRoundRect(
                    color = p.accentGlow,
                    topLeft = Offset(headX + headW * 0.12f, eyeY - headH * 0.08f),
                    size = Size(headW * 0.76f, headH * 0.22f),
                    cornerRadius = CornerRadius(6f * scale)
                )
                // Red headband accent
                drawRect(
                    color = p.headGearSecondary,
                    topLeft = Offset(headX - 2f * scale, headY + headH * 0.16f),
                    size = Size(headW + 4f * scale, headH * 0.11f)
                )
            }
            SkinIds.GOLDEN_DOMINUS -> {
                // Iconic Dominus dark cowl framing glowing golden eyes + crown!
                drawRoundRect(
                    color = p.headGearPrimary,
                    topLeft = Offset(headX - 4f * scale, headY - 4f * scale),
                    size = Size(headW + 8f * scale, headH + 6f * scale),
                    cornerRadius = CornerRadius(12f * scale),
                    style = Stroke(width = 10f * scale)
                )
                drawRoundRect(
                    color = Color(0xFF140729),
                    topLeft = Offset(headX + headW * 0.12f, headY + headH * 0.18f),
                    size = Size(headW * 0.76f, headH * 0.65f),
                    cornerRadius = CornerRadius(8f * scale)
                )
                // Glowing golden eyes
                drawOval(
                    color = Color(0xFFFFD700),
                    topLeft = Offset(headX + headW * 0.24f, eyeY - 3f * scale),
                    size = Size(headW * 0.18f, headH * 0.14f)
                )
                drawOval(
                    color = Color(0xFFFFD700),
                    topLeft = Offset(headX + headW * 0.58f, eyeY - 3f * scale),
                    size = Size(headW * 0.18f, headH * 0.14f)
                )
                drawCrown(cx, headY - 3f * scale, headW * 0.68f, p.headGearSecondary)
            }
            SkinIds.GALAXY_DRAGON -> {
                // Cosmic helmet + neon cyan eyes + curved dragon horns
                drawRoundRect(
                    color = p.headGearPrimary,
                    topLeft = Offset(headX - 3f * scale, headY - 3f * scale),
                    size = Size(headW + 6f * scale, headH * 0.42f),
                    cornerRadius = CornerRadius(10f * scale)
                )
                drawHorns(cx, headY, headW, headW * 0.6f, p.headGearSecondary)
                // Glowing dragon eyes
                drawRoundRect(
                    color = Color(0xFF00F5D4),
                    topLeft = Offset(headX + headW * 0.22f, eyeY),
                    size = Size(headW * 0.2f, headH * 0.13f),
                    cornerRadius = CornerRadius(4f * scale)
                )
                drawRoundRect(
                    color = Color(0xFF00F5D4),
                    topLeft = Offset(headX + headW * 0.58f, eyeY),
                    size = Size(headW * 0.2f, headH * 0.13f),
                    cornerRadius = CornerRadius(4f * scale)
                )
                // Confident smirk
                drawArc(
                    color = Color.White,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - headW * 0.18f, headY + headH * 0.64f),
                    size = Size(headW * 0.36f, headH * 0.18f),
                    style = Stroke(width = 2.5f * scale, cap = StrokeCap.Round)
                )
            }
            else -> {
                // Blox Runner: stylish brown hair + cool cyan sunglasses + Roblox smile!
                drawRoundRect(
                    color = p.headGearSecondary,
                    topLeft = Offset(headX - 2f * scale, headY - 6f * scale),
                    size = Size(headW + 4f * scale, headH * 0.34f),
                    cornerRadius = CornerRadius(10f * scale)
                )
                // Cool shades
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(headX + headW * 0.12f, eyeY - headH * 0.08f),
                    size = Size(headW * 0.34f, headH * 0.24f),
                    cornerRadius = CornerRadius(5f * scale)
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(headX + headW * 0.54f, eyeY - headH * 0.08f),
                    size = Size(headW * 0.34f, headH * 0.24f),
                    cornerRadius = CornerRadius(5f * scale)
                )
                drawRoundRect(
                    color = p.accentGlow,
                    topLeft = Offset(headX + headW * 0.12f, eyeY - headH * 0.08f),
                    size = Size(headW * 0.34f, headH * 0.24f),
                    cornerRadius = CornerRadius(5f * scale),
                    style = Stroke(width = 2.5f * scale)
                )
                drawRoundRect(
                    color = p.accentGlow,
                    topLeft = Offset(headX + headW * 0.54f, eyeY - headH * 0.08f),
                    size = Size(headW * 0.34f, headH * 0.24f),
                    cornerRadius = CornerRadius(5f * scale),
                    style = Stroke(width = 2.5f * scale)
                )
                drawLine(
                    color = p.accentGlow,
                    start = Offset(headX + headW * 0.46f, eyeY + headH * 0.02f),
                    end = Offset(headX + headW * 0.54f, eyeY + headH * 0.02f),
                    strokeWidth = 2.5f * scale
                )
                // Classic friendly Roblox smile
                drawArc(
                    color = Color(0xFF1E293B),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - headW * 0.18f, headY + headH * 0.62f),
                    size = Size(headW * 0.36f, headH * 0.2f),
                    style = Stroke(width = 3f * scale, cap = StrokeCap.Round)
                )
            }
        }
    }

    private fun DrawScope.drawCrown(cx: Float, baseY: Float, width: Float, color: Color) {
        val h = width * 0.55f
        val left = cx - width / 2f
        scratchCrownPath.reset()
        scratchCrownPath.moveTo(left, baseY)
        scratchCrownPath.lineTo(left - width * 0.08f, baseY - h)
        scratchCrownPath.lineTo(left + width * 0.26f, baseY - h * 0.45f)
        scratchCrownPath.lineTo(cx, baseY - h * 1.15f)
        scratchCrownPath.lineTo(left + width * 0.74f, baseY - h * 0.45f)
        scratchCrownPath.lineTo(left + width * 1.08f, baseY - h)
        scratchCrownPath.lineTo(left + width, baseY)
        scratchCrownPath.close()
        drawPath(scratchCrownPath, color = color)
        drawPath(scratchCrownPath, color = Color(0xFFFFF59D), style = Stroke(width = 2f))
    }

    private fun DrawScope.drawHorns(cx: Float, headY: Float, headW: Float, unit: Float, color: Color) {
        scratchHornPath.reset()
        scratchHornPath.moveTo(cx - headW * 0.34f, headY + unit * 0.15f)
        scratchHornPath.lineTo(cx - headW * 0.65f, headY - unit * 0.55f)
        scratchHornPath.lineTo(cx - headW * 0.16f, headY + unit * 0.02f)
        scratchHornPath.close()
        drawPath(scratchHornPath, color = color)

        scratchHornPath.reset()
        scratchHornPath.moveTo(cx + headW * 0.34f, headY + unit * 0.15f)
        scratchHornPath.lineTo(cx + headW * 0.65f, headY - unit * 0.55f)
        scratchHornPath.lineTo(cx + headW * 0.16f, headY + unit * 0.02f)
        scratchHornPath.close()
        drawPath(scratchHornPath, color = color)
    }

    private fun DrawScope.drawDragonWing(
        anchorX: Float,
        anchorY: Float,
        dir: Float,
        u: Float,
        flap: Float,
        glow: Color
    ) {
        scratchWingPath.reset()
        scratchWingPath.moveTo(anchorX, anchorY)
        scratchWingPath.lineTo(anchorX + dir * u * 1.9f, anchorY - u * 0.9f + flap)
        scratchWingPath.lineTo(anchorX + dir * u * 1.4f, anchorY + u * 0.45f + flap * 0.5f)
        scratchWingPath.lineTo(anchorX + dir * u * 0.9f, anchorY + u * 0.25f)
        scratchWingPath.lineTo(anchorX + dir * u * 0.6f, anchorY + u * 0.7f)
        scratchWingPath.close()
        drawPath(scratchWingPath, color = Color(0xFF5B21B6).copy(alpha = 0.9f))
        drawPath(scratchWingPath, color = glow, style = Stroke(width = 2.5f))
    }

    private fun Color.darken(factor: Float): Color {
        val f = (1f - factor).coerceIn(0f, 1f)
        return Color(red * f, green * f, blue * f, alpha)
    }

    private fun Color.lighten(factor: Float): Color {
        return Color(
            red = (red + (1f - red) * factor).coerceIn(0f, 1f),
            green = (green + (1f - green) * factor).coerceIn(0f, 1f),
            blue = (blue + (1f - blue) * factor).coerceIn(0f, 1f),
            alpha = alpha
        )
    }
}
