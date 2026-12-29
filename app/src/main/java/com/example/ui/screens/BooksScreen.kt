package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CurriculumCatalog
import com.example.model.DigitalBook
import com.example.model.DigitalChapter
import com.example.model.ProvinceOption
import com.example.ui.AsyncActionState
import com.example.ui.DataState
import com.example.ui.components.ActionStatusCard
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.ProvinceDropdownBar
import com.example.ui.theme.UstadUrduFontFamily

@Composable
fun BooksScreen(
    selectedProvince: ProvinceOption,
    isUrduUi: Boolean,
    booksState: DataState<List<DigitalBook>>,
    selectedBookId: String?,
    selectedGradeKey: String?,
    chaptersState: DataState<List<DigitalChapter>>,
    digitizeAction: AsyncActionState,
    onProvinceSelected: (ProvinceOption) -> Unit,
    onOpenBook: (String?) -> Unit,
    onSelectGrade: (String?) -> Unit,
    onSaveOfflinePdf: (
        province: ProvinceOption,
        bookTitle: String,
        gradeLevel: String,
        subject: String,
        language: String,
        pdfUri: Uri?,
    ) -> Unit,
    onDigitize: (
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
        existingBookId: String?,
    ) -> Unit,
    onDigitizeFromLocalPdf: (DigitalBook, Int) -> Unit,
    onDeleteBook: (String) -> Unit,
    onCreatePaperFromBook: (DigitalBook) -> Unit,
    onStartMockFromBook: (DigitalBook) -> Unit,
    onDismissAction: () -> Unit,
) {
    var showUploadForm by remember { mutableStateOf(false) }
    var targetExistingBook by remember { mutableStateOf<DigitalBook?>(null) }
    var uploadDefaultGrade by remember { mutableStateOf("Class 1") }
    var awaitingUploadCompletion by remember { mutableStateOf(false) }

    val selectedBook = (booksState as? DataState.Success)?.data?.firstOrNull { it.id == selectedBookId }
    val selectedClassOption = CurriculumCatalog.schoolClasses.firstOrNull { it.gradeKey == selectedGradeKey }

    LaunchedEffect(digitizeAction, awaitingUploadCompletion) {
        if (!awaitingUploadCompletion) return@LaunchedEffect
        when (digitizeAction) {
            is AsyncActionState.Success -> {
                showUploadForm = false
                targetExistingBook = null
                awaitingUploadCompletion = false
            }
            is AsyncActionState.Error -> {
                // Keep the upload form open so the user sees the error and keeps their Class/file choices.
                awaitingUploadCompletion = false
            }
            else -> Unit
        }
    }

    if (selectedBook != null && !showUploadForm) {
        BookReaderView(
            book = selectedBook,
            chaptersState = chaptersState,
            isUrduUi = isUrduUi,
            isWorking = digitizeAction is AsyncActionState.Working,
            onBack = { onOpenBook(null) },
            onAddChapter = {
                onDismissAction()
                awaitingUploadCompletion = false
                targetExistingBook = selectedBook
                showUploadForm = true
            },
            onDigitizeLocalPages = { startPage -> onDigitizeFromLocalPdf(selectedBook, startPage) },
            onCreatePaper = { onCreatePaperFromBook(selectedBook) },
            onStartMock = { onStartMockFromBook(selectedBook) },
        )
        return
    }

    if (showUploadForm) {
        DigitizeBookForm(
            selectedProvince = selectedProvince,
            isUrduUi = isUrduUi,
            existingBook = targetExistingBook,
            initialGradeLevel = targetExistingBook?.gradeLevel ?: uploadDefaultGrade,
            digitizeAction = digitizeAction,
            onDismissAction = onDismissAction,
            onBack = {
                showUploadForm = false
                targetExistingBook = null
                awaitingUploadCompletion = false
            },
            onSaveOfflinePdf = { province, title, grade, subject, lang, pdfUri ->
                awaitingUploadCompletion = true
                onSaveOfflinePdf(province, title, grade, subject, lang, pdfUri)
            },
            onSubmit = { province, title, grade, subject, lang, chHint, rawText, pdfUri, startPage, imgUri ->
                awaitingUploadCompletion = true
                onDigitize(
                    province,
                    title,
                    grade,
                    subject,
                    lang,
                    chHint,
                    rawText,
                    pdfUri,
                    startPage,
                    imgUri,
                    targetExistingBook?.id,
                )
            },
        )
        return
    }

    if (selectedClassOption != null) {
        BackHandler { onSelectGrade(null) }
        val classBooks = (booksState as? DataState.Success)?.data
            ?.filter {
                it.provinceCode == selectedProvince.code &&
                    it.gradeLevel.equals(selectedClassOption.gradeKey, ignoreCase = true)
            }
            .orEmpty()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ActionStatusCard(state = digitizeAction, onDismiss = onDismissAction)
            }
            item {
                SelectedClassHeaderCard(
                    classOption = selectedClassOption,
                    boardName = selectedProvince.boardName,
                    bookCount = classBooks.size,
                    isUrduUi = isUrduUi,
                    onBack = { onSelectGrade(null) },
                    onUploadForClass = {
                        onDismissAction()
                        awaitingUploadCompletion = false
                        targetExistingBook = null
                        uploadDefaultGrade = selectedClassOption.gradeKey
                        showUploadForm = true
                    },
                )
            }
            when (booksState) {
                DataState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                }
                is DataState.Error -> {
                    item {
                        EmptyLibraryCard(
                            title = "Unable to load books",
                            subtitle = booksState.message,
                        )
                    }
                }
                is DataState.Success -> {
                    if (classBooks.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                title = if (isUrduUi) {
                                    "${selectedClassOption.titleUr} کی ابھی کوئی کتاب موجود نہیں"
                                } else {
                                    "No books for ${selectedClassOption.titleEn} yet"
                                },
                                subtitle = if (isUrduUi) {
                                    "اوپر بٹن دبا کر ${selectedClassOption.titleUr} کی پہلی درسی کتاب اپ لوڈ کریں۔"
                                } else {
                                    "Tap \"Upload Book for ${selectedClassOption.titleEn}\" above to digitize a textbook PDF, photo, or chapter."
                                },
                            )
                        }
                    } else {
                        items(classBooks, key = { it.id }) { book ->
                            DigitalBookCard(
                                book = book,
                                onClick = { onOpenBook(book.id) },
                                onDelete = { onDeleteBook(book.id) },
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val allBooks = (booksState as? DataState.Success)?.data.orEmpty()
    val provinceBooks = remember(allBooks, selectedProvince.code) {
        allBooks.filter { it.provinceCode == selectedProvince.code }
    }
    val bookCountsByGrade = remember(provinceBooks) {
        provinceBooks.groupingBy { it.gradeLevel }.eachCount()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ProvinceDropdownBar(
                selectedProvince = selectedProvince,
                isUrduUi = isUrduUi,
                onProvinceSelected = onProvinceSelected,
            )
        }

        item {
            ActionStatusCard(state = digitizeAction, onDismiss = onDismissAction)
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isUrduUi) {
                            "Books • درسی کتب (جماعت اول تا دہم)"
                        } else {
                            "Books • Class 1 to 10 Textbooks"
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleLarge.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = if (isUrduUi) {
                            "اپنی کلاس منتخب کریں یا PDF کتاب / صفحے کی تصویر اپ لوڈ کر کے ڈیجیٹل بنائیں۔"
                        } else {
                            "Select any class (Class 1–10) below or upload a ${selectedProvince.boardName} PDF textbook or page photo to digitize."
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                    )
                    Button(
                        onClick = {
                            onDismissAction()
                            awaitingUploadCompletion = false
                            targetExistingBook = null
                            uploadDefaultGrade = "Class 1"
                            showUploadForm = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_digitize_form_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUrduUi) "کتاب اپ لوڈ کریں" else "Upload Book",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = if (isUrduUi) "کلاس منتخب کریں (اول تا دہم)" else "Classes (Class 1 – Class 10)",
                style = if (isUrduUi) {
                    MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            ClassesGridSection(
                classes = CurriculumCatalog.schoolClasses,
                bookCountsByGrade = bookCountsByGrade,
                isUrduUi = isUrduUi,
                onClassSelected = { classOption -> onSelectGrade(classOption.gradeKey) },
            )
        }

        item {
            Text(
                text = if (isUrduUi) "آپ کی ڈیجیٹل کتب لائبریری" else "Your Digital Textbook Library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        when (booksState) {
            DataState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is DataState.Error -> {
                item {
                    EmptyLibraryCard(
                        title = "Unable to load books",
                        subtitle = booksState.message,
                    )
                }
            }
            is DataState.Success -> {
                if (provinceBooks.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = if (isUrduUi) {
                                "${selectedProvince.nameUr} کی ابھی کوئی کتاب محفوظ نہیں"
                            } else {
                                "No ${selectedProvince.nameEn} textbooks saved yet"
                            },
                            subtitle = if (isUrduUi) {
                                "کسی بھی کلاس پر کلک کریں یا اوپر بٹن دبا کر PDF یا ڈیجیٹل کتاب محفوظ کریں۔"
                            } else {
                                "Select a class (1–10) above or upload a ${selectedProvince.boardName} PDF textbook to save offline or digitize."
                            },
                        )
                    }
                } else {
                    items(provinceBooks, key = { it.id }) { book ->
                        DigitalBookCard(
                            book = book,
                            onClick = { onOpenBook(book.id) },
                            onDelete = { onDeleteBook(book.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalBookCard(
    book: DigitalBook,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("book_card_${book.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${book.boardName} • ${book.gradeLevel} • ${book.subject}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete book",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (book.summary.isNotBlank()) {
                Text(
                    text = book.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (book.localPdfPath.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "PDF • ${book.pdfPageCount}p",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${book.chapterCount} Chapters",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${book.questionCount} Qs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = book.language,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BookReaderView(
    book: DigitalBook,
    chaptersState: DataState<List<DigitalChapter>>,
    isUrduUi: Boolean,
    isWorking: Boolean,
    onBack: () -> Unit,
    onAddChapter: () -> Unit,
    onDigitizeLocalPages: (Int) -> Unit,
    onCreatePaper: () -> Unit,
    onStartMock: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val hasLocalPdf = book.localPdfPath.isNotBlank()
    // 0 = Digital Text, 1 = Question Bank, 2 = Offline PDF
    var selectedSectionTab by remember(book.id, hasLocalPdf, book.chapterCount) {
        mutableIntStateOf(if (hasLocalPdf && book.chapterCount == 0L) 2 else 0)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to books")
                    }
                    Column {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${book.boardName} • ${book.gradeLevel} • ${book.subject}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = onAddChapter) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chapter")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCreatePaper,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("book_to_paper_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isUrduUi) "پیپر بنائیں" else "Make Paper")
                }
                OutlinedButton(
                    onClick = onStartMock,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("book_to_mock_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isUrduUi) "ٹیسٹ لیں" else "Mock Quiz")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasLocalPdf) {
                    FilterChip(
                        selected = selectedSectionTab == 2,
                        onClick = { selectedSectionTab = 2 },
                        label = { Text(if (isUrduUi) "PDF کتاب" else "PDF Book") },
                    )
                }
                FilterChip(
                    selected = selectedSectionTab == 0,
                    onClick = { selectedSectionTab = 0 },
                    label = { Text(if (isUrduUi) "ڈیجیٹل متن" else "Digital Notes") },
                )
                FilterChip(
                    selected = selectedSectionTab == 1,
                    onClick = { selectedSectionTab = 1 },
                    label = { Text(if (isUrduUi) "سوال بینک" else "Questions") },
                )
            }
        }

        if (selectedSectionTab == 2 && hasLocalPdf) {
            item {
                LocalPdfReaderCard(
                    book = book,
                    isUrduUi = isUrduUi,
                    isDigitizing = isWorking,
                    onDigitizeCurrentPages = onDigitizeLocalPages,
                )
            }
        } else when (chaptersState) {
            DataState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }
            }
            is DataState.Error -> {
                item { EmptyLibraryCard("Error loading chapters", chaptersState.message) }
            }
            is DataState.Success -> {
                if (chaptersState.data.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = "No chapters yet",
                            subtitle = "Tap + Chapter to digitize pages for this book.",
                        )
                    }
                } else {
                    items(chaptersState.data, key = { it.id }) { chapter ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Chapter ${chapter.chapterNumber}: ${chapter.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )

                                if (selectedSectionTab == 0) {
                                    if (chapter.keyPoints.isNotEmpty()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = "Key Study Points",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                chapter.keyPoints.forEach { pt ->
                                                    Text(
                                                        text = "• $pt",
                                                        style = MaterialTheme.typography.bodySmall,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = chapter.digitalText,
                                        style = if (book.language == "Urdu") {
                                            MaterialTheme.typography.bodyLarge.copy(fontFamily = UstadUrduFontFamily)
                                        } else {
                                            MaterialTheme.typography.bodyMedium
                                        },
                                    )
                                } else {
                                    if (chapter.mcqs.isNotEmpty()) {
                                        Text(
                                            text = "MCQs (${chapter.mcqs.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        chapter.mcqs.forEachIndexed { idx, mcq ->
                                            val labels = listOf("A", "B", "C", "D")
                                            Text(
                                                text = "${idx + 1}. ${mcq.question}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                text = "Ans: (${labels.getOrElse(mcq.correctIndex) { "A" }}) ${mcq.options.getOrElse(mcq.correctIndex) { "" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (chapter.shortQuestions.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Short Questions (${chapter.shortQuestions.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        chapter.shortQuestions.forEachIndexed { idx, sq ->
                                            Text(
                                                text = "${idx + 1}. ${sq.question}\n   → ${sq.answer}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                    if (chapter.longQuestions.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Long Questions (${chapter.longQuestions.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        chapter.longQuestions.forEachIndexed { idx, lq ->
                                            Text(
                                                text = "${idx + 1}. ${lq.question}\n   Outline: ${lq.outline}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
