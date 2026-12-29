package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PdfAndDocumentHelper
import com.example.model.DigitalBook
import com.example.ui.theme.UstadUrduFontFamily

@Composable
fun LocalPdfReaderCard(
    book: DigitalBook,
    isUrduUi: Boolean,
    isDigitizing: Boolean,
    onDigitizeCurrentPages: (startPageOneBased: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalPages = book.pdfPageCount.coerceAtLeast(1)
    var currentPageZeroBased by remember(book.id) { mutableIntStateOf(0) }
    var pageBitmap by remember(book.id) { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember(book.id) { mutableStateOf(true) }
    var renderError by remember(book.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(book.localPdfPath, currentPageZeroBased) {
        isRendering = true
        renderError = null
        try {
            val bmp = PdfAndDocumentHelper.renderSingleLocalPdfPage(
                filePath = book.localPdfPath,
                pageIndexZeroBased = currentPageZeroBased,
                maxWidthPx = 1280,
            )
            pageBitmap = bmp
            if (bmp == null) {
                renderError = if (isUrduUi) "محفوظ شدہ PDF فائل نہیں ملی۔" else "Saved PDF file could not be loaded."
            }
        } catch (e: Exception) {
            renderError = e.localizedMessage ?: "Failed to render PDF page."
        } finally {
            isRendering = false
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Offline PDF",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isUrduUi) "آف لائن محفوظ PDF" else "Offline Saved PDF",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${currentPageZeroBased + 1} / $totalPages",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 560.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = pageBitmap
                when {
                    isRendering && bmp == null -> CircularProgressIndicator()
                    renderError != null -> Text(
                        text = renderError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                    bmp != null -> Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF page ${currentPageZeroBased + 1} of ${book.title}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                if (isRendering && bmp != null) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { if (currentPageZeroBased > 0) currentPageZeroBased-- },
                    enabled = currentPageZeroBased > 0 && !isRendering,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_prev_page_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isUrduUi) "پچھلا" else "Prev")
                }

                OutlinedButton(
                    onClick = { if (currentPageZeroBased < totalPages - 1) currentPageZeroBased++ },
                    enabled = currentPageZeroBased < totalPages - 1 && !isRendering,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_next_page_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(if (isUrduUi) "اگلا" else "Next")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }

            val endPage = (currentPageZeroBased + 3).coerceAtMost(totalPages)
            Button(
                onClick = { onDigitizeCurrentPages(currentPageZeroBased + 1) },
                enabled = !isDigitizing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("digitize_current_pdf_pages_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                if (isDigitizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isUrduUi) "ڈیجیٹل ہو رہا ہے…" else "Digitizing…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrduUi) {
                            "صفحہ ${currentPageZeroBased + 1} تا $endPage ڈیجیٹل نوٹس بنائیں"
                        } else {
                            "Digitize Pages ${currentPageZeroBased + 1}–$endPage with AI"
                        },
                        style = if (isUrduUi) {
                            MaterialTheme.typography.labelLarge.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                    )
                }
            }
        }
    }
}
