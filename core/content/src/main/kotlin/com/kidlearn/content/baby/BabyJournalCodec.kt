package com.kidlearn.content.baby

import com.kidlearn.domain.model.BabyJournal
import com.kidlearn.domain.model.BabyWord
import com.kidlearn.domain.model.FocusWords
import com.kidlearn.domain.model.WordProgress
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** The family's journal as human-readable JSON. */
internal object BabyJournalCodec {
    private val json = Json { prettyPrint = true }

    fun encode(journal: BabyJournal): String = json.encodeToString(
        JsonObject.serializer(),
        buildJsonObject {
            put("format", "kidlearn-baby-words")
            put("version", 1)
            put("customWords", buildJsonArray {
                journal.customWords.forEach { w ->
                    add(buildJsonObject {
                        put("id", w.id)
                        put("word", w.text)
                        put("category", w.category)
                        put("play", w.play)
                    })
                }
            })
            put("homeWords", buildJsonObject { journal.homeWords.forEach { (id, text) -> put(id, text) } })
            put("progress", buildJsonObject {
                journal.progress.forEach { (id, p) ->
                    put(id, buildJsonObject {
                        p.understoodAtMillis?.let { put("understoodAtMillis", it) }
                        p.saidAtMillis?.let { put("saidAtMillis", it) }
                    })
                }
            })
            put("focus", buildJsonObject {
                put("wordIds", buildJsonArray { journal.focus.wordIds.forEach { add(JsonPrimitive(it)) } })
                put("chosenAtMillis", journal.focus.chosenAtMillis)
            })
        },
    )

    /** Throws if [text] is not a journal, so the caller can keep the damaged file. */
    fun decode(text: String): BabyJournal {
        val root = requireNotNull(Json.parseToJsonElement(text) as? JsonObject) { "not a baby words journal" }
        val focus = root["focus"] as? JsonObject
        return BabyJournal(
            customWords = (root["customWords"] as? JsonArray).orEmpty().mapNotNull { item ->
                val o = item as? JsonObject ?: return@mapNotNull null
                BabyWord(
                    id = o.text("id") ?: return@mapNotNull null,
                    text = o.text("word") ?: return@mapNotNull null,
                    category = o.text("category").orEmpty(),
                    play = o.text("play").orEmpty(),
                    isCustom = true,
                )
            },
            homeWords = (root["homeWords"] as? JsonObject).orEmpty()
                .mapNotNull { (id, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { id to it } }.toMap(),
            progress = (root["progress"] as? JsonObject).orEmpty()
                .mapNotNull { (id, v) -> (v as? JsonObject)?.let { id to WordProgress(it.long("understoodAtMillis"), it.long("saidAtMillis")) } }
                .toMap(),
            focus = FocusWords(
                wordIds = (focus?.get("wordIds") as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
                chosenAtMillis = focus?.long("chosenAtMillis") ?: 0,
            ),
        )
    }

    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
}

internal fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
