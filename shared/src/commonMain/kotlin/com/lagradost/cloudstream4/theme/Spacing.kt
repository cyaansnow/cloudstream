package com.lagradost.cloudstream4.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Design-system 4dp spacing scale and Phone/TV layout margins.
 */
@Immutable
data class CloudStreamSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    val phoneScreenHorizontal: Dp = 16.dp,
    val tabletScreenHorizontal: Dp = 24.dp,
    val tvOverscanHorizontal: Dp = 48.dp,
    val tvOverscanVertical: Dp = 27.dp,
    val phoneGridGutter: Dp = 8.dp,
    val tvGridGutter: Dp = 16.dp,
    val phoneRowGap: Dp = 20.dp,
    val tvRowGap: Dp = 28.dp,
    val phoneCardGap: Dp = 12.dp,
    val tvCardGap: Dp = 16.dp,
) {
    fun screenHorizontal(isTv: Boolean): Dp =
        if (isTv) tvOverscanHorizontal else phoneScreenHorizontal

    fun gridGutter(isTv: Boolean): Dp =
        if (isTv) tvGridGutter else phoneGridGutter

    fun rowGap(isTv: Boolean): Dp =
        if (isTv) tvRowGap else phoneRowGap

    fun cardGap(isTv: Boolean): Dp =
        if (isTv) tvCardGap else phoneCardGap
}

val CloudStreamSpacing = CloudStreamSpacingTokens()
