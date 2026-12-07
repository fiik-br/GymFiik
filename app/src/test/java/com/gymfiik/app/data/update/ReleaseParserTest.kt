package com.gymfiik.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parser da API de releases do GitHub: asset certo, versão e notas. */
class ReleaseParserTest {

    private fun releaseJson(
        tag: String = "v0.1.9",
        draft: Boolean = false,
        prerelease: Boolean = false,
        body: String = "## Novidades\n- **Cronômetro**\nCorreção `x`",
        assets: String = """
            {"name":"GymFiik-0.1.9-releaseTest.apk","browser_download_url":"https://example/test.apk","size":10},
            {"name":"GymFiik-0.1.9-release.apk","browser_download_url":"https://example/app.apk","size":12345}
        """.trimIndent(),
    ): String = """
        {"tag_name":"$tag","draft":$draft,"prerelease":$prerelease,
         "html_url":"https://github.com/fiik-br/GymFiik/releases/tag/$tag",
         "body":"${body.replace("\"", "\\\"").replace("\n", "\\n")}",
         "assets":[$assets]}
    """.trimIndent()

    @Test
    fun picksReleaseApkAndKeepsNotesAndSize() {
        val release = ReleaseParser.parseLatest(releaseJson())

        assertEquals("0.1.9", release?.versionName)
        assertEquals("https://example/app.apk", release?.downloadUrl)
        assertEquals(12345L, release?.sizeBytes)
        assertTrue(release!!.htmlUrl.endsWith("/tag/v0.1.9"))
    }

    @Test
    fun ignoresDraftsAndPrereleases() {
        assertNull(ReleaseParser.parseLatest(releaseJson(draft = true)))
        assertNull(ReleaseParser.parseLatest(releaseJson(prerelease = true)))
    }

    @Test
    fun malformedPayloadsReturnNull() {
        assertNull(ReleaseParser.parseLatest("não é json"))
        assertNull(ReleaseParser.parseLatest("""{"tag_name":"v0.1.9","assets":[]}"""))
        assertNull(ReleaseParser.parseLatest(releaseJson(tag = "")))
    }

    @Test
    fun newerVersionComparison() {
        assertTrue(ReleaseParser.isNewerVersion("v0.1.9", "0.1.8"))
        assertTrue(ReleaseParser.isNewerVersion("0.2.0", "0.1.99"))
        assertTrue(!ReleaseParser.isNewerVersion("0.1.8", "0.1.8"))
        assertTrue(!ReleaseParser.isNewerVersion("v0.1.8-rc.1", "0.1.8"))
        assertTrue(ReleaseParser.isNewerVersion("0.1.10", "0.1.9"))
    }

    @Test
    fun notesAreCleanedForDisplay() {
        assertEquals(
            "Novidades\nCronômetro\nCorreção x",
            ReleaseParser.cleanReleaseNotes("## Novidades\n- **Cronômetro**\nCorreção `x`"),
        )
        assertEquals("Sem notas nesta versão.", ReleaseParser.cleanReleaseNotes("   "))
    }
}
