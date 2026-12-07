package com.nutricontrol.app.backup

import android.content.Context
import android.net.Uri
import androidx.annotation.Keep
import androidx.room.withTransaction
import com.google.gson.GsonBuilder
import com.nutricontrol.app.BuildConfig
import com.nutricontrol.app.data.CachedProductEntity
import com.nutricontrol.app.data.ClinicalHistoryEntity
import com.nutricontrol.app.data.MenuHistoryEntity
import com.nutricontrol.app.data.NutriControlDatabase
import com.nutricontrol.app.data.ProductHistoryEntity
import com.nutricontrol.app.data.SemaphoreOverrideEntity
import com.nutricontrol.app.data.UserProfileEntity

/**
 * Contenido completo de una copia de seguridad local.
 *
 * Se versiona el esquema para poder rechazar copias creadas por una versión más
 * nueva de la app antes de tocar la base de datos. No incluye PDFs, imágenes ni
 * analíticas originales: solo los datos que la app guarda en Room.
 */
@Keep
data class BackupEnvelope(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val createdAt: Long = System.currentTimeMillis(),
    val profile: UserProfileEntity? = null,
    val history: List<ProductHistoryEntity> = emptyList(),
    val clinicalHistory: ClinicalHistoryEntity? = null,
    val semaphoreOverrides: List<SemaphoreOverrideEntity> = emptyList(),
    val cachedProducts: List<CachedProductEntity> = emptyList(),
    /**
     * Nullable para que las copias antiguas, creadas antes de existir esta
     * tabla, se puedan importar sin fallar: Gson deja el campo a null.
     */
    val menuHistory: List<MenuHistoryEntity>? = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class BackupImportResult(
    val hasProfile: Boolean,
    val historyCount: Int,
    val hasClinicalHistory: Boolean,
    val overridesCount: Int,
    val cachedProductsCount: Int,
    val menusCount: Int = 0
)

object BackupService {

    private val gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun export(context: Context, uri: Uri, db: NutriControlDatabase): BackupEnvelope {
        val envelope = BackupEnvelope(
            profile = db.userProfileDao().getProfile(),
            history = db.productHistoryDao().getAll(),
            clinicalHistory = db.clinicalHistoryDao().get(),
            semaphoreOverrides = db.semaphoreOverrideDao().getAll(),
            cachedProducts = db.cachedProductDao().getAll(),
            menuHistory = db.menuHistoryDao().getAll()
        )
        val json = gson.toJson(envelope)
        val stream = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo abrir el archivo de destino.")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
        return envelope
    }

    suspend fun import(context: Context, uri: Uri, db: NutriControlDatabase): BackupImportResult {
        val texto = context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: error("No se pudo leer el archivo seleccionado.")

        val envelope = runCatching {
            gson.fromJson(texto, BackupEnvelope::class.java)
        }.getOrNull() ?: error("El archivo no es una copia de seguridad válida.")

        require(envelope.schemaVersion in 1..BackupEnvelope.CURRENT_SCHEMA_VERSION) {
            "La copia usa el esquema v${envelope.schemaVersion} y esta versión solo entiende hasta " +
                "v${BackupEnvelope.CURRENT_SCHEMA_VERSION}."
        }

        // Todo o nada: si falla una inserción, Room revierte la transacción y la
        // base anterior queda intacta.
        db.withTransaction {
            db.userProfileDao().deleteAll()
            envelope.profile?.let { db.userProfileDao().insertOrUpdate(it) }

            db.productHistoryDao().deleteAll()
            if (envelope.history.isNotEmpty()) {
                db.productHistoryDao().insertAll(envelope.history)
            }

            db.clinicalHistoryDao().borrar()
            envelope.clinicalHistory?.let { db.clinicalHistoryDao().guardar(it) }

            db.semaphoreOverrideDao().deleteAll()
            if (envelope.semaphoreOverrides.isNotEmpty()) {
                db.semaphoreOverrideDao().upsertAll(envelope.semaphoreOverrides)
            }

            db.cachedProductDao().deleteAll()
            if (envelope.cachedProducts.isNotEmpty()) {
                db.cachedProductDao().insertAll(envelope.cachedProducts)
            }

            db.menuHistoryDao().deleteAll()
            val menus = envelope.menuHistory.orEmpty()
            if (menus.isNotEmpty()) {
                db.menuHistoryDao().insertAll(menus)
            }
        }

        return BackupImportResult(
            hasProfile = envelope.profile != null,
            historyCount = envelope.history.size,
            hasClinicalHistory = envelope.clinicalHistory != null,
            overridesCount = envelope.semaphoreOverrides.size,
            cachedProductsCount = envelope.cachedProducts.size,
            menusCount = envelope.menuHistory.orEmpty().size
        )
    }
}
