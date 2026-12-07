package com.nutricontrol.app.data

import com.google.common.truth.Truth.assertThat
import com.google.gson.JsonParser
import com.nutricontrol.app.viewmodel.ImportSelection
import com.nutricontrol.app.viewmodel.aplicarSugerencias
import org.junit.Test

/**
 * Pruebas de la importación de sugerencias del Estudio Clínico al perfil.
 *
 * Lo importante aquí es que solo se aplique lo que el usuario marcó y que la
 * operación sea acumulativa sin duplicar: importar dos veces no debe repetir
 * condiciones ni ingredientes.
 */
class ClinicalProfileImportTest {

    private fun parse(json: String): ClinicalProfileSuggestions {
        ClinicalProfileRepository.logger = { }
        return ClinicalProfileRepository.parse(
            JsonParser.parseString(json).asJsonObject
        )
    }

    private fun sugerencias(): ClinicalProfileSuggestions {
        val json = """
            {
              "schemaVersion": 1,
              "profileSummary": "1 rasgo(s) en ROJO, 1 en AMARILLO",
              "periodo": {"desde": "2020-04-01", "hasta": "2026-08-25"},
              "condiciones": [
                {"id": "cond-lipidos", "etiqueta": "Dislipidemia", "nivel": "ROJO", "enumKey": "",
                 "detalle": "LDL maximo 177", "nota": "Confirmalo con tu medico"},
                {"id": "cond-urico", "etiqueta": "Acido urico elevado", "nivel": "AMARILLO",
                 "enumKey": "HIPERURICEMIA", "detalle": "7,7 mg/dL", "nota": "Consulta"}
              ],
              "restricciones": {
                "alimentos": [
                  {"nombre": "Bebida azucarada", "grupo": "Bebidas", "motivo": "Azucar libre",
                   "claves": "refresco"}
                ],
                "aditivos": [
                  {"codigo": "E951", "nombre": "Aspartamo", "tipo": "Edulcorante", "motivo": "IARC 2B"}
                ],
                "alergenos": ["milk", "gluten"]
              },
              "avisoImportacion": "No es un diagnostico"
            }
        """.trimIndent()
        return ClinicalProfileRepository.parse(JsonParser.parseString(json).asJsonObject)
    }

    @Test
    fun `lee las sugerencias del asset`() {
        val s = sugerencias()

        assertThat(s.condiciones).hasSize(2)
        assertThat(s.alimentosEnRojo).hasSize(1)
        assertThat(s.aditivosEnRojo).hasSize(1)
        assertThat(s.alergenos.map { it.nombre }).containsExactly("Leche", "Gluten")
        assertThat(s.isEmpty).isFalse()
    }

    @Test
    fun `mapea la condicion con enumKey al enum de la aplicacion`() {
        val s = sugerencias()

        val urico = s.condiciones.first { it.id == "cond-urico" }
        assertThat(urico.condicion).isEqualTo(MedicalCondition.HIPERURICEMIA)

        val lipidos = s.condiciones.first { it.id == "cond-lipidos" }
        assertThat(lipidos.condicion).isNull()
    }

    @Test
    fun `sin seleccion no se cambia nada`() {
        val perfil = UserProfileEntity()

        val resultado = perfil.aplicarSugerencias(sugerencias(), ImportSelection())

        assertThat(resultado).isEqualTo(perfil)
    }

    @Test
    fun `solo se aplica lo que el usuario marco`() {
        val perfil = UserProfileEntity()
        val marcado = ImportSelection(condiciones = setOf("cond-lipidos"))

        val resultado = perfil.aplicarSugerencias(sugerencias(), marcado)

        assertThat(resultado.customConditions).containsExactly("Dislipidemia")
        assertThat(resultado.conditions).doesNotContain(MedicalCondition.HIPERURICEMIA)
        assertThat(resultado.bannedIngredients).isEmpty()
        assertThat(resultado.bannedAdditiveCodes).isEmpty()
    }

    @Test
    fun `una condicion con enumKey entra en la lista de condiciones medicas`() {
        val perfil = UserProfileEntity()
        val marcado = ImportSelection(condiciones = setOf("cond-urico"))

        val resultado = perfil.aplicarSugerencias(sugerencias(), marcado)

        assertThat(resultado.conditions).contains(MedicalCondition.HIPERURICEMIA)
        assertThat(resultado.customConditions).isEmpty()
        // NINGUNO no debe sobrevivir cuando hay una condicion real.
        assertThat(resultado.conditions).doesNotContain(MedicalCondition.NINGUNO)
    }

    @Test
    fun `los alimentos y aditivos en rojo van a sus listas correspondientes`() {
        val perfil = UserProfileEntity()
        val marcado = ImportSelection(
            alimentos = setOf("alimento-Bebida azucarada"),
            aditivos = setOf("aditivo-E951"),
            alergenos = setOf("milk")
        )

        val resultado = perfil.aplicarSugerencias(sugerencias(), marcado)

        assertThat(resultado.bannedIngredients).containsExactly("Bebida azucarada")
        assertThat(resultado.bannedAdditiveCodes).containsExactly("E951")
        assertThat(resultado.selectedAllergenIds).containsExactly("milk")
    }

    @Test
    fun `importar dos veces no duplica entradas`() {
        val marcado = ImportSelection(
            condiciones = setOf("cond-lipidos", "cond-urico"),
            alimentos = setOf("alimento-Bebida azucarada"),
            aditivos = setOf("aditivo-E951"),
            alergenos = setOf("milk", "gluten")
        )

        val unaVez = UserProfileEntity().aplicarSugerencias(sugerencias(), marcado)
        val dosVeces = unaVez.aplicarSugerencias(sugerencias(), marcado)

        assertThat(dosVeces.conditions.count { it == MedicalCondition.HIPERURICEMIA }).isEqualTo(1)
        assertThat(dosVeces.customConditions).hasSize(1)
        assertThat(dosVeces.bannedIngredients).hasSize(1)
        assertThat(dosVeces.bannedAdditiveCodes).hasSize(1)
        assertThat(dosVeces.selectedAllergenIds).hasSize(2)
    }

    @Test
    fun `respeta las restricciones que el usuario ya tenia`() {
        val perfil = UserProfileEntity(
            selectedAllergenIds = listOf("eggs"),
            bannedIngredients = listOf("aceite de palma"),
            bannedAdditiveCodes = listOf("E621"),
            customConditions = listOf("Asma")
        )
        val marcado = ImportSelection(
            condiciones = setOf("cond-lipidos"),
            alergenos = setOf("milk")
        )

        val resultado = perfil.aplicarSugerencias(sugerencias(), marcado)

        assertThat(resultado.selectedAllergenIds).containsExactly("eggs", "milk")
        assertThat(resultado.bannedIngredients).containsExactly("aceite de palma")
        assertThat(resultado.bannedAdditiveCodes).containsExactly("E621")
        assertThat(resultado.customConditions).containsExactly("Asma", "Dislipidemia")
    }

    @Test
    fun `una etiqueta ya presente no se vuelve a anadir`() {
        val perfil = UserProfileEntity(customConditions = listOf("dislipidemia"))
        val marcado = ImportSelection(condiciones = setOf("cond-lipidos"))

        val resultado = perfil.aplicarSugerencias(sugerencias(), marcado)

        assertThat(resultado.customConditions).hasSize(1)
    }

    @Test
    fun `un historial con esquema futuro se ignora`() {
        val futuro = """
            {"schemaVersion": 99, "condiciones": [{"id": "x", "etiqueta": "Y", "nivel": "ROJO"}]}
        """.trimIndent()

        val s = parse(futuro)

        assertThat(s.isEmpty).isTrue()
    }

    @Test
    fun `un historial incompleto no rompe el parser`() {
        val s = parse("""{"schemaVersion": 1}""")

        assertThat(s.condiciones).isEmpty()
        assertThat(s.alimentosEnRojo).isEmpty()
        assertThat(s.alergenos).isEmpty()
    }
}
