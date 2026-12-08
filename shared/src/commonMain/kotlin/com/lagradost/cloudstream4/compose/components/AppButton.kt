package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

enum class AppButtonStyle {
    Primary,
    Secondary,
    Accent,
    Text,
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Primary,
    enabled: Boolean = true,
    shape: Shape = CloudStreamTheme.shapes.pill,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    val height = when (style) {
        AppButtonStyle.Text -> if (isTv) 44.dp else 40.dp
        else -> if (isTv) 48.dp else 44.dp
    }

    val horizontalPadding = when (style) {
        AppButtonStyle.Primary, AppButtonStyle.Accent -> if (isTv) spacing.xl else spacing.lg
        AppButtonStyle.Secondary -> if (isTv) spacing.lg else spacing.md
        AppButtonStyle.Text -> if (isTv) spacing.md else spacing.sm
    }

    val focusModifier = Modifier.tvFocus(
        shape = shape,
        focusedScale = if (isTv) 1.03f else 1.01f,
    )

    if (style == AppButtonStyle.Text) {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 0.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = colors.onBackground,
                disabledContentColor = colors.disabledText,
            ),
            modifier = modifier.height(height).then(focusModifier),
        ) {
            AppButtonContent(text = text, leadingIcon = leadingIcon)
        }
        return
    }

    val containerColor: Color
    val contentColor: Color
    val border: BorderStroke?

    when (style) {
        AppButtonStyle.Primary -> {
            containerColor = colors.onBackground
            contentColor = colors.background
            border = null
        }

        AppButtonStyle.Secondary -> {
            containerColor = colors.surfaceVariant
            contentColor = colors.onBackground
            border = BorderStroke(1.dp, colors.border)
        }

        AppButtonStyle.Accent -> {
            containerColor = colors.primary
            contentColor = Color.White
            border = null
        }

        AppButtonStyle.Text -> error("Handled above")
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        border = border,
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = colors.surfaceContainer,
            disabledContentColor = colors.disabledText,
        ),
        modifier = modifier.height(height).then(focusModifier),
    ) {
        AppButtonContent(text = text, leadingIcon = leadingIcon)
    }
}

@Composable
private fun AppButtonContent(
    text: String,
    leadingIcon: (@Composable () -> Unit)?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(CloudStreamTheme.spacing.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Color.Transparent,
    contentColor: Color = CloudStreamTheme.colors.onBackground,
    content: @Composable () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val size = if (isTv) 48.dp else 44.dp
    val shape = CloudStreamTheme.shapes.pill

    IconButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContentColor = CloudStreamTheme.colors.disabledText,
        ),
        modifier = modifier
            .size(size)
            .tvFocus(
                shape = shape,
                focusedScale = if (isTv) 1.03f else 1.01f,
            ),
        content = content,
    )
}
