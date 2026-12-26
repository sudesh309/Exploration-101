package com.kidlearn.content.baby

import com.kidlearn.content.parse.ManifestException
import com.kidlearn.domain.model.BabyActivity
import com.kidlearn.domain.model.BabyContent
import com.kidlearn.domain.model.BabyWord
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** Reads the bundled `baby/words.json`. The format is described in docs/BABY_WORDS.md. */
object BabyContentParser {
    fun parse(text: String): BabyContent {
        val root = Json.parseToJsonElement(text) as? JsonObject ?: throw ManifestException("baby words: expected an object")
        val content = BabyContent(
            words = root.items("words").map { o ->
                BabyWord(o.required("id"), o.required("word"), o.required("category"), o.required("play"))
            },
            activities = root.items("activities").map { o ->
                BabyActivity(o.required("id"), o.required("area"), o.required("title"), o.required("moment"), o.required("steps"))
            },
        )
        requireUnique("word", content.words.map { it.id })
        requireUnique("activity", content.activities.map { it.id })
        return content
    }

    private fun JsonObject.items(key: String): List<JsonObject> =
        (this[key] as? JsonArray)?.map { it as? JsonObject ?: throw ManifestException("$key: expected objects") }
            ?: throw ManifestException("baby words: missing list '$key'")

    private fun JsonObject.required(key: String): String =
        text(key)?.takeIf { it.isNotBlank() } ?: throw ManifestException("baby words: missing '$key' in $this")

    private fun requireUnique(what: String, ids: List<String>) {
        val repeated = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        if (repeated.isNotEmpty()) throw ManifestException("baby words: repeated $what ids $repeated")
    }
}
