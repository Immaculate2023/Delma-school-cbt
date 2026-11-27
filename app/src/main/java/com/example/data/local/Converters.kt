package com.example.data.local

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class Converters {

    @TypeConverter
    fun fromUserRole(value: UserRole): String = value.name

    @TypeConverter
    fun toUserRole(value: String): UserRole = UserRole.valueOf(value)

    @TypeConverter
    fun fromQuestionType(value: QuestionType): String = value.name

    @TypeConverter
    fun toQuestionType(value: String): QuestionType = QuestionType.valueOf(value)

    @TypeConverter
    fun fromExamSelectionMode(value: ExamSelectionMode): String = value.name

    @TypeConverter
    fun toExamSelectionMode(value: String): ExamSelectionMode = ExamSelectionMode.valueOf(value)

    @TypeConverter
    fun fromAttemptStatus(value: AttemptStatus): String = value.name

    @TypeConverter
    fun toAttemptStatus(value: String): AttemptStatus = AttemptStatus.valueOf(value)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
}

object JsonCodec {
    private val moshi = Moshi.Builder().build()

    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val longListAdapter = moshi.adapter<List<Long>>(
        Types.newParameterizedType(List::class.java, Long::class.javaObjectType)
    )
    private val optionMapAdapter = moshi.adapter<Map<String, List<String>>>(
        Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            Types.newParameterizedType(List::class.java, String::class.java)
        )
    )

    fun encodeStringList(items: List<String>): String {
        return stringListAdapter.toJson(items)
    }

    fun decodeStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return runCatching { stringListAdapter.fromJson(json) }.getOrNull().orEmpty()
    }

    fun encodeLongList(items: List<Long>): String {
        return longListAdapter.toJson(items)
    }

    fun decodeLongList(json: String): List<Long> {
        if (json.isBlank()) return emptyList()
        return runCatching { longListAdapter.fromJson(json) }.getOrNull().orEmpty()
    }

    fun encodeOptionOrderMap(map: Map<Long, List<String>>): String {
        val stringKeyMap = map.mapKeys { it.key.toString() }
        return optionMapAdapter.toJson(stringKeyMap)
    }

    fun decodeOptionOrderMap(json: String): Map<Long, List<String>> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            optionMapAdapter.fromJson(json)
                ?.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> id to v } }
                ?.toMap()
        }.getOrNull().orEmpty()
    }
}
