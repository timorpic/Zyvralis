package cool.swise.zyvralis.design.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/** Air corners: 8 for ribbons, 16 for tiles, 26 for panels, 28 for heroes. */
val Shapes = Shapes(
    small = RoundedCornerShape(AirTokens.Radius.ribbon),
    medium = RoundedCornerShape(AirTokens.Radius.tile),
    large = RoundedCornerShape(AirTokens.Radius.panel),
    extraLarge = RoundedCornerShape(AirTokens.Radius.hero)
)
