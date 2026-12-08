package cool.swise.zyvralis.design.theme

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier

/** Lifts snackbars above the floating navigation bar and the system nav inset. */
fun Modifier.snackbarAboveFloatingBar(): Modifier =
    padding(bottom = NativeTokens.Space.floatingBarInset).navigationBarsPadding()
