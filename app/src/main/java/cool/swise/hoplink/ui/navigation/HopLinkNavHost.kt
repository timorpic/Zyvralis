package cool.swise.hoplink.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import cool.swise.hoplink.ui.feature.connections.ConnectionsScreen
import cool.swise.hoplink.ui.feature.connections.ConnectionsViewModel
import cool.swise.hoplink.ui.feature.home.HomeScreen
import cool.swise.hoplink.ui.feature.home.HomeViewModel
import cool.swise.hoplink.ui.feature.logs.LogsScreen
import cool.swise.hoplink.ui.feature.logs.LogsViewModel
import cool.swise.hoplink.ui.feature.profiles.ProfilesScreen
import cool.swise.hoplink.ui.feature.profiles.ProfilesViewModel
import cool.swise.hoplink.ui.feature.proxy.ProxyScreen
import cool.swise.hoplink.ui.feature.proxy.ProxyViewModel
import cool.swise.hoplink.ui.feature.settings.SettingsScreen

private const val LOG_ROUTE = "logs"

@Composable
fun HopLinkNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                RootDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RootDestination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(RootDestination.Home.route) {
                val viewModel: HomeViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    viewModel.onPermissionResult(result.resultCode == Activity.RESULT_OK)
                }

                LaunchedEffect(state.pendingPermission) {
                    if (state.pendingPermission) {
                        val consent = VpnService.prepare(context)
                        if (consent == null) {
                            viewModel.onPermissionResult(true)
                        } else {
                            permissionLauncher.launch(consent)
                        }
                    }
                }

                HomeScreen(
                    state = state,
                    onToggle = viewModel::onToggle,
                    onRefresh = viewModel::refresh,
                    onModeSelected = viewModel::onModeSelected,
                    onUpdateSubscription = viewModel::onUpdateSubscription,
                    onNavigateSettings = {
                        navController.navigate(RootDestination.Settings.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateProxy = {
                        navController.navigate(RootDestination.Proxy.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateLogs = { navController.navigate(LOG_ROUTE) },
                    onMessageShown = viewModel::consumeMessage
                )
            }
            composable(RootDestination.Proxy.route) {
                val viewModel: ProxyViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ProxyScreen(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onRegionChange = viewModel::onRegionChange,
                    onSortToggle = viewModel::onSortToggle,
                    onGroupToggle = viewModel::onGroupToggle,
                    onSelectNode = viewModel::onSelectNode,
                    onTestGroup = viewModel::onTestGroup,
                    onTestAll = viewModel::onTestAll,
                    onRefresh = viewModel::load,
                    onMessageShown = viewModel::consumeMessage
                )
            }
            composable(RootDestination.Profiles.route) {
                val viewModel: ProfilesViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ProfilesScreen(
                    state = state,
                    onImportUrl = viewModel::importUrl,
                    onImportFile = viewModel::importFile,
                    onSelect = viewModel::select,
                    onUpdate = viewModel::update,
                    onDelete = viewModel::delete,
                    onRename = viewModel::rename,
                    onValidate = viewModel::validate,
                    onMessageShown = viewModel::consumeMessage
                )
            }
            composable(RootDestination.Connections.route) {
                val viewModel: ConnectionsViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ConnectionsScreen(
                    state = state,
                    onStartPolling = viewModel::startPolling,
                    onStopPolling = viewModel::stopPolling,
                    onQueryChange = viewModel::onQueryChange,
                    onAppFilter = viewModel::setAppFilter,
                    onRuleFilter = viewModel::setRuleFilter,
                    onChainFilter = viewModel::setChainFilter,
                    onShowDetail = viewModel::showDetail,
                    onDismissDetail = viewModel::dismissDetail,
                    onClose = viewModel::close,
                    onCloseAll = viewModel::closeAll,
                    onMessageShown = viewModel::consumeMessage
                )
            }
            composable(LOG_ROUTE) {
                val viewModel: LogsViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                LogsScreen(
                    state = state,
                    onLevelChange = viewModel::setLevel,
                    onQueryChange = viewModel::onQueryChange,
                    onToggleAutoScroll = viewModel::toggleAutoScroll,
                    onClear = viewModel::clear,
                    onExport = viewModel::export,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RootDestination.Settings.route) { SettingsScreen() }
        }
    }
}
