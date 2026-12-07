package com.nutricontrol.app.menu

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MenuFetcherTest {

    @Test
    fun `acepta solo direcciones http y https`() {
        assertThat(MenuFetcher.esUrlWeb("https://carta.example.com/menu")).isTrue()
        assertThat(MenuFetcher.esUrlWeb("HTTP://carta.example.com")).isTrue()
        assertThat(MenuFetcher.esUrlWeb("  https://carta.example.com/menu  ")).isTrue()

        assertThat(MenuFetcher.esUrlWeb("MENU-TABLE-12")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("javascript:alert(1)")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("ftp://carta.example.com")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("")).isFalse()
    }

    @Test
    fun `detecta un pdf por cabecera o por extension`() {
        assertThat(MenuFetcher.parecePdf("application/pdf", "https://example.com/carta")).isTrue()
        assertThat(MenuFetcher.parecePdf(null, "https://example.com/carta.pdf")).isTrue()
        assertThat(MenuFetcher.parecePdf(null, "https://example.com/carta.PDF?v=2")).isTrue()

        assertThat(MenuFetcher.parecePdf("text/html", "https://example.com/carta")).isFalse()
        assertThat(MenuFetcher.parecePdf(null, "https://example.com/carta")).isFalse()
    }

    @Test
    fun `extrae el texto visible sin scripts ni estilos`() {
        val html = """
            <html>
              <head><style>.x { color: red }</style></head>
              <body>
                <script>alert('no debe salir')</script>
                <h1>Carta del restaurante</h1>
                <p>Paella de marisco 18 €</p>
                <ul>
                  <li>Tarta de queso</li>
                  <li>Croquetas de jamón</li>
                </ul>
                <footer>Aviso legal</footer>
              </body>
            </html>
        """.trimIndent()

        val texto = MenuFetcher.extraerTextoHtml(html, "https://example.com")

        assertThat(texto).contains("Paella de marisco")
        assertThat(texto).contains("Tarta de queso")
        assertThat(texto).contains("Croquetas de jamón")
        assertThat(texto).doesNotContain("alert")
        assertThat(texto).doesNotContain("color: red")
        assertThat(texto).doesNotContain("Aviso legal")
    }

    @Test
    fun `conserva una linea por bloque para que el motor separe platos`() {
        val html = "<html><body><p>Plato uno</p><p>Plato dos</p><p>Plato tres</p></body></html>"

        val lineas = MenuFetcher.extraerTextoHtml(html, "https://example.com").lines()

        assertThat(lineas).containsAtLeast("Plato uno", "Plato dos", "Plato tres")
    }
}
