package com.ariexpense.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AriExpenseShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object ExpressiveRadii {
    val HeroCard = 28.dp
    val Card = 24.dp
    val GridTile = 20.dp
    val Fab = 18.dp
    val Button = 20.dp
    val Pill = 999.dp
}
