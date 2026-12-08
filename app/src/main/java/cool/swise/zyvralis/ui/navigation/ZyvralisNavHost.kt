package cool.swise.zyvralis.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import cool.swise.zyvralis.design.component.NativeAtmosphere
import cool.swise.zyvralis.ui.feature.connections.ConnectionsScreen
import cool.swise.zyvralis.ui.feature.connections.ConnectionsViewModel
import cool.swise.zyvralis.ui.feature.home.HomeScreen
import cool.swise.zyvralis.ui.feature.home.HomeViewModel
import cool.swise.zyvralis.ui.feature.logs.LogsScreen
import cool.swise.zyvralis.ui.feature.logs.LogsViewModel
import cool.swise.zyvralis.ui.feature.profiles.ProfilesScreen
import cool.swise.zyvralis.ui.feature.profiles.ProfilesViewModel
import cool.swise.zyvralis.ui.feature.proxy.ProxyScreen
import cool.swise.zyvralis.ui.feature.proxy.ProxyViewModel
import cool.swise.zyvralis.ui.feature.providers.ProvidersScreen
import cool.swise.zyvralis.ui.feature.providers.ProvidersViewModel
import cool.swise.zyvralis.ui.feature.editor.YamlEditorScreen
import cool.swise.zyvralis.ui.feature.editor.YamlEditorViewModel
import cool.swise.zyvralis.ui.feature.rules.RulesScreen
import cool.swise.zyvralis.ui.feature.rules.RulesViewModel
import cool.swise.zyvralis.ui.feature.settings.SettingsScreen
import cool.swise.zyvralis.ui.feature.settings.SettingsSection
import cool.swise.zyvralis.ui.feature.settings.SettingsViewModel
import cool.swise.zyvralis.ui.feature.settings.SplitTunnelScreen
import cool.swise.zyvralis.ui.feature.settings.SplitTunnelViewModel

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
fun ZyvralisNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val inSettingsSection = currentRoute?.startsWith(SETTINGS_SECTION_ROUTE) == true
    val activeDestination = RootDestination.entries.firstOrNull { it.route == currentRoute }
        ?: if (inSettingsSection) RootDestination.Settings else null
    val onSelectDestination: (RootDestination) -> Unit = { destination ->
        val inSettings = destination == RootDestination.Settings && inSettingsSection
        if (inSettings) {
            // Return to the settings hub instead of doing nothing.
            navController.popBackStack(
                RootDestination.Settings.route,
                inclusive = false
            )
        } else if (currentRoute != destination.route) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NativeAtmosphere(Modifier.matchParentSize())
        Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0)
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
            // Screens share one transparent atmosphere, so cross-fading them
            // composites both at once. Switch instantly instead of ghosting.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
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
                    onHideUnavailableToggle = viewModel::onHideUnavailableToggle,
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
                    onUpdateSubscription = viewModel::updateSubscription,
                    onDelete = viewModel::delete,
                    onRename = viewModel::rename,
                    onValidate = viewModel::validate,
                    onEdit = { profile -> navController.navigate(editorRoute(profile.id)) },
                    onOverride = { profile ->
                        navController.navigate(editorOverrideRoute(profile.id))
                    },
                    onDuplicate = viewModel::duplicate,
                    onSetAutoUpdate = viewModel::setAutoUpdate,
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
                    onSortChange = viewModel::setSort,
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
                    onToggleStreaming = viewModel::toggleStreaming,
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
                    onToggleDisabled = viewModel::setDisabled,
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
                    onToggleSystemApps = viewModel::toggleSystemApps,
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

            // Fade the content out before it reaches the floating bar, so a
            // white card passing underneath cannot read as a white frame.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            0.6f to MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                FloatingNavigationBar(
                    activeDestination = activeDestination,
                    onSelect = onSelectDestination,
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
        onTunMtuChange = viewModel::setTunMtu,
        onTunUdpTimeoutChange = viewModel::setTunUdpTimeout,
        onControllerPortChange = viewModel::saveControllerPort,
        onMixedPortChange = viewModel::saveMixedPort,
        onControllerLanAccessChange = viewModel::setControllerLanAccess,
        onRegenerateControllerSecret = viewModel::regenerateControllerSecret,
        onUpdateIntervalChange = viewModel::setUpdateInterval,
        onSubscriptionUserAgentChange = viewModel::setSubscriptionUserAgent,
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
        onNavigateLogs = { navController.navigate(LOG_ROUTE) { launchSingleTop = true } },
        onSaveMeta = viewModel::saveMeta,
        onGenerateAgeKey = viewModel::generateAgeKey,
        onSaveAgeSecretKey = viewModel::saveAgeSecretKey,
        onSaveControllerTlsPort = viewModel::saveControllerTlsPort,
        onImportControllerTls = viewModel::importControllerTlsFile,
        onImportGeo = viewModel::importGeo,
        onRefreshEnvironment = viewModel::refreshEnvironment,
        onCheckUpdate = viewModel::checkForUpdate,
        onDismissUpdate = viewModel::dismissUpdate,
        onMessageShown = viewModel::consumeMessage
    )
}
