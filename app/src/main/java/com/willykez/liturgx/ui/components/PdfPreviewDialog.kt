package com.willykez.liturgx.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.sharing.MediaStoreSaver
import com.willykez.liturgx.data.sharing.PdfShareUtils
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private enum class PdfBusyAction { NONE, SAVE, SHARE }

private const val MAX_RENDER_DIMENSION_PX = 1920f
private const val PREFERRED_RENDER_SCALE = 2.5f
private const val PAGE_CACHE_RADIUS = 2

private class PdfDocumentSession(file: File) : AutoCloseable {
    private val pfd: ParcelFileDescriptor =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer: PdfRenderer = PdfRenderer(pfd)
    private val mutex = Mutex()

    val pageCount: Int get() = renderer.pageCount

    suspend fun renderPage(index: Int): Bitmap? = mutex.withLock {
        if (index !in 0 until renderer.pageCount) return@withLock null
        withContext(Dispatchers.IO) {
            try {
                renderer.openPage(index).use { page ->
                    val maxNative = maxOf(page.width, page.height).toFloat().coerceAtLeast(1f)
                    val scale = minOf(PREFERRED_RENDER_SCALE, MAX_RENDER_DIMENSION_PX / maxNative)
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

/**
 * Full-bleed preview of a generated PDF with swipeable multi-page rendering via [PdfRenderer],
 * crisp white paper framing, page controls, and Save (Downloads/LiturgX) / Share actions.
 */
@Composable
fun PdfPreviewDialog(
    file: File,
    color: LiturgicalColor,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = seasonAccent(color)

    var session by remember(file) { mutableStateOf<PdfDocumentSession?>(null) }
    var pageCount by remember(file) { mutableIntStateOf(0) }
    var loadError by remember(file) { mutableStateOf(false) }
    var busy by remember(file) { mutableStateOf(PdfBusyAction.NONE) }
    var saved by remember(file) { mutableStateOf(false) }

    val pageCache = remember(file) { mutableStateMapOf<Int, Bitmap>() }
    val failedPages = remember(file) { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(file) {
        val opened = withContext(Dispatchers.IO) {
            runCatching { PdfDocumentSession(file) }.getOrNull()
        }
        if (opened == null || opened.pageCount <= 0) {
            opened?.close()
            loadError = true
            session = null
            pageCount = 0
        } else {
            session = opened
            pageCount = opened.pageCount
            loadError = false
        }
    }

    DisposableEffect(file) {
        onDispose {
            pageCache.clear()
            failedPages.clear()
            session?.close()
            session = null
        }
    }

    val pagerState = rememberPagerState(initialPage = 0) { pageCount.coerceAtLeast(1) }

    // Drop distant page references so large yearly PDFs stay within memory limits
    // while keeping currently displayed and neighboring pages intact.
    LaunchedEffect(pagerState.currentPage, pageCount) {
        val current = pagerState.currentPage
        val staleKeys = pageCache.keys.filter { abs(it - current) > PAGE_CACHE_RADIUS }
        staleKeys.forEach { pageCache.remove(it) }
    }

    fun performSave() {
        busy = PdfBusyAction.SAVE
        scope.launch {
            val displayName = sanitizeFileName(file.nameWithoutExtension) + ".pdf"
            val uri = withContext(Dispatchers.IO) {
                MediaStoreSaver.savePdf(context, file, displayName)
            }
            busy = PdfBusyAction.NONE
            if (uri != null) {
                saved = true
                Toast.makeText(context, AppStrings.savedToDownloads(lang), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, AppStrings.savePdfFailed(lang), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) performSave() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = AppStrings.pdfPreviewTitle(lang),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (pageCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = AppStrings.pageCounter(lang, pagerState.currentPage + 1, pageCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_pdf_preview"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = AppStrings.close(lang))
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    loadError -> {
                        Text(
                            text = AppStrings.pdfOpenFailed(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    session == null || pageCount == 0 -> {
                        CircularProgressIndicator(color = accent)
                    }
                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            pageSpacing = 16.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_pager"),
                        ) { pageIndex ->
                            val currentSession = session
                            LaunchedEffect(currentSession, pageIndex) {
                                if (currentSession != null && !pageCache.containsKey(pageIndex) && failedPages[pageIndex] != true) {
                                    val rendered = currentSession.renderPage(pageIndex)
                                    if (rendered != null) {
                                        pageCache[pageIndex] = rendered
                                    } else {
                                        failedPages[pageIndex] = true
                                    }
                                }
                            }

                            BoxWithConstraints(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val pageRatio = 595f / 842f
                                val useHeightFirst = maxWidth / maxHeight > pageRatio
                                val pageModifier = if (useHeightFirst) {
                                    Modifier.fillMaxSize().aspectRatio(pageRatio, matchHeightConstraintsFirst = true)
                                } else {
                                    Modifier.fillMaxWidth().aspectRatio(pageRatio)
                                }
                                Box(
                                    modifier = pageModifier
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = RoundedCornerShape(10.dp),
                                            ambientColor = Color.Black.copy(alpha = 0.14f),
                                            spotColor = Color.Black.copy(alpha = 0.18f),
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .border(
                                            width = 0.75.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(10.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val bmp = pageCache[pageIndex]
                                    when {
                                        bmp != null -> {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = AppStrings.pageCounter(lang, pageIndex + 1, pageCount),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        failedPages[pageIndex] == true -> {
                                            Text(
                                                text = AppStrings.pdfPageFailed(lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF5A564E),
                                            )
                                        }
                                        else -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 2.5.dp,
                                                color = accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pageCount > 1) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    IconButton(
                        onClick = {
                            val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.testTag("pdf_prev_page"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppStrings.prevPage(lang),
                        )
                    }
                    Text(
                        text = "${pagerState.currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    IconButton(
                        onClick = {
                            val target = (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        },
                        enabled = pagerState.currentPage < pageCount - 1,
                        modifier = Modifier.testTag("pdf_next_page"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = AppStrings.nextPage(lang),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (busy != PdfBusyAction.NONE) return@OutlinedButton
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) performSave() else saveLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            performSave()
                        }
                    },
                    enabled = busy == PdfBusyAction.NONE && !loadError,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_save_button"),
                ) {
                    if (busy == PdfBusyAction.SAVE) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Icon(
                            if (saved) Icons.Filled.Check else Icons.Filled.Download,
                            contentDescription = null,
                            tint = if (saved) accent else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            busy == PdfBusyAction.SAVE -> AppStrings.saving(lang)
                            saved -> AppStrings.saved(lang)
                            else -> AppStrings.save(lang)
                        },
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = {
                        if (busy != PdfBusyAction.NONE) return@Button
                        runCatching { PdfShareUtils.share(context, file) }
                            .onFailure {
                                Toast.makeText(context, AppStrings.sharePdfFailed(lang), Toast.LENGTH_SHORT).show()
                            }
                    },
                    enabled = busy == PdfBusyAction.NONE && !loadError,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_share_button"),
                ) {
                    Icon(Icons.Filled.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.share(lang), maxLines = 1)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
