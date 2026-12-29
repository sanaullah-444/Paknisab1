package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.UstadAiService
import com.example.data.UstadRepository
import com.example.data.local.UstadDatabase
import com.example.ui.components.LanguageToggleChip
import com.example.ui.screens.BooksScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PapersScreen
import com.example.ui.screens.PrepAndMockScreen
import com.example.ui.theme.UstadUrduFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {
    val context = LocalContext.current

    val viewModel: UstadViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = UstadDatabase.getInstance(app)
                UstadViewModel(
                    repository = UstadRepository(db.ustadDao()),
                    aiService = UstadAiService(),
                )
            }
        }
    )

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedProvince by viewModel.selectedProvince.collectAsStateWithLifecycle()
    val selectedPost by viewModel.selectedPost.collectAsStateWithLifecycle()
    val isUrduUi by viewModel.isUrduUi.collectAsStateWithLifecycle()
    val schoolName by viewModel.schoolName.collectAsStateWithLifecycle()

    val booksState by viewModel.booksState.collectAsStateWithLifecycle()
    val selectedBookId by viewModel.selectedBookId.collectAsStateWithLifecycle()
    val selectedBookGrade by viewModel.selectedBookGrade.collectAsStateWithLifecycle()
    val chaptersState by viewModel.chaptersState.collectAsStateWithLifecycle()
    val papersState by viewModel.papersState.collectAsStateWithLifecycle()
    val selectedPaper by viewModel.selectedPaper.collectAsStateWithLifecycle()
    val paperSourceBook by viewModel.paperSourceBook.collectAsStateWithLifecycle()
    val studyNotesState by viewModel.studyNotesState.collectAsStateWithLifecycle()
    val selectedNote by viewModel.selectedNote.collectAsStateWithLifecycle()
    val mockAttemptsState by viewModel.mockAttemptsState.collectAsStateWithLifecycle()

    val digitizeAction by viewModel.digitizeAction.collectAsStateWithLifecycle()
    val paperAction by viewModel.paperAction.collectAsStateWithLifecycle()
    val noteAction by viewModel.noteAction.collectAsStateWithLifecycle()
    val mockAction by viewModel.mockAction.collectAsStateWithLifecycle()
    val mockSession by viewModel.mockSession.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }

    if (showSettingsDialog) {
        var editableSchool by remember(schoolName) { mutableStateOf(schoolName) }
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Text(
                    text = if (isUrduUi) "ایپ سیٹنگز" else "Workspace Preferences",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${selectedProvince.nameEn} (${selectedProvince.boardName})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Exam Authority: ${selectedProvince.examAuthority} • Post: ${selectedPost.shortTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editableSchool,
                        onValueChange = { editableSchool = it },
                        label = {
                            Text(if (isUrduUi) "اسکول / ادارے کا نام" else "Default School / Institute Header")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            viewModel.updateSchoolName(editableSchool)
                            showSettingsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (isUrduUi) "محفوظ کریں" else "Save Header")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(if (isUrduUi) "بند کریں" else "Close")
                }
            },
        )
    }

    val navItems = listOf(
        Triple(
            MainTab.HOME,
            if (isUrduUi) stringResource(R.string.nav_home_ur) else stringResource(R.string.nav_home),
            Icons.Rounded.Dashboard to Icons.Outlined.Dashboard,
        ),
        Triple(
            MainTab.BOOKS,
            if (isUrduUi) stringResource(R.string.nav_books_ur) else stringResource(R.string.nav_books),
            Icons.Rounded.AutoStories to Icons.Outlined.AutoStories,
        ),
        Triple(
            MainTab.PAPERS,
            if (isUrduUi) stringResource(R.string.nav_papers_ur) else stringResource(R.string.nav_papers),
            Icons.Rounded.Description to Icons.Outlined.Description,
        ),
        Triple(
            MainTab.PREP,
            if (isUrduUi) stringResource(R.string.nav_prep_ur) else stringResource(R.string.nav_prep),
            Icons.Rounded.WorkspacePremium to Icons.Outlined.WorkspacePremium,
        ),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        LanguageToggleChip(
                            isUrduUi = isUrduUi,
                            onToggle = { viewModel.toggleLanguage() },
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "PakNisab",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "پاک نصاب",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("workspace_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Workspace settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail && !mockSession.isActive) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = if (isUrduUi) {
                                            MaterialTheme.typography.labelMedium.copy(fontFamily = UstadUrduFontFamily)
                                        } else {
                                            MaterialTheme.typography.labelSmall
                                        },
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !mockSession.isActive) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(0.dp),
                    ) {
                        when (activeTab) {
                            MainTab.HOME -> {
                                val bCount = (booksState as? DataState.Success)?.data?.size ?: 0
                                val pCount = (papersState as? DataState.Success)?.data?.size ?: 0
                                val mCount = (mockAttemptsState as? DataState.Success)?.data?.size ?: 0
                                HomeScreen(
                                    selectedProvince = selectedProvince,
                                    selectedPost = selectedPost,
                                    isUrduUi = isUrduUi,
                                    bookCount = bCount,
                                    paperCount = pCount,
                                    mockCount = mCount,
                                    onProvinceSelected = viewModel::selectProvince,
                                    onNavigateTab = { tab ->
                                        if (tab == MainTab.BOOKS) {
                                            viewModel.openBook(null)
                                            viewModel.selectBookGrade(null)
                                        }
                                        viewModel.selectTab(tab)
                                    },
                                    onSelectPostAndOpenPrep = { post ->
                                        viewModel.selectPost(post)
                                        viewModel.selectTab(MainTab.PREP)
                                    },
                                )
                            }

                            MainTab.BOOKS -> {
                                BooksScreen(
                                    selectedProvince = selectedProvince,
                                    isUrduUi = isUrduUi,
                                    booksState = booksState,
                                    selectedBookId = selectedBookId,
                                    selectedGradeKey = selectedBookGrade,
                                    chaptersState = chaptersState,
                                    digitizeAction = digitizeAction,
                                    onProvinceSelected = viewModel::selectProvince,
                                    onOpenBook = viewModel::openBook,
                                    onSelectGrade = viewModel::selectBookGrade,
                                    onSaveOfflinePdf = { province, title, grade, subj, lang, pdfUri ->
                                        viewModel.saveOfflinePdfBook(
                                            context = context,
                                            province = province,
                                            bookTitle = title,
                                            gradeLevel = grade,
                                            subject = subj,
                                            language = lang,
                                            pdfUri = pdfUri,
                                        )
                                    },
                                    onDigitize = { province, title, grade, subj, lang, chHint, raw, pdf, page, img, existingId ->
                                        viewModel.digitizeTextbook(
                                            context = context,
                                            province = province,
                                            bookTitle = title,
                                            gradeLevel = grade,
                                            subject = subj,
                                            language = lang,
                                            chapterTitleHint = chHint,
                                            rawText = raw,
                                            pdfUri = pdf,
                                            pdfStartPageOneBased = page,
                                            imageUri = img,
                                            existingBookId = existingId,
                                        )
                                    },
                                    onDigitizeFromLocalPdf = viewModel::digitizeFromSavedLocalPdf,
                                    onDeleteBook = viewModel::deleteBook,
                                    onCreatePaperFromBook = viewModel::createPaperFromBook,
                                    onStartMockFromBook = viewModel::startMockFromDigitizedBook,
                                    onDismissAction = viewModel::clearActionStates,
                                )
                            }

                            MainTab.PAPERS -> {
                                PapersScreen(
                                    selectedProvince = selectedProvince,
                                    isUrduUi = isUrduUi,
                                    defaultSchoolName = schoolName,
                                    booksState = booksState,
                                    papersState = papersState,
                                    selectedPaper = selectedPaper,
                                    sourceBook = paperSourceBook,
                                    paperAction = paperAction,
                                    onOpenPaper = viewModel::openPaper,
                                    onClearSourceBook = viewModel::clearPaperSourceBook,
                                    onGeneratePaper = viewModel::generateExamPaper,
                                    onDeletePaper = viewModel::deletePaper,
                                    onDismissAction = viewModel::clearActionStates,
                                )
                            }

                            MainTab.PREP -> {
                                PrepAndMockScreen(
                                    selectedProvince = selectedProvince,
                                    selectedPost = selectedPost,
                                    isUrduUi = isUrduUi,
                                    studyNotesState = studyNotesState,
                                    mockAttemptsState = mockAttemptsState,
                                    selectedNote = selectedNote,
                                    noteAction = noteAction,
                                    mockAction = mockAction,
                                    mockSession = mockSession,
                                    onSelectPost = viewModel::selectPost,
                                    onOpenNote = viewModel::openNote,
                                    onGenerateNote = viewModel::generateStudyNote,
                                    onDeleteNote = viewModel::deleteStudyNote,
                                    onStartMockTest = viewModel::startAiMockTest,
                                    onSelectMockAnswer = viewModel::selectMockAnswer,
                                    onJumpMockQuestion = viewModel::jumpToMockQuestion,
                                    onSubmitMockTest = viewModel::submitMockTest,
                                    onExitMockSession = viewModel::exitMockSession,
                                    onDismissAction = viewModel::clearActionStates,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
