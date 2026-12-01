package com.gymfiik.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalMonoFontFamily = compositionLocalOf<FontFamily> { FontFamily.Monospace }

@Composable
fun rememberForjaMonoFontFamily(): FontFamily {
    val assets = LocalContext.current.assets
    return remember { FontFamily(Font("fonts/RedHatMono[wght].ttf", assetManager = assets)) }
}

/**
 * Display e headline em Alatsi; título, corpo e rótulos em Instrument Sans;
 * números e selos em Red Hat Mono — os mesmos tokens do mockup HTML.
 */
@get:Composable
val GymFiikTypography: Typography
    get() {
        val assets = LocalContext.current.assets
        val display = remember {
            FontFamily(Font("fonts/Alatsi-Regular.ttf", assetManager = assets))
        }
        val body = remember {
            FontFamily(
                Font("fonts/InstrumentSans[wdth,wght].ttf", assetManager = assets, weight = FontWeight.Normal),
                Font("fonts/InstrumentSans[wdth,wght].ttf", assetManager = assets, weight = FontWeight.Bold),
            )
        }
        val mono = remember {
            FontFamily(Font("fonts/RedHatMono[wght].ttf", assetManager = assets))
        }
        return remember(display, body, mono) {
            Typography(
                displayLarge = TextStyle(
                    fontFamily = display,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = (-0.5).sp,
                ),
                displayMedium = TextStyle(
                    fontFamily = display,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.25).sp,
                ),
                displaySmall = TextStyle(
                    fontFamily = display,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-1).sp,
                ),
                headlineLarge = TextStyle(
                    fontFamily = display,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    letterSpacing = (-0.25).sp,
                ),
                headlineMedium = TextStyle(
                    fontFamily = display,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    letterSpacing = (-0.2).sp,
                ),
                headlineSmall = TextStyle(
                    fontFamily = display,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                ),
                titleLarge = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                ),
                titleMedium = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                ),
                titleSmall = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                bodyLarge = TextStyle(
                    fontFamily = body,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                ),
                bodyMedium = TextStyle(
                    fontFamily = body,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                bodySmall = TextStyle(
                    fontFamily = body,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.1.sp,
                ),
                labelLarge = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    letterSpacing = 0.1.sp,
                ),
                labelMedium = TextStyle(
                    fontFamily = mono,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                ),
                labelSmall = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.3.sp,
                ),
            )
        }
    }

/** Número grande em Red Hat Mono (`mono-lg` do design). */
@Composable
fun gymFiikMonoLarge(): TextStyle = MaterialTheme.typography.labelLarge.copy(
    fontFamily = LocalMonoFontFamily.current,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.5).sp,
)

/** Número médio em Red Hat Mono (`mono-md` do design). */
@Composable
fun gymFiikMonoMedium(): TextStyle = MaterialTheme.typography.labelLarge.copy(
    fontFamily = LocalMonoFontFamily.current,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.2).sp,
)
