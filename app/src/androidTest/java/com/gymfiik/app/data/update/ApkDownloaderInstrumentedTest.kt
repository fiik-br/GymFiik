package com.gymfiik.app.data.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gymfiik.app.BuildConfig
import java.io.File
import java.io.IOException
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** O próprio APK instalado passa na conferência pacote/versão/assinatura. */
@RunWith(AndroidJUnit4::class)
class ApkDownloaderInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun installedApkPassesValidation() {
        ApkDownloader(context).validateDownloadedApk(
            file = File(context.packageCodePath),
            expectedVersionName = BuildConfig.VERSION_NAME,
            requireNewer = false,
        )
    }

    @Test
    fun wrongExpectedVersionIsRejected() {
        assertThrows(IOException::class.java) {
            ApkDownloader(context).validateDownloadedApk(
                file = File(context.packageCodePath),
                expectedVersionName = "9.9.9",
                requireNewer = false,
            )
        }
    }
}
