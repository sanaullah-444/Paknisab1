package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.AppPreferences
import com.example.model.DigitalBook
import com.example.model.DigitalChapter
import com.example.model.GeneratedPaper
import com.example.model.MockTestAttempt
import com.example.model.StudyNote
import kotlinx.coroutines.flow.Flow

@Dao
interface UstadDao {

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    fun observePreferences(): Flow<AppPreferences?>

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    suspend fun getPreferencesOnce(): AppPreferences?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreferences(prefs: AppPreferences)

    @Query("SELECT * FROM books ORDER BY createdAtMillis DESC")
    fun observeBooks(): Flow<List<DigitalBook>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: String): DigitalBook?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: DigitalBook)

    @Update
    suspend fun updateBook(book: DigitalBook)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: String)

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterNumber ASC")
    fun observeChapters(bookId: String): Flow<List<DigitalChapter>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterNumber ASC")
    suspend fun getChaptersForBookOnce(bookId: String): List<DigitalChapter>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: DigitalChapter)

    @Query("SELECT * FROM papers ORDER BY createdAtMillis DESC")
    fun observePapers(): Flow<List<GeneratedPaper>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaper(paper: GeneratedPaper)

    @Query("DELETE FROM papers WHERE id = :paperId")
    suspend fun deletePaperById(paperId: String)

    @Query("SELECT * FROM study_notes ORDER BY createdAtMillis DESC")
    fun observeStudyNotes(): Flow<List<StudyNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNote(note: StudyNote)

    @Query("DELETE FROM study_notes WHERE id = :noteId")
    suspend fun deleteStudyNoteById(noteId: String)

    @Query("SELECT * FROM mock_attempts ORDER BY createdAtMillis DESC")
    fun observeMockAttempts(): Flow<List<MockTestAttempt>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockAttempt(attempt: MockTestAttempt)
}
