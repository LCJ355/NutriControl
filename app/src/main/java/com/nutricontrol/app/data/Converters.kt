package com.nutricontrol.app.data

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromMedicalConditionList(value: List<MedicalCondition>): String {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toMedicalConditionList(value: String): List<MedicalCondition> {
        val type = object : TypeToken<List<MedicalCondition>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, type)
    }
}
