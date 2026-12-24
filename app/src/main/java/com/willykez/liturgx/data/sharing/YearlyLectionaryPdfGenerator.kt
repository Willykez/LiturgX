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
import com.willykez.liturgx.core.CycleResolver
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.core.RegionSettings
import com.willykez.liturgx.core.SwahiliDate
import com.willykez.liturgx.data.LectionaryRepository
import com.willykez.liturgx.data.bible.BibleRepository
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ceil

private val FIXED_SOLEMNITY_PERIOD_KEYS = setOf(
    "mchana", "epifania", "maria_mama_wa_mungu", "jumatano_ya_majivu",
    "alhamisi_kuu", "ijumaa_kuu", "vigilia_ya_pasaka", "kupaa_kwa_bwana",
    "fungu_takatifu_la_mwili_na_damu_ya_kristo", "familia_takatifu",
    "ubatizo_wa_bwana", "moyo_mtakatifu_wa_yesu", "utatu_mtakatifu",
)
private val MAJOR_SAINT_RANKS = setOf("Sikukuu", "Sikukuu Kuu")

private data class CitationEntry(val label: String, val citation: String, val passageText: String?)

/**
 * Editorial A4 Ordo / Yearly Lectionary PDF with a dedicated print-ready Cover Page,
 * color legend, cycle summary, bundled Newsreader & Inter fonts, and crisp hairline layout.
 */
object YearlyLectionaryPdfGenerator {

    enum class PdfContentMode { REFERENCES_ONLY, FULL_TEXT }

    private const val MARGIN = 48
    private const val CONTENT_WIDTH = PdfTheme.PAGE_WIDTH - MARGIN * 2

    fun buildAndGenerate(context: Context, year: Int, region: RegionSettings, mode: PdfContentMode): File {
        val repository = LectionaryRepository(context)
        val bibleRepository = if (mode == PdfContentMode.FULL_TEXT) BibleRepository(context) else null
        val entries = mutableListOf<DayEntry>()

        var date = LocalDate.of(year, 1, 1)
        val end = LocalDate.of(year, 12, 31)
        while (!date.isAfter(end)) {
            try {
                val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
                val result = repository.getForDate(date, region)
                val resolved = result.resolved
                val saintRank = resolved.overridingSaint?.daraja
                val isSpecial = resolved.periodKey in FIXED_SOLEMNITY_PERIOD_KEYS ||
                    resolved.season.key == "sikukuu_maalum" ||
                    (saintRank != null && saintRank in MAJOR_SAINT_RANKS)

                if (isSunday || isSpecial) {
                    val title = resolved.overridingSaint?.jina ?: resolved.label
                    val citations = ReadingPresenter.present(result.readings).map { item ->
                        val passage = bibleRepository?.getPassage(item.citation)?.renderedText()
                        CitationEntry(item.label, item.citation, passage)
                    }
                    if (citations.isNotEmpty() || resolved.overridingSaint != null) {
                        entries += DayEntry(date, title, resolved.color, citations)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("YearlyPdfGenerator", "Skipping $date", e)
            }
            date = date.plusDays(1)
        }

        check(entries.isNotEmpty()) { "No days resolved for $year" }
        return generate(context, year, entries, mode)
    }

    private data class DayEntry(
        val date: LocalDate,
        val title: String,
        val color: LiturgicalColor,
        val citations: List<CitationEntry>,
    )

    private fun generate(context: Context, year: Int, entries: List<DayEntry>, mode: PdfContentMode): File {
        val document = PdfDocument()
        try {
            val footerLabel = "LiturgX  \u00b7  Kalenda ya Masomo $year"
            val cursor = PageCursor(document, context, footerLabel)

            // ── Editorial Cover Page ──
            cursor.newPage(drawFooter = false)
            drawCoverPage(cursor.canvas()!!, context, year, mode, entries.size)
            cursor.finishCurrentSilently()

            var lastMonth = -1
            entries.forEachIndexed { index, entry ->
                val isNewMonth = entry.date.monthValue != lastMonth
                if (index == 0 || mode == PdfContentMode.FULL_TEXT || isNewMonth) {
                    cursor.newPage(accentBar = if (mode == PdfContentMode.FULL_TEXT) PdfTheme.printColor(entry.color) else null)
                } else {
                    cursor.advance(8)
                }

                if (isNewMonth) {
                    cursor.drawMonthHeader(SwahiliDate.monthName(entry.date.monthValue).uppercase())
                    lastMonth = entry.date.monthValue
                }

                val dateLabel = "${SwahiliDate.weekdayName(entry.date.dayOfWeek)}, ${entry.date.dayOfMonth} ${SwahiliDate.monthName(entry.date.monthValue)}"
                if (mode == PdfContentMode.FULL_TEXT) {
                    cursor.drawDayBlockFullText(dateLabel, entry.title, entry.color, entry.citations)
                } else {
                    cursor.drawDayBlockReferencesOnly(dateLabel, entry.title, entry.color, entry.citations)
                }
            }

            cursor.finishPage()

            val suffix = if (mode == PdfContentMode.FULL_TEXT) "kamili" else "marejeo"
            val outFile = File(File(context.cacheDir, "pdfs").apply { mkdirs() }, "kalenda_ya_masomo_${year}_$suffix.pdf")
            FileOutputStream(outFile).use { document.writeTo(it) }
            return outFile
        } finally {
            document.close()
        }
    }

    private fun drawCoverPage(
        c: Canvas,
        context: Context,
        year: Int,
        mode: PdfContentMode,
        dayCount: Int,
    ) {
        val brandColor = PdfTheme.printColor(LiturgicalColor.ZAMBARAU)
        val cx = PdfTheme.PAGE_WIDTH / 2f

        // Delicate outer print frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfTheme.RULE
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        c.drawRect(RectF(36f, 36f, PdfTheme.PAGE_WIDTH - 36f, PdfTheme.PAGE_HEIGHT - 36f), framePaint)

        // Centered cross ornament
        PdfTheme.drawCross(c, cx, 196f, 34f, brandColor, strokeWidth = 2f)

        val eyebrowPaint = PdfTheme.makePaint(PdfTheme.sans(context, Typeface.BOLD), 9.5f, brandColor, letterSpacing = 0.22f).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("LITURGX  \u00b7  KISWAHILI", cx, 266f, eyebrowPaint)

        val titlePaint = PdfTheme.makePaint(PdfTheme.serif(context, Typeface.BOLD), 32f, PdfTheme.INK).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Kalenda ya Masomo", cx, 326f, titlePaint)

        val yearPaint = PdfTheme.makePaint(PdfTheme.serif(context), 56f, brandColor).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText(year.toString(), cx, 396f, yearPaint)

        // Thin centered rule
        val rulePaint = Paint().apply { color = brandColor; strokeWidth = 1.4f }
        c.drawLine(cx - 42f, 428f, cx + 42f, 428f, rulePaint)

        val subPaint = PdfTheme.makePaint(PdfTheme.sans(context), 11.5f, PdfTheme.INK_MUTED).apply {
            textAlign = Paint.Align.CENTER
        }
        val modeLabel = if (mode == PdfContentMode.FULL_TEXT) "Masomo Kamili" else "Marejeo ya Masomo"
        c.drawText("Dominika zote na Sikukuu Maalum \u2014 $modeLabel", cx, 462f, subPaint)

        val sundayCycle = CycleResolver.sundayCycle(year)
        val weekdayCycle = CycleResolver.weekdayCycle(year)
        val cyclePaint = PdfTheme.makePaint(PdfTheme.serif(context, Typeface.ITALIC), 12f, PdfTheme.INK).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Mwaka wa Liturujia: $sundayCycle  \u00b7  Mzunguko wa Wiki: $weekdayCycle  \u00b7  Siku $dayCount", cx, 490f, cyclePaint)

        // Clean liturgical color legend box near bottom
        val legendTop = 620f
        val legendBox = RectF(118f, legendTop, PdfTheme.PAGE_WIDTH - 118f, legendTop + 126f)
        c.drawRoundRect(legendBox, 8f, 8f, Paint().apply { color = PdfTheme.TINT_SURFACE })
        c.drawRoundRect(legendBox, 8f, 8f, framePaint)

        val legendTitlePaint = PdfTheme.makePaint(PdfTheme.sans(context, Typeface.BOLD), 8f, PdfTheme.INK_MUTED, letterSpacing = 0.14f).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("RANGI ZA LITURUJIA", cx, legendTop + 22f, legendTitlePaint)

        val items = listOf(
            LiturgicalColor.KIJANI to "Kijani \u2014 Muda wa Kawaida",
            LiturgicalColor.ZAMBARAU to "Zambarau \u2014 Majilio na Kwaresima",
            LiturgicalColor.NYEUPE to "Nyeupe / Dhahabu \u2014 Noeli, Pasaka, Sikukuu",
            LiturgicalColor.NYEKUNDU to "Nyekundu \u2014 Pentekoste, Mateso, Mashahidi",
            LiturgicalColor.WARIDI to "Waridi \u2014 Gaudete na Laetare",
        )
        val itemPaint = PdfTheme.makePaint(PdfTheme.sans(context), 9.2f, PdfTheme.INK)
        var rowY = legendTop + 42f
        items.forEach { (col, desc) ->
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfTheme.printColor(col) }
            c.drawCircle(146f, rowY - 3f, 3.5f, dotPaint)
            c.drawText(desc, 158f, rowY, itemPaint)
            rowY += 17f
        }

        val footPaint = PdfTheme.makePaint(PdfTheme.sans(context), 8.5f, PdfTheme.INK_MUTED).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Imetengenezwa na LiturgX", cx, PdfTheme.PAGE_HEIGHT - 58f, footPaint)
    }

    private class PageCursor(
        private val document: PdfDocument,
        private val context: Context,
        private val footerLabel: String,
    ) {
        private val serifRegular = PdfTheme.serif(context)
        private val serifBold = PdfTheme.serif(context, Typeface.BOLD)
        private val sansRegular = PdfTheme.sans(context)
        private val sansBold = PdfTheme.sans(context, Typeface.BOLD)

        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN
        private var pageNumber = 0
        private var showFooter = true

        fun canvas(): Canvas? = canvas

        fun newPage(drawFooter: Boolean = true, accentBar: Int? = null) {
            page?.let {
                if (showFooter) {
                    PdfTheme.drawRunningFooter(it.canvas, context, footerLabel, pageNumber, MARGIN)
                }
                document.finishPage(it)
            }
            showFooter = drawFooter
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PdfTheme.PAGE_WIDTH, PdfTheme.PAGE_HEIGHT, pageNumber).create()
            val newPage = document.startPage(info)
            val c = newPage.canvas
            c.drawColor(PdfTheme.PAPER)
            if (accentBar != null) {
                c.drawRect(0f, 0f, PdfTheme.PAGE_WIDTH.toFloat(), 5f, Paint().apply { color = accentBar })
            }
            page = newPage
            canvas = c
            y = MARGIN
        }

        fun finishCurrentSilently() {
            page?.let { document.finishPage(it) }
            page = null
        }

        fun finishPage() {
            page?.let {
                if (showFooter) {
                    PdfTheme.drawRunningFooter(it.canvas, context, footerLabel, pageNumber, MARGIN)
                }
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

        fun drawMonthHeader(label: String) {
            val monthPaint = PdfTheme.makePaint(serifBold, 17f, PdfTheme.INK)
            val lineH = ceil(monthPaint.descent() - monthPaint.ascent()).toInt()
            ensureSpace(lineH + 16)
            canvas?.let { c ->
                c.drawText(label, MARGIN.toFloat(), y - monthPaint.ascent(), monthPaint)
                val ruleY = (y + lineH + 5).toFloat()
                c.drawLine(MARGIN.toFloat(), ruleY, (PdfTheme.PAGE_WIDTH - MARGIN).toFloat(), ruleY, Paint().apply {
                    color = PdfTheme.INK
                    strokeWidth = 1f
                })
            }
            y += lineH + 18
        }

        fun drawDayBlockReferencesOnly(
            dateLabel: String,
            title: String,
            color: LiturgicalColor,
            citations: List<CitationEntry>,
        ) {
            val accentInt = PdfTheme.printColor(color)
            val dp = PdfTheme.makePaint(sansBold, 8.6f, accentInt, letterSpacing = 0.06f)
            val tp = PdfTheme.makePaint(serifBold, 12.2f, PdfTheme.INK)
            val cp = PdfTheme.makePaint(sansRegular, 9.2f, PdfTheme.INK_MUTED)

            val estHeight = 14 + 18 + citations.size * 14 + 12
            if (y + estHeight > PdfTheme.PAGE_HEIGHT - MARGIN && estHeight <= PdfTheme.PAGE_HEIGHT - 2 * MARGIN) {
                newPage()
            }

            canvas?.let { c ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = accentInt }
                c.drawCircle(MARGIN + 3.5f, y + 6f, 3f, dotPaint)
            }
            drawWrapped(dateLabel.uppercase(), dp, indent = 12)
            advance(1)
            drawWrapped(title, tp, indent = 0)
            advance(3)
            for (c in citations) {
                drawWrapped("${c.label}:  ${c.citation}", cp, indent = 0)
            }
            advance(10)
            canvas?.drawLine(
                MARGIN.toFloat(),
                y.toFloat(),
                (PdfTheme.PAGE_WIDTH - MARGIN).toFloat(),
                y.toFloat(),
                Paint().apply { this.color = PdfTheme.RULE; strokeWidth = 0.7f },
            )
            y += 6
        }

        fun drawDayBlockFullText(
            dateLabel: String,
            title: String,
            color: LiturgicalColor,
            citations: List<CitationEntry>,
        ) {
            val accentInt = PdfTheme.printColor(color)
            val dp = PdfTheme.makePaint(sansBold, 8.5f, accentInt, letterSpacing = 0.10f)
            val tp = PdfTheme.makePaint(serifBold, 20f, PdfTheme.INK)
            val hp = PdfTheme.makePaint(sansBold, 8.5f, accentInt, letterSpacing = 0.08f)
            val cp = PdfTheme.makePaint(serifBold, 12f, PdfTheme.INK)
            val bp = PdfTheme.makePaint(serifRegular, 10.8f, PdfTheme.INK)

            drawWrapped(dateLabel.uppercase(), dp)
            advance(4)
            drawWrapped(title, tp)
            advance(12)
            canvas?.drawLine(
                MARGIN.toFloat(), y.toFloat(),
                (PdfTheme.PAGE_WIDTH - MARGIN).toFloat(), y.toFloat(),
                Paint().apply { this.color = PdfTheme.RULE; strokeWidth = 0.8f },
            )
            y += 16

            val capacity = PdfTheme.PAGE_HEIGHT - 2 * MARGIN
            citations.forEachIndexed { idx, entry ->
                val body = entry.passageText ?: entry.citation
                val blockH = 14 + 18 + measureWrappedHeight(body, bp)
                if (y + blockH + 18 > PdfTheme.PAGE_HEIGHT - MARGIN && blockH + 18 <= capacity) {
                    newPage()
                }
                drawWrapped(entry.label.uppercase(), hp)
                advance(2)
                drawWrapped(entry.citation, cp)
                if (body != entry.citation) {
                    advance(6)
                    drawWrapped(body, bp)
                }
                advance(12)
                if (idx != citations.lastIndex) {
                    canvas?.drawLine(
                        MARGIN.toFloat(), y.toFloat(),
                        (PdfTheme.PAGE_WIDTH - MARGIN).toFloat(), y.toFloat(),
                        Paint().apply { this.color = PdfTheme.RULE; strokeWidth = 0.6f },
                    )
                    y += 12
                }
            }
        }

        private fun measureWrappedHeight(text: String, paint: TextPaint): Int {
            if (text.isEmpty()) return 0
            return text.split("\n").sumOf { paragraph ->
                if (paragraph.isEmpty()) (paint.textSize * 0.8f).toInt()
                else StaticLayout.Builder
                    .obtain(paragraph, 0, paragraph.length, paint, CONTENT_WIDTH)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                    .height
            }
        }

        private fun drawWrapped(text: String, paint: TextPaint, indent: Int = 0) {
            if (text.isEmpty()) return
            val width = CONTENT_WIDTH - indent
            text.split("\n").forEach { paragraph ->
                if (paragraph.isEmpty()) {
                    advance((paint.textSize * 0.8f).toInt())
                    return@forEach
                }
                val layout = StaticLayout.Builder
                    .obtain(paragraph, 0, paragraph.length, paint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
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
