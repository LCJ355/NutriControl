package com.nutricontrol.app.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

@Database(
    entities = [
        UserProfileEntity::class,
        ProductHistoryEntity::class,
        PurineFoodEntity::class,
        PurineAliasEntity::class,
        CachedProductEntity::class,
        SemaphoreOverrideEntity::class,
        ClinicalHistoryEntity::class,
        MenuHistoryEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class NutriControlDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun productHistoryDao(): ProductHistoryDao
    abstract fun purineFoodDao(): PurineFoodDao
    abstract fun purineAliasDao(): PurineAliasDao
    abstract fun cachedProductDao(): CachedProductDao
    abstract fun semaphoreOverrideDao(): SemaphoreOverrideDao
    abstract fun clinicalHistoryDao(): ClinicalHistoryDao
    abstract fun menuHistoryDao(): MenuHistoryDao

    companion object {
        private const val TAG = "NutriControlDb"

        @Volatile
        private var INSTANCE: NutriControlDatabase? = null

        // v6 -> v7: la caché de productos guarda la fecha de última edición en
        // Open Food Facts, que es la fecha en la que se basa el Nutri-Score.
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_products ADD COLUMN lastModified INTEGER")
            }
        }

        // v7 -> v8: el historial guarda el análisis completo para no perder
        // restricciones ni recomendación al reabrir un producto.
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE product_history ADD COLUMN analysisJson TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        // v8 -> v9: historial de cartas de restaurante analizadas. Solo se guardan
        // si el usuario lo confirma al terminar el analisis.
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `menu_history` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`url` TEXT NOT NULL, " +
                        "`domain` TEXT NOT NULL, " +
                        "`source` TEXT NOT NULL, " +
                        "`savedAt` INTEGER NOT NULL, " +
                        "`dangerCount` INTEGER NOT NULL, " +
                        "`warningCount` INTEGER NOT NULL, " +
                        "`dishesCount` INTEGER NOT NULL, " +
                        "`analysisJson` TEXT NOT NULL)"
                )
            }
        }

        fun getDatabase(context: Context): NutriControlDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NutriControlDatabase::class.java,
                    "nutricontrol_database"
                )
                    .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .addCallback(SeedDatabaseCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedDatabaseCallback(
        private val context: Context
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    prepopulatePurineFoods(database.purineFoodDao(), context)
                    prepopulatePurineAliases(database.purineAliasDao(), context)
                }
            }
        }

        private suspend fun prepopulatePurineFoods(dao: PurineFoodDao, ctx: Context) {
            try {
                val json = ctx.assets.open("purine_foods.json").bufferedReader().use { it.readText() }
                val array = JSONArray(json)
                val foods = mutableListOf<PurineFoodEntity>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    foods.add(
                        PurineFoodEntity(
                            nameEs = obj.getString("nameEs"),
                            nameEn = obj.getString("nameEn"),
                            purineMg = obj.getInt("purineMg"),
                            category = obj.getString("category"),
                            isAlcohol = obj.optBoolean("isAlcohol", false)
                        )
                    )
                }

                dao.insertAll(foods)
            } catch (e: Exception) {
                Log.e(TAG, "No se pudieron precargar los alimentos con purinas", e)
            }
        }

        private suspend fun prepopulatePurineAliases(dao: PurineAliasDao, ctx: Context) {
            try {
                val json = ctx.assets.open("purine_aliases.json").bufferedReader().use { it.readText() }
                val array = JSONArray(json)
                val aliases = mutableListOf<PurineAliasEntity>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val keywords = mutableListOf<String>()
                    obj.getJSONArray("keywords").let { kwArray ->
                        for (j in 0 until kwArray.length()) {
                            keywords.add(kwArray.getString(j))
                        }
                    }
                    aliases.add(PurineAliasEntity.from(keywords, obj.getString("singular")))
                }

                dao.insertAll(aliases)
            } catch (e: Exception) {
                Log.e(TAG, "No se pudieron precargar los alias de purinas", e)
            }
        }
    }
}