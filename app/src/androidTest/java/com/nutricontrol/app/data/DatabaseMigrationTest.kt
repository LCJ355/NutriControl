package com.nutricontrol.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    private val testDb = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NutriControlDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migraDe7A8YConservaElHistorial() {
        helper.createDatabase(testDb, 7).apply {
            execSQL(
                """
                INSERT INTO product_history (
                    barcode, productName, brand, scanDate, ocrText, scannedWith,
                    glucoseLabel, glucoseCarbs, glucoseSugars, glucoseFiber,
                    glucoseReason, uricAcidLabel, uricAcidReason, overallLabel
                ) VALUES (
                    '1234567890123', 'Producto', 'Marca', 1, '', 'OCR',
                    'FAVORABLE', 1.0, 2.0, 3.0,
                    'ok', 'FAVORABLE', 'ok', 'SIN ALERTAS'
                )
                """.trimIndent()
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            testDb,
            8,
            true,
            NutriControlDatabase.MIGRATION_7_8
        )

        db.query("SELECT analysisJson FROM product_history").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("")
        }
        db.close()
    }

    @Test
    fun migraDe8A9YCreaLaTablaDeCartas() {
        helper.createDatabase(testDb, 8).apply { close() }

        val db = helper.runMigrationsAndValidate(
            testDb,
            9,
            true,
            NutriControlDatabase.MIGRATION_8_9
        )

        db.execSQL(
            """
            INSERT INTO menu_history (
                url, domain, source, savedAt, dangerCount, warningCount,
                dishesCount, analysisJson
            ) VALUES (
                'https://carta.example.com', 'carta.example.com', 'WEB', 1, 1, 2, 3, '{}'
            )
            """.trimIndent()
        )

        db.query("SELECT domain, dishesCount FROM menu_history").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("carta.example.com")
            assertThat(cursor.getInt(1)).isEqualTo(3)
        }
        db.close()
    }
}
