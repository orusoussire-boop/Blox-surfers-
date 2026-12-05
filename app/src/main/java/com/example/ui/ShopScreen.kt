package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SkinEntity
import com.example.data.local.SkinRarity
import com.example.game.RobloxAvatarRenderer.drawShowcaseAvatar
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberIndigo
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.OutlineGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun ShopScreen(
    uiState: AppUiState,
    feedbackFlow: SharedFlow<ShopFeedback>,
    onSkinAction: (SkinEntity) -> Unit,
    onBackClick: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var previewSkinId by remember(uiState.equippedSkin.id) { mutableStateOf(uiState.equippedSkin.id) }
    val previewSkin = uiState.skins.firstOrNull { it.id == previewSkinId } ?: uiState.equippedSkin

    LaunchedEffect(feedbackFlow) {
        feedbackFlow.collect { fb ->
            val msg = when (fb) {
                is ShopFeedback.Purchased -> context.getString(R.string.shop_purchased_toast, fb.skinName)
                is ShopFeedback.Equipped -> "${fb.skinName} équipé !"
                is ShopFeedback.InsufficientCoins -> context.getString(R.string.shop_insufficient_coins, fb.missingCoins)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "shop_preview")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 62.83f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shop_anim"
    )

    Scaffold(
        containerColor = DeepSpace,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CyberIndigo, DeepSpace)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("shop_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.shop_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = CyberSurfaceElevated,
                        border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                                text = uiState.profile.coins.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcadeGold
                            )
                        }
                    }
                }

                // Featured Live Skin Stage
                val rarityColor = rarityAccentColor(previewSkin.rarity)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = CyberSurface,
                    border = BorderStroke(1.5.dp, rarityColor.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 124.dp, height = 148.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(rarityColor.copy(alpha = 0.2f), DeepSpace.copy(alpha = 0.6f))
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawShowcaseAvatar(
                                    skinId = previewSkin.id,
                                    centerX = size.width / 2f,
                                    bottomY = size.height * 0.89f,
                                    scale = 0.74f,
                                    animTime = animTime
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            RarityBadge(rarity = previewSkin.rarity)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = previewSkin.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = previewSkin.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = rarityColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = previewSkin.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Skin Catalog List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.skins, key = { it.id }) { skin ->
                        SkinShopCard(
                            skin = skin,
                            playerCoins = uiState.profile.coins,
                            isSelectedForPreview = skin.id == previewSkin.id,
                            onSelectPreview = { previewSkinId = skin.id },
                            onActionClick = {
                                previewSkinId = skin.id
                                onSkinAction(skin)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinShopCard(
    skin: SkinEntity,
    playerCoins: Int,
    isSelectedForPreview: Boolean,
    onSelectPreview: () -> Unit,
    onActionClick: () -> Unit
) {
    val accent = rarityAccentColor(skin.rarity)
    val canAfford = playerCoins >= skin.price

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectPreview)
            .testTag("skin_card_${skin.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelectedForPreview) CyberSurfaceElevated else CyberSurface,
        border = BorderStroke(
            width = if (skin.isEquipped || isSelectedForPreview) 1.5.dp else 1.dp,
            color = if (skin.isEquipped) EmeraldBoost else if (isSelectedForPreview) accent else OutlineGlow
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini Roblox avatar thumbnail
            Box(
                modifier = Modifier
                    .size(width = 72.dp, height = 84.dp)
                    .background(DeepSpace.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawShowcaseAvatar(
                        skinId = skin.id,
                        centerX = size.width / 2f,
                        bottomY = size.height * 0.88f,
                        scale = 0.42f,
                        animTime = 0f
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RarityBadge(rarity = skin.rarity)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = skin.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = skin.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action CTA
            when {
                skin.isEquipped -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldBoost.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, EmeraldBoost)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldBoost,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.shop_equipped),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBoost
                            )
                        }
                    }
                }
                skin.isOwned -> {
                    Button(
                        onClick = onActionClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("skin_action_${skin.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = DeepSpace
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shop_equip),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onActionClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("skin_action_${skin.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) ArcadeGold else CyberSurfaceElevated,
                            contentColor = if (canAfford) DeepSpace else CrimsonAlert
                        ),
                        border = if (canAfford) null else BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (canAfford) Icons.Filled.MonetizationOn else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${skin.price}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RarityBadge(rarity: String) {
    val color = rarityAccentColor(rarity)
    val label = runCatching { SkinRarity.valueOf(rarity).label }.getOrDefault(rarity)
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

private fun rarityAccentColor(rarity: String): Color = when (rarity) {
    SkinRarity.RARE.name -> ElectricCyan
    SkinRarity.EPIC.name -> ArcadeGold
    SkinRarity.LEGENDARY.name -> NeonMagenta
    else -> Color(0xFF94A3B8)
}
