package com.batteryhealth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.batteryhealth.app.ui.BatteryHealthScreen
import com.batteryhealth.app.ui.LearnMoreScreen
import com.batteryhealth.app.ui.theme.BatteryHealthTheme

/**
 * Launched from Settings → Apps → Battery Health (APPLICATION_PREFERENCES) or by the Accessibility
 * button shortcut. There is intentionally no LAUNCHER entry.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: BatteryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BatteryHealthTheme {
                BatteryHealthApp(viewModel = viewModel, onExit = { finish() })
            }
        }
    }
}

@Composable
private fun BatteryHealthApp(viewModel: BatteryViewModel, onExit: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLearnMore by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // The user may have started Shizuku while the app was in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshShizuku() }

    BackHandler(enabled = showLearnMore) { showLearnMore = false }

    Crossfade(targetState = showLearnMore, label = "screen") { learnMore ->
        if (learnMore) {
            LearnMoreScreen(onBack = { showLearnMore = false })
        } else {
            BatteryHealthScreen(
                state = state,
                snackbarHostState = snackbarHostState,
                onBack = onExit,
                onSync = viewModel::syncNow,
                onLearnMore = { showLearnMore = true },
                onClearHistory = viewModel::clearHistory
            )
        }
    }
}
