package com.kidlearn.domain

import com.kidlearn.domain.model.BabyActivity
import com.kidlearn.domain.model.BabyJournal
import com.kidlearn.domain.model.BabyWord
import com.kidlearn.domain.model.WordStage
import com.kidlearn.domain.usecase.activitiesForDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class BabyJournalTest {
    private val day = 24L * 60 * 60 * 1000
    private val start = 1000 * day
    private val words = listOf("a", "b", "c", "d", "e").map { BabyWord(it, it, "c", "p") }
    private fun BabyJournal.focusAt(now: Long) = withCurrentFocus(words, now)

    @Test
    fun `the same three words stay for a week and then the next ones follow`() {
        val first = BabyJournal().focusAt(start)
        assertEquals(listOf("a", "b", "c"), first.focus.wordIds)
        assertEquals(first, first.focusAt(start + 6 * day))
        assertEquals(listOf("d", "e", "a"), first.focusAt(start + 7 * day).focus.wordIds)
    }

    @Test
    fun `a word the baby says is replaced but an understood word stays`() {
        val journal = BabyJournal().focusAt(start)
            .withStage("a", WordStage.UNDERSTANDS, start)
            .withStage("b", WordStage.SAYS, start)
            .focusAt(start + day)
        assertEquals(listOf("a", "c", "d"), journal.focus.wordIds)
        assertEquals(start, journal.focus.chosenAtMillis)
    }

    @Test
    fun `focus shrinks when few words are left`() {
        val journal = words.drop(1).fold(BabyJournal()) { j, w -> j.withStage(w.id, WordStage.SAYS, start) }
        assertEquals(listOf("a"), journal.focusAt(start).focus.wordIds)
        assertEquals(listOf("a"), journal.focusAt(start).focusAt(start + 8 * day).focus.wordIds)
    }

    @Test
    fun `a new family word is practised straight away and can be removed`() {
        val custom = BabyWord("x", "Nani", "Family", "p")
        val journal = BabyJournal().focusAt(start).withCustomWord(custom)
        val all = journal.customWords + words
        assertEquals(listOf("x", "a", "b"), journal.withCurrentFocus(all, start + day).focus.wordIds)
        assertEquals(listOf("a", "b", "c"), journal.withoutCustomWord("x").focusAt(start + day).focus.wordIds)
    }

    @Test
    fun `stages keep first dates and can be undone`() {
        val says = BabyJournal().withStage("a", WordStage.UNDERSTANDS, 1).withStage("a", WordStage.SAYS, 2)
        assertEquals(1L, says.progress["a"]?.understoodAtMillis)
        assertEquals(WordStage.UNDERSTANDS, says.withStage("a", WordStage.UNDERSTANDS, 3).stageOf("a"))
        assertEquals(WordStage.NEW, says.withStage("a", WordStage.NEW, 3).stageOf("a"))
    }

    @Test
    fun `each area gets one activity that changes at local midnight`() {
        val games = listOf("0", "1", "2").map { BabyActivity(it, "think", it, "", "") } +
            listOf("m0", "m1").map { BabyActivity(it, "move", it, "", "") }
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        val midnight = 300 * day - 330 * 60_000L // 00:00 in India on day 300
        assertEquals(listOf("2", "m1"), activitiesForDay(games, midnight - 1, india).map { it.id })
        assertEquals(listOf("0", "m0"), activitiesForDay(games, midnight, india).map { it.id })
        assertEquals(emptyList<BabyActivity>(), activitiesForDay(emptyList(), midnight, india))
    }
}
