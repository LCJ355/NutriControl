package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * Ajuste local de una entrada del semáforo.
 *
 * El asset `food_semaphore.json` es la valoración que calcula el proyecto Estudio
 * Clínico y no se toca. Esta tabla guarda encima lo que decide el usuario:
 *
 *   OCULTO  -> deja de mostrarse (por ejemplo, un alimento que no consume).
 *   AÑADIDO -> entrada propia, con su propio nivel y motivo.
 *
 * Cualquier ajuste es reversible: al borrar la fila vuelve a valer el asset.
 */
@Entity(tableName = "semaphore_overrides")
data class SemaphoreOverrideEntity(
    @PrimaryKey val ref: String,
    /** "FOOD" o "ADDITIVE". */
    val tipo: String,
    /** "OCULTO" o "AÑADIDO". */
    val accion: String,
    /** Nombre visible; solo en las entradas añadidas. */
    val etiqueta: String = "",
    /** Nivel elegido; solo se usa en las entradas añadidas. */
    val nivel: String = "",
    /** Agrupación visible; solo en las añadidas. */
    val grupo: String = "",
    val etiquetaGrupo: String = "",
    /** Motivo redactado por el usuario; solo en las añadidas. */
    val motivo: String = "",
    /** Cantidad o uso; solo en las añadidas. */
    val detalle: String = "",
    val actualizado: Long = System.currentTimeMillis()
) {
    companion object {
        const val TIPO_ALIMENTO = "FOOD"
        const val TIPO_ADITIVO = "ADDITIVE"
        const val ACCION_OCULTO = "OCULTO"
        const val ACCION_ANADIDO = "AÑADIDO"

        /** Clave de un alimento del asset: su nombre en minúsculas. */
        fun refAlimento(nombre: String): String = "FOOD:${nombre.trim().lowercase()}"

        /** Clave de un aditivo del asset: su código E en mayúsculas. */
        fun refAditivo(codigo: String): String = "ADDITIVE:${codigo.trim().uppercase()}"
    }
}

@Dao
interface SemaphoreOverrideDao {

    @Query("SELECT * FROM semaphore_overrides")
    suspend fun getAll(): List<SemaphoreOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: SemaphoreOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(overrides: List<SemaphoreOverrideEntity>)

    @Query("DELETE FROM semaphore_overrides WHERE ref = :ref")
    suspend fun deleteByRef(ref: String)

    /** Devuelve una entrada a su valor original del asset. */
    @Query("DELETE FROM semaphore_overrides WHERE ref = :ref AND accion = :accion")
    suspend fun deleteByRefAndAction(ref: String, accion: String)

    @Query("DELETE FROM semaphore_overrides WHERE tipo = :tipo")
    suspend fun deleteByType(tipo: String)

    @Query("DELETE FROM semaphore_overrides")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM semaphore_overrides")
    suspend fun count(): Int
}

/**
 * Historial clínico que el usuario ha importado, guardado como el JSON original.
 *
 * Se almacena el archivo tal cual en lugar de columnas sueltas: así el perfil
 * conserva todos sus datos (rasgos, criterios, condiciones y restricciones
 * sugeridas) sin duplicar el modelo, y los cambios de formato del Estudio
 * Clínico no obligan a migrar la base de datos.
 *
 * Solo existe una fila: importar otro archivo sustituye al anterior.
 */
@Entity(tableName = "clinical_history")
data class ClinicalHistoryEntity(
    @PrimaryKey val id: Int = 1,
    /** Contenido íntegro del archivo importado. */
    val json: String,
    /** Nombre del archivo de origen, para poder mostrarlo. */
    val nombreArchivo: String = "",
    val importado: Long = System.currentTimeMillis()
)

@Dao
interface ClinicalHistoryDao {

    @Query("SELECT * FROM clinical_history WHERE id = 1")
    suspend fun get(): ClinicalHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(historial: ClinicalHistoryEntity)

    @Query("DELETE FROM clinical_history")
    suspend fun borrar()

    @Query("SELECT COUNT(*) FROM clinical_history")
    suspend fun count(): Int
}
