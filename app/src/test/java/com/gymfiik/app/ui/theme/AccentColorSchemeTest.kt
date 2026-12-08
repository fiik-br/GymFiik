package com.gymfiik.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentColorSchemeTest {

    @Test
    fun mixColorsBlendsEndpoints() {
        val mixed = mixColors(Color.Black, Color.White, 0.5f)
        assertEquals(0.5f, mixed.red, 0.01f)
        assertEquals(0.5f, mixed.green, 0.01f)
        assertEquals(0.5f, mixed.blue, 0.01f)
    }

    @Test
    fun contentColorForPicksReadableText() {
        // branco sobre fundo escuro tem mais contraste
        assertEquals(Color.White, contentColorFor(Color(0xFF1A1B23)))
        // grafite sobre fundo claro tem mais contraste
        assertEquals(Color(0xFF1A1B23), contentColorFor(Color.White))
    }

    @Test
    fun accentColorSchemeUsesAccentAsPrimary() {
        val base = lightColorScheme()
        val accent = Color(0xFFEE6735)
        val scheme = accentColorScheme(base, accent, dark = false)
        assertEquals(accent, scheme.primary)
        assertEquals(contentColorFor(accent), scheme.onPrimary)
    }

    @Test
    fun accentColorSchemeKeepsContrastOnPrimaryContainer() {
        val base = lightColorScheme()
        val accent = Color(0xFF1A1B23)
        val scheme = accentColorScheme(base, accent, dark = false)
        assertTrue(contrastRatio(scheme.primaryContainer, scheme.onPrimaryContainer) >= 4.5)
    }

    @Test
    fun accentColorSchemeDarkVariantUsesReadablePrimary() {
        val base = lightColorScheme()
        val accent = Color(0xFF1A1B23)
        val scheme = accentColorScheme(base, accent, dark = true)
        assertTrue(contrastRatio(scheme.primary, scheme.onPrimary) >= 4.5)
        assertTrue(contrastRatio(scheme.primaryContainer, scheme.onPrimaryContainer) >= 4.5)
    }

    @Test
    fun everyAccentIsReadableInBothModes() {
        val lightBase = lightColorScheme()
        val darkBase = darkColorScheme()
        AccentOptions.entries.forEach { option ->
            val accent = option.color

            val light = accentColorScheme(lightBase, accent, dark = false)
            assertTrue("${option.label} light primary", contrastRatio(light.primary, light.onPrimary) >= 4.5)
            assertTrue(
                "${option.label} light primaryContainer",
                contrastRatio(light.primaryContainer, light.onPrimaryContainer) >= 4.5,
            )
            assertTrue(
                "${option.label} light secondaryContainer",
                contrastRatio(light.secondaryContainer, light.onSecondaryContainer) >= 4.5,
            )
            assertTrue(
                "${option.label} light secondary",
                contrastRatio(light.secondary, light.onSecondary) >= 4.5,
            )

            val dark = accentColorScheme(darkBase, accent, dark = true)
            assertTrue("${option.label} dark primary", contrastRatio(dark.primary, dark.onPrimary) >= 4.5)
            assertTrue(
                "${option.label} dark primaryContainer",
                contrastRatio(dark.primaryContainer, dark.onPrimaryContainer) >= 4.5,
            )
            assertTrue(
                "${option.label} dark secondaryContainer",
                contrastRatio(dark.secondaryContainer, dark.onSecondaryContainer) >= 4.5,
            )
            assertTrue(
                "${option.label} dark secondary",
                contrastRatio(dark.secondary, dark.onSecondary) >= 4.5,
            )
        }
    }

    @Test
    fun darkAccentIsLightenedForDarkModeButKeptInLightMode() {
        val graphite = AccentOptions.GRAFITE.color
        val light = accentColorScheme(lightColorScheme(), graphite, dark = false)
        val dark = accentColorScheme(darkColorScheme(), graphite, dark = true)

        assertEquals(graphite, light.primary)
        assertTrue(relativeLuminance(dark.primary) > relativeLuminance(graphite))
    }
}
