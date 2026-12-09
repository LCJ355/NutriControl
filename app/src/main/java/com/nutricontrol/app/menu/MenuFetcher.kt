package com.nutricontrol.app.menu

import android.content.Context
import com.nutricontrol.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface MenuFetchResult {
    data class Success(
        val text: String,
        val finalUrl: String,
        val source: MenuSource,
        val truncated: Boolean
    ) : MenuFetchResult

    data class Error(val message: String) : MenuFetchResult
}

/**
 * Descarga una carta web o PDF a partir de la URL leida en un QR.
 *
 * Politica de red:
 * - Solo HTTPS; nunca HTTP sin cifrar.
 * - Sin credenciales en la URL.
 * - Se rechazan localhost, IPs privadas, link-local, multicast y rangos de
 *   documentacion/CGNAT, tanto en la URL inicial como en cada redireccion.
 * - Las redirecciones se siguen a mano (maximo 3) para poder validar cada salto.
 * - La resolucion DNS tambien filtra direcciones privadas, lo que reduce el
 *   riesgo de DNS rebinding.
 */
object MenuFetcher {

    private const val MAX_BYTES = 6 * 1024 * 1024
    private const val MIN_TEXTO_WEB = 40
    private const val MAX_REDIRECCIONES = 3

    private const val USER_AGENT =
        "NutriControl/" + BuildConfig.VERSION_NAME + " (Android; Nutricion-app)"

    /** DNS que rechaza cualquier resolucion hacia una red no publica. */
    private object DnsPublica : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val direcciones = Dns.SYSTEM.lookup(hostname)
            if (direcciones.isEmpty() || direcciones.any { !esDireccionPublica(it) }) {
                throw UnknownHostException("Destino no permitido: $hostname")
            }
            return direcciones
        }
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        // Las redirecciones se validan una a una en descargarConCliente.
        .followRedirects(false)
        .followSslRedirects(false)
        .dns(DnsPublica)
        .build()

    /**
     * Verdadero si el contenido del QR es una URL HTTPS publica.
     * No resuelve nombres DNS: eso se hace en la conexion, donde tambien se
     * comprueba que ninguna IP sea privada.
     */
    fun esUrlWeb(contenido: String): Boolean {
        val httpUrl = contenido.trim().toHttpUrlOrNull() ?: return false
        if (httpUrl.scheme != "https") return false
        if (httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) return false
        if (httpUrl.port !in 1..65535) return false

        val host = httpUrl.host.removeSurrounding("[", "]").lowercase()
        if (host.isBlank()) return false
        if (host == "localhost" || host.endsWith(".localhost")) return false

        // Si el host es una IP literal, se valida aqui mismo. Los nombres se
        // validan al resolverlos en DnsPublica.
        if (esIpLiteral(host)) {
            val direccion = runCatching { InetAddress.getByName(host) }.getOrNull()
                ?: return false
            if (!esDireccionPublica(direccion)) return false
        }
        return true
    }

    /** Detecta un PDF por cabecera o por extension, aunque el servidor no la declare. */
    fun parecePdf(contentType: String?, url: String): Boolean {
        if (contentType?.contains("application/pdf", ignoreCase = true) == true) return true
        val ruta = runCatching { URI(url).path.orEmpty() }.getOrDefault("").lowercase()
        return ruta.endsWith(".pdf")
    }

    /** Extrae el texto visible de un HTML conservando una linea por bloque. */
    fun extraerTextoHtml(html: String, baseUrl: String): String {
        val documento = Jsoup.parse(html, baseUrl)
        documento.select("script,style,noscript,svg,iframe,nav,footer,header,form").remove()

        val lineas = LinkedHashSet<String>()
        documento.select("h1,h2,h3,h4,h5,h6,p,li,td,th").forEach { elemento ->
            val texto = elemento.text().trim()
            if (texto.length >= 2) lineas.add(texto)
        }

        // Webs hechas con divs sueltos: se recoge solo el texto propio de cada
        // uno para no duplicar el contenido de sus hijos.
        if (lineas.size < 5) {
            documento.select("div,span,a").forEach { elemento ->
                val texto = elemento.ownText().trim()
                if (texto.length >= 3) lineas.add(texto)
            }
        }

        return lineas.joinToString("\n")
    }

    suspend fun descargar(
        context: Context,
        url: String,
        onProgress: (String) -> Unit = {}
    ): MenuFetchResult = descargarConCliente(
        context = context,
        url = url,
        cliente = client,
        validarDestino = true,
        onProgress = onProgress
    )

    /**
     * Variante con cliente inyectable para pruebas. Con [validarDestino] en
     * false se permite un servidor local HTTP de test; produccion siempre usa
     * true y el cliente con DnsPublica.
     */
    internal suspend fun descargarConCliente(
        context: Context?,
        url: String,
        cliente: OkHttpClient,
        validarDestino: Boolean = true,
        onProgress: (String) -> Unit = {}
    ): MenuFetchResult = withContext(Dispatchers.IO) {
        var actual = url.trim()
        var saltos = 0

        try {
            while (true) {
                if (validarDestino && !esUrlWeb(actual)) {
                    return@withContext MenuFetchResult.Error(
                        "El QR no contiene una dirección HTTPS válida."
                    )
                }
                val httpUrl = actual.toHttpUrlOrNull()
                    ?: return@withContext MenuFetchResult.Error(
                        "La dirección de la carta no es válida."
                    )

                onProgress("Descargando la carta…")
                var redireccion: String? = null
                val descarga = cliente.newCall(peticion(httpUrl)).execute().use { respuesta ->
                    if (respuesta.isRedirect) {
                        val destino = respuesta.header("Location")
                            ?: return@withContext MenuFetchResult.Error(
                                "La web redirigió sin indicar destino."
                            )
                        redireccion = respuesta.request.url.resolve(destino)?.toString()
                        if (redireccion == null) {
                            return@withContext MenuFetchResult.Error(
                                "La redirección de la carta no es válida."
                            )
                        }
                        null
                    } else {
                        if (!respuesta.isSuccessful) {
                            return@withContext MenuFetchResult.Error(
                                "La web respondió con error HTTP ${respuesta.code}."
                            )
                        }
                        val cuerpo = respuesta.body
                            ?: return@withContext MenuFetchResult.Error(
                                "La carta llegó vacía."
                            )
                        val bytes = leerLimitado(cuerpo.byteStream())
                            ?: return@withContext MenuFetchResult.Error(
                                "La carta es demasiado grande para analizarla."
                            )
                        Descarga(
                            bytes = bytes,
                            contentType = cuerpo.contentType()?.toString(),
                            charset = cuerpo.contentType()?.charset(Charsets.UTF_8)
                                ?: Charsets.UTF_8,
                            finalUrl = respuesta.request.url.toString()
                        )
                    }
                }

                val siguiente = redireccion
                if (siguiente != null) {
                    saltos++
                    if (saltos > MAX_REDIRECCIONES) {
                        return@withContext MenuFetchResult.Error(
                            "La carta redirige demasiadas veces."
                        )
                    }
                    if (validarDestino && !esUrlWeb(siguiente)) {
                        return@withContext MenuFetchResult.Error(
                            "La carta redirige a un destino no permitido."
                        )
                    }
                    actual = siguiente
                    continue
                }

                if (descarga == null) {
                    return@withContext MenuFetchResult.Error(
                        "No se pudo leer la respuesta de la carta."
                    )
                }

                return@withContext procesarDescarga(context, descarga, onProgress)
            }
            @Suppress("UNREACHABLE_CODE")
            MenuFetchResult.Error("No se pudo descargar la carta.")
        } catch (error: Exception) {
            MenuFetchResult.Error(
                "No se pudo descargar la carta. Comprueba tu conexión a internet."
            )
        }
    }

    private fun peticion(url: HttpUrl): Request = Request.Builder()
        .url(url)
        .header("User-Agent", USER_AGENT)
        .header("Accept", "text/html,application/pdf;q=0.9,*/*;q=0.8")
        .build()

    private suspend fun procesarDescarga(
        context: Context?,
        descarga: Descarga,
        onProgress: (String) -> Unit
    ): MenuFetchResult {
        if (parecePdf(descarga.contentType, descarga.finalUrl)) {
            if (context == null) {
                return MenuFetchResult.Error("No hay contexto para leer el PDF.")
            }
            onProgress("Leyendo el PDF de la carta…")
            val texto = MenuPdfOcr.extraerTexto(context, descarga.bytes) { pagina, total ->
                onProgress("Leyendo PDF: página $pagina de $total")
            }
            if (texto.isBlank()) {
                return MenuFetchResult.Error(
                    "No se ha podido leer el PDF. Puede estar escaneado en baja calidad o protegido."
                )
            }
            return MenuFetchResult.Success(
                text = texto,
                finalUrl = descarga.finalUrl,
                source = MenuSource.PDF,
                truncated = descarga.bytes.size >= MAX_BYTES
            )
        }

        onProgress("Extrayendo el texto de la carta…")
        val html = String(descarga.bytes, descarga.charset)
        val texto = extraerTextoHtml(html, descarga.finalUrl)

        if (texto.length < MIN_TEXTO_WEB) {
            return MenuFetchResult.Error(
                "No se ha podido leer el texto de la carta. Puede que la web necesite JavaScript."
            )
        }

        return MenuFetchResult.Success(
            text = texto,
            finalUrl = descarga.finalUrl,
            source = MenuSource.WEB,
            truncated = descarga.bytes.size >= MAX_BYTES
        )
    }

    private data class Descarga(
        val bytes: ByteArray,
        val contentType: String?,
        val charset: java.nio.charset.Charset,
        val finalUrl: String
    )

    private fun leerLimitado(entrada: InputStream): ByteArray? {
        val salida = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val leidos = entrada.read(buffer)
            if (leidos < 0) break
            total += leidos
            if (total > MAX_BYTES) return null
            salida.write(buffer, 0, leidos)
        }
        return salida.toByteArray()
    }

    private fun esIpLiteral(host: String): Boolean =
        host.contains(":") || Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""").matches(host)

    /**
     * Direccion IP publica y enrutable por internet. Bloquea rangos privados,
     * loopback, link-local, CGNAT, multicast, documentacion y IPv6 ULA.
     */
    internal fun esDireccionPublica(direccion: InetAddress): Boolean {
        if (direccion.isAnyLocalAddress ||
            direccion.isLoopbackAddress ||
            direccion.isLinkLocalAddress ||
            direccion.isSiteLocalAddress ||
            direccion.isMulticastAddress
        ) {
            return false
        }

        return if (direccion is Inet4Address) {
            val b = direccion.address
            val primero = b[0].toInt() and 0xFF
            val segundo = b[1].toInt() and 0xFF
            val tercero = b[2].toInt() and 0xFF
            when {
                primero == 0 -> false
                primero == 10 -> false
                primero == 100 && segundo in 64..127 -> false
                primero == 127 -> false
                primero == 169 && segundo == 254 -> false
                primero == 172 && segundo in 16..31 -> false
                primero == 192 && segundo == 168 -> false
                primero == 192 && segundo == 0 && tercero == 0 -> false
                primero == 198 && segundo in 18..19 -> false
                primero >= 224 -> false
                else -> true
            }
        } else {
            val b = direccion.address
            // IPv4 mapeada en IPv6 (::ffff:a.b.c.d).
            if (b.size == 16 &&
                b.copyOfRange(0, 10).all { it == 0.toByte() } &&
                b[10] == 0xFF.toByte() &&
                b[11] == 0xFF.toByte()
            ) {
                return esDireccionPublica(InetAddress.getByAddress(b.copyOfRange(12, 16)))
            }
            val primero = b[0].toInt() and 0xFF
            // fc00::/7 (unique local). fe80::/10 ya lo cubre isLinkLocalAddress.
            primero != 0xFC && primero != 0xFD
        }
    }
}
