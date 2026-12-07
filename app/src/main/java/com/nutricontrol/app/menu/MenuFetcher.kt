package com.nutricontrol.app.menu

import android.content.Context
import com.nutricontrol.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URI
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
 * Solo se aceptan direcciones http/https. El tamano se limita para no llenar la
 * memoria con una pagina enorme y el texto se extrae con Jsoup; si la web no
 * expone texto (solo JavaScript), se devuelve un error que la UI convierte en
 * "abrir en el navegador".
 */
object MenuFetcher {

    private const val MAX_BYTES = 6 * 1024 * 1024
    private const val MIN_TEXTO_WEB = 40

    private const val USER_AGENT =
        "NutriControl/" + BuildConfig.VERSION_NAME + " (Android; Nutricion-app)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** Verdadero si el contenido del QR es una URL web que se puede descargar. */
    fun esUrlWeb(contenido: String): Boolean {
        val limpio = contenido.trim()
        if (!limpio.startsWith("http://", ignoreCase = true) &&
            !limpio.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        return runCatching {
            val uri = URI(limpio)
            (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
                !uri.host.isNullOrBlank()
        }.getOrDefault(false)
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
    ): MenuFetchResult = withContext(Dispatchers.IO) {
        if (!esUrlWeb(url)) {
            return@withContext MenuFetchResult.Error(
                "El QR no contiene una dirección web válida."
            )
        }

        try {
            onProgress("Descargando la carta…")
            val peticion = Request.Builder()
                .url(url.trim())
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/pdf;q=0.9,*/*;q=0.8")
                .build()

            val descarga = client.newCall(peticion).execute().use { respuesta ->
                if (!respuesta.isSuccessful) {
                    return@withContext MenuFetchResult.Error(
                        "La web respondió con error HTTP ${respuesta.code}."
                    )
                }
                val cuerpo = respuesta.body
                    ?: return@withContext MenuFetchResult.Error("La carta llegó vacía.")

                val bytes = leerLimitado(cuerpo.byteStream())
                    ?: return@withContext MenuFetchResult.Error(
                        "La carta es demasiado grande para analizarla."
                    )

                Descarga(
                    bytes = bytes,
                    contentType = cuerpo.contentType()?.toString(),
                    charset = cuerpo.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8,
                    finalUrl = respuesta.request.url.toString()
                )
            }

            if (parecePdf(descarga.contentType, descarga.finalUrl)) {
                onProgress("Leyendo el PDF de la carta…")
                val texto = MenuPdfOcr.extraerTexto(context, descarga.bytes) { pagina, total ->
                    onProgress("Leyendo PDF: página $pagina de $total")
                }
                if (texto.isBlank()) {
                    return@withContext MenuFetchResult.Error(
                        "No se ha podido leer el PDF. Puede estar escaneado en baja calidad o protegido."
                    )
                }
                return@withContext MenuFetchResult.Success(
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
                return@withContext MenuFetchResult.Error(
                    "No se ha podido leer el texto de la carta. Puede que la web necesite JavaScript."
                )
            }

            MenuFetchResult.Success(
                text = texto,
                finalUrl = descarga.finalUrl,
                source = MenuSource.WEB,
                truncated = descarga.bytes.size >= MAX_BYTES
            )
        } catch (error: Exception) {
            MenuFetchResult.Error(
                "No se pudo descargar la carta. Comprueba tu conexión a internet."
            )
        }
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
}
