package com.lagradost.cloudstream4.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/**
 * Design-system shape tokens for CloudStream (Phone & Android TV).
 */
@Immutable
data class CloudStreamShapeTokens(
    val card: CornerBasedShape = RoundedCornerShape(16.dp),
    val sheet: CornerBasedShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val squircle: CornerBasedShape = RoundedCornerShape(14.dp),
    val posterCard: CornerBasedShape = RoundedCornerShape(10.dp),
    val posterCardTv: CornerBasedShape = RoundedCornerShape(12.dp),
    val landscapeCard: CornerBasedShape = RoundedCornerShape(10.dp),
    val landscapeCardTv: CornerBasedShape = RoundedCornerShape(12.dp),
    val heroCard: CornerBasedShape = RoundedCornerShape(16.dp),
    val button: CornerBasedShape = RoundedCornerShape(10.dp),
    val pill: CornerBasedShape = CircleShape,
    val chip: CornerBasedShape = RoundedCornerShape(8.dp),
    val badge: CornerBasedShape = RoundedCornerShape(4.dp),
    val searchBar: CornerBasedShape = RoundedCornerShape(12.dp),
    val dialog: CornerBasedShape = RoundedCornerShape(20.dp),
    val bottomSheet: CornerBasedShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
) {
    fun cardFor(isTv: Boolean): CornerBasedShape = if (isTv) posterCardTv else posterCard

    fun toMaterial3Shapes(isTv: Boolean = false): Shapes = Shapes(
        extraSmall = badge,
        small = chip,
        medium = if (isTv) posterCardTv else posterCard,
        large = heroCard,
        extraLarge = bottomSheet,
    )
}

val CloudStreamShapes = CloudStreamShapeTokens()
