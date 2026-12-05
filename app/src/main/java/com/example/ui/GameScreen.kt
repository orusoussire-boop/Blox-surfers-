package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.GameEvent
import com.example.game.GamePhase
import com.example.game.HudSnapshot
import com.example.game.PowerUpType
import com.example.game.SubwayCanvasRenderer.renderDynamicWorld
import com.example.game.SubwayCanvasRenderer.renderStaticBackdrop
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.OutlineGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    skinId: String,
    previousHighScore: Int,
    onRunFinished: (score: Int, coinsEarned: Int) -> Unit,
    onGoShop: () -> Unit,
    onGoHome: () -> Unit
) {
    val engine = remember { GameEngine() }
    val frameTickState = remember { mutableLongStateOf(0L) }
    var hud by remember { mutableStateOf(engine.snapshot()) }
    var currentFps by remember { mutableIntStateOf(0) }
    var showControlsHint by remember { mutableStateOf(true) }
    var runSaved by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { 26.dp.toPx() }

    BackHandler {
        when (hud.phase) {
            GamePhase.RUNNING -> {
                engine.pause()
                hud = engine.snapshot()
            }
            GamePhase.PAUSED, GamePhase.CRASHED -> onGoHome()
        }
    }

    // High-precision frame loop (decoupled from Compose tree recompositions)
    LaunchedEffect(engine) {
        var lastFrameNs = withFrameNanos { it }
        var fpsFrames = 0
        var fpsAccumNs = 0L
        var lastHudSyncNs = lastFrameNs

        while (true) {
            withFrameNanos { nowNs ->
                val rawDeltaNs = (nowNs - lastFrameNs).coerceIn(0L, 45_000_000L)
                lastFrameNs = nowNs
                val dt = rawDeltaNs / 1_000_000_000f

                // Measure live FPS over ~0.4s windows
                if (rawDeltaNs > 0L) {
                    fpsFrames++
                    fpsAccumNs += rawDeltaNs
                    if (fpsAccumNs >= 400_000_000L) {
                        currentFps = ((fpsFrames * 1_000_000_000.0) / fpsAccumNs).roundToInt()
                        fpsFrames = 0
                        fpsAccumNs = 0L
                    }
                }

                val events = engine.step(dt)
                for (i in 0 until events.size) {
                    when (events[i]) {
                        GameEvent.POWERUP, GameEvent.CRASH -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        GameEvent.COIN, GameEvent.JUMP, GameEvent.SLIDE, GameEvent.LANE_SWITCH -> Unit
                    }
                }

                // Only invalidate the isolated Canvas draw pass (0 recompositions)
                frameTickState.longValue++

                // Throttle HUD Compose updates to ~15Hz or immediately on phase/coin changes
                val hudIntervalReached = (nowNs - lastHudSyncNs) >= 66_000_000L
                val phaseChanged = engine.phase != hud.phase
                val coinsChanged = engine.coinsCollected != hud.coins
                if (hudIntervalReached || phaseChanged || coinsChanged) {
                    lastHudSyncNs = nowNs
                    val snap = engine.snapshot()
                    hud = snap
                    if (showControlsHint && engine.runAnimTime >= 3.5f) {
                        showControlsHint = false
                    }
                    if (snap.phase == GamePhase.CRASHED && !runSaved) {
                        runSaved = true
                        onRunFinished(snap.score, snap.coins)
                    }
                }
            }
        }
    }

    fun restartGame() {
        engine.reset()
        runSaved = false
        showControlsHint = true
        hud = engine.snapshot()
        frameTickState.longValue++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpace)
            .pointerInput(engine, swipeThresholdPx) {
                var accumX = 0f
                var accumY = 0f
                var gestureHandled = false
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                        gestureHandled = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (gestureHandled) return@detectDragGestures
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                        if (abs(accumX) > swipeThresholdPx || abs(accumY) > swipeThresholdPx) {
                            gestureHandled = true
                            val event = if (abs(accumX) > abs(accumY)) {
                                if (accumX < 0f) engine.onSwipeLeft() else engine.onSwipeRight()
                            } else {
                                if (accumY < 0f) engine.onSwipeUp() else engine.onSwipeDown()
                            }
                            if (event != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                )
            }
    ) {
        // 1. Isolated zero-recomposition 3D-perspective Subway Canvas
        GameWorldCanvas(
            engine = engine,
            skinId = skinId,
            frameTickState = frameTickState
        )

        // 2. Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pause button
                Surface(
                    shape = CircleShape,
                    color = CyberSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, OutlineGlow)
                ) {
                    IconButton(
                        onClick = {
                            if (hud.phase == GamePhase.RUNNING) {
                                engine.pause()
                                hud = engine.snapshot()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = TextPrimary
                        )
                    }
                }

                // Score + Multiplier Pill
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CyberSurface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.5.dp,
                        if (hud.activePowerUps.isMultiplierActive) ArcadeGold else ElectricCyan.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hud.score.toString().padStart(5, '0'),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                            color = TextPrimary
                        )
                        if (hud.activePowerUps.isMultiplierActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = ArcadeGold
                            ) {
                                Text(
                                    text = "x2",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeepSpace,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Coins Pill
                Surface(
                    shape = CircleShape,
                    color = CyberSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = stringResource(R.string.cd_coin),
                            tint = ArcadeGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = hud.coins.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcadeGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary HUD Row: Active Power-Up Bars + Live FPS Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ActivePowerUpsHud(hud = hud)

                if (currentFps > 0) {
                    Surface(
                        shape = CircleShape,
                        color = DeepSpace.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, EmeraldBoost.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "FPS",
                                tint = EmeraldBoost,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$currentFps FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBoost
                            )
                        }
                    }
                }
            }
        }

        // Swipe controls hint during first 3.5 seconds of run
        if (hud.phase == GamePhase.RUNNING && showControlsHint) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                shape = CircleShape,
                color = DeepSpace.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
            ) {
                Text(
                    text = stringResource(R.string.controls_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 3. Pause Modal Overlay
        if (hud.phase == GamePhase.PAUSED) {
            GameModalOverlay(
                title = stringResource(R.string.game_pause),
                accent = ElectricCyan
            ) {
                Button(
                    onClick = {
                        engine.resume()
                        hud = engine.snapshot()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("resume_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepSpace)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.game_resume), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { restartGame() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, OutlineGlow)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.game_restart), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onGoHome,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, OutlineGlow)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.game_quit), style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 4. Game Over Modal Overlay
        if (hud.phase == GamePhase.CRASHED) {
            val isNewRecord = hud.score > previousHighScore && hud.score > 0
            GameModalOverlay(
                title = stringResource(R.string.game_over_title),
                accent = CrimsonAlert
            ) {
                if (isNewRecord) {
                    Surface(
                        shape = CircleShape,
                        color = ArcadeGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ArcadeGold)
                    ) {
                        Text(
                            text = stringResource(R.string.game_new_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatBox(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.game_score_label),
                        value = hud.score.toString(),
                        color = ElectricCyan
                    )
                    SummaryStatBox(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.game_coins_earned),
                        value = "+${hud.coins}",
                        color = ArcadeGold
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = { restartGame() },
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restart_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBoost, contentColor = DeepSpace)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.game_restart), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onGoShop,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("gameover_shop_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, ArcadeGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeGold),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Boutique",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("gameover_home_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, OutlineGlow),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.game_quit),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Isolated Canvas layer so frameTickState invalidates ONLY the draw phase,
 * avoiding any Compose tree recomposition during high-refresh-rate gameplay.
 */
@Composable
private fun GameWorldCanvas(
    engine: GameEngine,
    skinId: String,
    frameTickState: LongState
) {
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val popupStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                onDrawBehind {
                    renderStaticBackdrop()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subscribes ONLY this draw scope to frameTickState
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTickState.longValue
            renderDynamicWorld(engine = engine, skinId = skinId)

            // Draw floating popups directly on Canvas (zero layout/recomposition overhead)
            val popups = engine.popups
            for (i in 0 until popups.size) {
                val popup = popups[i]
                val alpha = (popup.life / popup.maxLife).coerceIn(0f, 1f)
                val measured = textMeasurer.measure(text = popup.text, style = popupStyle)
                val px = popup.xNorm * size.width - measured.size.width / 2f
                val py = popup.yNorm * size.height
                drawText(
                    textLayoutResult = measured,
                    color = popup.color.copy(alpha = alpha),
                    topLeft = Offset(px, py)
                )
            }
        }
    }
}

@Composable
private fun ActivePowerUpsHud(hud: HudSnapshot) {
    val active = hud.activePowerUps
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (active.isJetpackActive) {
            PowerUpTimerPill(
                icon = Icons.Filled.RocketLaunch,
                label = PowerUpType.JETPACK.displayName,
                remaining = active.jetpackRemaining,
                total = active.jetpackTotal,
                color = ArcadeAmber
            )
        }
        if (active.isMagnetActive) {
            PowerUpTimerPill(
                icon = Icons.Rounded.Bolt,
                label = PowerUpType.MAGNET.displayName,
                remaining = active.magnetRemaining,
                total = active.magnetTotal,
                color = ElectricCyan
            )
        }
        if (active.isMultiplierActive) {
            PowerUpTimerPill(
                icon = Icons.Filled.AutoAwesome,
                label = PowerUpType.SCORE_MULTIPLIER.displayName,
                remaining = active.multiplierRemaining,
                total = active.multiplierTotal,
                color = ArcadeGold
            )
        }
    }
}

@Composable
private fun PowerUpTimerPill(
    icon: ImageVector,
    label: String,
    remaining: Float,
    total: Float,
    color: Color
) {
    val progress = (remaining / total).coerceIn(0f, 1f)
    Surface(
        modifier = Modifier.widthIn(max = 210.dp),
        shape = RoundedCornerShape(14.dp),
        color = DeepSpace.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${String.format("%.1f", remaining)}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = color
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = color,
                    trackColor = CyberSurfaceElevated,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun GameModalOverlay(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpace.copy(alpha = 0.76f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = CyberSurface,
            border = BorderStroke(2.dp, accent.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = accent,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepSpace.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = color)
        }
    }
}
