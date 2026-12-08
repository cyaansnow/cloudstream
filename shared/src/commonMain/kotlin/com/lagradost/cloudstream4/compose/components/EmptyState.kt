package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.generated.resources.Res
import com.lagradost.cloudstream4.generated.resources.info
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import org.jetbrains.compose.resources.painterResource

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = {
        Icon(
            painter = painterResource(Res.drawable.info),
            contentDescription = null,
            tint = CloudStreamTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
    },
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenHorizontal(isTv), vertical = spacing.xxxl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.height(spacing.md))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(spacing.lg))
                AppButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    style = AppButtonStyle.Secondary,
                )
            }
        }
    }
}
