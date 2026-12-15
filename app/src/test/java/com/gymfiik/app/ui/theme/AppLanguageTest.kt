package com.gymfiik.app.ui.theme

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** Resolução do idioma do app: sistema suportado ou inglês; manual vence. */
class AppLanguageTest {

    @Test
    fun systemLanguageIsUsedWhenSupported() {
        assertEquals("pt-BR", AppLanguage.resolveSystemLocale(Locale.forLanguageTag("pt-BR")).toLanguageTag())
        assertEquals("es", AppLanguage.resolveSystemLocale(Locale.forLanguageTag("es-ES")).toLanguageTag())
        assertEquals("de", AppLanguage.resolveSystemLocale(Locale.GERMAN).toLanguageTag())
        assertEquals("fr", AppLanguage.resolveSystemLocale(Locale.FRENCH).toLanguageTag())
        assertEquals("it", AppLanguage.resolveSystemLocale(Locale.ITALIAN).toLanguageTag())
        assertEquals("ja", AppLanguage.resolveSystemLocale(Locale.JAPANESE).toLanguageTag())
        assertEquals("en", AppLanguage.resolveSystemLocale(Locale.ENGLISH).toLanguageTag())
    }

    @Test
    fun unsupportedSystemLanguageFallsBackToEnglish() {
        assertEquals("en", AppLanguage.resolveSystemLocale(Locale.forLanguageTag("ko-KR")).toLanguageTag())
        assertEquals("en", AppLanguage.resolveSystemLocale(Locale.forLanguageTag("ru-RU")).toLanguageTag())
        assertEquals("en", AppLanguage.resolveSystemLocale(Locale.forLanguageTag("zh-CN")).toLanguageTag())
    }

    @Test
    fun manualChoiceWinsOverSystem() {
        val system = Locale.forLanguageTag("pt-BR")
        assertEquals("en", AppLanguage.effectiveLocale(AppLanguage.ENGLISH, system).toLanguageTag())
        assertEquals("ja", AppLanguage.effectiveLocale(AppLanguage.JAPANESE, system).toLanguageTag())
        assertEquals("pt-BR", AppLanguage.effectiveLocale(AppLanguage.AUTO, system).toLanguageTag())
        assertEquals("en", AppLanguage.effectiveLocale(AppLanguage.AUTO, Locale.forLanguageTag("ko-KR")).toLanguageTag())
    }

    @Test
    fun storageRoundTripDefaultsToAuto() {
        assertEquals(AppLanguage.AUTO, AppLanguage.fromStorage(null))
        assertEquals(AppLanguage.AUTO, AppLanguage.fromStorage("desconhecido"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStorage("es"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromStorage("JA"))
    }
}
