package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.FloatingCalculatorService
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FloatingMiniCalcOverlay
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.UpdateModal
import com.example.ui.components.checkHasNewerUpdateSilent
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val vm: CalculatorViewModel = viewModel()
                val themePreset by vm.themePreset.collectAsState()
                val glassOpacity by vm.glassOpacity.collectAsState()
                val angleUnit by vm.angleUnit.collectAsState()
                val decimalPlaces by vm.decimalPlaces.collectAsState()
                val showFloatingMiniCalc by vm.showFloatingMiniCalc.collectAsState()
                val autoUpdateCheck by vm.autoUpdateCheck.collectAsState()
                var pendingOverlayLaunch by remember { mutableStateOf(false) }
                var showStartupUpdateModal by remember { mutableStateOf(false) }

                LaunchedEffect(autoUpdateCheck) {
                    if (autoUpdateCheck) {
                        val hasNew = checkHasNewerUpdateSilent(
                            installedVersion = "v${BuildConfig.VERSION_NAME}",
                            installedCode = BuildConfig.VERSION_CODE
                        )
                        if (hasNew) showStartupUpdateModal = true
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME && pendingOverlayLaunch) {
                            pendingOverlayLaunch = false
                            if (FloatingCalculatorService.canDrawOverlays(this@MainActivity)) {
                                vm.toggleFloatingMiniCalc(false)
                                FloatingCalculatorService.start(this@MainActivity)
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                MyApplicationTheme(themePreset = themePreset) {
                    val currentTab by vm.currentTab.collectAsState()

                    if (currentTab != "calculator") {
                        BackHandler {
                            vm.selectTab(if (currentTab == "history") "settings" else "calculator")
                        }
                    }

                    LiquidGlassBackground {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Crossfade(
                                targetState = currentTab,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "main_tab_crossfade"
                            ) { tab ->
                                when (tab) {
                                    "calculator" -> CalculatorScreen(viewModel = vm)
                                    "settings" -> SettingsScreen(viewModel = vm)
                                    "history" -> HistoryScreen(viewModel = vm)
                                }
                            }

                            if (showFloatingMiniCalc) {
                                FloatingMiniCalcOverlay(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    decimalPlaces = decimalPlaces,
                                    onTapFeedback = { vm.triggerKeyFeedback() },
                                    onEnableSystemOverlay = {
                                        if (FloatingCalculatorService.canDrawOverlays(this@MainActivity)) {
                                            vm.toggleFloatingMiniCalc(false)
                                            FloatingCalculatorService.start(this@MainActivity)
                                        } else {
                                            pendingOverlayLaunch = true
                                            FloatingCalculatorService.openOverlayPermissionSettings(this@MainActivity)
                                        }
                                    },
                                    onInsertToMain = { resText -> vm.insertConstant(resText) },
                                    onClose = { vm.toggleFloatingMiniCalc(false) }
                                )
                            }

                            if (showStartupUpdateModal) {
                                UpdateModal(onDismiss = { showStartupUpdateModal = false })
                            }
                        }
                    }
                }
            }
        }
    }
}
