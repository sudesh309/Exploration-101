package com.kidlearn.feature.babywords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidlearn.domain.model.BabyActivity
import com.kidlearn.domain.model.BabyContent
import com.kidlearn.domain.model.BabyJournal
import com.kidlearn.domain.model.BabyWord
import com.kidlearn.domain.model.WordStage
import com.kidlearn.domain.repository.BabyWordsRepository
import com.kidlearn.domain.repository.Clock
import com.kidlearn.domain.usecase.activitiesForDay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class WordItem(val word: BabyWord, val homeWord: String?, val stage: WordStage)

data class BabyWordsUiState(
    val loading: Boolean = true,
    val focus: List<WordItem> = emptyList(),
    /** Today's plan: one activity per development area. */
    val today: List<BabyActivity> = emptyList(),
    /** Every activity, grouped by development area. */
    val library: List<Pair<String, List<BabyActivity>>> = emptyList(),
    /** All words, grouped by category; the family's own words come first. */
    val groups: List<Pair<String, List<WordItem>>> = emptyList(),
    val understands: Int = 0,
    val says: Int = 0,
)

class BabyWordsViewModel(
    private val repository: BabyWordsRepository,
    private val clock: Clock = Clock.SYSTEM,
) : ViewModel() {

    // Restarts when the page is reopened after a while, which also picks up a new day or week.
    val state: StateFlow<BabyWordsUiState> = flow {
        val content = repository.content()
        repository.updateJournal { it.withCurrentFocus(it.customWords + content.words, clock.nowMillis()) }
        emitAll(
            repository.observeJournal().map { journal ->
                toUiState(journal, content)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BabyWordsUiState())

    fun setStage(word: BabyWord, stage: WordStage) = edit { it.withStage(word.id, stage, clock.nowMillis()) }

    fun setHomeWord(word: BabyWord, homeWord: String) = edit { it.withHomeWord(word.id, homeWord) }

    fun addWord(text: String, homeWord: String) {
        if (text.isBlank()) return
        val word = BabyWord(
            id = "custom-${UUID.randomUUID()}",
            text = text.trim(),
            category = CUSTOM_CATEGORY,
            play = "Say it each time you see or use it together. Then wait a few seconds for a look, a point or a sound.",
        )
        edit { it.withCustomWord(word).withHomeWord(word.id, homeWord) }
    }

    fun removeWord(word: BabyWord) = edit { it.withoutCustomWord(word.id) }

    private fun edit(change: (BabyJournal) -> BabyJournal) {
        viewModelScope.launch {
            val words = repository.content().words
            repository.updateJournal { journal ->
                val changed = change(journal)
                changed.withCurrentFocus(changed.customWords + words, clock.nowMillis())
            }
        }
    }

    private fun toUiState(journal: BabyJournal, content: BabyContent): BabyWordsUiState {
        val items = (journal.customWords + content.words).map { WordItem(it, journal.homeWords[it.id], journal.stageOf(it.id)) }
        val byId = items.associateBy { it.word.id }
        val says = items.count { it.stage == WordStage.SAYS }
        return BabyWordsUiState(
            loading = false,
            focus = journal.focus.wordIds.mapNotNull(byId::get),
            today = activitiesForDay(content.activities, clock.nowMillis()),
            library = content.activities.groupBy { it.area }.toList(),
            groups = items.groupBy { it.word.category }.toList(),
            understands = says + items.count { it.stage == WordStage.UNDERSTANDS },
            says = says,
        )
    }

    private companion object {
        const val CUSTOM_CATEGORY = "Our family's words"
    }
}
