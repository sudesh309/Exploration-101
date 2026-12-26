package com.kidlearn.content.baby

import com.kidlearn.domain.model.BabyContent
import com.kidlearn.domain.model.BabyJournal
import com.kidlearn.domain.repository.BabyWordsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Keeps the journal in one JSON file. Writes go to a temp file that is then renamed, and a file
 * that cannot be read is set aside as `*.damaged` rather than overwritten.
 */
class FileBabyWordsRepository(
    private val journalFile: File,
    private val io: CoroutineDispatcher,
    private val readContent: () -> String,
) : BabyWordsRepository {
    private val mutex = Mutex()
    private val journal = MutableStateFlow<BabyJournal?>(null)

    override suspend fun content(): BabyContent = withContext(io) { BabyContentParser.parse(readContent()) }

    override fun observeJournal(): Flow<BabyJournal> =
        journal.onStart { mutex.withLock { ensureLoaded() } }.filterNotNull()

    override suspend fun updateJournal(transform: (BabyJournal) -> BabyJournal) = mutex.withLock {
        val before = ensureLoaded()
        val updated = transform(before)
        if (updated != before) {
            withContext(io) { write(updated) }
            journal.value = updated
        }
    }

    private fun write(updated: BabyJournal) {
        journalFile.parentFile?.mkdirs()
        val temp = File(journalFile.parentFile, "${journalFile.name}.tmp")
        temp.writeText(BabyJournalCodec.encode(updated))
        if (!temp.renameTo(journalFile)) throw IOException("Could not save the baby words journal")
    }

    /** Must be called with [mutex] held. */
    private suspend fun ensureLoaded(): BabyJournal {
        journal.value?.let { return it }
        val loaded = withContext(io) {
            if (!journalFile.isFile) return@withContext BabyJournal()
            val text = journalFile.readText()
            try {
                BabyJournalCodec.decode(text)
            } catch (e: IllegalArgumentException) { // includes SerializationException
                journalFile.renameTo(File(journalFile.parentFile, "${journalFile.name}.damaged"))
                BabyJournal()
            }
        }
        journal.value = loaded
        return loaded
    }
}
