package com.kidlearn.content

import com.kidlearn.content.baby.BabyContentParser
import com.kidlearn.content.baby.FileBabyWordsRepository
import com.kidlearn.content.parse.ManifestException
import com.kidlearn.domain.model.BabyJournal
import com.kidlearn.domain.model.BabyWord
import com.kidlearn.domain.model.WordStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BabyWordsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(file: File) = FileBabyWordsRepository(file, Dispatchers.Unconfined) { "{}" }

    @Test
    fun `the shipped word list is valid`() {
        val content = BabyContentParser.parse(File("../../app/src/main/assets/baby/words.json").readText())
        assertTrue(content.words.size >= 30)
        val perArea = content.activities.groupBy { it.area }
        assertEquals(4, perArea.size)
        assertTrue(perArea.values.all { it.size >= 7 }) // at least a week without repeats
    }

    @Test
    fun `repeated ids are rejected`() {
        val word = """{"id":"a","word":"A","category":"c","play":"p"}"""
        assertThrows(ManifestException::class.java) {
            BabyContentParser.parse("""{"words":[$word,$word],"activities":[]}""")
        }
    }

    @Test
    fun `the journal survives a restart`() = runTest {
        val file = File(folder.root, "baby/journal.json")
        val saved = BabyJournal()
            .withCustomWord(BabyWord("custom-1", "Nani", "Family", "Say \"Nani\""))
            .withHomeWord("custom-1", "नानी")
            .withStage("ball", WordStage.SAYS, 5)
            .withStage("milk", WordStage.UNDERSTANDS, 6)
        repository(file).updateJournal { saved }
        repository(file).updateJournal { it.withHomeWord("milk", "दूध") } // replaces an existing file
        assertEquals(saved.withHomeWord("milk", "दूध"), repository(file).observeJournal().first())
    }

    @Test
    fun `a damaged journal is kept aside, not overwritten`() = runTest {
        val file = File(folder.root, "journal.json").apply { writeText("{ broken") }
        val repository = repository(file)
        assertEquals(BabyJournal(), repository.observeJournal().first())
        repository.updateJournal { it.withStage("ball", WordStage.SAYS, 1) }
        assertEquals("{ broken", File(folder.root, "journal.json.damaged").readText())
    }
}
