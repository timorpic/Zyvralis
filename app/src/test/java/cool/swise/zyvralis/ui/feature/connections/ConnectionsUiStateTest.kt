package cool.swise.zyvralis.ui.feature.connections

import cool.swise.zyvralis.data.repository.ConnectionUi
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionsUiStateTest {

    private fun connection(
        id: String,
        app: String,
        host: String,
        rule: String = "MATCH",
        chains: List<String> = listOf("Proxy")
    ) = ConnectionUi(
        id = id,
        appName = app,
        packageName = null,
        host = host,
        destinationIp = "1.1.1.1",
        destinationPort = 443,
        sourceIp = "172.19.0.1",
        network = "tcp",
        upload = 0,
        download = 0,
        chains = chains,
        rule = rule,
        rulePayload = "",
        startedAt = 0
    )

    private val items = listOf(
        connection("1", "浏览器", "example.com", "DOMAIN-SUFFIX"),
        connection("2", "聊天", "chat.example.net", "MATCH", listOf("DIRECT"))
    )

    @Test
    fun filtersByQueryAcrossFields() {
        assertEquals(
            listOf("1"),
            ConnectionsUiState(items = items, query = "example.com").visibleItems.map { it.id }
        )
        assertEquals(
            listOf("2"),
            ConnectionsUiState(items = items, query = "聊天").visibleItems.map { it.id }
        )
    }

    @Test
    fun filtersByAppRuleAndChain() {
        assertEquals(
            listOf("2"),
            ConnectionsUiState(items = items, appFilter = "聊天").visibleItems.map { it.id }
        )
        assertEquals(
            listOf("1"),
            ConnectionsUiState(items = items, ruleFilter = "DOMAIN-SUFFIX").visibleItems.map { it.id }
        )
        assertEquals(
            listOf("2"),
            ConnectionsUiState(items = items, chainFilter = "DIRECT").visibleItems.map { it.id }
        )
    }

    @Test
    fun exposesDistinctFilterOptions() {
        val state = ConnectionsUiState(items = items)
        assertEquals(listOf("浏览器", "聊天").sorted(), state.apps)
        assertEquals(listOf("DIRECT", "Proxy"), state.chains)
        assertEquals(listOf("DOMAIN-SUFFIX", "MATCH"), state.rules)
    }
}
