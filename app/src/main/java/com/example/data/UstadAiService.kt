package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.LongQuestionItem
import com.example.model.McqItem
import com.example.model.ProvinceOption
import com.example.model.ShortQuestionItem
import com.example.model.TeacherPostOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class DigitizedChapterResult(
    val chapterTitle: String,
    val bookSummary: String,
    val digitalText: String,
    val keyPoints: List<String>,
    val mcqs: List<McqItem>,
    val shortQuestions: List<ShortQuestionItem>,
    val longQuestions: List<LongQuestionItem>,
)

data class GeneratedPaperResult(
    val title: String,
    val mcqs: List<McqItem>,
    val shortQuestions: List<ShortQuestionItem>,
    val longQuestions: List<LongQuestionItem>,
    val formattedPaperText: String,
    val answerKeyText: String,
)

data class GeneratedStudyNoteResult(
    val title: String,
    val summary: String,
    val bulletPoints: List<String>,
    val fullContent: String,
)

data class MockQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val topic: String,
)

class UstadAiService {

    companion object {
        private const val TAG = "UstadAiService"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }

    private fun mcqItemSchema(): Schema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Question stem"),
            "options" to Schema.array(Schema.string(), description = "Exactly 4 answer choices"),
            "correctIndex" to Schema.integer(description = "Zero-based index 0 to 3 of correct option"),
            "explanation" to Schema.string(description = "Brief explanation of the correct answer"),
        )
    )

    private fun shortItemSchema(): Schema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Short question"),
            "answer" to Schema.string(description = "Concise model answer"),
        )
    )

    private fun longItemSchema(): Schema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Detailed/essay question"),
            "outline" to Schema.string(description = "Key marking points or answer outline"),
        )
    )

    private val digitizeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "chapterTitle" to Schema.string(description = "Clean chapter or unit title"),
                "bookSummary" to Schema.string(description = "2-sentence overview of the digitized textbook unit"),
                "digitalText" to Schema.string(description = "Clean, structured digital textbook text extracted and organized with headings"),
                "keyPoints" to Schema.array(Schema.string(), description = "5 to 8 concise bullet takeaways"),
                "mcqs" to Schema.array(mcqItemSchema(), description = "5 to 8 curriculum-aligned MCQs"),
                "shortQuestions" to Schema.array(shortItemSchema(), description = "4 to 5 short-answer questions"),
                "longQuestions" to Schema.array(longItemSchema(), description = "2 descriptive questions with answer outlines"),
            )
        )
    }

    private val paperSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Exam paper title"),
                "mcqs" to Schema.array(mcqItemSchema(), description = "Objective MCQ section"),
                "shortQuestions" to Schema.array(shortItemSchema(), description = "Short questions section"),
                "longQuestions" to Schema.array(longItemSchema(), description = "Descriptive/long questions section"),
            )
        )
    }

    private val studyNoteSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Study note title"),
                "summary" to Schema.string(description = "Concise 2-3 sentence summary"),
                "bulletPoints" to Schema.array(Schema.string(), description = "6 to 10 high-yield exam takeaways"),
                "fullContent" to Schema.string(description = "Detailed structured study guide with definitions, examples, and exam tips"),
            )
        )
    }

    private val mockTestSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "MCQ question stem"),
                            "options" to Schema.array(Schema.string(), description = "Exactly 4 options"),
                            "correctIndex" to Schema.integer(description = "Index 0..3 of correct option"),
                            "explanation" to Schema.string(description = "Clear explanation for review"),
                            "topic" to Schema.string(description = "Short topic tag e.g. Pedagogy, Science, English"),
                        )
                    ),
                    description = "List of MCQs for the mock test"
                )
            )
        )
    }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) },
    )

    private fun createDigitizeModels(systemPrompt: String) =
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, digitizeSchema, 8192, systemPrompt) to
            buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, digitizeSchema, 8192, systemPrompt)

    private fun createPaperModels(systemPrompt: String) =
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, paperSchema, 8192, systemPrompt) to
            buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, paperSchema, 8192, systemPrompt)

    private fun createNoteModels(systemPrompt: String) =
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, studyNoteSchema, 6144, systemPrompt) to
            buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, studyNoteSchema, 6144, systemPrompt)

    private fun createMockModels(systemPrompt: String) =
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, mockTestSchema, 8192, systemPrompt) to
            buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, mockTestSchema, 8192, systemPrompt)

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        inputContent: Content,
    ): String {
        suspend fun execute(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallback) }
    }

    suspend fun digitizeTextbookContent(
        province: ProvinceOption,
        gradeLevel: String,
        subject: String,
        language: String,
        chapterTitleHint: String,
        rawText: String,
        pageBitmaps: List<Bitmap>,
    ): DigitizedChapterResult {
        val sysPrompt = """
            You are an expert Pakistani curriculum editor specializing in ${province.nameEn} (${province.boardName}).
            Convert uploaded textbook pages or text into clean, accurate digital textbook content, study takeaways, and board-style questions.
            Preserve ${if (language == "Urdu") "Urdu script cleanly and accurately" else if (language == "Bilingual") "both English and Urdu cleanly" else "clear academic English"}.
            Output strictly valid JSON matching the schema.
        """.trimIndent()

        val (primary, fallback) = createDigitizeModels(sysPrompt)
        val promptContent = content {
            pageBitmaps.take(4).forEach { bmp ->
                image(bmp)
            }
            text(
                buildString {
                    appendLine("Digitize this textbook material for:")
                    appendLine("- Province/Board: ${province.nameEn} (${province.boardName})")
                    appendLine("- Class: $gradeLevel")
                    appendLine("- Subject: $subject")
                    appendLine("- Output Language: $language")
                    if (chapterTitleHint.isNotBlank()) {
                        appendLine("- Suggested Chapter Title: $chapterTitleHint")
                    }
                    if (rawText.isNotBlank()) {
                        appendLine("\nExtracted/Provided Textbook Text:\n${rawText.take(12000)}")
                    } else {
                        appendLine("\nRead the attached textbook page image(s) carefully and transcribe/digitize all concepts, key points, and generate MCQs, short questions, and long questions.")
                    }
                }
            )
        }

        val jsonStr = streamStructuredJson(primary, fallback, promptContent)
        require(jsonStr.isNotBlank()) { "AI returned an empty response while digitizing." }
        val json = JSONObject(jsonStr)
        return DigitizedChapterResult(
            chapterTitle = json.optString("chapterTitle", chapterTitleHint.ifBlank { "$subject Chapter" }),
            bookSummary = json.optString("bookSummary", "Digitized $gradeLevel $subject (${province.boardName})"),
            digitalText = json.optString("digitalText", rawText.ifBlank { "Digitized chapter content." }),
            keyPoints = parseStringArray(json.optJSONArray("keyPoints")),
            mcqs = parseMcqArray(json.optJSONArray("mcqs")),
            shortQuestions = parseShortArray(json.optJSONArray("shortQuestions")),
            longQuestions = parseLongArray(json.optJSONArray("longQuestions")),
        )
    }

    suspend fun generateExamPaper(
        province: ProvinceOption,
        schoolName: String,
        gradeLevel: String,
        subject: String,
        topicOrChapters: String,
        sourceContext: String,
        language: String,
        mcqCount: Int,
        shortCount: Int,
        longCount: Int,
        durationMinutes: Int,
        totalMarks: Int,
    ): GeneratedPaperResult {
        val sysPrompt = """
            You are a senior Pakistani Board exam paper setter for ${province.nameEn} (${province.boardName}).
            Generate balanced, unambiguous, curriculum-aligned exam questions and a matching answer key.
            Respect the requested language ($language). Output strictly valid JSON matching the schema.
        """.trimIndent()

        val (primary, fallback) = createPaperModels(sysPrompt)
        val promptContent = content {
            text(
                buildString {
                    appendLine("Create a complete exam paper with:")
                    appendLine("- Province/Board: ${province.nameEn} (${province.boardName})")
                    appendLine("- Class: $gradeLevel")
                    appendLine("- Subject: $subject")
                    appendLine("- Topics / Chapters: $topicOrChapters")
                    appendLine("- Language: $language")
                    appendLine("- Exact Counts: $mcqCount MCQs (4 options each), $shortCount Short Questions, $longCount Long Questions.")
                    if (sourceContext.isNotBlank()) {
                        appendLine("\nBase questions primarily on this digitized textbook content:\n${sourceContext.take(10000)}")
                    }
                }
            )
        }

        val jsonStr = streamStructuredJson(primary, fallback, promptContent)
        require(jsonStr.isNotBlank()) { "AI returned an empty response while generating paper." }
        val json = JSONObject(jsonStr)
        val title = json.optString("title", "$gradeLevel $subject Exam Paper")
        val mcqs = parseMcqArray(json.optJSONArray("mcqs")).take(mcqCount.coerceAtLeast(1))
        val shorts = parseShortArray(json.optJSONArray("shortQuestions")).take(shortCount.coerceAtLeast(0))
        val longs = parseLongArray(json.optJSONArray("longQuestions")).take(longCount.coerceAtLeast(0))

        val formattedPaper = formatPaperText(
            title = title,
            schoolName = schoolName,
            province = province,
            gradeLevel = gradeLevel,
            subject = subject,
            durationMinutes = durationMinutes,
            totalMarks = totalMarks,
            mcqs = mcqs,
            shorts = shorts,
            longs = longs,
        )
        val answerKey = formatAnswerKeyText(title, mcqs, shorts, longs)

        return GeneratedPaperResult(
            title = title,
            mcqs = mcqs,
            shortQuestions = shorts,
            longQuestions = longs,
            formattedPaperText = formattedPaper,
            answerKeyText = answerKey,
        )
    }

    suspend fun generateStudyNote(
        province: ProvinceOption,
        post: TeacherPostOption,
        subject: String,
        topic: String,
        language: String,
    ): GeneratedStudyNoteResult {
        val sysPrompt = """
            You are an expert teacher educator preparing candidates for ${province.nameEn} (${province.examAuthority}) recruitment and ${province.boardName} curriculum mastery.
            Produce clear, exam-oriented study notes tailored for the ${post.shortTitle} (${post.fullTitleEn}) cadre.
            Use requested language ($language). Output strictly valid JSON matching the schema.
        """.trimIndent()

        val (primary, fallback) = createNoteModels(sysPrompt)
        val promptContent = content {
            text(
                """
                Generate comprehensive, easy-to-revise study notes for:
                - Province & Exam Authority: ${province.nameEn} (${province.examAuthority} / ${province.boardName})
                - Target Teaching Post: ${post.shortTitle} (${post.fullTitleEn} - ${post.bps})
                - Subject: $subject
                - Topic: $topic
                - Language: $language
                Include definitions, textbook-aligned concepts, and practical classroom/exam tips.
                """.trimIndent()
            )
        }

        val jsonStr = streamStructuredJson(primary, fallback, promptContent)
        require(jsonStr.isNotBlank()) { "AI returned an empty response while generating study notes." }
        val json = JSONObject(jsonStr)
        return GeneratedStudyNoteResult(
            title = json.optString("title", "$post: $topic"),
            summary = json.optString("summary", "High-yield notes for ${post.shortTitle} preparation."),
            bulletPoints = parseStringArray(json.optJSONArray("bulletPoints")),
            fullContent = json.optString("fullContent", ""),
        )
    }

    suspend fun generateMockTest(
        province: ProvinceOption,
        post: TeacherPostOption,
        subjectFocus: String,
        questionCount: Int,
        language: String,
        sourceContext: String = "",
    ): List<MockQuestion> {
        val sysPrompt = """
            You are an official ${province.examAuthority} test constructor for ${province.nameEn} teacher recruitment (${post.shortTitle} - ${post.fullTitleEn}).
            Create realistic, non-trivial multiple-choice questions matching ${province.boardName} textbooks and ETEA/KPPSC exam patterns.
            Output strictly valid JSON matching the schema.
        """.trimIndent()

        val (primary, fallback) = createMockModels(sysPrompt)
        val promptContent = content {
            text(
                buildString {
                    appendLine("Generate exactly $questionCount MCQs for:")
                    appendLine("- Province/Authority: ${province.nameEn} (${province.examAuthority})")
                    appendLine("- Post: ${post.shortTitle} (${post.fullTitleEn}, ${post.bps})")
                    appendLine("- Subject Focus: $subjectFocus")
                    appendLine("- Language: $language")
                    appendLine("- Syllabus Breakdown Reference: ${post.syllabusBreakdown.joinToString { "${it.topic} (${it.percentage}%)" }}")
                    if (sourceContext.isNotBlank()) {
                        appendLine("\nReference Digitized Textbook Content:\n${sourceContext.take(8000)}")
                    }
                }
            )
        }

        val jsonStr = streamStructuredJson(primary, fallback, promptContent)
        require(jsonStr.isNotBlank()) { "AI returned an empty response while building mock test." }
        val json = JSONObject(jsonStr)
        val array = json.optJSONArray("questions") ?: JSONArray()
        val results = mutableListOf<MockQuestion>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val q = item.optString("question").trim()
            val opts = parseStringArray(item.optJSONArray("options")).let { list ->
                when {
                    list.size >= 4 -> list.take(4)
                    else -> list + List(4 - list.size) { "Option ${it + list.size + 1}" }
                }
            }
            if (q.isNotBlank()) {
                results.add(
                    MockQuestion(
                        question = q,
                        options = opts,
                        correctIndex = item.optInt("correctIndex", 0).coerceIn(0, 3),
                        explanation = item.optString("explanation", "Review the textbook concept."),
                        topic = item.optString("topic", subjectFocus),
                    )
                )
            }
        }
        return results
    }

    private fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).trim().takeIf { it.isNotEmpty() }
        }
    }

    private fun parseMcqArray(arr: JSONArray?): List<McqItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = obj.optString("question").trim()
            if (q.isEmpty()) return@mapNotNull null
            val rawOpts = parseStringArray(obj.optJSONArray("options"))
            val opts = if (rawOpts.size >= 4) rawOpts.take(4) else rawOpts + List(4 - rawOpts.size) { "Option ${it + 1}" }
            McqItem(
                question = q,
                options = opts,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                explanation = obj.optString("explanation", ""),
            )
        }
    }

    private fun parseShortArray(arr: JSONArray?): List<ShortQuestionItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = obj.optString("question").trim()
            if (q.isEmpty()) return@mapNotNull null
            ShortQuestionItem(
                question = q,
                answer = obj.optString("answer", ""),
            )
        }
    }

    private fun parseLongArray(arr: JSONArray?): List<LongQuestionItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = obj.optString("question").trim()
            if (q.isEmpty()) return@mapNotNull null
            LongQuestionItem(
                question = q,
                outline = obj.optString("outline", ""),
            )
        }
    }

    private fun formatPaperText(
        title: String,
        schoolName: String,
        province: ProvinceOption,
        gradeLevel: String,
        subject: String,
        durationMinutes: Int,
        totalMarks: Int,
        mcqs: List<McqItem>,
        shorts: List<ShortQuestionItem>,
        longs: List<LongQuestionItem>,
    ): String = buildString {
        if (schoolName.isNotBlank()) appendLine(schoolName.uppercase())
        appendLine(title)
        appendLine("${province.nameEn} (${province.boardName}) | $gradeLevel | $subject")
        appendLine("Time Allowed: $durationMinutes mins   |   Total Marks: $totalMarks")
        appendLine("=".repeat(44))
        if (mcqs.isNotEmpty()) {
            appendLine("\nSECTION A — OBJECTIVE (MCQs)")
            mcqs.forEachIndexed { idx, m ->
                appendLine("${idx + 1}. ${m.question}")
                val labels = listOf("A", "B", "C", "D")
                m.options.forEachIndexed { oIdx, opt ->
                    appendLine("   (${labels.getOrElse(oIdx) { "?" }}) $opt")
                }
            }
        }
        if (shorts.isNotEmpty()) {
            appendLine("\nSECTION B — SHORT QUESTIONS")
            shorts.forEachIndexed { idx, sq ->
                appendLine("${idx + 1}. ${sq.question}")
            }
        }
        if (longs.isNotEmpty()) {
            appendLine("\nSECTION C — DESCRIPTIVE / LONG QUESTIONS")
            longs.forEachIndexed { idx, lq ->
                appendLine("${idx + 1}. ${lq.question}")
            }
        }
    }

    private fun formatAnswerKeyText(
        title: String,
        mcqs: List<McqItem>,
        shorts: List<ShortQuestionItem>,
        longs: List<LongQuestionItem>,
    ): String = buildString {
        appendLine("ANSWER KEY — $title")
        appendLine("=".repeat(40))
        if (mcqs.isNotEmpty()) {
            appendLine("\nSection A (MCQs):")
            val labels = listOf("A", "B", "C", "D")
            mcqs.forEachIndexed { idx, m ->
                val ansLabel = labels.getOrElse(m.correctIndex) { "A" }
                val ansText = m.options.getOrElse(m.correctIndex) { "" }
                appendLine("${idx + 1}. ($ansLabel) $ansText")
                if (m.explanation.isNotBlank()) appendLine("    Note: ${m.explanation}")
            }
        }
        if (shorts.isNotEmpty()) {
            appendLine("\nSection B (Short Answers):")
            shorts.forEachIndexed { idx, sq ->
                appendLine("${idx + 1}. ${sq.answer}")
            }
        }
        if (longs.isNotEmpty()) {
            appendLine("\nSection C (Marking Outlines):")
            longs.forEachIndexed { idx, lq ->
                appendLine("${idx + 1}. ${lq.outline}")
            }
        }
    }
}
