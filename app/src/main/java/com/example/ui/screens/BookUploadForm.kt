package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.model.ProvinceOption
import com.example.model.SchoolClassOption
import com.example.ui.AsyncActionState
import com.example.ui.components.ActionStatusCard
import com.example.ui.components.ProvinceDropdownBar
import com.example.ui.theme.UstadUrduFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitizeBookForm(
    selectedProvince: ProvinceOption,
    isUrduUi: Boolean,
    existingBook: DigitalBook?,
    initialGradeLevel: String = "Class 1",
    digitizeAction: AsyncActionState,
    onDismissAction: () -> Unit,
    onBack: () -> Unit,
    onSaveOfflinePdf: (
        province: ProvinceOption,
        bookTitle: String,
        gradeLevel: String,
        subject: String,
        language: String,
        pdfUri: Uri?,
    ) -> Unit,
    onSubmit: (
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
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bookProvince by remember(existingBook, selectedProvince) {
        mutableStateOf(existingBook?.let { ProvinceOption.fromCode(it.provinceCode) } ?: selectedProvince)
    }
    var bookTitle by remember(existingBook) { mutableStateOf(existingBook?.title ?: "") }
    var gradeLevel by remember(existingBook, initialGradeLevel) {
        mutableStateOf(existingBook?.gradeLevel ?: initialGradeLevel)
    }
    var subject by remember(existingBook) { mutableStateOf(existingBook?.subject ?: "General Science") }
    var language by remember(existingBook) { mutableStateOf(existingBook?.language ?: "English") }
    var chapterHint by remember { mutableStateOf("") }
    var rawText by remember { mutableStateOf("") }

    var pickedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pickedPdfName by remember { mutableStateOf("") }
    // >0 exact count, -1 cloud stream verified on save, 0 unset
    var pdfTotalPages by remember { mutableIntStateOf(0) }
    var pdfStartPage by remember { mutableIntStateOf(1) }
    var isInspectingPdf by remember { mutableStateOf(false) }

    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pickedImageName by remember { mutableStateOf("") }

    var pickerError by remember { mutableStateOf<String?>(null) }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(existingBook != null) }

    val selectedClassOption = CurriculumCatalog.schoolClasses
        .firstOrNull { it.gradeKey.equals(gradeLevel, ignoreCase = true) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pickerError = null
        onDismissAction()
        pickedImageUri = null
        pickedImageName = ""
        isInspectingPdf = true
        pickedPdfUri = null
        pickedPdfName = ""
        pdfTotalPages = 0
        pdfStartPage = 1

        scope.launch {
            val result = PdfAndDocumentHelper.inspectPdfUri(context, uri)
            isInspectingPdf = false
            result.fold(
                onSuccess = { info ->
                    pickedPdfUri = uri
                    pickedPdfName = info.displayName
                    pdfTotalPages = info.pageCount
                    pdfStartPage = 1
                    if (existingBook == null && bookTitle.isBlank()) {
                        val suggestedTitle = PdfAndDocumentHelper.cleanTitleFromFileName(info.displayName)
                        if (suggestedTitle.isNotBlank()) {
                            bookTitle = suggestedTitle
                        }
                    }
                },
                onFailure = { err ->
                    pickedPdfUri = null
                    pickedPdfName = ""
                    pdfTotalPages = 0
                    pickerError = err.localizedMessage ?: if (isUrduUi) {
                        "یہ PDF فائل پڑھی نہیں جا سکی۔ براہِ کرم دوسری فائل منتخب کریں۔"
                    } else {
                        "Could not read this PDF file. Please choose another file."
                    }
                },
            )
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pickerError = null
        onDismissAction()
        pickedPdfUri = null
        pickedPdfName = ""
        pdfTotalPages = 0
        pickedImageUri = uri
        scope.launch {
            pickedImageName = PdfAndDocumentHelper.getDisplayFileName(context, uri) ?: "Page photo"
        }
    }

    val isWorking = digitizeAction is AsyncActionState.Working
    val canInteract = !isWorking && !isInspectingPdf
    val hasPdf = pickedPdfUri != null
    val hasPhoto = pickedImageUri != null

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
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("upload_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            existingBook != null && isUrduUi -> "نیا باب شامل کریں"
                            existingBook != null -> "Add Chapter"
                            isUrduUi -> "کتاب اپ لوڈ کریں"
                            else -> "Upload Book"
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleLarge.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = existingBook?.title ?: if (isUrduUi) {
                            "پہلے جماعت منتخب کریں، پھر کتاب اپ لوڈ کریں"
                        } else {
                            "Pick a class first, then choose your PDF or photo"
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        item {
            ActionStatusCard(state = digitizeAction, onDismiss = onDismissAction)
        }

        if (pickerError != null) {
            item {
                UploadInlineErrorCard(
                    message = pickerError.orEmpty(),
                    onDismiss = { pickerError = null },
                )
            }
        }

        if (existingBook == null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isUrduUi) "1. جماعت منتخب کریں" else "1. Select Class",
                                style = if (isUrduUi) {
                                    MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (selectedClassOption != null) {
                                        if (isUrduUi) selectedClassOption.titleUr else "${selectedClassOption.titleEn} • ${selectedClassOption.titleUr}"
                                    } else {
                                        gradeLevel
                                    },
                                    style = if (isUrduUi) {
                                        MaterialTheme.typography.labelMedium.copy(fontFamily = UstadUrduFontFamily)
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        ClassSelectorGrid(
                            classes = CurriculumCatalog.schoolClasses,
                            selectedGradeKey = gradeLevel,
                            isUrduUi = isUrduUi,
                            onSelectClass = { classOption ->
                                gradeLevel = classOption.gradeKey
                            },
                        )

                        ProvinceDropdownBar(
                            selectedProvince = bookProvince,
                            isUrduUi = isUrduUi,
                            onProvinceSelected = { bookProvince = it },
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (existingBook == null) {
                            if (isUrduUi) "2. کتاب کی فائل منتخب کریں" else "2. Choose Book File"
                        } else {
                            if (isUrduUi) "فائل منتخب کریں" else "Choose Source File"
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Bold,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                pickerError = null
                                runCatching {
                                    pdfPicker.launch(arrayOf("application/pdf"))
                                }.onFailure {
                                    pickerError = if (isUrduUi) {
                                        "اس ڈیوائس پر PDF منتخب کرنے والی ایپ نہیں ملی۔"
                                    } else {
                                        "No file picker app found to select a PDF."
                                    }
                                }
                            },
                            enabled = canInteract,
                            colors = if (hasPdf) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("pick_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrduUi) "PDF کتاب" else "Pick PDF",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                pickerError = null
                                runCatching {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }.onFailure {
                                    pickerError = if (isUrduUi) {
                                        "گیلری کھولنے میں مسئلہ پیش آیا۔"
                                    } else {
                                        "Unable to open photo picker on this device."
                                    }
                                }
                            },
                            enabled = canInteract,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("pick_photo_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrduUi) "صفحے کی تصویر" else "Page Photo",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }

                    if (isInspectingPdf) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (isUrduUi) "PDF چیک کی جا رہی ہے…" else "Checking selected PDF…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (hasPdf) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "PDF attached",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pickedPdfName.ifBlank { "Textbook.pdf" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = when {
                                            pdfTotalPages > 0 && isUrduUi -> "$pdfTotalPages صفحات • محفوظ کرنے کے لیے تیار"
                                            pdfTotalPages > 0 -> "$pdfTotalPages pages • Ready to save offline"
                                            isUrduUi -> "PDF منسلک ہے • محفوظ کرتے وقت تصدیق ہوگی"
                                            else -> "PDF attached • Pages verified on save"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        pickedPdfUri = null
                                        pickedPdfName = ""
                                        pdfTotalPages = 0
                                        pdfStartPage = 1
                                    },
                                    modifier = Modifier.testTag("clear_pdf_button"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove PDF", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    if (hasPhoto) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Photo attached",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pickedImageName.ifBlank { "Page photo" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isUrduUi) "AI ڈیجیٹلائزیشن کے لیے تیار" else "Ready for AI digitization",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        pickedImageUri = null
                                        pickedImageName = ""
                                    },
                                    modifier = Modifier.testTag("clear_photo_button"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (existingBook == null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isUrduUi) "3. کتاب کی تفصیل" else "3. Book Details",
                            style = if (isUrduUi) {
                                MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold,
                        )

                        OutlinedTextField(
                            value = bookTitle,
                            onValueChange = { bookTitle = it },
                            label = {
                                Text(
                                    if (isUrduUi) "کتاب کا نام (خودکار یا اپنی مرضی کا)" else "Book Title (auto-filled from PDF or custom)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_book_title_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { subjectMenuExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("upload_subject_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = subject,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                }
                                DropdownMenu(
                                    expanded = subjectMenuExpanded,
                                    onDismissRequest = { subjectMenuExpanded = false },
                                ) {
                                    CurriculumCatalog.subjects.forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(s) },
                                            onClick = {
                                                subject = s
                                                subjectMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurriculumCatalog.languages.forEach { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { language = lang },
                                    label = { Text(lang) },
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (hasPdf && existingBook == null) {
            item {
                val targetLabel = if (isUrduUi) {
                    "PDF محفوظ کریں — ${selectedClassOption?.titleUr ?: gradeLevel} (${bookProvince.nameUr})"
                } else {
                    "Save PDF to $gradeLevel (${bookProvince.nameEn})"
                }
                Button(
                    onClick = {
                        pickerError = null
                        onSaveOfflinePdf(
                            bookProvince,
                            bookTitle,
                            gradeLevel,
                            subject,
                            language,
                            pickedPdfUri,
                        )
                    },
                    enabled = canInteract,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_offline_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(if (isUrduUi) "محفوظ ہو رہا ہے…" else "Saving PDF…")
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = targetLabel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item {
            val digitizeActionBlock: () -> Unit = {
                pickerError = null
                if (!hasPdf && !hasPhoto && rawText.isBlank()) {
                    pickerError = if (isUrduUi) {
                        "پہلے PDF کتاب، صفحے کی تصویر منتخب کریں، یا نیچے 'مزید آپشنز' میں متن لکھیں۔"
                    } else {
                        "Please pick a PDF, choose a page photo, or paste text in More options."
                    }
                } else {
                    onSubmit(
                        bookProvince,
                        bookTitle,
                        gradeLevel,
                        subject,
                        language,
                        chapterHint,
                        rawText,
                        pickedPdfUri,
                        pdfStartPage,
                        pickedImageUri,
                    )
                }
            }

            if (hasPdf && existingBook == null) {
                OutlinedButton(
                    onClick = digitizeActionBlock,
                    enabled = canInteract,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_digitize_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrduUi) "AI سے باب اور سوالات بھی بنائیں" else "Also Digitize Chapter with AI",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Button(
                    onClick = digitizeActionBlock,
                    enabled = canInteract,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_digitize_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(if (isUrduUi) "تیار ہو رہا ہے…" else "Digitizing…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUrduUi) {
                                "AI سے ڈیجیٹل باب اور سوالات بنائیں"
                            } else {
                                "Digitize Chapter & Questions (AI)"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = { showAdvancedOptions = !showAdvancedOptions },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("toggle_advanced_upload_button"),
                    ) {
                        Text(
                            text = if (isUrduUi) {
                                "مزید آپشنز (باب کا نام / متن پیسٹ / صفحہ نمبر)"
                            } else {
                                "More options (chapter title, page range, paste text)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showAdvancedOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAdvancedOptions) "Hide options" else "Show options",
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedOptions) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = chapterHint,
                                onValueChange = { chapterHint = it },
                                label = { Text(if (isUrduUi) "باب کا عنوان (اختیاری)" else "Chapter Title (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (hasPdf && pdfTotalPages > 0) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = if (isUrduUi) {
                                                "AI کے لیے شروع کا صفحہ منتخب کریں (ایک بار میں 3 صفحات):"
                                            } else {
                                                "Starting PDF page for AI digitization (up to 3 pages):"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = { if (pdfStartPage > 1) pdfStartPage-- },
                                                enabled = pdfStartPage > 1,
                                                modifier = Modifier.height(48.dp),
                                            ) { Text("- Page") }
                                            Text(
                                                text = "Pages $pdfStartPage–${(pdfStartPage + 2).coerceAtMost(pdfTotalPages)}",
                                                fontWeight = FontWeight.Bold,
                                            )
                                            OutlinedButton(
                                                onClick = { if (pdfStartPage < pdfTotalPages) pdfStartPage++ },
                                                enabled = pdfStartPage < pdfTotalPages,
                                                modifier = Modifier.height(48.dp),
                                            ) { Text("+ Page") }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = rawText,
                                onValueChange = { rawText = it },
                                label = {
                                    Text(
                                        if (isUrduUi) {
                                            "یا کتاب کا متن یہاں پیسٹ کریں"
                                        } else {
                                            "Or paste / type textbook chapter text"
                                        }
                                    )
                                },
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("digitize_raw_text_input"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassSelectorGrid(
    classes: List<SchoolClassOption>,
    selectedGradeKey: String,
    isUrduUi: Boolean,
    onSelectClass: (SchoolClassOption) -> Unit,
) {
    val shortUrduNames = listOf("اول", "دوم", "سوم", "چہارم", "پنجم", "ششم", "ہفتم", "ہشتم", "نہم", "دہم")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        classes.chunked(5).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowItems.forEach { classOption ->
                    val isSelected = classOption.gradeKey.equals(selectedGradeKey, ignoreCase = true)
                    val subtitle = if (isUrduUi) {
                        shortUrduNames.getOrElse(classOption.number - 1) { "${classOption.number}" }
                    } else {
                        "Class"
                    }
                    Surface(
                        onClick = { onSelectClass(classOption) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("upload_class_chip_${classOption.number}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${classOption.number}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                text = subtitle,
                                style = if (isUrduUi) {
                                    MaterialTheme.typography.labelSmall.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadInlineErrorCard(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Upload error",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
