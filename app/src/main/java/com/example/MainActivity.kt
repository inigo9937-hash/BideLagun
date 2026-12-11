package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.BideLagunProtectionScreen
import com.example.ui.screens.BideLagunVaultScreen
import com.example.ui.screens.SafeRouteScreen
import com.example.ui.theme.BideLagunTheme
import com.example.ui.viewmodel.BideLagunViewModel
import kotlinx.serialization.Serializable

@Serializable object ProtectionRoute
@Serializable object SafeRouteRoute
@Serializable object VaultRoute

private data class NavItem(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BideLagunTheme {
                BideLagunAppShell()
            }
        }
    }
}

@Composable
fun BideLagunAppShell(vm: BideLagunViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val acoustic by vm.acousticState.collectAsStateWithLifecycle()
    val purplePoints by vm.purplePoints.collectAsStateWithLifecycle()
    val evidenceList by vm.evidenceList.collectAsStateWithLifecycle()
    val snackMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackMsg) {
        if (snackMsg != null) {
            snackbarHostState.showSnackbar(snackMsg!!)
            vm.clearSnackbar()
        }
    }

    // Never expose emergency controls on accidental Back while in Stealth Mode
    BackHandler(enabled = uiState.stealthMode) {}

    val navItems = remember {
        listOf(
            NavItem("Protección", Icons.Default.Shield, ProtectionRoute, "nav_protection"),
            NavItem("Ruta Segura", Icons.Default.DirectionsWalk, SafeRouteRoute, "nav_safe_route"),
            NavItem("Bóveda", Icons.Default.Lock, VaultRoute, "nav_vault")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !uiState.stealthMode) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !uiState.stealthMode) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ProtectionRoute,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    composable<ProtectionRoute> {
                        BideLagunProtectionScreen(
                            state = uiState,
                            acoustic = acoustic,
                            evidenceCount = evidenceList.size,
                            onTriggerSos = vm::triggerSos,
                            onToggleStealth = vm::toggleStealth,
                            onStartFakeCall = vm::startFakeCall,
                            onStopFakeCall = vm::stopFakeCall,
                            onSubmitPin = vm::submitPin,
                            onDispatchTeam = vm::dispatchPuntoMoradoTeam,
                            onSwitchAcousticMode = vm::switchAcousticMode
                        )
                    }
                    composable<SafeRouteRoute> {
                        SafeRouteScreen(
                            safeRoute = uiState.safeRoute,
                            purplePoints = purplePoints,
                            onStartRoute = vm::startSafeRoute,
                            onConfirmArrivedHome = vm::confirmArrivedHome,
                            onSimulateRouteExpired = vm::simulateRouteExpired,
                            onRequestPointEscort = { pt ->
                                vm.triggerSos("Acompañamiento solicitado hacia ${pt.name}", false)
                                vm.dispatchPuntoMoradoTeam("${pt.name} (${pt.code})")
                            }
                        )
                    }
                    composable<VaultRoute> {
                        BideLagunVaultScreen(
                            state = uiState,
                            evidenceList = evidenceList,
                            onUpdateSettings = vm::updateSafetySettings,
                            onPurgeEvidence = vm::purgeEvidenceNow
                        )
                    }
                }
            }
        }
    }
}
