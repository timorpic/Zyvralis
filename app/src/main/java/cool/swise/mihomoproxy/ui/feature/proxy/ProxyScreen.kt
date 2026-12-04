package cool.swise.mihomoproxy.ui.feature.proxy

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cool.swise.mihomoproxy.design.component.ScreenScaffold

@Composable
fun ProxyScreen(modifier: Modifier = Modifier) {
    ScreenScaffold(title = "代理", modifier = modifier) {
        Text("策略组与节点管理将在 Phase 3 接入真实内核数据")
    }
}
