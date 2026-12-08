package com.mihon.presentation.settings.widget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Composable
fun PreferenceGroupHeader(title: String) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing
    val colors = CloudStreamTheme.colors

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal(isTv) + spacing.xxs,
                end = spacing.screenHorizontal(isTv),
                top = spacing.lg,
                bottom = spacing.xs,
            ),
    ) {
        Text(
            text = title,
            color = colors.primary,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}
