package com.example.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

data class McqItem(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
)

data class ShortQuestionItem(
    val question: String = "",
    val answer: String = "",
)

data class LongQuestionItem(
    val question: String = "",
    val outline: String = "",
)

@Entity(tableName = "app_preferences")
data class AppPreferences(
    @PrimaryKey val id: Int = 1,
    val selectedProvince: String = "KP",
    val preferredPost: String = "PST",
    val schoolName: String = "",
    val languageCode: String = "EN",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "books")
data class DigitalBook(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val provinceCode: String = "KP",
    val boardName: String = "KPTBB",
    val gradeLevel: String = "Class 5",
    val subject: String = "General Science",
    val language: String = "English",
    val sourceType: String = "PDF",
    val localPdfPath: String = "",
    val pdfPageCount: Int = 0,
    val summary: String = "",
    val chapterCount: Long = 0L,
    val questionCount: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = DigitalBook::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["bookId"])],
)
data class DigitalChapter(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val bookId: String = "",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val digitalText: String = "",
    val keyPoints: List<String> = emptyList(),
    val mcqs: List<McqItem> = emptyList(),
    val shortQuestions: List<ShortQuestionItem> = emptyList(),
    val longQuestions: List<LongQuestionItem> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "papers")
data class GeneratedPaper(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val schoolName: String = "",
    val provinceCode: String = "KP",
    val gradeLevel: String = "Class 5",
    val subject: String = "General Science",
    val language: String = "English",
    val durationMinutes: Long = 90L,
    val totalMarks: Long = 50L,
    val mcqSection: List<McqItem> = emptyList(),
    val shortSection: List<ShortQuestionItem> = emptyList(),
    val longSection: List<LongQuestionItem> = emptyList(),
    val formattedPaperText: String = "",
    val answerKeyText: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_notes")
data class StudyNote(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val provinceCode: String = "KP",
    val postCode: String = "PST",
    val subject: String = "Pedagogy",
    val language: String = "English",
    val summary: String = "",
    val bulletPoints: List<String> = emptyList(),
    val fullContent: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mock_attempts")
data class MockTestAttempt(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val provinceCode: String = "KP",
    val postCode: String = "PST",
    val subject: String = "All Subjects",
    val totalQuestions: Long = 10L,
    val correctCount: Long = 0L,
    val scorePercent: Long = 0L,
    val timeSpentSeconds: Long = 0L,
    val weakTopics: List<String> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
)
