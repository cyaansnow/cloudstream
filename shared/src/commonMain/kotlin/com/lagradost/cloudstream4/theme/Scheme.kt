package com.lagradost.cloudstream4.theme

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Maps to the XML custom attrs declared in attrs.xml:
 * TODO: Remove this comment when we migrate fully
 *  and attrs.xml will no longer be used at all.
 *
 * | XML ?attr                | Here               |
 * |--------------------------|--------------------|
 * | primaryBlackBackground   | [background]       |
 * | primaryGrayBackground    | [surfaceVariant]   |
 * | iconGrayBackground       | [surface]          |
 * | boxItemBackground        | [surfaceContainer] |
 * | textColor                | [onBackground]     |
 * | grayTextColor            | [onSurfaceVariant] |
 * | iconColor                | [icon]             |
 * | colorPrimary             | [primary]          |
 * | colorOngoing             | [ongoing]          |
 *
 * All fields are [MutableState] so Compose recomposes automatically
 * if the scheme is swapped at runtime (e.g. user changes theme without restart).
 */
@Stable
class CloudStreamColorScheme(
    background: Color,
    surfaceVariant: Color,
    surface: Color,
    surfaceContainer: Color,
    onBackground: Color,
    onSurfaceVariant: Color,
    icon: Color,
    primary: Color,
    ongoing: Color,
    isLight: Boolean,
    elevatedSurface: Color = surfaceVariant,
    border: Color = onBackground.copy(alpha = 0.10f),
    borderFocused: Color = onBackground,
    disabledText: Color = onBackground.copy(alpha = 0.38f),
    success: Color = CloudStreamPalette.Success,
    error: Color = CloudStreamPalette.Error,
    warning: Color = CloudStreamPalette.Warning,
    info: Color = CloudStreamPalette.Info,
    scrim: Color = CloudStreamPalette.Scrim,
    playerScrim: Color = CloudStreamPalette.PlayerScrim,
    glassSurface: Color = surfaceVariant.copy(alpha = 0.84f),
    glassBorderTop: Color = onBackground.copy(alpha = 0.16f),
    glassBorderBottom: Color = onBackground.copy(alpha = 0.04f),
) {
    /** primaryBlackBackground */
    var background by mutableStateOf(background)

    /** primaryGrayBackground */
    var surfaceVariant by mutableStateOf(surfaceVariant)

    /** iconGrayBackground */
    var surface by mutableStateOf(surface)

    /** boxItemBackground */
    var surfaceContainer by mutableStateOf(surfaceContainer)

    /** textColor */
    var onBackground by mutableStateOf(onBackground)

    /** grayTextColor */
    var onSurfaceVariant by mutableStateOf(onSurfaceVariant)

    /** iconColor */
    var icon by mutableStateOf(icon)

    /** colorPrimary */
    var primary by mutableStateOf(primary)

    /** colorOngoing */
    var ongoing by mutableStateOf(ongoing)
    var isLight by mutableStateOf(isLight)

    /** Interactive hover/focus surface (Level 4) */
    var elevatedSurface by mutableStateOf(elevatedSurface)

    /** Subtle 1dp hairline divider/border (essential in AMOLED) */
    var border by mutableStateOf(border)

    /** High-contrast focus border (TV / D-pad) */
    var borderFocused by mutableStateOf(borderFocused)

    /** Muted/disabled text */
    var disabledText by mutableStateOf(disabledText)

    var success by mutableStateOf(success)
    var error by mutableStateOf(error)
    var warning by mutableStateOf(warning)
    var info by mutableStateOf(info)
    var scrim by mutableStateOf(scrim)
    var playerScrim by mutableStateOf(playerScrim)
    var glassSurface by mutableStateOf(glassSurface)
    var glassBorderTop by mutableStateOf(glassBorderTop)
    var glassBorderBottom by mutableStateOf(glassBorderBottom)

    fun copy(
        background: Color = this.background,
        surfaceVariant: Color = this.surfaceVariant,
        surface: Color = this.surface,
        surfaceContainer: Color = this.surfaceContainer,
        onBackground: Color = this.onBackground,
        onSurfaceVariant: Color = this.onSurfaceVariant,
        icon: Color = this.icon,
        primary: Color = this.primary,
        ongoing: Color = this.ongoing,
        isLight: Boolean = this.isLight,
        elevatedSurface: Color = this.elevatedSurface,
        border: Color = this.border,
        borderFocused: Color = this.borderFocused,
        disabledText: Color = this.disabledText,
        success: Color = this.success,
        error: Color = this.error,
        warning: Color = this.warning,
        info: Color = this.info,
        scrim: Color = this.scrim,
        playerScrim: Color = this.playerScrim,
        glassSurface: Color = this.glassSurface,
        glassBorderTop: Color = this.glassBorderTop,
        glassBorderBottom: Color = this.glassBorderBottom,
    ) = CloudStreamColorScheme(
        background, surfaceVariant, surface, surfaceContainer,
        onBackground, onSurfaceVariant, icon, primary, ongoing, isLight,
        elevatedSurface, border, borderFocused, disabledText,
        success, error, warning, info, scrim, playerScrim,
        glassSurface, glassBorderTop, glassBorderBottom,
    )
}

internal fun darkScheme() = CloudStreamColorScheme(
    background = CloudStreamPalette.DarkBlackBg,
    surfaceVariant = CloudStreamPalette.DarkPrimaryGrayBg,
    surface = CloudStreamPalette.DarkIconGrayBg,
    surfaceContainer = CloudStreamPalette.DarkBoxItemBg,
    onBackground = CloudStreamPalette.DarkText,
    onSurfaceVariant = CloudStreamPalette.DarkGrayText,
    icon = CloudStreamPalette.DarkIcon,
    primary = CloudStreamPalette.Primary,
    ongoing = CloudStreamPalette.Ongoing,
    isLight = false,
    elevatedSurface = CloudStreamPalette.DarkElevatedSurface,
)

internal fun amoledScheme() = darkScheme().copy(
    background = CloudStreamPalette.AmoledBlack,
    surface = CloudStreamPalette.AmoledBlack,
    surfaceVariant = CloudStreamPalette.AmoledBlack,
    surfaceContainer = CloudStreamPalette.AmoledBlack,
    elevatedSurface = CloudStreamPalette.AmoledElevatedSurface,
    border = CloudStreamPalette.DarkText.copy(alpha = 0.14f),
)

internal fun amoledLightScheme() = amoledScheme().copy(
    surfaceVariant = CloudStreamPalette.AmoledNearBlack,
)

internal fun lightScheme() = CloudStreamColorScheme(
    background = CloudStreamPalette.LightBlackBg,
    surfaceVariant = CloudStreamPalette.LightPrimaryGrayBg,
    surface = CloudStreamPalette.LightIconGrayBg,
    surfaceContainer = CloudStreamPalette.LightBoxItemBg,
    onBackground = CloudStreamPalette.LightText,
    onSurfaceVariant = CloudStreamPalette.LightGrayText,
    icon = CloudStreamPalette.LightIcon,
    primary = CloudStreamPalette.Primary,
    ongoing = CloudStreamPalette.Ongoing,
    isLight = true,
)

internal fun draculaScheme() = CloudStreamColorScheme(
    background = CloudStreamPalette.DraculaBlackBg,
    surfaceVariant = CloudStreamPalette.DraculaPrimaryGrayBg,
    surface = CloudStreamPalette.DraculaIconGrayBg,
    surfaceContainer = CloudStreamPalette.DraculaBoxItemBg,
    onBackground = CloudStreamPalette.DraculaText,
    onSurfaceVariant = CloudStreamPalette.DraculaGrayText,
    icon = CloudStreamPalette.DraculaIcon,
    primary = CloudStreamPalette.Primary,
    ongoing = CloudStreamPalette.Ongoing,
    isLight = false,
)

internal fun lavenderScheme() = CloudStreamColorScheme(
    background = CloudStreamPalette.LavenderBlackBg,
    surfaceVariant = CloudStreamPalette.LavenderPrimaryGrayBg,
    surface = CloudStreamPalette.LavenderIconGrayBg,
    surfaceContainer = CloudStreamPalette.LavenderBoxItemBg,
    onBackground = CloudStreamPalette.LavenderText,
    onSurfaceVariant = CloudStreamPalette.LavenderGrayText,
    icon = CloudStreamPalette.LavenderIcon,
    primary = CloudStreamPalette.Primary,
    ongoing = CloudStreamPalette.Ongoing,
    isLight = true,
)

internal fun silentBlueScheme() = CloudStreamColorScheme(
    background = CloudStreamPalette.SilentBlueBlackBg,
    surfaceVariant = CloudStreamPalette.SilentBluePrimaryGrayBg,
    surface = CloudStreamPalette.SilentBlueIconGrayBg,
    surfaceContainer = CloudStreamPalette.SilentBlueBoxItemBg,
    onBackground = CloudStreamPalette.SilentBlueText,
    onSurfaceVariant = CloudStreamPalette.SilentBlueGrayText,
    icon = CloudStreamPalette.SilentBlueIcon,
    primary = CloudStreamPalette.Primary,
    ongoing = CloudStreamPalette.Ongoing,
    isLight = false,
)