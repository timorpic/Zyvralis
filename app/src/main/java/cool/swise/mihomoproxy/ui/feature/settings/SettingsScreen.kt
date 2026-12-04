package cool.swise.mihomoproxy.ui.feature.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cool.swise.mihomoproxy.design.component.ScreenScaffold

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    ScreenScaffold(title = "设置", modifier = modifier) {
        Text("系统、DNS 与内核设置将在后续阶段实现")
    }
}
