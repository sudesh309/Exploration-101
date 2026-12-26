package com.kidlearn.domain.model

/** A first word, with a screen-free way for a grown-up to use it in everyday life. */
data class BabyWord(
    val id: String,
    val text: String,
    val category: String,
    val play: String,
    val isCustom: Boolean = false,
)

/** A short off-screen activity for a grown-up and baby; [area] is the ability it mainly builds. */
data class BabyActivity(val id: String, val area: String, val title: String, val moment: String, val steps: String)

/** The word list and games shipped with the app. */
data class BabyContent(val words: List<BabyWord>, val activities: List<BabyActivity>)

enum class WordStage { NEW, UNDERSTANDS, SAYS }

data class WordProgress(val understoodAtMillis: Long? = null, val saidAtMillis: Long? = null) {
    val stage: WordStage
        get() = when {
            saidAtMillis != null -> WordStage.SAYS
            understoodAtMillis != null -> WordStage.UNDERSTANDS
            else -> WordStage.NEW
        }
}

/** The few words the family is repeating at the moment. */
data class FocusWords(val wordIds: List<String> = emptyList(), val chosenAtMillis: Long = 0)

/**
 * Everything a family records about their baby's words. Immutable: every `with…` function
 * returns an updated copy, which the repository then saves.
 */
data class BabyJournal(
    val customWords: List<BabyWord> = emptyList(),
    /** Word id to the same word in the family's own language. */
    val homeWords: Map<String, String> = emptyMap(),
    val progress: Map<String, WordProgress> = emptyMap(),
    val focus: FocusWords = FocusWords(),
) {
    fun stageOf(wordId: String): WordStage = progress[wordId]?.stage ?: WordStage.NEW

    fun withStage(wordId: String, stage: WordStage, nowMillis: Long): BabyJournal {
        val old = progress[wordId] ?: WordProgress()
        val updated = when (stage) {
            WordStage.NEW -> return copy(progress = progress - wordId)
            WordStage.UNDERSTANDS -> WordProgress(understoodAtMillis = old.understoodAtMillis ?: nowMillis)
            WordStage.SAYS -> WordProgress(old.understoodAtMillis ?: nowMillis, old.saidAtMillis ?: nowMillis)
        }
        return copy(progress = progress + (wordId to updated))
    }

    fun withHomeWord(wordId: String, homeWord: String): BabyJournal {
        val text = homeWord.trim()
        return copy(homeWords = if (text.isEmpty()) homeWords - wordId else homeWords + (wordId to text))
    }

    /** Adds a family word (a name, a pet, a favourite toy) and starts practising it right away. */
    fun withCustomWord(word: BabyWord): BabyJournal = copy(
        customWords = customWords + word.copy(isCustom = true),
        focus = focus.copy(wordIds = (listOf(word.id) + focus.wordIds).take(FOCUS_SIZE)),
    )

    fun withoutCustomWord(wordId: String): BabyJournal = copy(
        customWords = customWords.filterNot { it.id == wordId },
        homeWords = homeWords - wordId,
        progress = progress - wordId,
        focus = focus.copy(wordIds = focus.wordIds - wordId),
    )

    /**
     * Keeps the same few words for a week, because babies need many repetitions. Words the baby
     * already says are swapped out at once; after a week the next words in the list take over.
     */
    fun withCurrentFocus(allWords: List<BabyWord>, nowMillis: Long): BabyJournal {
        val toLearn = allWords.filter { stageOf(it.id) != WordStage.SAYS }.map { it.id }
        val expired = nowMillis - focus.chosenAtMillis !in 0 until FOCUS_MILLIS
        val kept = if (expired) emptyList() else focus.wordIds.filter { it in toLearn }.take(FOCUS_SIZE)

        val lastPosition = focus.wordIds.maxOfOrNull { id -> allWords.indexOfFirst { it.id == id } } ?: -1
        val afterLast = allWords.drop(lastPosition + 1) + allWords.take(lastPosition + 1)
        val next = afterLast.map { it.id }.filter { it in toLearn && it !in kept }
        return copy(
            focus = FocusWords(
                wordIds = kept + next.take(FOCUS_SIZE - kept.size),
                chosenAtMillis = if (expired) nowMillis else focus.chosenAtMillis,
            ),
        )
    }

    companion object {
        const val FOCUS_SIZE = 3
        private const val FOCUS_MILLIS = 7L * 24 * 60 * 60 * 1000
    }
}
