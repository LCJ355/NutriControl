package com.nutricontrol.app.data

import com.google.common.truth.Truth.assertThat
import com.google.gson.JsonParser
import org.junit.Test
import java.io.ByteArrayInputStream

/**
 * Pruebas de la importación del historial clínico.
 *
 * Lo que se protege aquí es que la app no pueda quedarse con datos clínicos sin
 * que el usuario los haya importado: un archivo se acepta solo si declara ser un
 * perfil personal, y el catálogo neutro que viaja con la app se rechaza.
 */
class HistorialClinicoImportTest {

    private fun parse(json: String): FoodSemaphore {
        FoodSemaphoreRepository.logger = { }
        return FoodSemaphoreRepository.parse(JsonParser.parseString(json).asJsonObject)
    }

    private fun importar(json: String): Result<FoodSemaphore> {
        FoodSemaphoreRepository.logger = { }
        return FoodSemaphoreRepository.parseHistorial(
            ByteArrayInputStream(json.toByteArray(Charsets.UTF_8))
        )
    }

    private val cuerpoComun = """
        "criteria": [],
        "foods": [
          {"name": "Avena", "group": "cereales", "groupLabel": "Cereales", "level": "SAFE",
           "criteria": [], "reason": "", "portion": "", "alternatives": "",
           "allergens": [], "keywords": "avena"}
        ],
        "additives": []
    """.trimIndent()

    private fun neutro() = """
        {"schemaVersion": 1, "personalizado": false,
         "source": "Catalogo base (criterios publicados, sin datos de paciente)",
         $cuerpoComun}
    """.trimIndent()

    private fun personal() = """
        {"schemaVersion": 1, "personalizado": true,
         "source": "data/datos_completos.csv",
         "profile": {
           "summary": "1 rasgo(s) en ROJO",
           "activeKeys": ["lipidos"],
           "traits": [
             {"key": "lipidos", "label": "Dislipidemia", "level": "AVOID", "reason": "LDL maximo 177"}
           ]
         },
         "condiciones": [
           {"id": "cond-lipidos", "etiqueta": "Dislipidemia", "nivel": "ROJO", "enumKey": "",
            "detalle": "LDL 177", "nota": "Confirmalo con tu medico"}
         ],
         $cuerpoComun}
    """.trimIndent()

    @Test
    fun `el catalogo neutro no trae rasgos ni datos clinicos`() {
        val s = parse(neutro())

        assertThat(s.personalizado).isFalse()
        assertThat(s.traits).isEmpty()
        assertThat(s.profileSummary).isEmpty()
        assertThat(s.foods).hasSize(1)
    }

    @Test
    fun `un historial personal trae sus rasgos y su resumen`() {
        val s = parse(personal())

        assertThat(s.personalizado).isTrue()
        assertThat(s.traits).hasSize(1)
        assertThat(s.traits[0].label).isEqualTo("Dislipidemia")
        assertThat(s.profileSummary).contains("ROJO")
    }

    @Test
    fun `se acepta un historial personalizado`() {
        val resultado = importar(personal())

        assertThat(resultado.isSuccess).isTrue()
        assertThat(resultado.getOrNull()?.personalizado).isTrue()
    }

    @Test
    fun `se rechaza el catalogo neutro como historial`() {
        val resultado = importar(neutro())

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("catalogo base")
    }

    @Test
    fun `se rechaza un archivo con esquema mas nuevo`() {
        val futuro = personal().replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")

        val resultado = importar(futuro)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("v99")
    }

    @Test
    fun `se rechaza un archivo sin catalogo`() {
        val vacio = """{"schemaVersion": 1, "personalizado": true, "foods": [], "additives": []}"""

        val resultado = importar(vacio)

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).contains("no contiene alimentos")
    }

    @Test
    fun `se rechaza un archivo que no es json de la aplicacion`() {
        val resultado = importar("""{"lo_que_sea": true}""")

        assertThat(resultado.isFailure).isTrue()
    }
}
