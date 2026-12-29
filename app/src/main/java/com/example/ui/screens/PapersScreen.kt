package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PdfAndDocumentHelper
import com.example.model.CurriculumCatalog
import com.example.model.DigitalBook
import com.example.model.GeneratedPaper
import com.example.model.ProvinceOption
import com.example.ui.AsyncActionState
import com.example.ui.DataState
import com.example.ui.components.ActionStatusCard
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.theme.UstadUrduFontFamily
import kotlinx.coroutines.launch

@Composable
fun PapersScreen(
    selectedProvince: ProvinceOption,
    isUrduUi: Boolean,
    defaultSchoolName: String,
    booksState: DataState<List<DigitalBook>>,
    papersState: DataState<List<GeneratedPaper>>,
    selectedPaper: GeneratedPaper?,
    sourceBook: DigitalBook?,
    paperAction: AsyncActionState,
    onOpenPaper: (GeneratedPaper?) -> Unit,
    onClearSourceBook: () -> Unit,
    onGeneratePaper: (
        schoolName: String,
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
    ) -> Unit,
    onDeletePaper: (String) -> Unit,
    onDismissAction: () -> Unit,
) {
    var showBuilder by remember(sourceBook) { mutableStateOf(sourceBook != null) }

    if (selectedPaper != null) {
        PaperReaderView(
            paper = selectedPaper,
            isUrduUi = isUrduUi,
            onBack = { onOpenPaper(null) },
        )
        return
    }

    if (showBuilder) {
        PaperBuilderForm(
            selectedProvince = selectedProvince,
            isUrduUi = isUrduUi,
            defaultSchoolName = defaultSchoolName,
            availableBooks = (booksState as? DataState.Success)?.data.orEmpty(),
            initialSourceBook = sourceBook,
            paperAction = paperAction,
            onDismissAction = onDismissAction,
            onBack = {
                showBuilder = false
                onClearSourceBook()
            },
            onSubmit = { school, grade, subject, topics, lang, mcqs, shorts, longs, mins, marks, book ->
                onGeneratePaper(school, grade, subject, topics, lang, mcqs, shorts, longs, mins, marks, book)
            },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ActionStatusCard(state = paperAction, onDismiss = onDismissAction)
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isUrduUi) "اسمارٹ پیپر جنریٹر" else "Smart Exam Paper Generator",
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleLarge.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = if (isUrduUi) {
                            "اپنی اپ لوڈ کردہ کتاب یا نصاب کے مطابق چند سیکنڈ میں MCQs، مختصر اور تفصیلی سوالات کا پیپر اور جوابی کلید تیار کریں۔"
                        } else {
                            "Build ${selectedProvince.boardName}-aligned papers from your digitized books or syllabus topics, complete with Answer Key and PDF export."
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
                    )
                    Button(
                        onClick = { showBuilder = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_paper_builder_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUrduUi) "نیا پیپر تیار کریں" else "Create New Exam Paper",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = if (isUrduUi) "تیار شدہ پیپرز" else "Saved Exam Papers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        when (papersState) {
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
                item { EmptyLibraryCard("Unable to load papers", papersState.message) }
            }
            is DataState.Success -> {
                if (papersState.data.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = if (isUrduUi) "ابھی کوئی پیپر محفوظ نہیں" else "No exam papers yet",
                            subtitle = if (isUrduUi) {
                                "اوپر بٹن دبا کر اپنا پہلا پیپر اور جوابی کلید تیار کریں۔"
                            } else {
                                "Tap \"Create New Exam Paper\" to build a board-style test in English, Urdu, or Bilingual format."
                            },
                        )
                    }
                } else {
                    items(papersState.data, key = { it.id }) { paper ->
                        SavedPaperCard(
                            paper = paper,
                            onClick = { onOpenPaper(paper) },
                            onDelete = { onDeletePaper(paper.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPaperCard(
    paper: GeneratedPaper,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("paper_card_${paper.id}"),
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
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = paper.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${paper.provinceCode} • ${paper.gradeLevel} • ${paper.subject}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete paper",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${paper.totalMarks} Marks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${paper.durationMinutes} min • ${paper.language}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperBuilderForm(
    selectedProvince: ProvinceOption,
    isUrduUi: Boolean,
    defaultSchoolName: String,
    availableBooks: List<DigitalBook>,
    initialSourceBook: DigitalBook?,
    paperAction: AsyncActionState,
    onDismissAction: () -> Unit,
    onBack: () -> Unit,
    onSubmit: (
        schoolName: String,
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
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedBook by remember { mutableStateOf(initialSourceBook) }
    var schoolName by remember { mutableStateOf(defaultSchoolName) }
    var gradeLevel by remember { mutableStateOf(initialSourceBook?.gradeLevel ?: "Class 5") }
    var subject by remember { mutableStateOf(initialSourceBook?.subject ?: "General Science") }
    var topics by remember { mutableStateOf(initialSourceBook?.title ?: "") }
    var language by remember { mutableStateOf(initialSourceBook?.language ?: "English") }

    var mcqCount by remember { mutableIntStateOf(10) }
    var shortCount by remember { mutableIntStateOf(5) }
    var longCount by remember { mutableIntStateOf(2) }
    var durationMinutes by remember { mutableIntStateOf(90) }

    var gradeExpanded by remember { mutableStateOf(false) }
    var subjectExpanded by remember { mutableStateOf(false) }
    var bookExpanded by remember { mutableStateOf(false) }

    val totalMarks = (mcqCount * 1) + (shortCount * 3) + (longCount * 5)
    val isWorking = paperAction is AsyncActionState.Working

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to papers")
                }
                Text(
                    text = if (isUrduUi) "پیپر سیٹنگز (${selectedProvince.boardName})" else "New Paper (${selectedProvince.boardName})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item {
            ActionStatusCard(state = paperAction, onDismiss = onDismissAction)
        }

        if (availableBooks.isNotEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { bookExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = selectedBook?.let { "Book Source: ${it.title}" }
                                ?: "Optional: Ground in Digitized Book",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DropdownMenu(
                        expanded = bookExpanded,
                        onDismissRequest = { bookExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Use Province Syllabus)") },
                            onClick = {
                                selectedBook = null
                                bookExpanded = false
                            },
                        )
                        availableBooks.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.title} (${b.gradeLevel})") },
                                onClick = {
                                    selectedBook = b
                                    gradeLevel = b.gradeLevel
                                    subject = b.subject
                                    language = b.language
                                    if (topics.isBlank()) topics = b.title
                                    bookExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = schoolName,
                onValueChange = { schoolName = it },
                label = { Text(if (isUrduUi) "اسکول / ادارے کا نام" else "School / Institute Header (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { gradeExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text(gradeLevel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    DropdownMenu(
                        expanded = gradeExpanded,
                        onDismissRequest = { gradeExpanded = false },
                    ) {
                        CurriculumCatalog.gradeLevels.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g) },
                                onClick = { gradeLevel = g; gradeExpanded = false },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { subjectExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text(subject, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    DropdownMenu(
                        expanded = subjectExpanded,
                        onDismissRequest = { subjectExpanded = false },
                    ) {
                        CurriculumCatalog.subjects.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s) },
                                onClick = { subject = s; subjectExpanded = false },
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = topics,
                onValueChange = { topics = it },
                label = { Text(if (isUrduUi) "ابواب یا موضوعات" else "Chapters / Topics (e.g. Unit 1–3, Motion & Force)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paper_topics_input"),
            )
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurriculumCatalog.languages.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { language = lang },
                        label = { Text(lang) },
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Question Blueprint (Total: $totalMarks Marks)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    StepperRow("MCQs (1 mark each)", mcqCount, 1, 30) { mcqCount = it }
                    StepperRow("Short Questions (3 marks each)", shortCount, 0, 15) { shortCount = it }
                    StepperRow("Long Questions (5 marks each)", longCount, 0, 8) { longCount = it }
                    StepperRow("Time Allowed (mins)", durationMinutes, 15, 180, step = 15) { durationMinutes = it }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSubmit(
                        schoolName,
                        gradeLevel,
                        subject,
                        topics,
                        language,
                        mcqCount,
                        shortCount,
                        longCount,
                        durationMinutes,
                        totalMarks,
                        selectedBook,
                    )
                },
                enabled = !isWorking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_paper_submit_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                if (isWorking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Generating Paper…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrduUi) "پیپر اور جوابی کلید بنائیں" else "Generate Paper & Answer Key",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int = 1,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onChange((value - step).coerceAtLeast(min)) },
                enabled = value > min,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(48.dp),
            ) { Text("-") }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(
                onClick = { onChange((value + step).coerceAtMost(max)) },
                enabled = value < max,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(48.dp),
            ) { Text("+") }
        }
    }
}

@Composable
private fun PaperReaderView(
    paper: GeneratedPaper,
    isUrduUi: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAnswerKeyTab by remember { mutableStateOf(false) }
    var includeKeyInPdf by remember { mutableStateOf(true) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to papers")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = paper.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${paper.gradeLevel} • ${paper.subject} • ${paper.totalMarks} Marks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isUrduUi) "PDF میں جوابی کلید شامل کریں" else "Include Answer Key in PDF",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = includeKeyInPdf,
                            onCheckedChange = { includeKeyInPdf = it },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        val uri = PdfAndDocumentHelper.exportPaperToPdfAndShare(
                                            context = context,
                                            paper = paper,
                                            includeAnswerKey = includeKeyInPdf,
                                        )
                                        PdfAndDocumentHelper.launchPdfShareChooser(context, uri, paper.title)
                                    } catch (e: Exception) {
                                        statusNotice = e.localizedMessage ?: "Failed to export PDF."
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_paper_pdf_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isUrduUi) "PDF شیئر کریں" else "Share PDF")
                        }

                        OutlinedButton(
                            onClick = {
                                val textToCopy = if (showAnswerKeyTab) paper.answerKeyText else paper.formattedPaperText
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText(paper.title, textToCopy))
                                statusNotice = "Copied to clipboard!"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_paper_text_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isUrduUi) "کاپی کریں" else "Copy Text")
                        }
                    }

                    if (statusNotice != null) {
                        Text(
                            text = statusNotice ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showAnswerKeyTab,
                    onClick = { showAnswerKeyTab = false },
                    label = { Text(if (isUrduUi) "سوالیہ پرچہ" else "Question Paper") },
                )
                FilterChip(
                    selected = showAnswerKeyTab,
                    onClick = { showAnswerKeyTab = true },
                    label = { Text(if (isUrduUi) "جوابی کلید" else "Answer Key") },
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = if (showAnswerKeyTab) paper.answerKeyText else paper.formattedPaperText,
                    style = if (paper.language == "Urdu") {
                        MaterialTheme.typography.bodyLarge.copy(fontFamily = UstadUrduFontFamily)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    modifier = Modifier.padding(18.dp),
                )
            }
        }
    }
}
