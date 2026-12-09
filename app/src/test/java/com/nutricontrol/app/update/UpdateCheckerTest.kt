package com.nutricontrol.app.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `una version publicada mas alta cuenta como nueva`() {
        assertThat(UpdateChecker.isNewer("1.2.0", "1.2.1")).isTrue()
        assertThat(UpdateChecker.isNewer("1.2.0", "v1.3.0")).isTrue()
        assertThat(UpdateChecker.isNewer("1.9.0", "1.10.0")).isTrue()
    }

    @Test
    fun `la misma version no cuenta como nueva`() {
        assertThat(UpdateChecker.isNewer("1.2.0", "1.2.0")).isFalse()
        assertThat(UpdateChecker.isNewer("1.2.0", "V-1.2.0")).isFalse()
        assertThat(UpdateChecker.isNewer("1.2", "1.2.0")).isFalse()
    }

    @Test
    fun `una version publicada mas baja no cuenta como nueva`() {
        assertThat(UpdateChecker.isNewer("1.2.0", "1.1.0")).isFalse()
        assertThat(UpdateChecker.isNewer("1.2.0", "1.1")).isFalse()
    }

    @Test
    fun `una etiqueta sin numeros nunca es mas nueva`() {
        assertThat(UpdateChecker.isNewer("1.2.0", "")).isFalse()
        assertThat(UpdateChecker.isNewer("1.2.0", "ultima")).isFalse()
    }

    @Test
    fun `lee etiqueta y pagina del release`() {
        val body = """
            {"url":"https://api.github.com/x","tag_name":"v1.3.0","name":"1.3.0",
             "html_url":"https://github.com/LCJ355/NutriControl/releases/tag/v1.3.0"}
        """.trimIndent()

        assertThat(UpdateChecker.jsonString(body, "tag_name")).isEqualTo("v1.3.0")
        assertThat(UpdateChecker.jsonString(body, "html_url"))
            .isEqualTo("https://github.com/LCJ355/NutriControl/releases/tag/v1.3.0")
        assertThat(UpdateChecker.jsonString(body, "no_existe")).isNull()
    }

    @Test
    fun `lee el apk adjunto al release`() {
        val body = """
            {"tag_name":"v1.3.0","html_url":"https://github.com/LCJ355/NutriControl/releases/tag/v1.3.0",
             "assets":[{"name":"NutriControl-1.3.0.apk",
                        "browser_download_url":"https://github.com/LCJ355/NutriControl/releases/download/v1.3.0/NutriControl-1.3.0.apk"}]}
        """.trimIndent()

        assertThat(UpdateChecker.apkUrl(body)).isEqualTo(
            "https://github.com/LCJ355/NutriControl/releases/download/v1.3.0/NutriControl-1.3.0.apk"
        )
    }

    @Test
    fun `un release sin apk no tiene enlace de descarga`() {
        assertThat(UpdateChecker.apkUrl("""{"tag_name":"v1.3.0","assets":[]}""")).isNull()
    }

    @Test
    fun `separa el listado de releases en objetos`() {
        val body = """[{"tag_name":"v1.3.0"},{"tag_name":"v1.2.0"}]"""
        val objects = UpdateChecker.jsonObjects(body)

        assertThat(objects).hasSize(2)
        assertThat(UpdateChecker.jsonString(objects[0], "tag_name")).isEqualTo("v1.3.0")
        assertThat(UpdateChecker.jsonString(objects[1], "tag_name")).isEqualTo("v1.2.0")
        assertThat(UpdateChecker.jsonObjects("[]")).isEmpty()
    }

    @Test
    fun `las llaves dentro de textos no rompen el listado`() {
        val body = """[{"body":"texto con { y } dentro"},{"tag_name":"v1.3.0"}]"""
        val objects = UpdateChecker.jsonObjects(body)

        assertThat(objects).hasSize(2)
        assertThat(UpdateChecker.jsonString(objects[1], "tag_name")).isEqualTo("v1.3.0")
    }

    @Test
    fun `elige la etiqueta mas alta aunque llegue desordenada`() {
        assertThat(
            UpdateChecker.highestTag(listOf("v1.9.0", "v1.10.0", "v1.2.0", "sin-numeros"))
        ).isEqualTo("v1.10.0")
        assertThat(UpdateChecker.highestTag(listOf("1.9", "1.10", "1.8"))).isEqualTo("1.10")
        assertThat(UpdateChecker.highestTag(listOf("ultima", "principal"))).isNull()
        assertThat(UpdateChecker.highestTag(emptyList())).isNull()
    }

    @Test
    fun `una etiqueta sin release cuenta aunque haya releases antiguas`() {
        val newest = UpdateChecker.newestOf(
            releases = listOf("v1.1.0" to "https://github.com/x/releases/download/v1.1.0/a.apk"),
            tags = listOf("v1.3.0", "v1.1.0")
        )

        assertThat(newest?.first).isEqualTo("v1.3.0")
        assertThat(newest?.second).isEqualTo(UpdateChecker.RELEASES_PAGE)
    }

    @Test
    fun `sin nada publicado no hay version`() {
        assertThat(UpdateChecker.newestOf(emptyList(), emptyList())).isNull()
        assertThat(UpdateChecker.newestOf(emptyList(), listOf("ultima"))).isNull()
    }

    @Test
    fun `lee los nombres de etiqueta del json`() {
        val body = """[{"name":"v1.3.0","zipball_url":"z"},{"name":"v1.2.0","zipball_url":"z"}]"""

        assertThat(UpdateChecker.tagNames(body)).containsExactly("v1.3.0", "v1.2.0").inOrder()
        assertThat(UpdateChecker.tagNames("[]")).isEmpty()
    }
}
