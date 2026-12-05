package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.ShopRepository
import com.example.ui.GameScreen
import com.example.ui.HomeScreen
import com.example.ui.MainViewModel
import com.example.ui.ShopScreen
import com.example.ui.theme.BloxSurfersTheme

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_GAME = "game"
    const val ROUTE_SHOP = "shop"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = ShopRepository(database.gameDao())
        val viewModelFactory = MainViewModel.factory(repository)

        setContent {
            BloxSurfersTheme {
                val navController = rememberNavController()
                val viewModel: MainViewModel = viewModel(factory = viewModelFactory)
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_HOME
                ) {
                    composable(AppRoutes.ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onPlayClick = { navController.navigate(AppRoutes.ROUTE_GAME) },
                            onShopClick = { navController.navigate(AppRoutes.ROUTE_SHOP) }
                        )
                    }
                    composable(AppRoutes.ROUTE_SHOP) {
                        ShopScreen(
                            uiState = uiState,
                            feedbackFlow = viewModel.feedback,
                            onSkinAction = { skin -> viewModel.onSkinAction(skin) },
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable(AppRoutes.ROUTE_GAME) {
                        GameScreen(
                            skinId = uiState.equippedSkin.id,
                            previousHighScore = uiState.profile.highScore,
                            onRunFinished = { score, coins ->
                                viewModel.recordRunResult(score = score, coinsEarned = coins)
                            },
                            onGoShop = {
                                navController.navigate(AppRoutes.ROUTE_SHOP) {
                                    popUpTo(AppRoutes.ROUTE_HOME)
                                }
                            },
                            onGoHome = {
                                navController.popBackStack(AppRoutes.ROUTE_HOME, inclusive = false)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun enableHighRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val currentMode = currentDisplay.mode
        val supportedModes = currentDisplay.supportedModes
        val bestMode = supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: supportedModes.maxByOrNull { it.refreshRate }

        val params: WindowManager.LayoutParams = window.attributes
        if (bestMode != null) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate.coerceAtLeast(90f)
        } else {
            params.preferredRefreshRate = 120f
        }
        window.attributes = params
    }
}
