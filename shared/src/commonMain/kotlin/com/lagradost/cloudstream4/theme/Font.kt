package com.lagradost.cloudstream4.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lagradost.cloudstream4.generated.resources.Res
import com.lagradost.cloudstream4.generated.resources.productsans_black
import com.lagradost.cloudstream4.generated.resources.productsans_blackitalic
import com.lagradost.cloudstream4.generated.resources.productsans_bold
import com.lagradost.cloudstream4.generated.resources.productsans_bolditalic
import com.lagradost.cloudstream4.generated.resources.productsans_italic
import com.lagradost.cloudstream4.generated.resources.productsans_light
import com.lagradost.cloudstream4.generated.resources.productsans_lightitalic
import com.lagradost.cloudstream4.generated.resources.productsans_medium
import com.lagradost.cloudstream4.generated.resources.productsans_mediumitalic
import com.lagradost.cloudstream4.generated.resources.productsans_regular
import com.lagradost.cloudstream4.generated.resources.productsans_thin
import com.lagradost.cloudstream4.generated.resources.productsans_thinitalic
import org.jetbrains.compose.resources.Font

object AppFont {
    val googleSans @Composable get() = FontFamily(
        Font(Res.font.productsans_thin, weight = FontWeight.W100, style = FontStyle.Normal),
        Font(Res.font.productsans_thinitalic, weight = FontWeight.W100, style = FontStyle.Italic),

        Font(Res.font.productsans_light, weight = FontWeight.W300, style = FontStyle.Normal),
        Font(Res.font.productsans_lightitalic, weight = FontWeight.W300, style = FontStyle.Italic),

        Font(Res.font.productsans_regular, weight = FontWeight.W400, style = FontStyle.Normal),
        Font(Res.font.productsans_italic, weight = FontWeight.W400, style = FontStyle.Italic),

        Font(Res.font.productsans_medium, weight = FontWeight.W500, style = FontStyle.Normal),
        Font(Res.font.productsans_mediumitalic, weight = FontWeight.W500, style = FontStyle.Italic),

        Font(Res.font.productsans_bold, weight = FontWeight.W700, style = FontStyle.Normal),
        Font(Res.font.productsans_bolditalic, weight = FontWeight.W700, style = FontStyle.Italic),

        Font(Res.font.productsans_black, weight = FontWeight.W900, style = FontStyle.Normal),
        Font(Res.font.productsans_blackitalic, weight = FontWeight.W900, style = FontStyle.Italic))

    private val defaultTypography = Typography()

    val typography @Composable get() = typography(isTv = LocalIsTv.current)

    @Composable
    fun typography(isTv: Boolean): Typography = googleSans.let { fontFamily ->
        Typography(
            displayLarge = defaultTypography.displayLarge.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTv) 40.sp else 32.sp,
                lineHeight = if (isTv) 46.sp else 38.sp,
                letterSpacing = (-0.5).sp,
            ),
            displayMedium = defaultTypography.displayMedium.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTv) 34.sp else 28.sp,
                lineHeight = if (isTv) 40.sp else 34.sp,
                letterSpacing = (-0.25).sp,
            ),
            displaySmall = defaultTypography.displaySmall.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isTv) 28.sp else 24.sp,
                lineHeight = if (isTv) 34.sp else 30.sp,
                letterSpacing = 0.sp,
            ),
            headlineLarge = defaultTypography.headlineLarge.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTv) 26.sp else 22.sp,
                lineHeight = if (isTv) 32.sp else 28.sp,
                letterSpacing = 0.sp,
            ),
            headlineMedium = defaultTypography.headlineMedium.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isTv) 22.sp else 20.sp,
                lineHeight = if (isTv) 28.sp else 26.sp,
                letterSpacing = 0.sp,
            ),
            headlineSmall = defaultTypography.headlineSmall.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 20.sp else 18.sp,
                lineHeight = if (isTv) 26.sp else 24.sp,
                letterSpacing = 0.sp,
            ),
            titleLarge = defaultTypography.titleLarge.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 19.sp else 17.sp,
                lineHeight = if (isTv) 25.sp else 22.sp,
                letterSpacing = 0.sp,
            ),
            titleMedium = defaultTypography.titleMedium.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 17.sp else 15.sp,
                lineHeight = if (isTv) 22.sp else 20.sp,
                letterSpacing = 0.1.sp,
            ),
            titleSmall = defaultTypography.titleSmall.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 15.sp else 13.sp,
                lineHeight = if (isTv) 20.sp else 18.sp,
                letterSpacing = 0.1.sp,
            ),
            bodyLarge = defaultTypography.bodyLarge.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = if (isTv) 17.sp else 15.sp,
                lineHeight = if (isTv) 24.sp else 22.sp,
                letterSpacing = 0.15.sp,
            ),
            bodyMedium = defaultTypography.bodyMedium.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = if (isTv) 15.sp else 14.sp,
                lineHeight = if (isTv) 21.sp else 20.sp,
                letterSpacing = 0.2.sp,
            ),
            bodySmall = defaultTypography.bodySmall.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = if (isTv) 13.sp else 12.sp,
                lineHeight = if (isTv) 18.sp else 16.sp,
                letterSpacing = 0.25.sp,
            ),
            labelLarge = defaultTypography.labelLarge.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 15.sp else 14.sp,
                lineHeight = if (isTv) 20.sp else 18.sp,
                letterSpacing = 0.1.sp,
            ),
            labelMedium = defaultTypography.labelMedium.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isTv) 13.sp else 12.sp,
                lineHeight = if (isTv) 17.sp else 16.sp,
                letterSpacing = 0.3.sp,
            ),
            labelSmall = defaultTypography.labelSmall.copy(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTv) 11.sp else 10.sp,
                lineHeight = if (isTv) 14.sp else 13.sp,
                letterSpacing = 0.5.sp,
            ),
        )
    }
}

/** Applies tabular numerals (`tnum`) for player timestamps, episode numbers, and sizes. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

