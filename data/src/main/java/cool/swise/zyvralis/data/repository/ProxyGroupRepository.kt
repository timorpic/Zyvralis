package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** A selectable or automatic node inside a strategy group. */
data class ProxyNodeUi(
    val name: String,
    val type: String,
    val delay: Int?,
    val selected: Boolean,
    val alive: Boolean
)

/** A strategy group as reported by the core. */
data class ProxyGroupUi(
    val name: String,
    val type: String,
    val current: String,
    val delay: Int?,
    val nodes: List<ProxyNodeUi>,
    val isSelector: Boolean,
    val icon: String? = null
) {
    val isAutomatic: Boolean
        get() = type.equals("URLTest", true) ||
            type.equals("Fallback", true) ||
            type.equals("LoadBalance", true)
}

/** Reads, switches and health-checks the core's strategy groups. */
@Singleton
class ProxyGroupRepository @Inject constructor(
    private val api: MihomoApiClient,
    private val configManager: MihomoConfigManager,
    private val settings: SettingsStore
) {

    @Volatile
    private var iconsKey: String? = null

    @Volatile
    private var icons: Map<String, String> = emptyMap()

    /** Reads every strategy group and its members from the core. */
    suspend fun loadProxyGroups(): Result<List<ProxyGroupUi>> = runCatching {
        val groupIcons = groupIcons()
        // Provider-backed nodes are only listed under /providers/proxies, not
        // in the top-level map, so merge them before resolving delays.
        val proxies = api.proxies().toMutableMap()
        runCatching {
            api.proxyProviders().values.forEach { provider ->
                provider.proxies.forEach { proxy ->
                    if (proxy.name.isNotBlank()) proxies[proxy.name] = proxy
                }
            }
        }
        proxies.entries
            .filter { (_, entry) -> entry.isGroup }
            .map { (groupName, group) ->
                val memberNames = group.all.orEmpty()
                val nodes = memberNames.map { memberName ->
                    val member = proxies[memberName]
                    ProxyNodeUi(
                        name = memberName,
                        type = member?.type.orEmpty(),
                        delay = member?.latestDelay,
                        selected = memberName == group.now,
                        alive = member?.alive ?: true
                    )
                }
                val current = group.now.orEmpty()
                ProxyGroupUi(
                    name = groupName,
                    type = group.type,
                    current = current,
                    delay = proxies[current]?.latestDelay,
                    nodes = nodes,
                    isSelector = group.type.equals("Selector", ignoreCase = true),
                    icon = groupIcons[groupName]?.takeIf { it.isNotBlank() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    /** Icons declared by the selected profile, cached until the profile changes. */
    private suspend fun groupIcons(): Map<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val profileId = settings.selectedProfileId.first()
                ?: return@runCatching emptyMap<String, String>()
            val profile = configManager.listProfiles().firstOrNull { it.id == profileId }
                ?: return@runCatching emptyMap<String, String>()
            val key = "${profile.id}:${profile.updatedAt}:" +
                "${File(profile.filePath).lastModified()}:${configManager.overrideRevision(profile)}"
            if (key == iconsKey) return@runCatching icons
            val loaded = configManager.proxyGroupIcons(profile)
                ?: return@runCatching emptyMap<String, String>()
            iconsKey = key
            icons = loaded
            loaded
        }.getOrDefault(emptyMap())
    }

    /** Switches the selected node of a Selector group. */
    suspend fun selectNode(group: String, node: String): Result<Unit> = runCatching {
        api.selectProxy(group, node)
    }

    /** Asks the core to health-check one group. */
    suspend fun testGroup(name: String): Result<Unit> = runCatching {
        api.testGroupDelay(name, DELAY_TEST_URL, DELAY_TIMEOUT_MS)
    }

    /** Asks the core to health-check every group concurrently. */
    suspend fun testAllGroups(): Result<Unit> = runCatching {
        val groups = loadProxyGroups().getOrThrow()
        coroutineScope {
            groups.map { group ->
                async {
                    runCatching { api.testGroupDelay(group.name, DELAY_TEST_URL, DELAY_TIMEOUT_MS) }
                }
            }.awaitAll()
        }
        Unit
    }

    private companion object {
        const val DELAY_TEST_URL = "http://cp.cloudflare.com/generate_204"
        const val DELAY_TIMEOUT_MS = 5000
    }
}
