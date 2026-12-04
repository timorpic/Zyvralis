package cool.swise.mihomoproxy.ui.feature.connections

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cool.swise.mihomoproxy.design.component.ScreenScaffold

@Composable
fun ConnectionsScreen(modifier: Modifier = Modifier) {
    ScreenScaffold(title = "连接", modifier = modifier) {
        Text("实时连接将在 Phase 5 接入 Mihomo Connections API")
    }
}
