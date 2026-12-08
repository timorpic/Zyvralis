package cool.swise.zyvralis.ui.feature.profiles

import cool.swise.zyvralis.mihomo.displayName
import cool.swise.zyvralis.i18n.t

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.ProfileItem
import cool.swise.zyvralis.data.repository.ProfileRepository
import cool.swise.zyvralis.mihomo.Profile
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfilesUiState(
    val loading: Boolean = true,
    val items: List<ProfileItem> = emptyList(),
    val connected: Boolean = false,
    val importing: Boolean = false,
    val busyIds: Set<String> = emptySet(),
    val message: String? = null
)

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val repository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilesUiState())
    val uiState: StateFlow<ProfilesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.items.collect { items ->
                _uiState.update { it.copy(items = items, loading = false) }
            }
        }
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                _uiState.update { it.copy(connected = state == VpnState.Connected) }
            }
        }
    }

    fun importUrl(name: String, url: String, ageSecretKey: String? = null) {
        if (_uiState.value.importing) return
        viewModelScope.launch {
            _uiState.update { it.copy(importing = true) }
            repository.importUrl(name, url, ageSecretKey)
                .onSuccess { _uiState.update { state -> state.copy(message = t("已导入 %s", it.name)) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("导入失败")) } }
            _uiState.update { it.copy(importing = false) }
        }
    }

    fun updateSubscription(profile: Profile, url: String, ageSecretKey: String?) {
        if (profile.id in _uiState.value.busyIds) return
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.updateSubscription(profile, url, ageSecretKey)
                .onSuccess { _uiState.update { state -> state.copy(message = t("已更新 %s", profile.displayName())) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("更新失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun importFile(uri: Uri) {
        if (_uiState.value.importing) return
        viewModelScope.launch {
            _uiState.update { it.copy(importing = true) }
            repository.importFile(uri)
                .onSuccess { _uiState.update { state -> state.copy(message = t("已导入 %s", it.name)) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("导入失败")) } }
            _uiState.update { it.copy(importing = false) }
        }
    }

    fun duplicate(profile: Profile) {
        if (profile.id in _uiState.value.busyIds) return
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.duplicate(profile)
                .onSuccess { _uiState.update { state -> state.copy(message = t("已创建副本 %s", it.name)) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("复制失败")) } }
            markBusy(profile.id, false)
        }
    }

    /** Imports text from the clipboard: an http(s) URL or a YAML document. */
    fun importClipboard(text: String?, ageSecretKey: String? = null) {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) {
            _uiState.update { it.copy(message = t("剪贴板为空")) }
            return
        }
        if (raw.startsWith("http://") || raw.startsWith("https://")) {
            importUrl("", raw, ageSecretKey)
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(importing = true) }
                repository.importFile(
                    name = t("剪贴板导入"),
                    content = raw,
                    location = t("剪贴板")
                )
                    .onSuccess { _uiState.update { state -> state.copy(message = t("已导入 %s", it.name)) } }
                    .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("导入失败")) } }
                _uiState.update { it.copy(importing = false) }
            }
        }
    }

    fun select(profile: Profile) {
        if (profile.id in _uiState.value.busyIds) return
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.select(profile)
                .onSuccess { _uiState.update { it.copy(message = t("已切换到 %s", profile.displayName())) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("切换失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun update(profile: Profile) {
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.update(profile)
                .onSuccess { _uiState.update { it.copy(message = t("已更新 %s", profile.displayName())) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("更新失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun delete(profile: Profile) {
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.delete(profile)
                .onSuccess { _uiState.update { it.copy(message = t("已删除 %s", profile.displayName())) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("删除失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun rename(profile: Profile, name: String) {
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.rename(profile, name)
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("重命名失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun setAutoUpdate(profile: Profile, hours: Int?) {
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.setAutoUpdate(profile, hours)
                .onFailure { e ->
                    _uiState.update { it.copy(message = e.message ?: t("设置失败")) }
                }
            markBusy(profile.id, false)
        }
    }

    fun validate(profile: Profile) {
        viewModelScope.launch {
            markBusy(profile.id, true)
            repository.validate(profile)
                .onSuccess { _uiState.update { it.copy(message = t("%s 校验通过", profile.displayName())) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("校验失败")) } }
            markBusy(profile.id, false)
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun markBusy(id: String, busy: Boolean) {
        _uiState.update { state ->
            state.copy(
                busyIds = if (busy) state.busyIds + id else state.busyIds - id
            )
        }
    }
}
