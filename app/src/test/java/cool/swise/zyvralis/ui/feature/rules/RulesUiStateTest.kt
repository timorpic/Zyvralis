package cool.swise.zyvralis.ui.feature.rules

import cool.swise.zyvralis.data.repository.RuleUi
import org.junit.Assert.assertEquals
import org.junit.Test

class RulesUiStateTest {

    private fun rule(
        index: Int,
        type: String,
        payload: String,
        proxy: String = "DIRECT",
        hitCount: Long = 0
    ) = RuleUi(index, type, payload, proxy, hitCount, disabled = false)

    private val rules = listOf(
        rule(0, "DOMAIN-SUFFIX", "google.com", "Proxy"),
        rule(1, "IP-CIDR", "10.0.0.0/8", "DIRECT"),
        rule(2, "MATCH", "", "Proxy")
    )

    @Test
    fun filtersByTypeCaseInsensitively() {
        val state = RulesUiState(rules = rules, type = "domain-suffix")
        assertEquals(listOf(0), state.visibleRules.map { it.index })
    }

    @Test
    fun searchesPayloadProxyAndType() {
        assertEquals(listOf(1), RulesUiState(rules = rules, query = "10.0.0").visibleRules.map { it.index })
        assertEquals(listOf(2), RulesUiState(rules = rules, query = "match").visibleRules.map { it.index })
        assertEquals(
            listOf(0, 2),
            RulesUiState(rules = rules, query = "proxy").visibleRules.map { it.index }
        )
    }

    @Test
    fun combinesSearchAndTypeFilter() {
        val state = RulesUiState(rules = rules, query = "proxy", type = "MATCH")
        assertEquals(listOf(2), state.visibleRules.map { it.index })
    }

    @Test
    fun typesFollowKnownOrderThenUnknown() {
        val state = RulesUiState(
            rules = rules + rule(3, "SRC-PORT", "443", "DIRECT")
        )
        assertEquals(listOf("DOMAIN-SUFFIX", "IP-CIDR", "MATCH", "SRC-PORT"), state.types)
    }
}
