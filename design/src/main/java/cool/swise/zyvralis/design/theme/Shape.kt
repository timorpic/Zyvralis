package cool.swise.zyvralis.design.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/** Native corners: 8 for ribbons, 24 for tiles, 26 for panels, 28 for heroes. */
val Shapes = Shapes(
    small = RoundedCornerShape(NativeTokens.Radius.ribbon),
    medium = RoundedCornerShape(NativeTokens.Radius.tile),
    large = RoundedCornerShape(NativeTokens.Radius.panel),
    extraLarge = RoundedCornerShape(NativeTokens.Radius.hero)
)
