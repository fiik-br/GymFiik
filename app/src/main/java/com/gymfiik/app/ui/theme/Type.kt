package com.gymfiik.app.ui.theme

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
                displaySmall = TextStyle(
                    fontFamily = display,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-1).sp,
                ),
                headlineMedium = TextStyle(
                    fontFamily = display,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    letterSpacing = (-0.5).sp,
                ),
                titleLarge = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                ),
                titleMedium = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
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
                labelLarge = TextStyle(
                    fontFamily = body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                ),
                bodySmall = TextStyle(fontFamily = body, fontSize = 12.sp, lineHeight = 16.sp),
                labelMedium = TextStyle(fontFamily = mono, fontSize = 12.sp, lineHeight = 16.sp),
            )
        }
    }
