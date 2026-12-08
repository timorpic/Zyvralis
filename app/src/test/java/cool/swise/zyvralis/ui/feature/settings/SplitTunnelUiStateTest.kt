package cool.swise.zyvralis.ui.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitTunnelUiStateTest {

    private val apps = listOf(
        AppItem("com.example.user", "User", selected = true),
        AppItem("com.example.system", "System", selected = true, system = true)
    )

    @Test
    fun hidesSystemAppsByDefault() {
        val state = SplitTunnelUiState(apps = apps, loading = false)
        assertEquals(listOf("com.example.user"), state.visibleApps.map { it.packageName })
        assertEquals(2, state.selectedCount)
    }

    @Test
    fun showsSystemAppsWhenAsked() {
        val state = SplitTunnelUiState(apps = apps, loading = false, showSystem = true)
        assertTrue(state.visibleApps.any { it.packageName == "com.example.system" })
    }
}
