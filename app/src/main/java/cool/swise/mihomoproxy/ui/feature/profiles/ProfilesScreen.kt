package cool.swise.mihomoproxy.ui.feature.profiles

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cool.swise.mihomoproxy.design.component.ScreenScaffold

@Composable
fun ProfilesScreen(modifier: Modifier = Modifier) {
    ScreenScaffold(title = "配置文件", modifier = modifier) {
        Text("配置管理将在 Phase 4 接入真实文件与订阅")
    }
}
