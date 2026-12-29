package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.GeneratedPaper
import com.example.model.ProvinceOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PdfFileInfo(
    val displayName: String,
    /** Positive count when readable directly, -1 when cloud stream must be verified on save. */
    val pageCount: Int,
)

object PdfAndDocumentHelper {

    fun cleanTitleFromFileName(rawName: String?): String {
        if (rawName.isNullOrBlank()) return ""
        return rawName
            .substringBeforeLast(".pdf", missingDelimiterValue = rawName)
            .substringBeforeLast(".PDF", missingDelimiterValue = rawName)
            .replace(Regex("[_\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
    }

    suspend fun getDisplayFileName(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    suspend fun inspectPdfUri(context: Context, uri: Uri): Result<PdfFileInfo> = withContext(Dispatchers.IO) {
        val displayName = getDisplayFileName(context, uri) ?: "Textbook.pdf"
        try {
            val count = context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
            when {
                count == null -> Result.success(PdfFileInfo(displayName = displayName, pageCount = -1))
                count <= 0 -> Result.failure(IllegalStateException("This PDF has no readable pages."))
                else -> Result.success(PdfFileInfo(displayName = displayName, pageCount = count))
            }
        } catch (e: SecurityException) {
            Result.failure(
                IllegalStateException(
                    "This PDF is password-protected or access was denied. Please choose an unlocked PDF.",
                    e,
                )
            )
        } catch (e: OutOfMemoryError) {
            Result.failure(
                IllegalStateException("This PDF is too large to preview. You can try a smaller file.", e)
            )
        } catch (e: Exception) {
            // Cloud/virtual PDF providers sometimes fail direct FileDescriptor preview even when openInputStream works.
            val canStream = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val probe = ByteArray(16)
                    stream.read(probe) > 0
                } ?: false
            }.getOrDefault(false)
            if (canStream) {
                Result.success(PdfFileInfo(displayName = displayName, pageCount = -1))
            } else {
                Result.failure(
                    IllegalStateException("Unable to read the selected PDF file. Please pick another file.", e)
                )
            }
        }
    }

    suspend fun getPdfPageCount(context: Context, uri: Uri): Int =
        inspectPdfUri(context, uri).getOrNull()?.pageCount?.coerceAtLeast(0) ?: 0

    suspend fun renderPdfPagesToBitmaps(
        context: Context,
        uri: Uri,
        startPageZeroBased: Int,
        maxPages: Int = 3,
        maxWidthPx: Int = 1100,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val bitmaps = mutableListOf<Bitmap>()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                val start = startPageZeroBased.coerceIn(0, (total - 1).coerceAtLeast(0))
                val end = (start + maxPages).coerceAtMost(total)
                for (index in start until end) {
                    renderer.openPage(index).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 2.2f)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        bitmaps
    }

    suspend fun copyPdfToInternalStorage(
        context: Context,
        sourceUri: Uri,
        bookId: String,
    ): Pair<String, Int> = withContext(Dispatchers.IO) {
        val booksDir = File(context.filesDir, "saved_books").apply { mkdirs() }
        val safeId = bookId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "book_${System.currentTimeMillis()}" }
        val tempFile = File(booksDir, "$safeId.pdf.tmp")
        val destFile = File(booksDir, "$safeId.pdf")
        try {
            val input = try {
                context.contentResolver.openInputStream(sourceUri)
            } catch (e: SecurityException) {
                throw IllegalStateException("Permission denied while reading the PDF. Please pick the file again.", e)
            } ?: throw IllegalStateException("Unable to open the selected PDF file.")

            input.use { inStream ->
                FileOutputStream(tempFile).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                throw IllegalStateException("The selected PDF file is empty or failed to download.")
            }

            val pageCount = try {
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.pageCount
                    }
                }
            } catch (e: SecurityException) {
                throw IllegalStateException(
                    "This PDF is password-protected. Please unlock it before uploading.",
                    e,
                )
            } catch (e: OutOfMemoryError) {
                throw IllegalStateException("Not enough memory to open this PDF file.", e)
            } catch (e: Exception) {
                throw IllegalStateException("Selected file is not a valid readable PDF.", e)
            }

            if (pageCount <= 0) {
                throw IllegalStateException("The selected PDF contains no readable pages.")
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            destFile.absolutePath to pageCount
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            throw e
        }
    }

    suspend fun renderSingleLocalPdfPage(
        filePath: String,
        pageIndexZeroBased: Int,
        maxWidthPx: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                if (total <= 0) return@withContext null
                val index = pageIndexZeroBased.coerceIn(0, total - 1)
                renderer.openPage(index).use { page ->
                    val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.6f, 2.5f)
                    val w = (page.width * scale).toInt().coerceAtLeast(1)
                    val h = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }

    suspend fun renderLocalPdfPagesToBitmaps(
        filePath: String,
        startPageZeroBased: Int,
        maxPages: Int = 3,
        maxWidthPx: Int = 1100,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                if (total <= 0) return@withContext emptyList()
                val start = startPageZeroBased.coerceIn(0, total - 1)
                val end = (start + maxPages).coerceAtMost(total)
                for (index in start until end) {
                    renderer.openPage(index).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 2.2f)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        bitmaps
    }

    fun deleteLocalPdfIfExists(filePath: String) {
        if (filePath.isBlank()) return
        runCatching {
            val f = File(filePath)
            if (f.exists()) f.delete()
        }
    }

    suspend fun loadScaledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxSide / sampleSize > maxDimensionPx) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    suspend fun exportPaperToPdfAndShare(
        context: Context,
        paper: GeneratedPaper,
        includeAnswerKey: Boolean,
    ): Uri = withContext(Dispatchers.IO) {
        val pdfDoc = PdfDocument()
        val pageWidth = 595 // A4 width in points (72 dpi)
        val pageHeight = 842
        val margin = 42
        val contentWidth = pageWidth - (margin * 2)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 42, 87)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
        }

        val fullBody = buildString {
            val province = ProvinceOption.fromCode(paper.provinceCode)
            if (paper.schoolName.isNotBlank()) {
                appendLine(paper.schoolName.uppercase())
            }
            appendLine(paper.title)
            appendLine("${province.nameEn} (${province.boardName})  |  ${paper.gradeLevel}  |  ${paper.subject}")
            appendLine("Time: ${paper.durationMinutes} mins    Total Marks: ${paper.totalMarks}")
            appendLine("────────────────────────────────────────────────────────────")
            appendLine()
            append(paper.formattedPaperText)
            if (includeAnswerKey && paper.answerKeyText.isNotBlank()) {
                appendLine()
                appendLine()
                appendLine("════════════════════════════════════════════════════════════")
                append(paper.answerKeyText)
            }
        }

        val layout = StaticLayout.Builder
            .obtain(fullBody, 0, fullBody.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(3f, 1.15f)
            .build()

        var pageNumber = 1
        var currentLine = 0
        val totalLines = layout.lineCount
        val usableHeight = pageHeight - (margin * 2) - 28

        while (currentLine < totalLines) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            if (pageNumber == 1) {
                canvas.drawText("PAKNISAB EXAM PAPER", margin.toFloat(), margin.toFloat(), titlePaint)
            } else {
                canvas.drawText("${paper.title} (Page $pageNumber)", margin.toFloat(), margin.toFloat(), metaPaint)
            }

            val startY = layout.getLineTop(currentLine)
            var lastLine = currentLine
            while (lastLine < totalLines && (layout.getLineBottom(lastLine) - startY) <= usableHeight) {
                lastLine++
            }
            if (lastLine == currentLine) lastLine++

            canvas.save()
            canvas.translate(margin.toFloat(), (margin + 22 - startY).toFloat())
            canvas.clipRect(0, startY, contentWidth, layout.getLineBottom(lastLine - 1))
            layout.draw(canvas)
            canvas.restore()

            pdfDoc.finishPage(page)
            currentLine = lastLine
            pageNumber++
        }

        val papersDir = File(context.cacheDir, "papers").apply { mkdirs() }
        val safeName = paper.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "exam_paper" }
        val outFile = File(papersDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos ->
            pdfDoc.writeTo(fos)
        }
        pdfDoc.close()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun launchPdfShareChooser(context: Context, uri: Uri, title: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Exam Paper PDF"))
    }
}
