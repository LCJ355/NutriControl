package com.nutricontrol.app.menu

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.net.InetAddress

class MenuFetcherTest {

    @Test
    fun `acepta solo direcciones https publicas`() {
        assertThat(MenuFetcher.esUrlWeb("https://carta.example.com/menu")).isTrue()
        assertThat(MenuFetcher.esUrlWeb("HTTPS://carta.example.com")).isTrue()
        assertThat(MenuFetcher.esUrlWeb("  https://carta.example.com/menu  ")).isTrue()
        assertThat(MenuFetcher.esUrlWeb("https://carta.example.com:8443/menu")).isTrue()

        assertThat(MenuFetcher.esUrlWeb("http://carta.example.com")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("MENU-TABLE-12")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("javascript:alert(1)")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("ftp://carta.example.com")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("")).isFalse()
    }

    @Test
    fun `rechaza hosts locales credenciales e ips privadas`() {
        assertThat(MenuFetcher.esUrlWeb("https://localhost/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://menu.localhost/")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://usuario:clave@example.com/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://127.0.0.1/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://127.1.2.3/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://10.0.0.1/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://172.16.0.1/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://192.168.1.10/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://169.254.1.1/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://100.64.0.1/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://[::1]/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://[fc00::1]/menu")).isFalse()
        assertThat(MenuFetcher.esUrlWeb("https://[fe80::1]/menu")).isFalse()
    }

    @Test
    fun `clasifica direcciones ip publicas y privadas`() {
        val privadas = listOf(
            "0.0.0.1", "10.1.2.3", "100.64.0.1", "127.0.0.1", "169.254.10.10",
            "172.16.0.1", "192.168.0.1", "192.0.0.1", "198.18.0.1", "224.0.0.1",
            "::1", "fc00::1", "fd12::1", "fe80::1", "ff02::1", "::ffff:10.0.0.1"
        )
        val publicas = listOf("1.1.1.1", "8.8.8.8", "93.184.216.34", "2606:4700:4700::1111")

        for (ip in privadas) {
            assertThat(MenuFetcher.esDireccionPublica(InetAddress.getByName(ip)))
                .isFalse()
        }
        for (ip in publicas) {
            assertThat(MenuFetcher.esDireccionPublica(InetAddress.getByName(ip)))
                .isTrue()
        }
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
