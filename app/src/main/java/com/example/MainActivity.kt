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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FloatingMiniCalcOverlay
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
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
                                    onInsertToMain = { resText -> vm.insertConstant(resText) },
                                    onClose = { vm.toggleFloatingMiniCalc(false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
