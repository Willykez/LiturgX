package com.willykez.liturgx.data.sharing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.ui.components.CardFormat
import com.willykez.liturgx.ui.components.CardPalette
import com.willykez.liturgx.ui.components.CardTheme
import com.willykez.liturgx.ui.components.cardPaletteFor
import com.willykez.liturgx.ui.components.dedupeEyebrow
import com.willykez.liturgx.ui.components.splitPrimarySecondary
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Dedicated offscreen ultra-HD / 4K PNG renderer for LiturgX share cards.
 * Bypasses low-resolution on-screen preview captures and draws straight at posting resolution:
 *  - SQUARE:    2160 × 2160 px (2K+ / 4× Instagram crispness)
 *  - STORY:     2160 × 3840 px (true 4K UHD portrait)
 *  - EDITORIAL: 2160 px wide, auto-height (min 2700 px 4:5 poster)
 */
object ShareCardRenderer {

    private const val WIDTH_PX = 2160
    private const val SQUARE_HEIGHT_PX = 2160
    private const val STORY_HEIGHT_PX = 3840
    private const val MIN_EDITORIAL_HEIGHT_PX = 2700
    private const val MAX_EDITORIAL_HEIGHT_PX = 4200

    fun renderSingleCard(
        context: Context,
        dateText: String,
        seasonText: String,
        kindLabel: String,
        citation: String,
        passage: String,
        responseText: String?,
        liturgicalColor: LiturgicalColor,
        cardTheme: CardTheme,
        cardFormat: CardFormat,
        language: AppLanguage,
        brandName: String = "LiturgX",
    ): Bitmap {
        val palette = cardPaletteFor(cardTheme, liturgicalColor)
        val serifRegular = loadTypeface(context, R.font.newsreader, Typeface.NORMAL, Typeface.SERIF)
        val serifMedium = loadTypeface(context, R.font.newsreader, Typeface.BOLD, Typeface.SERIF)
        val serifItalic = loadTypeface(context, R.font.newsreader, Typeface.ITALIC, Typeface.SERIF)
        val sansRegular = loadTypeface(context, R.font.inter, Typeface.NORMAL, Typeface.SANS_SERIF)
        val sansBold = loadTypeface(context, R.font.inter, Typeface.BOLD, Typeface.SANS_SERIF)

        val outerMargin = 104f
        val innerPadX = 210f
        val contentW = (WIDTH_PX - innerPadX * 2).toInt()
        val isStory = cardFormat == CardFormat.STORY
        val isSquare = cardFormat == CardFormat.SQUARE

        val distinctSeason = dedupeEyebrow(seasonText, citation)
        val showDistinctBody = passage.isNotBlank() && passage.trim() != citation.trim()
        val (primaryBody, secondaryBody) = if (showDistinctBody) splitPrimarySecondary(passage) else "" to null
        val totalLen = passage.trim().length

        // Harmonized scale sizes for true 2160px wide posters
        val brandSize = 62f
        val tagSize = 36f
        val dateSize = if (isSquare) 42f else 48f
        val kindSize = 38f
        val citationSize = when {
            isStory && totalLen < 180 -> 132f
            isStory && totalLen < 420 -> 114f
            isSquare && totalLen < 200 -> 108f
            totalLen > 650 -> 88f
            else -> 102f
        }
        val bodySize = when {
            isStory && totalLen < 160 -> 84f
            isStory && totalLen < 320 -> 74f
            isStory && totalLen < 620 -> 62f
            isStory -> 52f
            isSquare && totalLen < 160 -> 68f
            isSquare && totalLen < 320 -> 58f
            isSquare -> 48f
            totalLen < 220 -> 74f
            totalLen < 600 -> 60f
            else -> 46f
        }
        val secondarySize = bodySize * 0.80f
        val responseSize = if (isSquare) 40f else 44f

        val primaryPaint = makeTextPaint(serifRegular, bodySize, palette.ink.toArgb())
        val secondaryPaint = makeTextPaint(serifItalic, secondarySize, palette.inkSecondary.toArgb())
        val citationPaint = makeTextPaint(serifMedium, citationSize, palette.ink.toArgb())
        val kindPaint = makeTextPaint(sansBold, kindSize, palette.accent.toArgb(), letterSpacing = 0.14f)
        val datePaint = makeTextPaint(sansRegular, dateSize, palette.inkMuted.toArgb())
        val seasonPaint = makeTextPaint(sansBold, tagSize, palette.accent.toArgb(), letterSpacing = 0.12f)
        val responsePaint = makeTextPaint(serifItalic, responseSize, palette.inkSecondary.toArgb())

        val isCentered = isSquare || isStory
        val alignment = if (isCentered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL

        val primaryLayout = if (primaryBody.isNotEmpty()) {
            buildLayout(primaryBody, primaryPaint, contentW, alignment, lineMult = 1.32f)
        } else null
        val secondaryLayout = if (!secondaryBody.isNullOrBlank()) {
            buildLayout(secondaryBody, secondaryPaint, contentW, alignment, lineMult = 1.34f)
        } else null
        val citationLayout = buildLayout(citation, citationPaint, contentW, alignment, lineMult = 1.14f)
        val responseLayout = if (!responseText.isNullOrBlank() && !isSquare) {
            buildLayout(responseText.trim(), responsePaint, contentW - 120, alignment, lineMult = 1.28f)
        } else null

        val headerHeight = 250f
        val footerHeight = 210f
        val bodyBlockHeight = buildBodyHeight(
            hasSeason = distinctSeason != null,
            seasonH = if (distinctSeason != null) measureTextHeight(seasonPaint) + 22f else 0f,
            dateH = measureTextHeight(datePaint),
            kindH = measureTextHeight(kindPaint),
            citationH = citationLayout.height.toFloat(),
            primaryH = primaryLayout?.height?.toFloat() ?: 0f,
            secondaryH = secondaryLayout?.height?.toFloat() ?: 0f,
            responseH = responseLayout?.let { it.height + 90f } ?: 0f,
            compact = isSquare,
        )

        val heightPx = when (cardFormat) {
            CardFormat.SQUARE -> SQUARE_HEIGHT_PX
            CardFormat.STORY -> STORY_HEIGHT_PX
            CardFormat.EDITORIAL -> {
                val needed = (outerMargin * 2 + headerHeight + bodyBlockHeight + footerHeight + 240f).toInt()
                needed.coerceIn(MIN_EDITORIAL_HEIGHT_PX, MAX_EDITORIAL_HEIGHT_PX)
            }
        }

        val bitmap = Bitmap.createBitmap(WIDTH_PX, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Rich background (artwork + vignette + subtle spotlight glow)
        drawRichBackground(context, canvas, WIDTH_PX.toFloat(), heightPx.toFloat(), cardTheme, palette)

        // 2. Ornamental double-hairline manuscript border + corner diamonds
        drawOrnamentalFrame(canvas, WIDTH_PX.toFloat(), heightPx.toFloat(), outerMargin, palette)

        // 3. Masthead (Cross + Brand + liturgical color pill)
        val mastTop = outerMargin + 88f
        val colorLabel = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }.uppercase()
        drawMasthead(
            canvas = canvas,
            left = innerPadX,
            right = WIDTH_PX - innerPadX,
            topY = mastTop,
            brandName = brandName,
            colorLabel = colorLabel,
            brandPaint = makeTextPaint(serifMedium, brandSize, palette.ink.toArgb()),
            tagPaint = makeTextPaint(sansBold, tagSize, palette.accent.toArgb(), letterSpacing = 0.12f),
            palette = palette,
        )

        // 4. Centerpiece Scripture block (optically centered between masthead and footer!)
        val availTop = mastTop + 150f
        val availBottom = heightPx - outerMargin - 175f
        val maxAvailH = (availBottom - availTop).coerceAtLeast(300f)
        var y = if (cardFormat != CardFormat.EDITORIAL && bodyBlockHeight < maxAvailH) {
            availTop + (maxAvailH - bodyBlockHeight) * 0.48f
        } else {
            availTop + 70f
        }

        val cx = WIDTH_PX / 2f
        canvas.save()
        canvas.clipRect(0f, availTop, WIDTH_PX.toFloat(), availBottom)
        if (distinctSeason != null) {
            if (isCentered) {
                seasonPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(distinctSeason.uppercase(), cx, y - seasonPaint.ascent(), seasonPaint)
            } else {
                canvas.drawText(distinctSeason.uppercase(), innerPadX, y - seasonPaint.ascent(), seasonPaint)
            }
            y += measureTextHeight(seasonPaint) + 18f
        }

        if (isCentered) {
            datePaint.textAlign = Paint.Align.CENTER
            canvas.drawText(dateText, cx, y - datePaint.ascent(), datePaint)
        } else {
            canvas.drawText(dateText, innerPadX, y - datePaint.ascent(), datePaint)
        }
        y += measureTextHeight(datePaint) + (if (isSquare) 56f else 84f)

        // Kind label
        if (isCentered) {
            kindPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(kindLabel.uppercase(), cx, y - kindPaint.ascent(), kindPaint)
        } else {
            canvas.drawText(kindLabel.uppercase(), innerPadX, y - kindPaint.ascent(), kindPaint)
        }
        y += measureTextHeight(kindPaint) + 28f

        // Citation headline
        drawStaticLayout(canvas, citationLayout, innerPadX, y)
        y += citationLayout.height + (if (isSquare) 38f else 54f)

        // Gold ornament divider with tiny center diamond
        drawCenterOrnamentRule(
            canvas = canvas,
            centerX = if (isCentered) cx else innerPadX + 110f,
            y = y,
            halfWidth = if (isCentered) 150f else 110f,
            color = palette.frameOuter.toArgb(),
        )
        y += if (isSquare) 44f else 64f

        // Primary Scripture (upright Newsreader serif)
        if (primaryLayout != null) {
            drawStaticLayout(canvas, primaryLayout, innerPadX, y)
            y += primaryLayout.height
        }

        // Secondary English Scripture (refined smaller italic paired underneath!)
        if (secondaryLayout != null) {
            y += 38f
            val subRuleW = 84f
            val ruleStart = if (isCentered) cx - subRuleW / 2f else innerPadX
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.rule.toArgb()
                strokeWidth = 2.2f
            }
            canvas.drawLine(ruleStart, y, ruleStart + subRuleW, y, rulePaint)
            y += 36f
            drawStaticLayout(canvas, secondaryLayout, innerPadX, y)
            y += secondaryLayout.height
        }

        // Mass Response Box (subtle translucent sanctuary tint)
        if (responseLayout != null && y + responseLayout.height + 90f < availBottom) {
            y += 72f
            val boxH = responseLayout.height + 64f
            val boxRect = RectF(innerPadX + 20f, y, WIDTH_PX - innerPadX - 20f, y + boxH)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.rule.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
            }
            canvas.drawRoundRect(boxRect, 24f, 24f, fillPaint)
            canvas.drawRoundRect(boxRect, 24f, 24f, borderPaint)
            drawStaticLayout(canvas, responseLayout, innerPadX + 60f, y + 32f)
        }
        canvas.restore()

        // 5. Footer
        drawFooter(
            canvas = canvas,
            left = innerPadX,
            right = WIDTH_PX - innerPadX,
            bottomY = heightPx - outerMargin - 70f,
            leftText = AppStrings.dailyReadingsFooter(language),
            rightText = AppStrings.motto(language),
            paint = makeTextPaint(sansRegular, 34f, palette.inkMuted.toArgb(), letterSpacing = 0.04f),
            rightPaint = makeTextPaint(sansBold, 31f, palette.accent.toArgb(), letterSpacing = 0.14f),
            ruleColor = palette.rule.toArgb(),
        )

        return bitmap
    }

    fun renderDailyCard(
        context: Context,
        dateText: String,
        seasonText: String,
        readings: List<DayCardReading>,
        liturgicalColor: LiturgicalColor,
        cardTheme: CardTheme,
        cardFormat: CardFormat,
        language: AppLanguage,
        brandName: String = "LiturgX",
    ): Bitmap {
        val palette = cardPaletteFor(cardTheme, liturgicalColor)
        val serifRegular = loadTypeface(context, R.font.newsreader, Typeface.NORMAL, Typeface.SERIF)
        val serifMedium = loadTypeface(context, R.font.newsreader, Typeface.BOLD, Typeface.SERIF)
        val serifItalic = loadTypeface(context, R.font.newsreader, Typeface.ITALIC, Typeface.SERIF)
        val sansRegular = loadTypeface(context, R.font.inter, Typeface.NORMAL, Typeface.SANS_SERIF)
        val sansBold = loadTypeface(context, R.font.inter, Typeface.BOLD, Typeface.SANS_SERIF)

        val outerMargin = 104f
        val innerPadX = 190f
        val contentW = (WIDTH_PX - innerPadX * 2).toInt()
        val isStory = cardFormat == CardFormat.STORY
        val isSquare = cardFormat == CardFormat.SQUARE

        val headingPaint = makeTextPaint(serifMedium, if (isSquare) 82f else 98f, palette.ink.toArgb())
        val eyebrowPaint = makeTextPaint(sansBold, 36f, palette.accent.toArgb(), letterSpacing = 0.14f)
        val datePaint = makeTextPaint(sansRegular, if (isSquare) 42f else 48f, palette.inkMuted.toArgb())
        val headingLayout = buildLayout(seasonText, headingPaint, contentW, Layout.Alignment.ALIGN_NORMAL, 1.12f)

        val showBodyInDaily = cardFormat == CardFormat.EDITORIAL
        val rowLayouts = readings.map { r ->
            val isGospel = r.kindLabel.contains("Injili", ignoreCase = true) ||
                r.kindLabel.contains("Gospel", ignoreCase = true)
            val kindPaint = makeTextPaint(sansBold, if (isSquare) 31f else 35f, if (isGospel) palette.accent.toArgb() else palette.inkMuted.toArgb(), letterSpacing = 0.12f)
            val citPaint = makeTextPaint(serifMedium, if (isSquare) 56f else if (isGospel) 72f else 64f, palette.ink.toArgb())
            val citLayout = buildLayout(r.citation, citPaint, contentW - 140, Layout.Alignment.ALIGN_NORMAL, 1.16f)
            val bodyLayout = if (showBodyInDaily && r.passageText.isNotBlank() && r.passageText.trim() != r.citation.trim()) {
                val bodyPaint = makeTextPaint(serifRegular, 44f, palette.inkSecondary.toArgb())
                buildLayout(r.passageText.trim(), bodyPaint, contentW - 140, Layout.Alignment.ALIGN_NORMAL, 1.28f)
            } else null
            val respLayout = if (!isSquare && !r.responseText.isNullOrBlank()) {
                val respPaint = makeTextPaint(serifItalic, 38f, palette.inkMuted.toArgb())
                val firstLine = r.responseText.lineSequence().firstOrNull().orEmpty()
                buildLayout(firstLine, respPaint, contentW - 140, Layout.Alignment.ALIGN_NORMAL, 1.2f)
            } else null
            Triple(Triple(isGospel, kindPaint, r.kindLabel.uppercase()), citLayout, bodyLayout to respLayout)
        }

        val totalRowsH = rowLayouts.sumOf { (_, cit, extra) ->
            val pad = if (isSquare) 82 else 112
            val bodyH = extra.first?.let { it.height + 26 } ?: 0
            val respH = extra.second?.let { it.height + 16 } ?: 0
            pad + 44 + cit.height + bodyH + respH
        }.toFloat()

        val headerHeight = 250f + measureTextHeight(eyebrowPaint) + headingLayout.height + measureTextHeight(datePaint) + 90f
        val footerHeight = 210f
        val heightPx = when (cardFormat) {
            CardFormat.SQUARE -> SQUARE_HEIGHT_PX
            CardFormat.STORY -> STORY_HEIGHT_PX
            CardFormat.EDITORIAL -> (outerMargin * 2 + headerHeight + totalRowsH + footerHeight + 180f)
                .toInt()
                .coerceIn(MIN_EDITORIAL_HEIGHT_PX, 5600)
        }

        val bitmap = Bitmap.createBitmap(WIDTH_PX, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawRichBackground(context, canvas, WIDTH_PX.toFloat(), heightPx.toFloat(), cardTheme, palette)
        drawOrnamentalFrame(canvas, WIDTH_PX.toFloat(), heightPx.toFloat(), outerMargin, palette)

        val mastTop = outerMargin + 88f
        val colorLabel = liturgicalColor.labelFor(language).replaceFirstChar { it.uppercase() }.uppercase()
        drawMasthead(
            canvas = canvas,
            left = innerPadX,
            right = WIDTH_PX - innerPadX,
            topY = mastTop,
            brandName = brandName,
            colorLabel = colorLabel,
            brandPaint = makeTextPaint(serifMedium, 62f, palette.ink.toArgb()),
            tagPaint = makeTextPaint(sansBold, 36f, palette.accent.toArgb(), letterSpacing = 0.12f),
            palette = palette,
        )

        var y = mastTop + 170f
        canvas.drawText(AppStrings.dailyReadingsHeading(language), innerPadX, y - eyebrowPaint.ascent(), eyebrowPaint)
        y += measureTextHeight(eyebrowPaint) + 20f
        drawStaticLayout(canvas, headingLayout, innerPadX, y)
        y += headingLayout.height + 16f
        canvas.drawText(dateText, innerPadX, y - datePaint.ascent(), datePaint)
        y += measureTextHeight(datePaint) + (if (isSquare) 48f else 72f)

        // Framed panel containing all readings cleanly
        val panelBottomLimit = heightPx - outerMargin - 200f
        val panelH = min(totalRowsH + 64f, panelBottomLimit - y)
        val panelRect = RectF(innerPadX, y, WIDTH_PX - innerPadX, y + panelH)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.rule.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        canvas.drawRoundRect(panelRect, 36f, 36f, fillPaint)
        canvas.drawRoundRect(panelRect, 36f, 36f, strokePaint)

        canvas.save()
        canvas.clipRect(panelRect)
        var ry = y + 32f
        rowLayouts.forEachIndexed { idx, (meta, citLayout, extra) ->
            val (isGospel, kindPaint, labelText) = meta
            val (bodyLayout, respLayout) = extra
            val rowStart = ry
            val padV = if (isSquare) 36f else 52f
            ry += padV
            val textLeft = innerPadX + 68f
            canvas.drawText(labelText, textLeft, ry - kindPaint.ascent(), kindPaint)
            ry += measureTextHeight(kindPaint) + 12f
            drawStaticLayout(canvas, citLayout, textLeft, ry)
            ry += citLayout.height
            if (bodyLayout != null) {
                ry += 22f
                drawStaticLayout(canvas, bodyLayout, textLeft, ry)
                ry += bodyLayout.height
            }
            if (respLayout != null) {
                ry += 14f
                drawStaticLayout(canvas, respLayout, textLeft, ry)
                ry += respLayout.height
            }
            ry += padV

            if (isGospel) {
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
                canvas.drawRoundRect(
                    RectF(innerPadX + 34f, rowStart + padV, innerPadX + 44f, ry - padV),
                    5f, 5f, barPaint,
                )
            }
            if (idx != rowLayouts.lastIndex) {
                val divPaint = Paint().apply { color = palette.rule.toArgb(); strokeWidth = 2f }
                canvas.drawLine(textLeft, ry, WIDTH_PX - innerPadX - 48f, ry, divPaint)
            }
        }
        canvas.restore()

        drawFooter(
            canvas = canvas,
            left = innerPadX,
            right = WIDTH_PX - innerPadX,
            bottomY = heightPx - outerMargin - 70f,
            leftText = AppStrings.dailyReadingsFooter(language),
            rightText = AppStrings.motto(language),
            paint = makeTextPaint(sansRegular, 34f, palette.inkMuted.toArgb(), letterSpacing = 0.04f),
            rightPaint = makeTextPaint(sansBold, 31f, palette.accent.toArgb(), letterSpacing = 0.14f),
            ruleColor = palette.rule.toArgb(),
        )

        return bitmap
    }

    private fun drawRichBackground(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: CardTheme,
        palette: CardPalette,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(palette.background.toArgb(), palette.backgroundEnd.toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val bgRes = theme.backgroundRes
        if (bgRes != null) {
            decodeFullResDrawable(context, bgRes)?.let { art ->
                drawCenterCrop(canvas, art, width, height)
                art.recycle()
            }
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height,
                    intArrayOf(palette.scrimTop.toArgb(), palette.scrimMid.toArgb(), palette.scrimBottom.toArgb()),
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width, height, scrimPaint)
        }

        // Subtle warm sanctuary radial spotlight glow behind centerpiece text
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f,
                height * 0.44f,
                width * 0.62f,
                intArrayOf(palette.glow.toArgb(), android.graphics.Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, glowPaint)
    }

    private fun drawOrnamentalFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        outerInset: Float,
        palette: CardPalette,
    ) {
        val innerInset = outerInset + 22f
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.frameOuter.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.frameInner.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRect(outerInset, outerInset, width - outerInset, height - outerInset, outerPaint)
        canvas.drawRect(innerInset, innerInset, width - innerInset, height - innerInset, innerPaint)

        val diamond = 18f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.frameOuter.toArgb() }
        listOf(
            outerInset to outerInset,
            (width - outerInset) to outerInset,
            outerInset to (height - outerInset),
            (width - outerInset) to (height - outerInset),
        ).forEach { (cx, cy) ->
            val path = Path().apply {
                moveTo(cx, cy - diamond)
                lineTo(cx + diamond, cy)
                lineTo(cx, cy + diamond)
                lineTo(cx - diamond, cy)
                close()
            }
            canvas.drawPath(path, fillPaint)
        }
    }

    private fun drawMasthead(
        canvas: Canvas,
        left: Float,
        right: Float,
        topY: Float,
        brandName: String,
        colorLabel: String,
        brandPaint: TextPaint,
        tagPaint: TextPaint,
        palette: CardPalette,
    ) {
        val crossH = 56f
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val cx = left + 18f
        canvas.drawLine(cx, topY + 2f, cx, topY + crossH, crossPaint)
        canvas.drawLine(cx - 17f, topY + crossH * 0.36f, cx + 17f, topY + crossH * 0.36f, crossPaint)

        val base = topY + crossH * 0.5f - (brandPaint.descent() + brandPaint.ascent()) / 2f
        canvas.drawText(brandName, left + 56f, base, brandPaint)

        val tagW = tagPaint.measureText(colorLabel)
        val dotR = 11f
        val dotX = right - tagW - 26f
        val dotY = topY + crossH * 0.5f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
        canvas.drawCircle(dotX, dotY, dotR, dotPaint)
        val tagBase = dotY - (tagPaint.descent() + tagPaint.ascent()) / 2f
        canvas.drawText(colorLabel, right - tagW, tagBase, tagPaint)

        val ruleY = topY + crossH + 46f
        val rulePaint = Paint().apply {
            color = palette.rule.toArgb()
            strokeWidth = 2.4f
        }
        canvas.drawLine(left, ruleY, right, ruleY, rulePaint)
    }

    private fun drawCenterOrnamentRule(
        canvas: Canvas,
        centerX: Float,
        y: Float,
        halfWidth: Float,
        color: Int,
    ) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        val gap = 22f
        canvas.drawLine(centerX - halfWidth, y, centerX - gap, y, linePaint)
        canvas.drawLine(centerX + gap, y, centerX + halfWidth, y, linePaint)
        val d = 10f
        val p = Path().apply {
            moveTo(centerX, y - d)
            lineTo(centerX + d, y)
            lineTo(centerX, y + d)
            lineTo(centerX - d, y)
            close()
        }
        canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawFooter(
        canvas: Canvas,
        left: Float,
        right: Float,
        bottomY: Float,
        leftText: String,
        rightText: String,
        paint: TextPaint,
        rightPaint: TextPaint,
        ruleColor: Int,
    ) {
        val ruleY = bottomY - 76f
        val rulePaint = Paint().apply { color = ruleColor; strokeWidth = 2.4f }
        canvas.drawLine(left, ruleY, right, ruleY, rulePaint)

        val base = bottomY - 12f
        canvas.drawText(leftText, left, base, paint)
        val rw = rightPaint.measureText(rightText)
        canvas.drawText(rightText, right - rw, base, rightPaint)
    }

    private fun buildBodyHeight(
        hasSeason: Boolean,
        seasonH: Float,
        dateH: Float,
        kindH: Float,
        citationH: Float,
        primaryH: Float,
        secondaryH: Float,
        responseH: Float,
        compact: Boolean,
    ): Float {
        var h = 0f
        if (hasSeason) h += seasonH
        h += dateH + (if (compact) 56f else 84f)
        h += kindH + 28f
        h += citationH + (if (compact) 38f else 54f)
        h += if (compact) 44f else 64f
        h += primaryH
        if (secondaryH > 0f) h += secondaryH + 74f
        h += responseH
        return h
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        lineMult: Float,
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, max(1, width))
        .setAlignment(alignment)
        .setLineSpacing(0f, lineMult)
        .setIncludePad(false)
        .build()

    private fun makeTextPaint(
        typeface: Typeface,
        sizePx: Float,
        color: Int,
        letterSpacing: Float = 0f,
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        this.typeface = typeface
        textSize = sizePx
        this.color = color
        this.letterSpacing = letterSpacing
    }

    private fun measureTextHeight(paint: TextPaint): Float =
        ceil(paint.descent() - paint.ascent()).toFloat()

    private fun loadTypeface(context: Context, fontRes: Int, style: Int, fallback: Typeface): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: fallback
        return if (style == Typeface.NORMAL) base else Typeface.create(base, style)
    }

    private fun decodeFullResDrawable(context: Context, @DrawableRes resId: Int): Bitmap? =
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }.getOrNull()

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Float, dstH: Float) {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dstW / dstH
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt()
            val xOff = (src.width - cropW) / 2
            Rect(xOff, 0, xOff + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt()
            val yOff = (src.height - cropH) / 2
            Rect(0, yOff, src.width, yOff + cropH)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(src, srcRect, RectF(0f, 0f, dstW, dstH), paint)
    }
}
