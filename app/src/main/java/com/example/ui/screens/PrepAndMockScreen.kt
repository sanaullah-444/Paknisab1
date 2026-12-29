package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CurriculumCatalog
import com.example.model.MockTestAttempt
import com.example.model.ProvinceOption
import com.example.model.StudyNote
import com.example.model.TeacherPostOption
import com.example.ui.AsyncActionState
import com.example.ui.DataState
import com.example.ui.MockSessionState
import com.example.ui.components.ActionStatusCard
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.UstadUrduFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrepAndMockScreen(
    selectedProvince: ProvinceOption,
    selectedPost: TeacherPostOption,
    isUrduUi: Boolean,
    studyNotesState: DataState<List<StudyNote>>,
    mockAttemptsState: DataState<List<MockTestAttempt>>,
    selectedNote: StudyNote?,
    noteAction: AsyncActionState,
    mockAction: AsyncActionState,
    mockSession: MockSessionState,
    onSelectPost: (TeacherPostOption) -> Unit,
    onOpenNote: (StudyNote?) -> Unit,
    onGenerateNote: (TeacherPostOption, subject: String, topic: String, language: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onStartMockTest: (TeacherPostOption, subjectFocus: String, questionCount: Int, language: String) -> Unit,
    onSelectMockAnswer: (Int, Int) -> Unit,
    onJumpMockQuestion: (Int) -> Unit,
    onSubmitMockTest: () -> Unit,
    onExitMockSession: () -> Unit,
    onDismissAction: () -> Unit,
) {
    if (mockSession.isActive) {
        ActiveMockSessionScreen(
            session = mockSession,
            onSelectAnswer = onSelectMockAnswer,
            onJumpQuestion = onJumpMockQuestion,
            onSubmit = onSubmitMockTest,
            onExit = onExitMockSession,
        )
        return
    }

    if (selectedNote != null) {
        StudyNoteReaderView(
            note = selectedNote,
            onBack = { onOpenNote(null) },
        )
        return
    }

    var subTab by remember { mutableIntStateOf(0) } // 0 = Teacher Prep & Notes, 1 = Mock Tests
    var noteSubject by remember(selectedPost) {
        mutableStateOf(selectedPost.keySubjects.firstOrNull() ?: "Pedagogy")
    }
    var noteTopic by remember { mutableStateOf("") }
    var noteLanguage by remember { mutableStateOf("English") }

    var mockSubject by remember(selectedPost) { mutableStateOf("Full ${selectedPost.shortTitle} Mix") }
    var mockCount by remember { mutableIntStateOf(10) }
    var mockLanguage by remember { mutableStateOf("English") }

    val starterTopics = CurriculumCatalog.kpStarterTopics[selectedPost.code].orEmpty()
    val isNoteWorking = noteAction is AsyncActionState.Working
    val isMockWorking = mockAction is AsyncActionState.Working

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    leadingIcon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isUrduUi) "بھرتی تیاری و نوٹس" else "Teacher Prep & Notes") },
                    modifier = Modifier.testTag("prep_subtab_notes"),
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isUrduUi) "فرضی ٹیسٹ" else "Mock Tests") },
                    modifier = Modifier.testTag("prep_subtab_mocks"),
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TeacherPostOption.entries) { post ->
                    FilterChip(
                        selected = post == selectedPost,
                        onClick = { onSelectPost(post) },
                        label = {
                            Text(
                                text = "${post.shortTitle} • ${post.bps}",
                                fontWeight = if (post == selectedPost) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier.testTag("post_filter_${post.code}"),
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kp_prep_banner),
                        contentDescription = "Teacher recruitment banner",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${selectedPost.fullTitleEn} (${selectedPost.bps})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = selectedProvince.examAuthority,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isUrduUi) {
                                "${selectedPost.titleUr} • فوکس: ${selectedPost.focusGrades}"
                            } else {
                                "Syllabus Focus: ${selectedPost.focusGrades}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        selectedPost.syllabusBreakdown.forEach { weight ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = weight.topic,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${weight.percentage}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (subTab == 0) {
            item { ActionStatusCard(state = noteAction, onDismiss = onDismissAction) }

            item {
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
                            text = if (isUrduUi) {
                                "${selectedPost.shortTitle} کے لیے نصابی نوٹس بنائیں"
                            } else {
                                "Generate ${selectedProvince.code} ${selectedPost.shortTitle} Study Notes"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedPost.keySubjects.forEach { subj ->
                                FilterChip(
                                    selected = noteSubject == subj,
                                    onClick = { noteSubject = subj },
                                    label = { Text(subj) },
                                )
                            }
                        }

                        if (starterTopics.isNotEmpty()) {
                            Text(
                                text = "Quick KP Syllabus Topics:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                starterTopics.forEach { t ->
                                    AssistChip(
                                        onClick = { noteTopic = t },
                                        label = { Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = noteTopic,
                            onValueChange = { noteTopic = it },
                            label = { Text(if (isUrduUi) "موضوع لکھیں" else "Topic (tap a chip above or type your own)") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("note_topic_input"),
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurriculumCatalog.languages.forEach { lang ->
                                FilterChip(
                                    selected = noteLanguage == lang,
                                    onClick = { noteLanguage = lang },
                                    label = { Text(lang) },
                                )
                            }
                        }

                        Button(
                            onClick = { onGenerateNote(selectedPost, noteSubject, noteTopic, noteLanguage) },
                            enabled = !isNoteWorking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_note_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (isNoteWorking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preparing Notes…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isUrduUi) "نوٹس تیار کریں" else "Generate Study Notes")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isUrduUi) "محفوظ شدہ نوٹس" else "Saved Study Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            when (studyNotesState) {
                DataState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is DataState.Error -> {
                    item { EmptyLibraryCard("Unable to load study notes", studyNotesState.message) }
                }
                is DataState.Success -> {
                    if (studyNotesState.data.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                title = "No study notes yet",
                                subtitle = "Tap any KP syllabus chip above and press Generate Study Notes.",
                            )
                        }
                    } else {
                        items(studyNotesState.data, key = { it.id }) { note ->
                            Card(
                                onClick = { onOpenNote(note) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${note.provinceCode} • ${note.postCode} • ${note.subject} • ${note.language}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = note.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete note",
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item { ActionStatusCard(state = mockAction, onDismiss = onDismissAction) }

            item {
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
                            text = if (isUrduUi) {
                                "${selectedPost.shortTitle} فرضی ٹیسٹ شروع کریں"
                            } else {
                                "Launch ${selectedProvince.examAuthority} ${selectedPost.shortTitle} Mock Test"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = "Subject Focus:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val options = listOf("Full ${selectedPost.shortTitle} Mix") + selectedPost.keySubjects
                            options.forEach { subj ->
                                FilterChip(
                                    selected = mockSubject == subj,
                                    onClick = { mockSubject = subj },
                                    label = { Text(subj) },
                                )
                            }
                        }

                        Text(
                            text = "Questions & Language:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20).forEach { count ->
                                FilterChip(
                                    selected = mockCount == count,
                                    onClick = { mockCount = count },
                                    label = { Text("$count MCQs") },
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurriculumCatalog.languages.forEach { lang ->
                                FilterChip(
                                    selected = mockLanguage == lang,
                                    onClick = { mockLanguage = lang },
                                    label = { Text(lang) },
                                )
                            }
                        }

                        Button(
                            onClick = { onStartMockTest(selectedPost, mockSubject, mockCount, mockLanguage) },
                            enabled = !isMockWorking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_mock_test_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (isMockWorking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preparing Questions…")
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isUrduUi) "ٹیسٹ شروع کریں" else "Start Timed Mock Test")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isUrduUi) "گزشتہ ٹیسٹ ریکارڈ" else "Recent Mock Test Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            when (mockAttemptsState) {
                DataState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is DataState.Error -> {
                    item { EmptyLibraryCard("Unable to load mock attempts", mockAttemptsState.message) }
                }
                is DataState.Success -> {
                    if (mockAttemptsState.data.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                title = "No mock tests completed yet",
                                subtitle = "Start a timed ${selectedPost.shortTitle} mock test above to track your progress.",
                            )
                        }
                    } else {
                        items(mockAttemptsState.data, key = { it.id }) { attempt ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = attempt.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${attempt.correctCount}/${attempt.totalQuestions} correct • ${attempt.timeSpentSeconds}s",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (attempt.weakTopics.isNotEmpty()) {
                                            Text(
                                                text = "Review: ${attempt.weakTopics.joinToString()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        color = if (attempt.scorePercent >= 60) SuccessGreenContainer else ErrorCrimsonContainer,
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = "${attempt.scorePercent}%",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (attempt.scorePercent >= 60) SuccessGreen else ErrorCrimson,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

@Composable
private fun StudyNoteReaderView(
    note: StudyNote,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to notes")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${note.provinceCode} • ${note.postCode} • ${note.subject}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (note.bulletPoints.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Key Exam Takeaways",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        note.bulletPoints.forEach { pt ->
                            Text(
                                text = "• $pt",
                                style = if (note.language == "Urdu") {
                                    MaterialTheme.typography.bodyMedium.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = note.fullContent,
                    style = if (note.language == "Urdu") {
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

@Composable
private fun ActiveMockSessionScreen(
    session: MockSessionState,
    onSelectAnswer: (Int, Int) -> Unit,
    onJumpQuestion: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit,
) {
    var confirmExit by remember { mutableStateOf(false) }
    BackHandler {
        if (session.isSubmitted) onExit() else confirmExit = true
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Exit Mock Test?") },
            text = { Text("Your current answers have not been submitted yet.") },
            confirmButton = {
                TextButton(onClick = { confirmExit = false; onExit() }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text("Continue Test") }
            },
        )
    }

    val total = session.questions.size
    val minutes = session.elapsedSeconds / 60
    val seconds = session.elapsedSeconds % 60
    val timeLabel = "%02d:%02d".format(minutes, seconds)

    if (session.isSubmitted) {
        val pct = if (total > 0) (session.correctCount * 100) / total else 0
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (pct >= 60) SuccessGreenContainer else ErrorCrimsonContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (pct >= 60) "Well Done!" else "Keep Practicing!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pct >= 60) SuccessGreen else ErrorCrimson,
                        )
                        Text(
                            text = "$pct% (${session.correctCount} / $total)",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Time: $timeLabel • ${session.title}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (session.weakTopics.isNotEmpty()) {
                            Text(
                                text = "Focus Areas: ${session.weakTopics.joinToString()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("finish_mock_review_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Back to Prep & Mocks")
                        }
                    }
                }
            }

            items(session.questions.size) { idx ->
                val q = session.questions[idx]
                val chosen = session.selectedAnswers[idx]
                val isCorrect = chosen == q.correctIndex
                val labels = listOf("A", "B", "C", "D")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Q${idx + 1}. ${q.question}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (isCorrect) "Correct" else "Incorrect",
                                tint = if (isCorrect) SuccessGreen else ErrorCrimson,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Your Answer: ${chosen?.let { "(${labels.getOrElse(it) { "?" }}) ${q.options.getOrElse(it) { "" }}" } ?: "Skipped"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) SuccessGreen else ErrorCrimson,
                        )
                        Text(
                            text = "Correct: (${labels.getOrElse(q.correctIndex) { "A" }}) ${q.options.getOrElse(q.correctIndex) { "" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen,
                        )
                        if (q.explanation.isNotBlank()) {
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val currentQ = session.questions.getOrNull(session.currentIndex) ?: return
    val selectedOpt = session.selectedAnswers[session.currentIndex]
    val labels = listOf("A", "B", "C", "D")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = { confirmExit = true }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit test")
                }
                Text(
                    text = "Q ${session.currentIndex + 1} / $total",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(timeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        LinearProgressIndicator(
            progress = { (session.currentIndex + 1).toFloat() / total.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(total) { idx ->
                val answered = session.selectedAnswers.containsKey(idx)
                val isCurrent = idx == session.currentIndex
                Surface(
                    onClick = { onJumpQuestion(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        answered -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${idx + 1}",
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.onPrimary
                                answered -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = currentQ.topic,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                item {
                    Text(
                        text = currentQ.question,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                items(currentQ.options.size) { optIdx ->
                    val isSelected = selectedOpt == optIdx
                    Surface(
                        onClick = { onSelectAnswer(session.currentIndex, optIdx) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mock_option_$optIdx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = labels.getOrElse(optIdx) { "?" },
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = currentQ.options[optIdx],
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onJumpQuestion(session.currentIndex - 1) },
                enabled = session.currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Previous") }

            if (session.currentIndex < total - 1) {
                Button(
                    onClick = { onJumpQuestion(session.currentIndex + 1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Next") }
            } else {
                Button(
                    onClick = onSubmit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("submit_mock_test_button"),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Submit Test") }
            }
        }
    }
}
