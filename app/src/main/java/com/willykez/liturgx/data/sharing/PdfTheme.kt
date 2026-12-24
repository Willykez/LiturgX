package com.willykez.liturgx.data.sharing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.willykez.liturgx.R
import com.willykez.liturgx.core.LiturgicalColor

/**
 * Shared Quiet Missal typography, print-safe pigments, and vector ornament helpers
 * for [DailyReadingPdfGenerator] and [YearlyLectionaryPdfGenerator].
 */
internal object PdfTheme {

    const val PAGE_WIDTH = 595   // A4 points (72 dpi)
    const val PAGE_HEIGHT = 842

    const val PAPER = 0xFFFFFFFF.toInt()
    const val TINT_SURFACE = 0xFFF7F5F0.toInt()
    const val INK = 0xFF191815.toInt()
    const val INK_MUTED = 0xFF686258.toInt()
    const val RULE = 0xFFE3DED4.toInt()

    /** Print-calibrated, high-contrast liturgical pigments for white paper. */
    fun printColor(color: LiturgicalColor): Int = when (color) {
        LiturgicalColor.ZAMBARAU -> 0xFF56328A.toInt()
        LiturgicalColor.NYEUPE -> 0xFF8B6710.toInt()
        LiturgicalColor.NYEKUNDU -> 0xFF961C31.toInt()
        LiturgicalColor.KIJANI -> 0xFF196140.toInt()
        LiturgicalColor.WARIDI -> 0xFFA8446E.toInt()
    }

    fun serif(context: Context, style: Int = Typeface.NORMAL): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, R.font.newsreader) }.getOrNull()
            ?: Typeface.SERIF
        return if (style == Typeface.NORMAL) base else Typeface.create(base, style)
    }

    fun sans(context: Context, style: Int = Typeface.NORMAL): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
            ?: Typeface.SANS_SERIF
        return if (style == Typeface.NORMAL) base else Typeface.create(base, style)
    }

    fun makePaint(
        typeface: Typeface,
        sizeSp: Float,
        color: Int,
        letterSpacing: Float = 0f,
    ) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = sizeSp
        this.color = color
        this.letterSpacing = letterSpacing
    }

    /** Crisp geometric liturgical cross drawn cleanly with rounded caps. */
    fun drawCross(canvas: Canvas, cx: Float, topY: Float, height: Float, color: Int, strokeWidth: Float = 1.6f) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val halfArm = height * 0.30f
        val armY = topY + height * 0.33f
        canvas.drawLine(cx, topY, cx, topY + height, paint)
        canvas.drawLine(cx - halfArm, armY, cx + halfArm, armY, paint)
    }

    /** Book-style running footer line across bottom margin. */
    fun drawRunningFooter(
        canvas: Canvas,
        context: Context,
        leftText: String,
        pageNumber: Int,
        margin: Int,
        language: com.willykez.liturgx.core.AppLanguage = com.willykez.liturgx.core.AppLanguage.SW,
    ) {
        val ruleY = (PAGE_HEIGHT - margin + 12).toFloat()
        val rulePaint = Paint().apply {
            color = RULE
            strokeWidth = 0.7f
        }
        canvas.drawLine(margin.toFloat(), ruleY, (PAGE_WIDTH - margin).toFloat(), ruleY, rulePaint)

        val textY = ruleY + 14f
        val leftPaint = makePaint(sans(context), 7.8f, INK_MUTED)
        val rightPaint = makePaint(sans(context), 7.8f, INK_MUTED).apply {
            textAlign = Paint.Align.RIGHT
        }
        val pageLabel = when (language) {
            com.willykez.liturgx.core.AppLanguage.EN -> "Page $pageNumber"
            com.willykez.liturgx.core.AppLanguage.BOTH -> "Ukurasa / Page $pageNumber"
            com.willykez.liturgx.core.AppLanguage.SW -> "Ukurasa $pageNumber"
        }
        canvas.drawText(leftText, margin.toFloat(), textY, leftPaint)
        canvas.drawText(pageLabel, (PAGE_WIDTH - margin).toFloat(), textY, rightPaint)
    }
}
