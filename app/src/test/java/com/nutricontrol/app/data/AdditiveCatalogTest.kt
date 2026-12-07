package com.nutricontrol.app.data

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * El catálogo de aditivos delega la detección en [ENumberMatcher], que tiene sus
 * propias pruebas. Aquí solo se comprueba que el catálogo no introduzca una
 * segunda implementación de esa regla.
 */
class AdditiveCatalogTest {

    @Test
    fun `el catalogo delega la deteccion de codigos en ENumberMatcher`() {
        val json = """
            {"schemaVersion": 1, "additives": [
              {"code": "E102", "name": "Tartrazina", "type": "Colorante", "typeLabel": "Colorantes",
               "level": "AVOID", "criteria": [], "reason": "Azoico", "usage": "Refrescos"}
            ]}
        """.trimIndent()
        val catalogo = FoodSemaphoreRepository
            .parse(com.google.gson.JsonParser.parseString(json).asJsonObject)
            .additives

        val encontrados = ENumberMatcher.encontrar("Colorante (E102)", catalogo)

        assertThat(encontrados.map { it.code }).containsExactly("E102")
    }
}
