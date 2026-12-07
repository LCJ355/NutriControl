package com.nutricontrol.app.data

import com.google.gson.JsonParser
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Pruebas del parser del semáforo exportado por el proyecto Estudio Clínico.
 *
 * El asset es la única fuente de la valoración clínica, así que el parser debe
 * ser tolerante con datos incompletos pero estricto con el esquema: si el archivo
 * declara una versión más nueva, no se debe mostrar nada en lugar de interpretar
 * mal los niveles.
 */
class FoodSemaphoreRepositoryTest {

    /** Recoge los diagnósticos del parser para poder comprobarlos. */
    private val avisos = mutableListOf<String>()

    private fun parse(json: String): FoodSemaphore {
        FoodSemaphoreRepository.logger = { avisos.add(it) }
        return FoodSemaphoreRepository.parse(
            JsonParser.parseString(json).asJsonObject,
            estricto = false
        )
    }

    private val completo = """
        {
          "schemaVersion": 1,
          "generatedAt": "2026-09-20 12:00:00",
          "source": "data/datos_completos.csv",
          "disclaimer": "Valoracion orientativa",
          "profile": {
            "summary": "1 rasgo(s) en ROJO, 4 en AMARILLO, 7 en VERDE",
            "activeKeys": ["lipidos", "glucemia"],
            "traits": [
              {"key": "lipidos", "label": "Dislipidemia aterogenica", "level": "AVOID", "reason": "LDL maximo 177"},
              {"key": "glucemia", "label": "Glucemia alterada", "level": "MODERATE", "reason": "Glucosa 114"}
            ]
          },
          "criteria": [
            {"key": "sfa_alto", "label": "Grasa saturada alta", "description": "Modula el LDL", "trait": "lipidos"}
          ],
          "foods": [
            {"name": "Avena", "group": "cereales", "groupLabel": "Cereales y derivados", "level": "SAFE",
             "criteria": ["fibra_alta"], "reason": "Betaglucanos", "portion": "40-60 g",
             "alternatives": "", "allergens": ["gluten"], "keywords": "avena|copos de avena"},
            {"name": "Mantequilla", "group": "grasas", "groupLabel": "Grasas y aceites", "level": "AVOID",
             "criteria": ["grasa_saturada_principal"], "reason": "50% saturada", "portion": "Evitar",
             "alternatives": "Aceite de oliva", "allergens": ["lacteos"], "keywords": "mantequilla"}
          ],
          "additives": [
            {"code": "E960", "name": "Glucosidos de esteviol", "type": "Edulcorante",
             "typeLabel": "Edulcorantes", "level": "SAFE", "criteria": [], "reason": "Natural",
             "usage": "Edulcorante de mesa"},
            {"code": "E951", "name": "Aspartamo", "type": "Edulcorante", "typeLabel": "Edulcorantes",
             "level": "AVOID", "criteria": ["edulcorante_artificial"], "reason": "IARC 2B",
             "usage": "Refrescos"}
          ],
          "summary": {"foods": {"SAFE": 1, "MODERATE": 0, "AVOID": 1}, "additives": {"SAFE": 1, "MODERATE": 0, "AVOID": 1}}
        }
    """.trimIndent()

    @Test
    fun `parsea el semaforo completo`() {
        val s = parse(completo)

        assertThat(s.schemaVersion).isEqualTo(1)
        assertThat(s.foods).hasSize(2)
        assertThat(s.additives).hasSize(2)
        assertThat(s.traits).hasSize(2)
        assertThat(s.criteria).hasSize(1)
        assertThat(s.isEmpty).isFalse()
    }

    @Test
    fun `traduce los niveles a la escala de la aplicacion`() {
        val s = parse(completo)

        assertThat(s.foods[0].level).isEqualTo(SemaphoreLevel.SAFE)
        assertThat(s.foods[1].level).isEqualTo(SemaphoreLevel.AVOID)
        assertThat(s.traits[0].level).isEqualTo(SemaphoreLevel.AVOID)
        assertThat(s.traits[1].level).isEqualTo(SemaphoreLevel.MODERATE)
    }

    @Test
    fun `agrupa y cuenta por nivel`() {
        val s = parse(completo)

        assertThat(s.countFoods(SemaphoreLevel.SAFE)).isEqualTo(1)
        assertThat(s.countFoods(SemaphoreLevel.AVOID)).isEqualTo(1)
        assertThat(s.countAdditives(SemaphoreLevel.SAFE)).isEqualTo(1)
        assertThat(s.additivesByLevel(SemaphoreLevel.AVOID).map { it.code }).containsExactly("E951")
    }

    @Test
    fun `resuelve el nivel de un aditivo por su codigo E`() {
        val s = parse(completo)

        assertThat(s.levelForAdditiveCode("E951")).isEqualTo(SemaphoreLevel.AVOID)
        assertThat(s.levelForAdditiveCode("e960")).isEqualTo(SemaphoreLevel.SAFE)
        assertThat(s.levelForAdditiveCode("E999")).isNull()
    }

    @Test
    fun `describe los criterios de una ficha`() {
        val s = parse(completo)

        val descritos = s.describeCriteria(listOf("sfa_alto", "no_existe"))
        assertThat(descritos).hasSize(1)
        assertThat(descritos[0].label).isEqualTo("Grasa saturada alta")
    }

    @Test
    fun `un esquema mas nuevo se ignora en lugar de interpretarse mal`() {
        val futuro = completo.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")

        val s = parse(futuro)

        assertThat(s.isEmpty).isTrue()
        assertThat(s.foods).isEmpty()
        assertThat(avisos).hasSize(1)
        assertThat(avisos[0]).contains("v99")
    }

    @Test
    fun `en la aplicacion un asset con esquema futuro falla de forma visible`() {
        val futuro = completo.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")

        val error = runCatching {
            FoodSemaphoreRepository.parse(JsonParser.parseString(futuro).asJsonObject, estricto = true)
        }.exceptionOrNull()

        assertThat(error).isInstanceOf(IllegalStateException::class.java)
        assertThat(error?.message).contains("esquema v99")
    }

    @Test
    fun `un asset minimo o incompleto no rompe el parser`() {
        val s = parse("""{"schemaVersion": 1}""")

        assertThat(s.foods).isEmpty()
        assertThat(s.additives).isEmpty()
        assertThat(s.profileSummary).isEmpty()
        assertThat(s.activeTraitKeys).isEmpty()
    }

    @Test
    fun `un nivel desconocido descarta solo esa ficha`() {
        val conNivelRaro = """
            {"schemaVersion": 1, "foods": [
              {"name": "Valido", "level": "SAFE", "criteria": [], "group": "x", "groupLabel": "X",
               "reason": "", "portion": "", "alternatives": "", "allergens": [], "keywords": ""},
              {"name": "Raro", "level": "AZUL", "criteria": [], "group": "x", "groupLabel": "X",
               "reason": "", "portion": "", "alternatives": "", "allergens": [], "keywords": ""}
            ]}
        """.trimIndent()

        val s = parse(conNivelRaro)

        assertThat(s.foods).hasSize(1)
        assertThat(s.foods[0].name).isEqualTo("Valido")
    }

    @Test
    fun `acepta tambien los nombres en espanol de los niveles`() {
        val enEspanol = """
            {"schemaVersion": 1, "additives": [
              {"code": "E621", "name": "Glutamato", "type": "Potenciador", "typeLabel": "Potenciadores",
               "level": "ROJO", "criteria": [], "reason": "", "usage": ""}
            ]}
        """.trimIndent()

        val s = parse(enEspanol)

        assertThat(s.additives).hasSize(1)
        assertThat(s.additives[0].level).isEqualTo(SemaphoreLevel.AVOID)
    }
}
