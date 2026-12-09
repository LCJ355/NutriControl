package com.nutricontrol.app.menu

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * Prueba el transporte HTTP(S) y las redirecciones con un servidor local.
 *
 * Se usa `validarDestino = false` a proposito: el servidor de test habla HTTP
 * para no depender de certificados, mientras que la politica de destinos se
 * comprueba por separado en los tests de `esUrlWeb`.
 */
class MenuFetcherTransportTest {

    private fun clientePrueba(): OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    @Test
    fun descargaHtmlYResuelveUnaRedireccionRelativa() = runBlocking {
        val servidor = ServidorPrueba(
            listOf(
                Respuesta(302, mapOf("Location" to "/carta-final"), ""),
                Respuesta(
                    200,
                    mapOf("Content-Type" to "text/html; charset=utf-8"),
                    "<html><body><h1>Carta</h1>" +
                        "<p>Paella de marisco 18 €</p>" +
                        "<p>Tarta de queso 6 €</p>" +
                        "<p>Ensalada mixta 7 €</p>" +
                        "</body></html>"
                )
            )
        )
        try {
            val resultado = MenuFetcher.descargarConCliente(
                context = null,
                url = "http://127.0.0.1:${servidor.puerto}/menu",
                cliente = clientePrueba(),
                validarDestino = false
            )

            val exito = resultado as MenuFetchResult.Success
            assertThat(exito.source).isEqualTo(MenuSource.WEB)
            assertThat(exito.text).contains("Paella de marisco")
            assertThat(exito.finalUrl).endsWith("/carta-final")
        } finally {
            servidor.close()
        }
    }

    @Test
    fun enProduccionRechazaHttpAntesDeConectar() = runBlocking {
        val resultado = MenuFetcher.descargarConCliente(
            context = null,
            url = "http://127.0.0.1:1/menu",
            cliente = clientePrueba(),
            validarDestino = true
        )

        assertThat(resultado).isInstanceOf(MenuFetchResult.Error::class.java)
        assertThat((resultado as MenuFetchResult.Error).message).contains("HTTPS")
    }

    @Test
    fun cortaLasRedireccionesExcesivas() = runBlocking {
        val servidor = ServidorPrueba(
            listOf(Respuesta(302, mapOf("Location" to "/seguir"), "")),
            infinito = true
        )
        try {
            val resultado = MenuFetcher.descargarConCliente(
                context = null,
                url = "http://127.0.0.1:${servidor.puerto}/0",
                cliente = clientePrueba(),
                validarDestino = false
            )

            assertThat(resultado).isInstanceOf(MenuFetchResult.Error::class.java)
            assertThat((resultado as MenuFetchResult.Error).message)
                .contains("demasiadas veces")
        } finally {
            servidor.close()
        }
    }

    private data class Respuesta(
        val codigo: Int,
        val cabeceras: Map<String, String>,
        val cuerpo: String
    )

    /** Servidor HTTP minimo que responde una vez por cada elemento de la lista. */
    private class ServidorPrueba(
        private val respuestas: List<Respuesta>,
        private val infinito: Boolean = false
    ) : AutoCloseable {
        private val socket = ServerSocket(0)
        private val indice = AtomicInteger(0)
        private val hilo = thread(isDaemon = true) {
            runCatching {
                var servidas = 0
                while (infinito || servidas < respuestas.size) {
                    socket.accept().use { conexion ->
                        val lector = conexion.getInputStream().bufferedReader(Charsets.US_ASCII)
                        while (true) {
                            val linea = lector.readLine() ?: break
                            if (linea.isEmpty()) break
                        }
                        val respuesta = if (infinito) {
                            respuestas[0]
                        } else {
                            respuestas[indice.getAndIncrement()]
                        }
                        servidas++
                        val cuerpo = respuesta.cuerpo.toByteArray(Charsets.UTF_8)
                        val cabeceras = buildString {
                            append("HTTP/1.1 ${respuesta.codigo} X\r\n")
                            respuesta.cabeceras.forEach { (clave, valor) ->
                                append("$clave: $valor\r\n")
                            }
                            append("Content-Length: ${cuerpo.size}\r\n")
                            append("Connection: close\r\n\r\n")
                        }
                        val salida = conexion.getOutputStream()
                        salida.write(cabeceras.toByteArray(Charsets.US_ASCII))
                        salida.write(cuerpo)
                        salida.flush()
                    }
                }
            }
        }

        val puerto: Int get() = socket.localPort

        override fun close() {
            runCatching { socket.close() }
            hilo.interrupt()
        }
    }
}
