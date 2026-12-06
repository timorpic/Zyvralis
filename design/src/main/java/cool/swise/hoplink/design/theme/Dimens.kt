package cool.swise.hoplink.design.theme

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

object Dimens {
    val ScreenPadding = 16.dp
    val SectionSpacing = 14.dp
    val ItemSpacing = 14.dp
    val SmallSpacing = 8.dp
    val CardPadding = 18.dp
    /** Tighter padding for content-driven list cards (profiles, providers, groups). */
    val ListCardPadding = 14.dp
    /** Vertical padding shared by every list row. */
    val RowSpacing = 12.dp
    /** Compact row height for dense lists. */
    val ListRowSpacing = 10.dp

    /** Bottom inset for scroll content under the floating navigation bar. */
    val FloatingBarContentPadding = 100.dp

    /** Top inset for scroll content under the pinned home header. */
    val HeaderContentPadding = 84.dp
}

/** Lifts snackbars above the floating navigation bar and the system nav inset. */
fun Modifier.snackbarAboveFloatingBar(): Modifier =
    padding(bottom = Dimens.FloatingBarContentPadding).navigationBarsPadding()
