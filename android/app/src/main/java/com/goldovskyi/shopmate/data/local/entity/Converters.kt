package com.goldovskyi.shopmate.data.local.entity

import androidx.room.TypeConverter
import org.json.JSONObject

/**
 * Перетворювачі типів для Room. Переліки (enum) Room зберігає за назвою сам,
 * а словник характеристик товару зберігається як JSON-рядок.
 */
class Converters {
    @TypeConverter
    fun specsToJson(specs: Map<String, String>): String = JSONObject(specs).toString()

    @TypeConverter
    fun jsonToSpecs(json: String): Map<String, String> {
        val obj = JSONObject(json)
        // JSONObject не гарантує порядок ключів, тому порядок задаємо явно через keys()
        return buildMap { obj.keys().forEach { key -> put(key, obj.getString(key)) } }
    }
}
