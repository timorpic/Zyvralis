package cool.swise.zyvralis.ui.common

import cool.swise.zyvralis.design.theme.NativeTokens

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ICON_SIZE_DP = 32

private val iconCache = LruCache<String, ImageBitmap>(64)

/** App icon resolved off the main thread, with a letter fallback. */
@Composable
fun AppIcon(packageName: String?, appName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(
        initialValue = packageName?.let { iconCache.get(it) },
        key1 = packageName
    ) {
        if (value == null && packageName != null) {
            value = withContext(Dispatchers.IO) { loadIcon(context, packageName) }
        }
    }
    val shape = RoundedCornerShape(NativeTokens.Radius.ribbon)

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = null,
            modifier = modifier
                .size(ICON_SIZE_DP.dp)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(ICON_SIZE_DP.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

private fun loadIcon(context: Context, packageName: String): ImageBitmap? {
    iconCache.get(packageName)?.let { return it }
    val bitmap = runCatching {
        context.packageManager.getApplicationIcon(packageName)
            .toBitmap(ICON_SIZE_DP * 3, ICON_SIZE_DP * 3)
            .asImageBitmap()
    }.getOrNull()
    if (bitmap != null) {
        iconCache.put(packageName, bitmap)
    }
    return bitmap
}
