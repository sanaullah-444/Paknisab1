package com.example.data.local

import androidx.room.TypeConverter
import com.example.model.LongQuestionItem
import com.example.model.McqItem
import com.example.model.ShortQuestionItem
import org.json.JSONArray
import org.json.JSONObject

class UstadTypeConverters {

    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromMcqList(list: List<McqItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("question", item.question)
                put("options", JSONArray(item.options))
                put("correctIndex", item.correctIndex)
                put("explanation", item.explanation)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    @TypeConverter
    fun toMcqList(raw: String): List<McqItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val optsArr = obj.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
                McqItem(
                    question = obj.optString("question"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0),
                    explanation = obj.optString("explanation"),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromShortQuestionList(list: List<ShortQuestionItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("question", item.question)
                    put("answer", item.answer)
                }
            )
        }
        return arr.toString()
    }

    @TypeConverter
    fun toShortQuestionList(raw: String): List<ShortQuestionItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                ShortQuestionItem(
                    question = obj.optString("question"),
                    answer = obj.optString("answer"),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromLongQuestionList(list: List<LongQuestionItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("question", item.question)
                    put("outline", item.outline)
                }
            )
        }
        return arr.toString()
    }

    @TypeConverter
    fun toLongQuestionList(raw: String): List<LongQuestionItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                LongQuestionItem(
                    question = obj.optString("question"),
                    outline = obj.optString("outline"),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
