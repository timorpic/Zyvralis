package cool.swise.zyvralis.ui.feature.settings

import cool.swise.zyvralis.i18n.t

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.BuildConfig
import cool.swise.zyvralis.data.repository.GeoDatabase
import cool.swise.zyvralis.data.repository.MetaFields
import cool.swise.zyvralis.data.repository.SettingsRepository
import cool.swise.zyvralis.data.repository.UpdateInfo
import cool.swise.zyvralis.data.repository.UpdateRepository
import cool.swise.zyvralis.mihomo.AgeKeyPair
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.common.TunStack
import cool.swise.zyvralis.data.settings.ThemeMode
import cool.swise.zyvralis.i18n.AppLanguage
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

data class SettingsUiState(
    val themeMode: String = ThemeMode.System,
    val language: String = AppLanguage.System.tag,
    val autoStart: Boolean = false,
    val allowLan: Boolean = false,
    val ipv6: Boolean = true,
    val logLevel: String = "info",
    val mode: String = "rule",
    val splitMode: String = SplitTunnelMode.Off,
    val splitApps: Set<String> = emptySet(),
    val bypassPrivateNetwork: Boolean = true,
    val dnsHijacking: Boolean = true,
    val allowBypass: Boolean = true,
    val tunStack: String = TunStack.Gvisor,
    val tunMtu: Int = 9000,
    val tunUdpTimeout: Int = 0,
    val controllerPort: Int = 0,
    val controllerSecret: String = "",
    val controllerLanAccess: Boolean = false,
    val controllerTlsPort: Int = 0,
    val controllerTlsCertificate: Boolean = false,
    val controllerTlsPrivateKey: Boolean = false,
    val controllerTlsValid: Boolean = false,
    val mixedPort: Int = 0,
    val updateIntervalHours: Int = 6,
    val subscriptionUserAgent: String = "",
    val systemProxy: Boolean = true,
    val dynamicNotification: Boolean = true,
    val vpnPermissionPending: Boolean = true,
    val notificationsGranted: Boolean = false,
    val kernelState: VpnState = VpnState.Stopped,
    val kernelVersion: String = "",
    val profileId: String? = null,
    val profileName: String? = null,
    val metaValues: Map<String, String>? = null,
    val ageSecretKey: String = "",
    val ageKeyPair: AgeKeyPair? = null,
    val overrideRevision: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val updateChecking: Boolean = false,
    val update: UpdateInfo? = null,
    val updateError: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SettingsRepository,
    private val settings: SettingsStore,
    private val updates: UpdateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settings.snapshot.collect { values ->
                _uiState.update {
                    it.copy(
                        themeMode = values.themeMode,
                        language = values.language,
                        autoStart = values.autoStart,
                        allowLan = values.allowLan,
                        ipv6 = values.ipv6,
                        logLevel = values.logLevel,
                        splitMode = values.splitTunnelMode,
                        splitApps = values.splitTunnelApps,
                        bypassPrivateNetwork = values.bypassPrivateNetwork,
                        dnsHijacking = values.dnsHijacking,
                        allowBypass = values.allowBypass,
                        tunStack = values.tunStack,
                        tunMtu = values.tunMtu,
                        tunUdpTimeout = values.tunUdpTimeout,
                        controllerLanAccess = values.controllerLanAccess,
                        mixedPort = values.mixedPort,
                        updateIntervalHours = values.updateIntervalHours,
                        subscriptionUserAgent = values.subscriptionUserAgent,
                        systemProxy = values.systemProxy,
                        mode = values.proxyMode,
                        dynamicNotification = values.dynamicNotification
                    )
                }
            }
        }
        viewModelScope.launch {
            settings.controllerPort.collect { port ->
                _uiState.update { it.copy(controllerPort = port) }
            }
        }
        viewModelScope.launch {
            settings.controllerSecret.collect { secret ->
                _uiState.update { it.copy(controllerSecret = secret) }
            }
        }
        viewModelScope.launch {
            settings.controllerTlsPort.collect { port ->
                _uiState.update { it.copy(controllerTlsPort = port) }
            }
        }
        viewModelScope.launch {
            settings.ageSecretKey.collect { key ->
                _uiState.update { it.copy(ageSecretKey = key) }
            }
        }
        viewModelScope.launch {
            settings.selectedProfileId.collect { id ->
                _uiState.update { it.copy(profileId = id) }
                loadProfileInfo()
            }
        }
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                _uiState.update { it.copy(kernelState = state) }
                if (state == VpnState.Connected) {
                    refreshKernelInfo()
                } else {
                    _uiState.update { it.copy(kernelVersion = "") }
                }
            }
        }
        refreshEnvironment()
    }

    fun refreshEnvironment() {
        _uiState.update {
            it.copy(
                vpnPermissionPending = repository.vpnPermissionPending(),
                notificationsGranted = repository.notificationsGranted()
            )
        }
        viewModelScope.launch { loadMeta() }
        viewModelScope.launch { loadAgeKey() }
        viewModelScope.launch { loadControllerTls() }
        viewModelScope.launch { loadController() }
    }

    fun saveControllerPort(port: Int) {
        viewModelScope.launch {
            repository.setControllerPort(port)
                .onSuccess {
                    _uiState.update { it.copy(message = t("控制器端口已保存，下次连接生效")) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("设置失败")) }
                }
        }
    }

    fun saveMixedPort(port: Int) {
        viewModelScope.launch {
            repository.setMixedPort(port)
                .onSuccess {
                    _uiState.update { it.copy(message = t("混合端口已保存，下次连接生效")) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("设置失败")) }
                }
        }
    }

    fun setControllerLanAccess(enabled: Boolean) {
        viewModelScope.launch { repository.setControllerLanAccess(enabled) }
    }

    fun regenerateControllerSecret() {
        viewModelScope.launch {
            repository.regenerateControllerSecret()
            _uiState.update { it.copy(message = t("控制器密钥已重置，下次连接生效")) }
        }
    }

    fun saveMeta(values: Map<String, String>, initial: Map<String, String>) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            repository.updateMeta(values, initial)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            message = t("Meta 特性已保存"),
                            overrideRevision = it.overrideRevision + 1
                        )
                    }
                    loadMeta()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("保存失败")) }
                }
            _uiState.update { it.copy(busy = false) }
        }
    }

    fun generateAgeKey(hybrid: Boolean) {
        viewModelScope.launch {
            repository.generateAgeKey(hybrid)
                .onSuccess { pair ->
                    _uiState.update {
                        it.copy(
                            ageKeyPair = pair,
                            ageSecretKey = pair.secretKey,
                            message = t("Age 密钥已生成并保存")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("生成失败")) }
                }
        }
    }

    fun saveAgeSecretKey(secretKey: String) {
        viewModelScope.launch {
            repository.saveAgeSecretKey(secretKey)
                .onSuccess { pair ->
                    _uiState.update {
                        it.copy(
                            ageKeyPair = pair,
                            ageSecretKey = secretKey.trim(),
                            message = t("Age 密钥已保存")
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("密钥无效")) }
                }
        }
    }

    fun saveControllerTlsPort(port: Int) {
        viewModelScope.launch {
            repository.setControllerTlsPort(port)
                .onSuccess {
                    _uiState.update { it.copy(message = t("控制器 TLS 端口已保存，下次连接生效")) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("设置失败")) }
                }
        }
    }

    fun importControllerTlsFile(uri: Uri, privateKey: Boolean) {
        viewModelScope.launch {
            repository.importControllerTlsFile(uri, privateKey)
                .onSuccess { name ->
                    _uiState.update { it.copy(message = t("已导入 %s，下次连接生效", name)) }
                    loadControllerTls()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("导入失败")) }
                }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setAutoStart(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoStart(enabled) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch { settings.setLanguage(tag) }
    }

    fun setAllowLan(enabled: Boolean) = applyToggle {
        repository.setAllowLan(enabled)
    }

    fun setIpv6(enabled: Boolean) {
        viewModelScope.launch { settings.setIpv6(enabled) }
    }

    fun setBypassPrivateNetwork(enabled: Boolean) {
        viewModelScope.launch { settings.setBypassPrivateNetwork(enabled) }
    }

    fun setDnsHijacking(enabled: Boolean) {
        viewModelScope.launch { settings.setDnsHijacking(enabled) }
    }

    fun setAllowBypass(enabled: Boolean) {
        viewModelScope.launch { settings.setAllowBypass(enabled) }
    }

    fun setTunStack(stack: String) {
        viewModelScope.launch { settings.setTunStack(stack) }
    }

    fun setTunMtu(mtu: Int) {
        viewModelScope.launch { settings.setTunMtu(mtu.coerceIn(1280, 9000)) }
    }

    fun setTunUdpTimeout(seconds: Int) {
        viewModelScope.launch { settings.setTunUdpTimeout(seconds.coerceAtLeast(0)) }
    }

    fun setUpdateInterval(hours: Int) {
        viewModelScope.launch {
            try {
                repository.setUpdateInterval(hours)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = e.message ?: t("设置失败")) }
            }
        }
    }

    fun setSubscriptionUserAgent(value: String) {
        viewModelScope.launch {
            try {
                repository.setSubscriptionUserAgent(value)
                _uiState.update { it.copy(message = t("User-Agent 已保存")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = e.message ?: t("设置失败")) }
            }
        }
    }

    fun setSystemProxy(enabled: Boolean) {
        viewModelScope.launch { settings.setSystemProxy(enabled) }
    }

    fun setMode(mode: String) {
        viewModelScope.launch {
            repository.setProxyMode(mode)
                .onFailure { e ->
                    _uiState.update { it.copy(message = e.message ?: t("切换模式失败")) }
                }
        }
    }

    fun setDynamicNotification(enabled: Boolean) {
        viewModelScope.launch { settings.setDynamicNotification(enabled) }
    }

    fun importGeo(uri: Uri, database: GeoDatabase) {
        viewModelScope.launch {
            repository.importGeoFile(uri, database)
                .onSuccess { name ->
                    _uiState.update {
                        it.copy(message = t("已导入 %s，重启内核后生效", name))
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("导入失败")) }
                }
        }
    }

    fun setLogLevel(level: String) {
        viewModelScope.launch {
            repository.setLogLevel(level)
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("设置失败")) } }
        }
    }

    fun restartKernel() = runTask(t("内核已重启")) { repository.restartKernel() }

    fun updateGeo() = runTask(t("GeoIP/GeoSite 已更新")) { repository.updateGeo() }

    fun flushFakeIp() = runTask(t("Fake-IP 缓存已清空")) { repository.flushFakeIp() }

    fun flushDns() = runTask(t("DNS 缓存已清空")) { repository.flushDns() }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val text = repository.exportBackup().getOrThrow()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error(t("无法写入文件"))
                }
            }
            _uiState.update {
                it.copy(
                    message = result.fold(
                        onSuccess = { t("备份已导出") },
                        onFailure = { e -> e.message ?: t("导出失败") }
                    )
                )
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val result = runCatching {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error(t("无法读取文件"))
                }
                withContext(Dispatchers.IO) { repository.importBackup(text).getOrThrow() }
            }
            _uiState.update {
                it.copy(
                    busy = false,
                    message = result.fold(
                        onSuccess = { count -> t("已恢复 %d 个配置", count) },
                        onFailure = { e -> e.message ?: t("恢复失败") }
                    )
                )
            }
            loadMeta()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun checkForUpdate() {
        if (_uiState.value.updateChecking) return
        _uiState.update { it.copy(updateChecking = true, update = null, updateError = null) }
        viewModelScope.launch {
            updates.check(BuildConfig.VERSION_NAME).fold(
                onSuccess = { info ->
                    _uiState.update { it.copy(updateChecking = false, update = info) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            updateError = error.message ?: t("检查更新失败")
                        )
                    }
                }
            )
        }
    }

    fun dismissUpdate() {
        _uiState.update { it.copy(update = null, updateError = null) }
    }

    private fun applyToggle(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { e ->
                _uiState.update { it.copy(message = e.message ?: t("设置失败")) }
            }
        }
    }

    private fun runTask(success: String, block: suspend () -> Result<Unit>) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            block()
                .onSuccess { _uiState.update { it.copy(message = success) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("操作失败")) } }
            _uiState.update { it.copy(busy = false) }
        }
    }

    private suspend fun refreshKernelInfo() {
        val version = runCatching { repository.kernelVersion() }.getOrNull() ?: return
        _uiState.update { it.copy(kernelVersion = version) }
    }

    private suspend fun loadProfileInfo() {
        val name = withContext(Dispatchers.IO) {
            runCatching { repository.activeProfileName() }.getOrNull()
        }
        _uiState.update { it.copy(profileName = name) }
        loadMeta()
    }

    private suspend fun loadController() {
        withContext(Dispatchers.IO) {
            runCatching {
                settings.ensureControllerPort()
                repository.controllerSecret()
            }
        }
    }

    private suspend fun loadMeta() {
        val snapshot = withContext(Dispatchers.IO) {
            runCatching { repository.metaSnapshot() }.getOrNull()
        }
        _uiState.update { it.copy(metaValues = snapshot?.values ?: MetaFields.read(null)) }
    }

    private suspend fun loadAgeKey() {
        val key = withContext(Dispatchers.IO) { settings.ageSecretKey.first() }
        if (key.isBlank()) {
            _uiState.update { it.copy(ageKeyPair = null) }
            return
        }
        val pair = withContext(Dispatchers.Default) { repository.ageKeyPair(key) }
        _uiState.update { it.copy(ageKeyPair = pair) }
    }

    private suspend fun loadControllerTls() {
        val status = withContext(Dispatchers.IO) {
            runCatching { repository.controllerTlsStatus() }.getOrNull()
        }
        _uiState.update {
            it.copy(
                controllerTlsCertificate = status?.certificate ?: false,
                controllerTlsPrivateKey = status?.privateKey ?: false,
                controllerTlsValid = status?.valid ?: false
            )
        }
    }

}
