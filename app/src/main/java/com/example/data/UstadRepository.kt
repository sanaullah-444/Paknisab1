package com.example.data

import com.example.data.local.UstadDao
import com.example.model.AppPreferences
import com.example.model.DigitalBook
import com.example.model.DigitalChapter
import com.example.model.GeneratedPaper
import com.example.model.MockTestAttempt
import com.example.model.ProvinceOption
import com.example.model.StudyNote
import com.example.model.TeacherPostOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class UstadRepository(
    private val dao: UstadDao,
) {

    fun observePreferences(): Flow<AppPreferences?> = dao.observePreferences()

    suspend fun ensurePreferences(): Result<Unit> = try {
        if (dao.getPreferencesOnce() == null) {
            dao.savePreferences(AppPreferences())
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePreferences(
        selectedProvince: String,
        preferredPost: String,
        schoolName: String,
        languageCode: String,
    ): Result<Unit> = try {
        dao.savePreferences(
            AppPreferences(
                id = 1,
                selectedProvince = ProvinceOption.fromCode(selectedProvince).code,
                preferredPost = TeacherPostOption.fromCode(preferredPost).code,
                schoolName = schoolName.take(120),
                languageCode = if (languageCode == "UR") "UR" else "EN",
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeBooks(): Flow<List<DigitalBook>> = dao.observeBooks()

    fun observeChapters(bookId: String): Flow<List<DigitalChapter>> = dao.observeChapters(bookId)

    suspend fun getChaptersForBook(bookId: String): Result<List<DigitalChapter>> = try {
        Result.success(dao.getChaptersForBookOnce(bookId))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveDigitizedBookWithChapter(
        book: DigitalBook,
        chapter: DigitalChapter,
        existingBookId: String? = null,
    ): Result<String> = try {
        val addedQuestions = (chapter.mcqs.size + chapter.shortQuestions.size + chapter.longQuestions.size).toLong()
        val now = System.currentTimeMillis()
        val targetBookId: String
        val chapterNumber: Long

        if (existingBookId.isNullOrBlank()) {
            val targetId = book.id.ifBlank { UUID.randomUUID().toString() }
            targetBookId = targetId
            chapterNumber = 1L
            dao.insertBook(
                book.copy(
                    id = targetBookId,
                    chapterCount = 1L,
                    questionCount = addedQuestions,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
            )
        } else {
            targetBookId = existingBookId
            val existing = dao.getBookById(existingBookId)
            val currentChapters = existing?.chapterCount ?: 0L
            val currentQuestions = existing?.questionCount ?: 0L
            chapterNumber = (currentChapters + 1L).coerceAtMost(100L)
            if (existing != null) {
                dao.updateBook(
                    existing.copy(
                        localPdfPath = existing.localPdfPath.ifBlank { book.localPdfPath },
                        pdfPageCount = if (existing.pdfPageCount > 0) existing.pdfPageCount else book.pdfPageCount,
                        chapterCount = chapterNumber,
                        questionCount = (currentQuestions + addedQuestions).coerceAtMost(1000L),
                        updatedAtMillis = now,
                    )
                )
            }
        }

        dao.insertChapter(
            chapter.copy(
                id = UUID.randomUUID().toString(),
                bookId = targetBookId,
                chapterNumber = chapterNumber,
                createdAtMillis = now,
            )
        )
        Result.success(targetBookId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveOfflinePdfBook(book: DigitalBook): Result<String> = try {
        val now = System.currentTimeMillis()
        val id = book.id.ifBlank { UUID.randomUUID().toString() }
        dao.insertBook(
            book.copy(
                id = id,
                sourceType = "PDF",
                chapterCount = 0L,
                questionCount = 0L,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteBook(bookId: String): Result<Unit> = try {
        val existing = dao.getBookById(bookId)
        if (existing != null && existing.localPdfPath.isNotBlank()) {
            PdfAndDocumentHelper.deleteLocalPdfIfExists(existing.localPdfPath)
        }
        dao.deleteBookById(bookId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observePapers(): Flow<List<GeneratedPaper>> = dao.observePapers()

    suspend fun savePaper(paper: GeneratedPaper): Result<String> = try {
        val newId = UUID.randomUUID().toString()
        dao.insertPaper(paper.copy(id = newId, createdAtMillis = System.currentTimeMillis()))
        Result.success(newId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deletePaper(paperId: String): Result<Unit> = try {
        dao.deletePaperById(paperId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeStudyNotes(): Flow<List<StudyNote>> = dao.observeStudyNotes()

    suspend fun saveStudyNote(note: StudyNote): Result<String> = try {
        val newId = UUID.randomUUID().toString()
        dao.insertStudyNote(note.copy(id = newId, createdAtMillis = System.currentTimeMillis()))
        Result.success(newId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteStudyNote(noteId: String): Result<Unit> = try {
        dao.deleteStudyNoteById(noteId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeMockAttempts(): Flow<List<MockTestAttempt>> = dao.observeMockAttempts()

    suspend fun saveMockAttempt(attempt: MockTestAttempt): Result<String> = try {
        val newId = UUID.randomUUID().toString()
        val total = attempt.totalQuestions.coerceIn(1L, 100L)
        val correct = attempt.correctCount.coerceIn(0L, total)
        val pct = ((correct * 100L) / total).coerceIn(0L, 100L)
        dao.insertMockAttempt(
            attempt.copy(
                id = newId,
                totalQuestions = total,
                correctCount = correct,
                scorePercent = pct,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
        Result.success(newId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
