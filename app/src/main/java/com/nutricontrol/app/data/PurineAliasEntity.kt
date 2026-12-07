package com.nutricontrol.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purine_aliases")
data class PurineAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keywordsCsv: String,
    val singular: String
) {
    val keywords: List<String>
        get() = keywordsCsv.split(KEYWORD_SEPARATOR).filter { it.isNotBlank() }

    companion object {
        const val KEYWORD_SEPARATOR = "|"

        fun from(keywords: List<String>, singular: String): PurineAliasEntity =
            PurineAliasEntity(
                keywordsCsv = keywords.joinToString(KEYWORD_SEPARATOR),
                singular = singular
            )
    }
}