package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MockQuestion
import com.example.data.PdfAndDocumentHelper
import com.example.data.UstadAiService
import com.example.data.UstadRepository
import com.example.model.DigitalBook
import com.example.model.DigitalChapter
import com.example.model.GeneratedPaper
import com.example.model.MockTestAttempt
import com.example.model.ProvinceOption
import com.example.model.StudyNote
import com.example.model.TeacherPostOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface AsyncActionState {
    data object Idle : AsyncActionState
    data class Working(val statusText: String) : AsyncActionState
    data class Success(val message: String) : AsyncActionState
    data class Error(val message: String) : AsyncActionState
}

enum class MainTab {
    HOME,
    BOOKS,
    PAPERS,
    PREP,
}

data class MockSessionState(
    val isActive: Boolean = false,
    val title: String = "",
    val province: ProvinceOption = ProvinceOption.KP,
    val post: TeacherPostOption = TeacherPostOption.PST,
    val subject: String = "All Subjects",
    val questions: List<MockQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val elapsedSeconds: Int = 0,
    val isSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val weakTopics: List<String> = emptyList(),
)

class UstadViewModel(
    private val repository: UstadRepository,
    private val aiService: UstadAiService,
) : ViewModel() {

    companion object {
        private const val TAG = "UstadViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private val _activeTab = MutableStateFlow(MainTab.HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _selectedProvince = MutableStateFlow(ProvinceOption.KP)
    val selectedProvince: StateFlow<ProvinceOption> = _selectedProvince.asStateFlow()

    private val _selectedPost = MutableStateFlow(TeacherPostOption.PST)
    val selectedPost: StateFlow<TeacherPostOption> = _selectedPost.asStateFlow()

    private val _isUrduUi = MutableStateFlow(false)
    val isUrduUi: StateFlow<Boolean> = _isUrduUi.asStateFlow()

    private val _schoolName = MutableStateFlow("")
    val schoolName: StateFlow<String> = _schoolName.asStateFlow()

    private val _selectedBookId = MutableStateFlow<String?>(null)
    val selectedBookId: StateFlow<String?> = _selectedBookId.asStateFlow()

    private val _selectedBookGrade = MutableStateFlow<String?>(null)
    val selectedBookGrade: StateFlow<String?> = _selectedBookGrade.asStateFlow()

    private val _selectedPaper = MutableStateFlow<GeneratedPaper?>(null)
    val selectedPaper: StateFlow<GeneratedPaper?> = _selectedPaper.asStateFlow()

    private val _selectedNote = MutableStateFlow<StudyNote?>(null)
    val selectedNote: StateFlow<StudyNote?> = _selectedNote.asStateFlow()

    private val _paperSourceBook = MutableStateFlow<DigitalBook?>(null)
    val paperSourceBook: StateFlow<DigitalBook?> = _paperSourceBook.asStateFlow()

    private val _digitizeAction = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val digitizeAction: StateFlow<AsyncActionState> = _digitizeAction.asStateFlow()

    private val _paperAction = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val paperAction: StateFlow<AsyncActionState> = _paperAction.asStateFlow()

    private val _noteAction = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val noteAction: StateFlow<AsyncActionState> = _noteAction.asStateFlow()

    private val _mockAction = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val mockAction: StateFlow<AsyncActionState> = _mockAction.asStateFlow()

    private val _mockSession = MutableStateFlow(MockSessionState())
    val mockSession: StateFlow<MockSessionState> = _mockSession.asStateFlow()

    private var timerJob: Job? = null

    val booksState: StateFlow<DataState<List<DigitalBook>>> = repository.observeBooks()
        .map<List<DigitalBook>, DataState<List<DigitalBook>>> { DataState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(DataState.Error(error.localizedMessage ?: "Failed to load books."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    @Suppress("OPT_IN_USAGE")
    val chaptersState: StateFlow<DataState<List<DigitalChapter>>> = _selectedBookId
        .flatMapLatest { bookId ->
            if (bookId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                repository.observeChapters(bookId)
                    .map<List<DigitalChapter>, DataState<List<DigitalChapter>>> { DataState.Success(it) }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        emit(DataState.Error(error.localizedMessage ?: "Failed to load chapters."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Success(emptyList()))

    val papersState: StateFlow<DataState<List<GeneratedPaper>>> = repository.observePapers()
        .map<List<GeneratedPaper>, DataState<List<GeneratedPaper>>> { DataState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(DataState.Error(error.localizedMessage ?: "Failed to load papers."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val studyNotesState: StateFlow<DataState<List<StudyNote>>> = repository.observeStudyNotes()
        .map<List<StudyNote>, DataState<List<StudyNote>>> { DataState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(DataState.Error(error.localizedMessage ?: "Failed to load study notes."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    val mockAttemptsState: StateFlow<DataState<List<MockTestAttempt>>> = repository.observeMockAttempts()
        .map<List<MockTestAttempt>, DataState<List<MockTestAttempt>>> { DataState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(DataState.Error(error.localizedMessage ?: "Failed to load mock attempts."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Loading)

    init {
        viewModelScope.launch {
            repository.ensurePreferences()
        }
        viewModelScope.launch {
            repository.observePreferences().collect { prefs ->
                if (prefs != null) {
                    _selectedProvince.value = ProvinceOption.fromCode(prefs.selectedProvince)
                    _selectedPost.value = TeacherPostOption.fromCode(prefs.preferredPost)
                    _schoolName.value = prefs.schoolName
                    _isUrduUi.value = prefs.languageCode == "UR"
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun selectProvince(province: ProvinceOption) {
        _selectedProvince.value = province
        saveCurrentPreferences()
    }

    fun selectPost(post: TeacherPostOption) {
        _selectedPost.value = post
        saveCurrentPreferences()
    }

    fun toggleLanguage() {
        _isUrduUi.value = !_isUrduUi.value
        saveCurrentPreferences()
    }

    fun updateSchoolName(name: String) {
        _schoolName.value = name.take(120)
        saveCurrentPreferences()
    }

    private fun saveCurrentPreferences() {
        viewModelScope.launch {
            repository.updatePreferences(
                selectedProvince = _selectedProvince.value.code,
                preferredPost = _selectedPost.value.code,
                schoolName = _schoolName.value,
                languageCode = if (_isUrduUi.value) "UR" else "EN",
            )
        }
    }

    fun openBook(bookId: String?) {
        _selectedBookId.value = bookId
    }

    fun selectBookGrade(gradeKey: String?) {
        _selectedBookGrade.value = gradeKey
    }

    fun openPaper(paper: GeneratedPaper?) {
        _selectedPaper.value = paper
    }

    fun openNote(note: StudyNote?) {
        _selectedNote.value = note
    }

    fun createPaperFromBook(book: DigitalBook) {
        _paperSourceBook.value = book
        _selectedBookId.value = null
        _activeTab.value = MainTab.PAPERS
    }

    fun clearPaperSourceBook() {
        _paperSourceBook.value = null
    }

    fun clearActionStates() {
        _digitizeAction.value = AsyncActionState.Idle
        _paperAction.value = AsyncActionState.Idle
        _noteAction.value = AsyncActionState.Idle
        _mockAction.value = AsyncActionState.Idle
    }

    fun saveOfflinePdfBook(
        context: Context,
        province: ProvinceOption,
        bookTitle: String,
        gradeLevel: String,
        subject: String,
        language: String,
        pdfUri: Uri?,
    ) {
        viewModelScope.launch {
            if (pdfUri == null) {
                _digitizeAction.value = AsyncActionState.Error("Please select a PDF book file first.")
                return@launch
            }
            _digitizeAction.value = AsyncActionState.Working("Saving PDF book offline…")
            try {
                val bookId = java.util.UUID.randomUUID().toString()
                val (localPath, pageCount) = PdfAndDocumentHelper.copyPdfToInternalStorage(
                    context = context,
                    sourceUri = pdfUri,
                    bookId = bookId,
                )
                val finalTitle = bookTitle.trim().ifBlank { "${province.boardName} $gradeLevel $subject" }
                val book = DigitalBook(
                    id = bookId,
                    title = finalTitle,
                    provinceCode = province.code,
                    boardName = province.boardName,
                    gradeLevel = gradeLevel,
                    subject = subject,
                    language = language,
                    sourceType = "PDF",
                    localPdfPath = localPath,
                    pdfPageCount = pageCount,
                    summary = "Saved offline PDF ($pageCount pages) • ${province.nameEn} (${province.boardName})",
                )
                repository.saveOfflinePdfBook(book).fold(
                    onSuccess = { savedId ->
                        _digitizeAction.value = AsyncActionState.Success(
                            "Saved \"$finalTitle\" offline ($pageCount pages) under ${province.nameEn}."
                        )
                        _selectedProvince.value = province
                        saveCurrentPreferences()
                        _selectedBookGrade.value = gradeLevel
                        _selectedBookId.value = savedId
                    },
                    onFailure = { err ->
                        PdfAndDocumentHelper.deleteLocalPdfIfExists(localPath)
                        _digitizeAction.value = AsyncActionState.Error(
                            err.localizedMessage ?: "Failed to save PDF book."
                        )
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Offline PDF save failed", e)
                _digitizeAction.value = AsyncActionState.Error(
                    e.localizedMessage ?: "Failed to save PDF book locally."
                )
            }
        }
    }

    fun digitizeFromSavedLocalPdf(
        book: DigitalBook,
        startPageOneBased: Int,
    ) {
        viewModelScope.launch {
            if (book.localPdfPath.isBlank()) {
                _digitizeAction.value = AsyncActionState.Error("No saved PDF file attached to this book.")
                return@launch
            }
            _digitizeAction.value = AsyncActionState.Working("Reading pages from saved PDF…")
            try {
                val bitmaps = PdfAndDocumentHelper.renderLocalPdfPagesToBitmaps(
                    filePath = book.localPdfPath,
                    startPageZeroBased = (startPageOneBased - 1).coerceAtLeast(0),
                    maxPages = 3,
                )
                if (bitmaps.isEmpty()) {
                    _digitizeAction.value = AsyncActionState.Error("Could not read pages from saved PDF.")
                    return@launch
                }
                _digitizeAction.value = AsyncActionState.Working("Digitizing into notes & questions…")
                val province = ProvinceOption.fromCode(book.provinceCode)
                val endPage = (startPageOneBased + bitmaps.size - 1).coerceAtMost(book.pdfPageCount.coerceAtLeast(startPageOneBased))
                val result = aiService.digitizeTextbookContent(
                    province = province,
                    gradeLevel = book.gradeLevel,
                    subject = book.subject,
                    language = book.language,
                    chapterTitleHint = "Pages $startPageOneBased–$endPage",
                    rawText = "",
                    pageBitmaps = bitmaps,
                )
                val chapter = DigitalChapter(
                    chapterNumber = 1L,
                    title = result.chapterTitle,
                    digitalText = result.digitalText,
                    keyPoints = result.keyPoints,
                    mcqs = result.mcqs,
                    shortQuestions = result.shortQuestions,
                    longQuestions = result.longQuestions,
                )
                repository.saveDigitizedBookWithChapter(
                    book = book,
                    chapter = chapter,
                    existingBookId = book.id,
                ).fold(
                    onSuccess = {
                        _digitizeAction.value = AsyncActionState.Success(
                            "Digitized \"${result.chapterTitle}\" (${result.mcqs.size} MCQs added)."
                        )
                    },
                    onFailure = { err ->
                        _digitizeAction.value = AsyncActionState.Error(
                            err.localizedMessage ?: "Failed to save digitized chapter."
                        )
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Local PDF digitization timed out", e)
                _digitizeAction.value = AsyncActionState.Error("Digitization timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Local PDF digitization failed", e)
                _digitizeAction.value = AsyncActionState.Error(
                    e.localizedMessage ?: "Failed to digitize saved PDF pages."
                )
            }
        }
    }

    fun digitizeTextbook(
        context: Context,
        province: ProvinceOption,
        bookTitle: String,
        gradeLevel: String,
        subject: String,
        language: String,
        chapterTitleHint: String,
        rawText: String,
        pdfUri: Uri?,
        pdfStartPageOneBased: Int,
        imageUri: Uri?,
        existingBookId: String? = null,
    ) {
        viewModelScope.launch {
            _digitizeAction.value = AsyncActionState.Working("Reading textbook material…")
            try {
                val bitmaps = mutableListOf<Bitmap>()
                var sourceType = "TEXT"
                var savedPdfPath = ""
                var savedPdfPages = 0
                var cleanupPdfOnFailure = false
                val generatedBookId = existingBookId ?: java.util.UUID.randomUUID().toString()
                val existingBook = if (existingBookId != null) {
                    (booksState.value as? DataState.Success)?.data?.firstOrNull { it.id == existingBookId }
                } else {
                    null
                }
                val existingAlreadyHasPdf = !existingBook?.localPdfPath.isNullOrBlank()

                if (pdfUri != null) {
                    sourceType = "PDF"
                    val storageKey = if (existingAlreadyHasPdf) {
                        "${generatedBookId}_chapter_${System.currentTimeMillis()}"
                    } else {
                        generatedBookId
                    }
                    val (copiedPath, pageCount) = PdfAndDocumentHelper.copyPdfToInternalStorage(
                        context = context,
                        sourceUri = pdfUri,
                        bookId = storageKey,
                    )
                    val rendered = try {
                        PdfAndDocumentHelper.renderLocalPdfPagesToBitmaps(
                            filePath = copiedPath,
                            startPageZeroBased = (pdfStartPageOneBased - 1).coerceAtLeast(0),
                            maxPages = 3,
                        )
                    } catch (e: Exception) {
                        PdfAndDocumentHelper.deleteLocalPdfIfExists(copiedPath)
                        throw e
                    }
                    if (existingAlreadyHasPdf) {
                        // Existing book already owns its offline PDF; keep only the rendered page bitmaps.
                        PdfAndDocumentHelper.deleteLocalPdfIfExists(copiedPath)
                    } else {
                        savedPdfPath = copiedPath
                        savedPdfPages = pageCount
                        cleanupPdfOnFailure = true
                    }
                    bitmaps.addAll(rendered)
                } else if (imageUri != null) {
                    sourceType = "IMAGE"
                    PdfAndDocumentHelper.loadScaledBitmapFromUri(context, imageUri)?.let {
                        bitmaps.add(it)
                    }
                }

                if (bitmaps.isEmpty() && rawText.isBlank()) {
                    if (cleanupPdfOnFailure && savedPdfPath.isNotBlank()) {
                        PdfAndDocumentHelper.deleteLocalPdfIfExists(savedPdfPath)
                    }
                    _digitizeAction.value = AsyncActionState.Error(
                        "Please select a PDF, choose a textbook page photo, or paste chapter text."
                    )
                    return@launch
                }

                _digitizeAction.value = AsyncActionState.Working("Digitizing into chapters & questions…")
                val result = try {
                    aiService.digitizeTextbookContent(
                        province = province,
                        gradeLevel = gradeLevel,
                        subject = subject,
                        language = language,
                        chapterTitleHint = chapterTitleHint,
                        rawText = rawText,
                        pageBitmaps = bitmaps,
                    )
                } catch (e: Exception) {
                    if (cleanupPdfOnFailure && savedPdfPath.isNotBlank()) {
                        PdfAndDocumentHelper.deleteLocalPdfIfExists(savedPdfPath)
                    }
                    throw e
                }

                val book = DigitalBook(
                    id = generatedBookId,
                    title = bookTitle.trim().ifBlank { "${province.boardName} $gradeLevel $subject" },
                    provinceCode = province.code,
                    boardName = province.boardName,
                    gradeLevel = gradeLevel,
                    subject = subject,
                    language = language,
                    sourceType = sourceType,
                    localPdfPath = savedPdfPath,
                    pdfPageCount = savedPdfPages,
                    summary = result.bookSummary,
                )
                val chapter = DigitalChapter(
                    chapterNumber = 1L,
                    title = result.chapterTitle,
                    digitalText = result.digitalText,
                    keyPoints = result.keyPoints,
                    mcqs = result.mcqs,
                    shortQuestions = result.shortQuestions,
                    longQuestions = result.longQuestions,
                )

                repository.saveDigitizedBookWithChapter(
                    book = book,
                    chapter = chapter,
                    existingBookId = existingBookId,
                ).fold(
                    onSuccess = { savedBookId ->
                        _digitizeAction.value = AsyncActionState.Success(
                            "Digitized \"${result.chapterTitle}\" with ${result.mcqs.size} MCQs and study notes."
                        )
                        _selectedProvince.value = province
                        saveCurrentPreferences()
                        _selectedBookGrade.value = gradeLevel
                        _selectedBookId.value = savedBookId
                    },
                    onFailure = { err ->
                        if (cleanupPdfOnFailure && savedPdfPath.isNotBlank()) {
                            PdfAndDocumentHelper.deleteLocalPdfIfExists(savedPdfPath)
                        }
                        _digitizeAction.value = AsyncActionState.Error(
                            err.localizedMessage ?: "Failed to save digitized book."
                        )
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Digitization timed out", e)
                _digitizeAction.value = AsyncActionState.Error("Digitization timed out. Try fewer PDF pages or shorter text.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Digitization failed", e)
                _digitizeAction.value = AsyncActionState.Error(e.localizedMessage ?: "Failed to digitize textbook.")
            }
        }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            if (_selectedBookId.value == bookId) _selectedBookId.value = null
            repository.deleteBook(bookId)
        }
    }

    fun generateExamPaper(
        schoolNameInput: String,
        gradeLevel: String,
        subject: String,
        topics: String,
        language: String,
        mcqCount: Int,
        shortCount: Int,
        longCount: Int,
        durationMinutes: Int,
        totalMarks: Int,
        sourceBook: DigitalBook?,
    ) {
        viewModelScope.launch {
            _paperAction.value = AsyncActionState.Working("Crafting exam paper & answer key…")
            try {
                if (schoolNameInput.isNotBlank() && schoolNameInput != _schoolName.value) {
                    updateSchoolName(schoolNameInput)
                }
                val province = _selectedProvince.value
                var sourceContext = ""
                if (sourceBook != null) {
                    val chaptersRes = repository.getChaptersForBook(sourceBook.id)
                    chaptersRes.getOrNull()?.let { chapters ->
                        sourceContext = chapters.joinToString("\n\n") { ch ->
                            "Chapter ${ch.chapterNumber}: ${ch.title}\n${ch.digitalText.take(2500)}"
                        }
                    }
                }

                val result = aiService.generateExamPaper(
                    province = province,
                    schoolName = schoolNameInput,
                    gradeLevel = gradeLevel,
                    subject = subject,
                    topicOrChapters = topics.ifBlank { "Full Syllabus Assessment" },
                    sourceContext = sourceContext,
                    language = language,
                    mcqCount = mcqCount,
                    shortCount = shortCount,
                    longCount = longCount,
                    durationMinutes = durationMinutes,
                    totalMarks = totalMarks,
                )

                val paper = GeneratedPaper(
                    title = result.title,
                    schoolName = schoolNameInput,
                    provinceCode = province.code,
                    gradeLevel = gradeLevel,
                    subject = subject,
                    language = language,
                    durationMinutes = durationMinutes.toLong(),
                    totalMarks = totalMarks.toLong(),
                    mcqSection = result.mcqs,
                    shortSection = result.shortQuestions,
                    longSection = result.longQuestions,
                    formattedPaperText = result.formattedPaperText,
                    answerKeyText = result.answerKeyText,
                )

                repository.savePaper(paper).fold(
                    onSuccess = { newId ->
                        _paperAction.value = AsyncActionState.Success("Exam paper saved!")
                        _selectedPaper.value = paper.copy(id = newId)
                        _paperSourceBook.value = null
                    },
                    onFailure = { err ->
                        _paperAction.value = AsyncActionState.Error(err.localizedMessage ?: "Could not save paper.")
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Paper generation timed out", e)
                _paperAction.value = AsyncActionState.Error("Paper generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Paper generation failed", e)
                _paperAction.value = AsyncActionState.Error(e.localizedMessage ?: "Failed to generate paper.")
            }
        }
    }

    fun deletePaper(paperId: String) {
        viewModelScope.launch {
            if (_selectedPaper.value?.id == paperId) _selectedPaper.value = null
            repository.deletePaper(paperId)
        }
    }

    fun generateStudyNote(
        post: TeacherPostOption,
        subject: String,
        topic: String,
        language: String,
    ) {
        if (topic.isBlank()) {
            _noteAction.value = AsyncActionState.Error("Please enter or choose a topic for notes.")
            return
        }
        viewModelScope.launch {
            _noteAction.value = AsyncActionState.Working("Preparing ${post.shortTitle} study notes…")
            try {
                val province = _selectedProvince.value
                val res = aiService.generateStudyNote(
                    province = province,
                    post = post,
                    subject = subject,
                    topic = topic,
                    language = language,
                )
                val note = StudyNote(
                    title = res.title,
                    provinceCode = province.code,
                    postCode = post.code,
                    subject = subject,
                    language = language,
                    summary = res.summary,
                    bulletPoints = res.bulletPoints,
                    fullContent = res.fullContent,
                )
                repository.saveStudyNote(note).fold(
                    onSuccess = { newId ->
                        _noteAction.value = AsyncActionState.Success("Study notes ready!")
                        _selectedNote.value = note.copy(id = newId)
                    },
                    onFailure = { err ->
                        _noteAction.value = AsyncActionState.Error(err.localizedMessage ?: "Failed to save study note.")
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study note generation timed out", e)
                _noteAction.value = AsyncActionState.Error("Note generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study note generation failed", e)
                _noteAction.value = AsyncActionState.Error(e.localizedMessage ?: "Failed to generate notes.")
            }
        }
    }

    fun deleteStudyNote(noteId: String) {
        viewModelScope.launch {
            if (_selectedNote.value?.id == noteId) _selectedNote.value = null
            repository.deleteStudyNote(noteId)
        }
    }

    fun startAiMockTest(
        post: TeacherPostOption,
        subjectFocus: String,
        questionCount: Int,
        language: String,
        sourceBook: DigitalBook? = null,
    ) {
        viewModelScope.launch {
            _mockAction.value = AsyncActionState.Working("Building ${post.shortTitle} mock test…")
            try {
                val province = _selectedProvince.value
                var sourceContext = ""
                if (sourceBook != null) {
                    repository.getChaptersForBook(sourceBook.id).getOrNull()?.let { chapters ->
                        sourceContext = chapters.joinToString("\n") { it.digitalText.take(2000) }
                    }
                }
                val questions = aiService.generateMockTest(
                    province = province,
                    post = post,
                    subjectFocus = subjectFocus,
                    questionCount = questionCount,
                    language = language,
                    sourceContext = sourceContext,
                )
                if (questions.isEmpty()) {
                    _mockAction.value = AsyncActionState.Error("No questions generated. Please retry.")
                    return@launch
                }
                _mockAction.value = AsyncActionState.Idle
                launchMockSession(
                    title = "${province.code} ${post.shortTitle} — $subjectFocus",
                    province = province,
                    post = post,
                    subject = subjectFocus,
                    questions = questions,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mock test generation timed out", e)
                _mockAction.value = AsyncActionState.Error("Mock test generation timed out. Try 10 questions.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mock test generation failed", e)
                _mockAction.value = AsyncActionState.Error(e.localizedMessage ?: "Failed to create mock test.")
            }
        }
    }

    fun startMockFromDigitizedBook(book: DigitalBook) {
        viewModelScope.launch {
            _mockAction.value = AsyncActionState.Working("Loading textbook MCQs…")
            val chapters = repository.getChaptersForBook(book.id).getOrNull().orEmpty()
            val bookMcqs = chapters.flatMap { ch ->
                ch.mcqs.map { mcq ->
                    MockQuestion(
                        question = mcq.question,
                        options = mcq.options,
                        correctIndex = mcq.correctIndex,
                        explanation = mcq.explanation,
                        topic = ch.title,
                    )
                }
            }
            if (bookMcqs.isNotEmpty()) {
                _mockAction.value = AsyncActionState.Idle
                _selectedBookId.value = null
                _activeTab.value = MainTab.PREP
                launchMockSession(
                    title = "${book.title} Quiz",
                    province = ProvinceOption.fromCode(book.provinceCode),
                    post = _selectedPost.value,
                    subject = book.subject,
                    questions = bookMcqs,
                )
            } else {
                _selectedBookId.value = null
                _activeTab.value = MainTab.PREP
                startAiMockTest(
                    post = _selectedPost.value,
                    subjectFocus = book.subject,
                    questionCount = 10,
                    language = book.language,
                    sourceBook = book,
                )
            }
        }
    }

    private fun launchMockSession(
        title: String,
        province: ProvinceOption,
        post: TeacherPostOption,
        subject: String,
        questions: List<MockQuestion>,
    ) {
        timerJob?.cancel()
        _mockSession.value = MockSessionState(
            isActive = true,
            title = title,
            province = province,
            post = post,
            subject = subject,
            questions = questions,
            currentIndex = 0,
            selectedAnswers = emptyMap(),
            elapsedSeconds = 0,
            isSubmitted = false,
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _mockSession.value
                if (!current.isActive || current.isSubmitted) break
                _mockSession.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    fun selectMockAnswer(questionIndex: Int, optionIndex: Int) {
        _mockSession.update { session ->
            if (session.isSubmitted) session
            else session.copy(selectedAnswers = session.selectedAnswers + (questionIndex to optionIndex))
        }
    }

    fun jumpToMockQuestion(index: Int) {
        _mockSession.update { session ->
            session.copy(currentIndex = index.coerceIn(0, (session.questions.size - 1).coerceAtLeast(0)))
        }
    }

    fun submitMockTest() {
        val session = _mockSession.value
        if (!session.isActive || session.isSubmitted || session.questions.isEmpty()) return
        timerJob?.cancel()

        var correct = 0
        val wrongTopics = linkedSetOf<String>()
        session.questions.forEachIndexed { idx, q ->
            if (session.selectedAnswers[idx] == q.correctIndex) {
                correct++
            } else {
                wrongTopics.add(q.topic.ifBlank { session.subject })
            }
        }

        val total = session.questions.size
        val pct = ((correct * 100) / total).coerceIn(0, 100)
        _mockSession.update {
            it.copy(
                isSubmitted = true,
                correctCount = correct,
                weakTopics = wrongTopics.take(10),
            )
        }

        viewModelScope.launch {
            val attempt = MockTestAttempt(
                title = session.title,
                provinceCode = session.province.code,
                postCode = session.post.code,
                subject = session.subject,
                totalQuestions = total.toLong(),
                correctCount = correct.toLong(),
                scorePercent = pct.toLong(),
                timeSpentSeconds = session.elapsedSeconds.toLong(),
                weakTopics = wrongTopics.take(10),
            )
            repository.saveMockAttempt(attempt)
        }
    }

    fun exitMockSession() {
        timerJob?.cancel()
        _mockSession.value = MockSessionState(isActive = false)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
