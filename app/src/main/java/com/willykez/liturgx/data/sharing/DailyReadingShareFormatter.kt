package com.willykez.liturgx.data.sharing

import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.ReadingItem
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.data.DayResult
import com.willykez.liturgx.data.bible.BiblePassage
import com.willykez.liturgx.data.bible.BilingualPassage

/**
 * Renders a day's readings as the plain-text block used when sharing to WhatsApp, Notes, etc. —
 * dashed dividers and the standard Mass-reading responses, the way a Tanzanian parish bulletin
 * lays a day's readings out. This is what the reading engine's verse text is *for*: before it,
 * sharing a day only ever meant sharing bare citations (see the old [ReadingBlock] copy-only
 * behaviour); now the full Scripture text travels with it.
 *
 * @param passages resolved verse text for each item, keyed by [ReadingItem.citation] —
 *   as looked up via [com.willykez.liturgx.data.bible.BibleRepository.getPassage]. A missing or
 *   null entry (an unresolvable citation, e.g. a Deuterocanonical First Reading) falls back to
 *   the bare citation text, same as the on-screen card does.
 */
object DailyReadingShareFormatter {

    private const val DIVIDER = "----------------------------------------"

    fun format(
        dayResult: DayResult,
        dateLine: String,
        items: List<ReadingItem>,
        passages: Map<String, BiblePassage?>,
        language: AppLanguage = AppLanguage.SW,
        bilingualPassages: Map<String, BilingualPassage?> = emptyMap(),
    ): String {
        val resolved = dayResult.resolved
        val sb = StringBuilder()

        sb.appendLine((resolved.overridingSaint?.jina ?: resolved.label).uppercase())
        sb.appendLine(dateLine)
        sb.appendLine(
            "${AppStrings.liturgicalColorLabel(language)}: ${resolved.color.labelFor(language)}"
                + (resolved.cycleYear?.let { " · ${AppStrings.yearCycleLabel(language, it)}" } ?: "")
                + (resolved.weekdayCycle?.let { " · ${AppStrings.weekdayCycleLabel(language, it)}" } ?: "")
        )
        sb.appendLine()

        items.forEach { item ->
            val label = ReadingPresenter.localizeLabel(item.label, item.kindKey, language)
            sb.appendLine(DIVIDER)
            sb.appendLine("${label.uppercase()}: ${item.citation}")
            sb.appendLine(DIVIDER)
            val body = bilingualPassages[item.citation]?.formatPlainText()
                ?: passages[item.citation]?.renderedText()
                ?: item.citation
            sb.appendLine(body)
            sb.appendLine()
            ReadingPresenter.massResponseFor(item.kindKey, language)?.let { response ->
                sb.appendLine(response)
                sb.appendLine()
            }
        }

        sb.appendLine(DIVIDER)
        sb.append(AppStrings.sentFrom(language))
        return sb.toString().trimEnd()
    }
}
