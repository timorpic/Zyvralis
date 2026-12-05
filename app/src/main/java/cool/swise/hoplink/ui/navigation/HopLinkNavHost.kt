package cool.swise.hoplink.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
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
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import cool.swise.hoplink.design.theme.Motion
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
import cool.swise.hoplink.ui.feature.providers.ProvidersScreen
import cool.swise.hoplink.ui.feature.providers.ProvidersViewModel
import cool.swise.hoplink.ui.feature.editor.YamlEditorScreen
import cool.swise.hoplink.ui.feature.editor.YamlEditorViewModel
import cool.swise.hoplink.ui.feature.rules.RulesScreen
import cool.swise.hoplink.ui.feature.rules.RulesViewModel
import cool.swise.hoplink.ui.feature.settings.SettingsScreen
import cool.swise.hoplink.ui.feature.settings.SettingsSection
import cool.swise.hoplink.ui.feature.settings.SettingsViewModel
import cool.swise.hoplink.ui.feature.settings.SplitTunnelScreen
import cool.swise.hoplink.ui.feature.settings.SplitTunnelViewModel

private const val LOG_ROUTE = "logs"
private const val RULES_ROUTE = "rules"
private const val SPLIT_TUNNEL_ROUTE = "split-tunnel"
private const val PROVIDERS_ROUTE = "providers"
private const val EDITOR_ROUTE = "editor"
private const val EDITOR_ARG = "profileId"
private const val SETTINGS_SECTION_ROUTE = "settings-section"
private const val SETTINGS_SECTION_ARG = "section"

private const val EDITOR_OVERRIDE_ARG = "override"

private fun editorRoute(profileId: String) =
    "$EDITOR_ROUTE/${android.net.Uri.encode(profileId)}"

private fun editorOverrideRoute(profileId: String) =
    "${editorRoute(profileId)}?$EDITOR_OVERRIDE_ARG=true"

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
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                windowInsets = WindowInsets.navigationBars
                    .only(WindowInsetsSides.Bottom)
                    .exclude(WindowInsets.ime)
            ) {
                RootDestination.entries.forEach { destination ->
                    // Settings sub-pages keep the Settings tab selected.
                    val inSettings = destination == RootDestination.Settings &&
                        currentRoute?.startsWith(SETTINGS_SECTION_ROUTE) == true
                    val selected = currentRoute == destination.route || inSettings
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (inSettings) {
                                // Return to the settings hub instead of doing nothing.
                                navController.popBackStack(
                                    RootDestination.Settings.route,
                                    inclusive = false
                                )
                            } else if (!selected) {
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
        NavHost(
            navController = navController,
            startDestination = RootDestination.Home.route,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            // Short, soft transitions: content never jumps into place.
            enterTransition = {
                fadeIn(tween(Motion.MediumMs)) +
                    slideInHorizontally(tween(Motion.MediumMs)) { it / 16 }
            },
            exitTransition = { fadeOut(tween(Motion.ShortMs)) },
            popEnterTransition = { fadeIn(tween(Motion.ShortMs)) },
            popExitTransition = {
                fadeOut(tween(Motion.ShortMs)) +
                    slideOutHorizontally(tween(Motion.ShortMs)) { it / 16 }
            }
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
                    onNavigateLogs = {
                        navController.navigate(LOG_ROUTE) { launchSingleTop = true }
                    },
                    onNavigateRules = {
                        navController.navigate(RULES_ROUTE) { launchSingleTop = true }
                    },
                    onNavigateConnections = {
                        navController.navigate(RootDestination.Connections.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onVisibleChange = viewModel::setVisible,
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
                    onProvidersClick = {
                        navController.navigate(PROVIDERS_ROUTE) { launchSingleTop = true }
                    },
                    onMessageShown = viewModel::consumeMessage
                )
            }
            composable(PROVIDERS_ROUTE) {
                val viewModel: ProvidersViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ProvidersScreen(
                    state = state,
                    onUpdate = viewModel::update,
                    onHealthCheck = viewModel::healthCheck,
                    onRefresh = viewModel::refresh,
                    onMessageShown = viewModel::consumeMessage,
                    onBack = { navController.popBackStack() }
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
                    onEdit = { profile -> navController.navigate(editorRoute(profile.id)) },
                    onOverride = { profile ->
                        navController.navigate(editorOverrideRoute(profile.id))
                    },
                    onDuplicate = viewModel::duplicate,
                    onImportClipboard = viewModel::importClipboard,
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
                    onVisibleChange = viewModel::setVisible,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RULES_ROUTE) {
                val viewModel: RulesViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                RulesScreen(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onTypeChange = viewModel::onTypeChange,
                    onRefresh = viewModel::load,
                    onMessageShown = viewModel::consumeMessage,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SPLIT_TUNNEL_ROUTE) {
                val viewModel: SplitTunnelViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SplitTunnelScreen(
                    state = state,
                    onModeChange = viewModel::setMode,
                    onQueryChange = viewModel::onQueryChange,
                    onToggleApp = viewModel::toggleApp,
                    onMessageShown = viewModel::consumeMessage,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "$EDITOR_ROUTE/{$EDITOR_ARG}?$EDITOR_OVERRIDE_ARG={$EDITOR_OVERRIDE_ARG}",
                arguments = listOf(
                    navArgument(EDITOR_ARG) { type = NavType.StringType },
                    navArgument(EDITOR_OVERRIDE_ARG) { defaultValue = "false" }
                )
            ) {
                val viewModel: YamlEditorViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                YamlEditorScreen(
                    state = state,
                    onTextChange = viewModel::onTextChange,
                    onQueryChange = viewModel::onQueryChange,
                    onNextMatch = viewModel::nextMatch,
                    onPreviousMatch = viewModel::previousMatch,
                    onValidate = viewModel::validate,
                    onSave = viewModel::save,
                    onRestoreBackup = viewModel::restoreBackup,
                    onMessageShown = viewModel::consumeMessage,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RootDestination.Settings.route) {
                SettingsDestination(navController = navController, section = null)
            }
            composable(
                route = "$SETTINGS_SECTION_ROUTE/{$SETTINGS_SECTION_ARG}",
                arguments = listOf(navArgument(SETTINGS_SECTION_ARG) { type = NavType.StringType })
            ) { entry ->
                SettingsDestination(
                    navController = navController,
                    section = SettingsSection.fromKey(
                        entry.arguments?.getString(SETTINGS_SECTION_ARG)
                    )
                )
            }
        }
        }
    }
}

@Composable
private fun SettingsDestination(navController: NavHostController, section: SettingsSection?) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        section = section,
        onOpenSection = { value ->
            navController.navigate("$SETTINGS_SECTION_ROUTE/${value.key}") {
                launchSingleTop = true
            }
        },
        onBack = { navController.popBackStack() },
        onThemeChange = viewModel::setThemeMode,
        onLanguageChange = viewModel::setLanguage,
        onAutoStartChange = viewModel::setAutoStart,
        onAllowLanChange = viewModel::setAllowLan,
        onIpv6Change = viewModel::setIpv6,
        onBypassPrivateChange = viewModel::setBypassPrivateNetwork,
        onDnsHijackChange = viewModel::setDnsHijacking,
        onAllowBypassChange = viewModel::setAllowBypass,
        onTunStackChange = viewModel::setTunStack,
        onUpdateIntervalChange = viewModel::setUpdateInterval,
        onSystemProxyChange = viewModel::setSystemProxy,
        onDynamicNotificationChange = viewModel::setDynamicNotification,
        onLogLevelChange = viewModel::setLogLevel,
        onModeChange = viewModel::setMode,
        onSplitTunnelClick = { navController.navigate(SPLIT_TUNNEL_ROUTE) },
        onRestartKernel = viewModel::restartKernel,
        onUpdateGeo = viewModel::updateGeo,
        onFlushFakeIp = viewModel::flushFakeIp,
        onFlushDns = viewModel::flushDns,
        onExportBackup = viewModel::exportBackup,
        onImportBackup = viewModel::importBackup,
        onNavigateRules = { navController.navigate(RULES_ROUTE) },
        onOpenEditor = { id -> navController.navigate(editorRoute(id)) },
        onImportGeo = viewModel::importGeo,
        onRefreshEnvironment = viewModel::refreshEnvironment,
        onMessageShown = viewModel::consumeMessage
    )
}
