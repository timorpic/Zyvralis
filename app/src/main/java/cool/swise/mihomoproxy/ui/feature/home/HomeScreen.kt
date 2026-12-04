package cool.swise.mihomoproxy.ui.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import cool.swise.mihomoproxy.R
import cool.swise.mihomoproxy.design.component.ScreenScaffold
import cool.swise.mihomoproxy.design.component.SectionCard
import cool.swise.mihomoproxy.design.theme.Dimens

@Composable
fun HomeScreen(
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenScaffold(
        title = "Mihomo Proxy",
        modifier = modifier,
        actions = {
            IconButton(onClick = onNavigateSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.navigation_settings)
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)) {
            Text(
                text = "内核状态将在 Phase 2 接入真实数据",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionCard(title = "连接") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = {},
                        enabled = false
                    ) {
                        Text("VPN 将在 Phase 2 接入")
                    }
                }
            }

            SectionCard(title = "当前配置") {
                Text("暂无配置", style = MaterialTheme.typography.bodyMedium)
            }

            SectionCard(title = "代理模式") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.SmallSpacing),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
                ) {
                    Text("Rule", style = MaterialTheme.typography.labelMedium)
                    Text("Global", style = MaterialTheme.typography.labelMedium)
                    Text("Direct", style = MaterialTheme.typography.labelMedium)
                }
            }

            SectionCard(title = "内核") {
                Text(
                    text = "尚未启动",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
