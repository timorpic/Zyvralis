package cool.swise.hoplink.ui.feature.settings

import cool.swise.hoplink.i18n.t

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.hoplink.data.repository.DnsSummary
import cool.swise.hoplink.data.repository.SettingsRepository
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.settings.SplitTunnelMode
import cool.swise.hoplink.data.settings.ThemeMode
import cool.swise.hoplink.i18n.AppLanguage
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    val tunStack: String = "gvisor",
    val updateIntervalHours: Int = 6,
    val systemProxy: Boolean = true,
    val dynamicNotification: Boolean = true,
    val vpnPermissionPending: Boolean = true,
    val notificationsGranted: Boolean = false,
    val kernelState: VpnState = VpnState.Stopped,
    val kernelVersion: String = "",
    val profileId: String? = null,
    val profileName: String? = null,
    val dns: DnsSummary? = null,
    val busy: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SettingsRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                settings.themeMode,
                settings.autoStart,
                settings.allowLan,
                settings.ipv6Enabled,
                settings.logLevel
            ) { themeMode, autoStart, allowLan, ipv6, logLevel ->
                SettingsValues(themeMode, autoStart, allowLan, ipv6, logLevel)
            }
                .combine(settings.splitTunnelMode) { values, mode ->
                    values.copy(splitMode = mode)
                }
                .combine(settings.splitTunnelApps) { values, apps ->
                    values.copy(splitApps = apps)
                }
                .combine(settings.bypassPrivateNetwork) { values, enabled ->
                    values.copy(bypassPrivateNetwork = enabled)
                }
                .combine(settings.dnsHijacking) { values, enabled ->
                    values.copy(dnsHijacking = enabled)
                }
                .combine(settings.allowBypass) { values, enabled ->
                    values.copy(allowBypass = enabled)
                }
                .combine(settings.tunStack) { values, stack ->
                    values.copy(tunStack = stack)
                }
                .combine(settings.updateIntervalHours) { values, hours ->
                    values.copy(updateIntervalHours = hours)
                }
                .combine(settings.systemProxy) { values, enabled ->
                    values.copy(systemProxy = enabled)
                }
                .combine(settings.proxyMode) { values, mode ->
                    values.copy(mode = mode)
                }
                .combine(settings.dynamicNotification) { values, enabled ->
                    values.copy(dynamicNotification = enabled)
                }
                .collect { values ->
                    _uiState.update {
                        it.copy(
                            themeMode = values.themeMode,
                            autoStart = values.autoStart,
                            allowLan = values.allowLan,
                            ipv6 = values.ipv6,
                            logLevel = values.logLevel,
                            splitMode = values.splitMode,
                            splitApps = values.splitApps,
                            bypassPrivateNetwork = values.bypassPrivateNetwork,
                            dnsHijacking = values.dnsHijacking,
                            allowBypass = values.allowBypass,
                            tunStack = values.tunStack,
                            updateIntervalHours = values.updateIntervalHours,
                            systemProxy = values.systemProxy,
                            mode = values.mode,
                            dynamicNotification = values.dynamicNotification
                        )
                    }
                }
        }
        viewModelScope.launch {
            settings.language.collect { tag ->
                _uiState.update { it.copy(language = tag) }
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
        viewModelScope.launch { loadDnsSummary() }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAutoStart(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoStart(enabled) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch { repository.setLanguage(tag) }
    }

    fun setAllowLan(enabled: Boolean) = applyToggle {
        repository.setAllowLan(enabled)
    }

    fun setIpv6(enabled: Boolean) {
        viewModelScope.launch { repository.setIpv6(enabled) }
    }

    fun setBypassPrivateNetwork(enabled: Boolean) {
        viewModelScope.launch { repository.setBypassPrivateNetwork(enabled) }
    }

    fun setDnsHijacking(enabled: Boolean) {
        viewModelScope.launch { repository.setDnsHijacking(enabled) }
    }

    fun setAllowBypass(enabled: Boolean) {
        viewModelScope.launch { repository.setAllowBypass(enabled) }
    }

    fun setTunStack(stack: String) {
        viewModelScope.launch { repository.setTunStack(stack) }
    }

    fun setUpdateInterval(hours: Int) {
        viewModelScope.launch { repository.setUpdateInterval(hours) }
    }

    fun setSystemProxy(enabled: Boolean) {
        viewModelScope.launch { repository.setSystemProxy(enabled) }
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
        viewModelScope.launch { repository.setDynamicNotification(enabled) }
    }

    fun importGeo(uri: Uri, geoSite: Boolean) {
        viewModelScope.launch {
            repository.importGeoFile(uri, geoSite)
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
            loadDnsSummary()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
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
        loadDnsSummary()
    }

    private suspend fun loadDnsSummary() {
        val summary = withContext(Dispatchers.IO) {
            runCatching { repository.dnsSummary() }.getOrNull()
        }
        _uiState.update { it.copy(dns = summary) }
    }

    private data class SettingsValues(
        val themeMode: String,
        val autoStart: Boolean,
        val allowLan: Boolean,
        val ipv6: Boolean,
        val logLevel: String,
        val splitMode: String = SplitTunnelMode.Off,
        val splitApps: Set<String> = emptySet(),
        val bypassPrivateNetwork: Boolean = true,
        val dnsHijacking: Boolean = true,
        val allowBypass: Boolean = true,
        val tunStack: String = "gvisor",
        val updateIntervalHours: Int = 6,
        val systemProxy: Boolean = true,
        val mode: String = "rule",
        val dynamicNotification: Boolean = true
    )
}
