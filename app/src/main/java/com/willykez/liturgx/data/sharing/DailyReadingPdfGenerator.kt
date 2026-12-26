package com.willykez.liturgx.data.sharing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

/** One reading's worth of content shared between DailyLiturgicalCard and DailyReadingPdfGenerator. */
data class DayCardReading(
    val kindLabel: String,
    val citation: String,
    val passageText: String,
    val responseText: String?,
)

/**
 * Print-ready A4 Quiet Missal PDF for a single liturgical day.
 * Uses bundled Newsreader & Inter fonts, print-safe pigments, generous margins, and subtle rules
 * (zero heavy ink-burning header blocks) with exact line-level pagination.
 */
object DailyReadingPdfGenerator {

    private const val MARGIN = 52
    private const val CONTENT_WIDTH = PdfTheme.PAGE_WIDTH - MARGIN * 2

    fun generate(
        context: Context,
        dateText: String,
        seasonText: String,
        color: LiturgicalColor,
        readings: List<DayCardReading>,
        language: AppLanguage = AppLanguage.SW,
    ): File {
        val document = PdfDocument()
        try {
            val cursor = PageCursor(document, context, "LiturgX  \u00b7  $dateText", language)
            val accentInt = PdfTheme.printColor(color)
            val colorName = color.labelFor(language).replaceFirstChar { it.uppercase() }

            val serifRegular = PdfTheme.serif(context)
            val serifMedium = PdfTheme.serif(context, Typeface.BOLD)
            val serifItalic = PdfTheme.serif(context, Typeface.ITALIC)
            val sansRegular = PdfTheme.sans(context)
            val sansBold = PdfTheme.sans(context, Typeface.BOLD)

            val mastPaint = PdfTheme.makePaint(serifMedium, 12.5f, PdfTheme.INK)
            val eyebrowPaint = PdfTheme.makePaint(sansBold, 8.2f, accentInt, letterSpacing = 0.12f)
            val titlePaint = PdfTheme.makePaint(serifMedium, 23f, PdfTheme.INK)
            val datePaint = PdfTheme.makePaint(sansRegular, 10.2f, PdfTheme.INK_MUTED)
            val labelPaint = PdfTheme.makePaint(sansBold, 8.4f, PdfTheme.INK_MUTED, letterSpacing = 0.10f)
            val gospelLabelPaint = PdfTheme.makePaint(sansBold, 8.4f, accentInt, letterSpacing = 0.10f)
            val citationPaint = PdfTheme.makePaint(serifMedium, 12.2f, PdfTheme.INK)
            val bodyPaint = PdfTheme.makePaint(serifRegular, 10.6f, PdfTheme.INK)
            val responsePaint = PdfTheme.makePaint(serifItalic, 9.6f, PdfTheme.INK_MUTED)

            cursor.newPage(accentBar = accentInt)

            // Masthead row with cross emblem + color badge
            cursor.drawMasthead(mastPaint, eyebrowPaint, accentInt, colorName)
            cursor.advance(16)
            cursor.drawHairline()
            cursor.advance(22)

            // Editorial Day Heading
            cursor.drawWrapped(AppStrings.massReadings(language).uppercase(), eyebrowPaint)
            cursor.advance(6)
            cursor.drawWrapped(seasonText, titlePaint, lineMult = 1.1f)
            cursor.advance(5)
            cursor.drawWrapped(dateText, datePaint)
            cursor.advance(22)
            cursor.drawHairline()
            cursor.advance(18)

            readings.forEachIndexed { index, reading ->
                val isGospel = reading.kindLabel.contains("Injili", ignoreCase = true) ||
                    reading.kindLabel.contains("Gospel", ignoreCase = true)
                val showBody = reading.passageText.isNotBlank() &&
                    reading.passageText.trim() != reading.citation.trim()
                val currentLabelPaint = if (isGospel) gospelLabelPaint else labelPaint

                val headerH = measureHeaderRowHeight(
                    reading.kindLabel.uppercase(),
                    reading.citation,
                    currentLabelPaint,
                    citationPaint,
                )
                val bodyText = reading.passageText.trim()
                val bodyH = if (showBody) 8 + measureWrappedHeight(bodyText, bodyPaint, lineMult = 1.22f) else 0
                val responseH = reading.responseText?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let { 8 + measureWrappedHeight(it, responsePaint) } ?: 0
                val blockHeight = headerH + bodyH + responseH

                // Avoid pushing a large reading onto a new page when ample space remains;
                // only prevent awkward orphans (header + fewer than ~4 lines) or keep short
                // readings intact near the bottom of a page.
                val minOrphanHeight = headerH + if (showBody) minOf(bodyH, 76) else responseH
                val pageCapacity = PdfTheme.PAGE_HEIGHT - 2 * MARGIN
                if (blockHeight <= pageCapacity * 0.42f) {
                    cursor.keepTogetherIfPossible(blockHeight + 16)
                } else {
                    cursor.keepTogetherIfPossible(minOrphanHeight + 16)
                }

                val textIndent = if (isGospel) 12 else 0
                if (isGospel) cursor.beginLeftAccentBar(accentInt)

                cursor.drawHeaderRow(
                    label = reading.kindLabel.uppercase(),
                    citation = reading.citation,
                    labelPaint = currentLabelPaint,
                    citationPaint = citationPaint,
                    indent = textIndent,
                )

                if (showBody) {
                    cursor.advance(8)
                    cursor.drawWrapped(bodyText, bodyPaint, indent = textIndent, lineMult = 1.22f)
                }

                reading.responseText?.trim()?.takeIf { it.isNotEmpty() }?.let { response ->
                    cursor.advance(8)
                    cursor.drawWrapped(response, responsePaint, indent = textIndent, lineMult = 1.18f)
                }

                if (isGospel) cursor.endLeftAccentBar()

                cursor.advance(14)
                if (index != readings.lastIndex) {
                    cursor.drawHairline()
                    cursor.advance(14)
                }
            }

            cursor.advance(18)
            cursor.drawClosingMark(accentInt)
            cursor.finishPage()

            val outFile = File(File(context.cacheDir, "pdfs").apply { mkdirs() }, "masomo_ya_leo.pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            return outFile
        } finally {
            document.close()
        }
    }

    private fun measureWrappedHeight(
        text: String,
        paint: TextPaint,
        width: Int = CONTENT_WIDTH,
        lineMult: Float = 1.18f,
    ): Int {
        if (text.isEmpty()) return 0
        return text.split("\n").sumOf { paragraph ->
            if (paragraph.isEmpty()) {
                (paint.textSize * 0.68f).toInt()
            } else {
                StaticLayout.Builder
                    .obtain(paragraph, 0, paragraph.length, paint, width)
                    .setLineSpacing(1.5f, lineMult)
                    .build()
                    .height
            }
        }
    }

    private fun measureHeaderRowHeight(
        label: String,
        citation: String,
        labelPaint: TextPaint,
        citationPaint: TextPaint,
    ): Int {
        val gap = 14f
        val lw = labelPaint.measureText(label)
        val cw = citationPaint.measureText(citation)
        return if (lw + gap + cw <= CONTENT_WIDTH - 12) {
            ceil(citationPaint.descent() - citationPaint.ascent()).toInt()
        } else {
            measureWrappedHeight(label, labelPaint) + 3 + measureWrappedHeight(citation, citationPaint)
        }
    }

    private class PageCursor(
        private val document: PdfDocument,
        private val context: Context,
        private val footerLabel: String,
        private val language: AppLanguage,
    ) {
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN
        private var pageNumber = 0
        private var activeAccentColor: Int? = null
        private var activeAccentStartY: Int = MARGIN

        fun beginLeftAccentBar(accent: Int) {
            activeAccentColor = accent
            activeAccentStartY = y
        }

        fun endLeftAccentBar() {
            val accent = activeAccentColor ?: return
            drawLeftAccentBar(activeAccentStartY, y, accent)
            activeAccentColor = null
        }

        fun newPage(accentBar: Int? = null) {
            page?.let {
                val active = activeAccentColor
                if (active != null && y > activeAccentStartY) {
                    drawLeftAccentBar(activeAccentStartY, y, active)
                }
                PdfTheme.drawRunningFooter(it.canvas, context, footerLabel, pageNumber, MARGIN, language)
                document.finishPage(it)
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PdfTheme.PAGE_WIDTH, PdfTheme.PAGE_HEIGHT, pageNumber).create()
            val newPage = document.startPage(info)
            val c = newPage.canvas
            c.drawColor(PdfTheme.PAPER)
            if (accentBar != null) {
                val barPaint = Paint().apply { color = accentBar }
                c.drawRect(0f, 0f, PdfTheme.PAGE_WIDTH.toFloat(), 5f, barPaint)
            }
            page = newPage
            canvas = c
            y = MARGIN
            if (activeAccentColor != null) {
                activeAccentStartY = MARGIN
            }
        }

        fun finishPage() {
            page?.let {
                val active = activeAccentColor
                if (active != null && y > activeAccentStartY) {
                    drawLeftAccentBar(activeAccentStartY, y, active)
                }
                PdfTheme.drawRunningFooter(it.canvas, context, footerLabel, pageNumber, MARGIN, language)
                document.finishPage(it)
            }
            page = null
        }

        fun advance(pt: Int) {
            ensureSpace(pt)
            y += pt
        }

        private fun ensureSpace(needed: Int) {
            if (y + needed > PdfTheme.PAGE_HEIGHT - MARGIN) newPage()
        }

        fun keepTogetherIfPossible(height: Int) {
            val capacity = PdfTheme.PAGE_HEIGHT - 2 * MARGIN
            if (y + height > PdfTheme.PAGE_HEIGHT - MARGIN && height <= capacity) {
                newPage()
            }
        }

        fun drawMasthead(brandPaint: TextPaint, colorPaint: TextPaint, accent: Int, colorName: String) {
            val c = canvas ?: return
            PdfTheme.drawCross(c, MARGIN + 6f, y.toFloat(), 14f, accent, strokeWidth = 1.5f)
            val baseline = y - brandPaint.ascent()
            c.drawText("LiturgX", MARGIN + 20f, baseline, brandPaint)

            val label = colorName.uppercase()
            val lw = colorPaint.measureText(label)
            val rightX = (PdfTheme.PAGE_WIDTH - MARGIN).toFloat()
            c.drawText(label, rightX - lw, y - colorPaint.ascent() + 2f, colorPaint)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            c.drawCircle(rightX - lw - 9f, y + 7f, 3f, dotPaint)
            y += ceil(brandPaint.descent() - brandPaint.ascent()).toInt()
        }

        fun drawHairline() {
            ensureSpace(1)
            val c = canvas ?: return
            val paint = Paint().apply { color = PdfTheme.RULE; strokeWidth = 0.8f }
            c.drawLine(MARGIN.toFloat(), y.toFloat(), (PdfTheme.PAGE_WIDTH - MARGIN).toFloat(), y.toFloat(), paint)
        }

        fun drawLeftAccentBar(startY: Int, endY: Int, accent: Int) {
            val c = canvas ?: return
            if (endY <= startY) return
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            c.drawRoundRect(
                RectF(MARGIN.toFloat(), startY + 2f, MARGIN + 2.5f, endY - 2f),
                1.5f, 1.5f, paint,
            )
        }

        fun drawClosingMark(accent: Int) {
            ensureSpace(26)
            val c = canvas ?: return
            val cx = PdfTheme.PAGE_WIDTH / 2f
            PdfTheme.drawCross(c, cx, y.toFloat(), 13f, accent, strokeWidth = 1.2f)
            y += 20
        }

        fun drawHeaderRow(
            label: String,
            citation: String,
            labelPaint: TextPaint,
            citationPaint: TextPaint,
            indent: Int = 0,
        ) {
            val gap = 14f
            val availableWidth = CONTENT_WIDTH - indent
            val lw = labelPaint.measureText(label)
            val cw = citationPaint.measureText(citation)
            if (lw + gap + cw <= availableWidth) {
                val h = ceil(citationPaint.descent() - citationPaint.ascent()).toInt()
                ensureSpace(h)
                val c = canvas
                if (c != null) {
                    val base = y - citationPaint.ascent()
                    c.drawText(label, (MARGIN + indent).toFloat(), base, labelPaint)
                    c.drawText(citation, (PdfTheme.PAGE_WIDTH - MARGIN) - cw, base, citationPaint)
                }
                y += h
            } else {
                drawWrapped(label, labelPaint, indent = indent)
                advance(3)
                drawWrapped(citation, citationPaint, indent = indent)
            }
        }

        fun drawWrapped(
            text: String,
            paint: TextPaint,
            indent: Int = 0,
            lineMult: Float = 1.18f,
        ) {
            if (text.isEmpty()) return
            val width = CONTENT_WIDTH - indent
            text.split("\n").forEach { paragraph ->
                if (paragraph.isEmpty()) {
                    advance((paint.textSize * 0.68f).toInt())
                    return@forEach
                }
                val layout = StaticLayout.Builder
                    .obtain(paragraph, 0, paragraph.length, paint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(1.5f, lineMult)
                    .build()

                var lineIndex = 0
                val lineCount = layout.lineCount
                while (lineIndex < lineCount) {
                    val lineH = layout.getLineBottom(lineIndex) - layout.getLineTop(lineIndex)
                    if (y + lineH > PdfTheme.PAGE_HEIGHT - MARGIN) {
                        newPage()
                        continue
                    }
                    val remaining = (PdfTheme.PAGE_HEIGHT - MARGIN) - y
                    var endLine = lineIndex
                    val top = layout.getLineTop(lineIndex)
                    while (endLine < lineCount && layout.getLineBottom(endLine) - top <= remaining) {
                        endLine++
                    }
                    if (endLine == lineIndex) {
                        newPage()
                        continue
                    }
                    canvas?.let { c ->
                        c.save()
                        c.clipRect(MARGIN + indent, y, PdfTheme.PAGE_WIDTH - MARGIN, PdfTheme.PAGE_HEIGHT - MARGIN)
                        c.translate((MARGIN + indent).toFloat(), (y - top).toFloat())
                        layout.draw(c)
                        c.restore()
                    }
                    y += layout.getLineBottom(endLine - 1) - top
                    lineIndex = endLine
                }
            }
        }
    }
}
