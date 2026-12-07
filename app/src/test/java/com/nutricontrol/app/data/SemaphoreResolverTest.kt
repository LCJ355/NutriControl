package com.nutricontrol.app.data

import com.google.common.truth.Truth.assertThat
import com.google.gson.JsonParser
import com.nutricontrol.app.viewmodel.ImportSelection
import com.nutricontrol.app.viewmodel.aplicarSugerencias
import org.junit.Test

/**
 * Pruebas de la fusión entre el semáforo que exporta el Estudio Clínico y los
 * ajustes locales del usuario.
 *
 * La regla que se comprueba es que el asset nunca se modifica desde la app: los
 * ajustes se guardan aparte, se aplican al mostrar y se pueden deshacer.
 */
class SemaphoreResolverTest {

    private fun base(): FoodSemaphore {
        val json = """
            {
              "schemaVersion": 1,
              "foods": [
                {"name": "Avena", "group": "cereales", "groupLabel": "Cereales", "level": "SAFE",
                 "criteria": ["fibra_alta"], "reason": "Betaglucanos", "portion": "40-60 g",
                 "alternatives": "", "allergens": ["gluten"], "keywords": "avena"},
                {"name": "Mantequilla", "group": "grasas", "groupLabel": "Grasas", "level": "AVOID",
                 "criteria": ["grasa_saturada_principal"], "reason": "50% saturada", "portion": "Evitar",
                 "alternatives": "Aceite de oliva", "allergens": ["milk"], "keywords": "mantequilla"}
              ],
              "additives": [
                {"code": "E951", "name": "Aspartamo", "type": "Edulcorante", "typeLabel": "Edulcorantes",
                 "level": "AVOID", "criteria": [], "reason": "IARC 2B", "usage": "Refrescos"}
              ]
            }
        """.trimIndent()
        return FoodSemaphoreRepository.parse(JsonParser.parseString(json).asJsonObject)
    }

    private fun oculto(nombre: String) = SemaphoreOverrideEntity(
        ref = SemaphoreOverrideEntity.refAlimento(nombre),
        tipo = SemaphoreOverrideEntity.TIPO_ALIMENTO,
        accion = SemaphoreOverrideEntity.ACCION_OCULTO
    )

    private fun propio(
        nombre: String,
        nivel: SemaphoreLevel = SemaphoreLevel.MODERATE,
        tipo: String = SemaphoreOverrideEntity.TIPO_ALIMENTO
    ) = SemaphoreOverrideEntity(
        ref = if (tipo == SemaphoreOverrideEntity.TIPO_ALIMENTO) {
            SemaphoreOverrideEntity.refAlimento(nombre)
        } else {
            SemaphoreOverrideEntity.refAditivo(nombre)
        },
        tipo = tipo,
        accion = SemaphoreOverrideEntity.ACCION_ANADIDO,
        etiqueta = nombre,
        nivel = nivel.name,
        grupo = "propios",
        etiquetaGrupo = "Propios",
        motivo = "Motivo propio",
        detalle = "1 racion"
    )

    @Test
    fun `sin ajustes se muestra el semaforo del estudio tal cual`() {
        val resuelto = SemaphoreResolver.resolver(base(), emptyList())

        assertThat(resuelto.entradas).hasSize(3)
        assertThat(resuelto.ocultos).isEmpty()
        assertThat(resuelto.ajustesLocales).isEqualTo(0)
        assertThat(resuelto.cuenta(SemaphoreLevel.SAFE)).isEqualTo(1)
        assertThat(resuelto.cuenta(SemaphoreLevel.AVOID)).isEqualTo(2)
    }

    @Test
    fun `ocultar una entrada la saca de la lista pero no la borra`() {
        val resuelto = SemaphoreResolver.resolver(base(), listOf(oculto("Mantequilla")))

        assertThat(resuelto.entradas.map { it.titulo }).doesNotContain("Mantequilla")
        assertThat(resuelto.ocultos.map { it.titulo }).containsExactly("Mantequilla")
        assertThat(resuelto.ajustesLocales).isEqualTo(1)
    }

    @Test
    fun `la referencia de un alimento no depende de mayusculas ni espacios`() {
        val resuelto = SemaphoreResolver.resolver(base(), listOf(oculto("  MANTEQUILLA ")))

        assertThat(resuelto.entradas.map { it.titulo }).doesNotContain("Mantequilla")
    }

    @Test
    fun `una entrada propia se anade y se marca como propia`() {
        val resuelto = SemaphoreResolver.resolver(base(), listOf(propio("Kéfir")))

        val anadida = resuelto.entradas.first { it.propio }
        assertThat(anadida.titulo).isEqualTo("Kéfir")
        assertThat(anadida.nivel).isEqualTo(SemaphoreLevel.MODERATE)
        assertThat(anadida.detalleEtiqueta).isEqualTo("Cantidad")
        assertThat(resuelto.entradas).hasSize(4)
    }

    @Test
    fun `una entrada propia sustituye a la del estudio con la misma referencia`() {
        val resuelto = SemaphoreResolver.resolver(base(), listOf(propio("Avena", SemaphoreLevel.AVOID)))

        val avena = resuelto.entradas.filter { it.titulo.equals("avena", ignoreCase = true) }
        assertThat(avena).hasSize(1)
        assertThat(avena[0].propio).isTrue()
        assertThat(avena[0].nivel).isEqualTo(SemaphoreLevel.AVOID)
    }

    @Test
    fun `ocultar y anadir a la vez se resuelve sin duplicar`() {
        val resuelto = SemaphoreResolver.resolver(
            base(),
            listOf(oculto("Mantequilla"), propio("Avena"))
        )

        val titulos = resuelto.entradas.map { it.titulo.lowercase() }
        assertThat(titulos).containsExactly("avena", "e951 · aspartamo")
        assertThat(resuelto.ocultos.map { it.titulo }).containsExactly("Mantequilla")
        assertThat(resuelto.ajustesLocales).isEqualTo(2)
    }

    @Test
    fun `los ajustes de aditivo usan el codigo E como referencia`() {
        val resuelto = SemaphoreResolver.resolver(
            base(),
            listOf(
                SemaphoreOverrideEntity(
                    ref = SemaphoreOverrideEntity.refAditivo("e951"),
                    tipo = SemaphoreOverrideEntity.TIPO_ADITIVO,
                    accion = SemaphoreOverrideEntity.ACCION_OCULTO
                )
            )
        )

        assertThat(resuelto.aditivos(SemaphoreLevel.AVOID)).isEmpty()
        assertThat(resuelto.ocultos.map { it.titulo }).containsExactly("E951 · Aspartamo")
    }

    @Test
    fun `el resultado se ordena por nivel`() {
        val resuelto = SemaphoreResolver.resolver(
            base(),
            listOf(propio("Kéfir", SemaphoreLevel.SAFE))
        )

        val niveles = resuelto.entradas.map { it.nivel }
        assertThat(niveles).containsExactly(
            SemaphoreLevel.SAFE, SemaphoreLevel.SAFE, SemaphoreLevel.AVOID, SemaphoreLevel.AVOID
        ).inOrder()
    }

    @Test
    fun `un semaforo vacio con ajustes sigue devolviendo las entradas propias`() {
        val resuelto = SemaphoreResolver.resolver(FoodSemaphore.EMPTY, listOf(propio("Kéfir")))

        assertThat(resuelto.entradas).hasSize(1)
        assertThat(resuelto.entradas[0].propio).isTrue()
    }

    @Test
    fun `sin asset ni ajustes devuelve el semaforo vacio`() {
        val resuelto = SemaphoreResolver.resolver(FoodSemaphore.EMPTY, emptyList())

        assertThat(resuelto.entradas).isEmpty()
        assertThat(resuelto.base.isEmpty).isTrue()
    }
}
