package com.willykez.liturgx.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.ColorMeaning
import com.willykez.liturgx.core.CommonOfSaints
import com.willykez.liturgx.core.LectionaryMetadata
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LiturgicalPreface
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.PrecedenceRule
import com.willykez.liturgx.core.YearCycleEntry
import com.willykez.liturgx.core.pickText
import com.willykez.liturgx.ui.components.CommonOfSaintsCard
import com.willykez.liturgx.ui.components.LiturgicalDot
import com.willykez.liturgx.ui.components.LiturgicalPill
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.components.MissalSectionHeader
import com.willykez.liturgx.ui.theme.seasonAccent
import java.time.LocalDate

private enum class GuideTab {
    COLORS, COMMONS, PREFACES, RULES, CYCLES;

    fun labelFor(lang: AppLanguage): String = when (this) {
        COLORS -> AppStrings.guideColors(lang)
        COMMONS -> AppStrings.guideCommons(lang)
        PREFACES -> AppStrings.guidePrefaces(lang)
        RULES -> AppStrings.guideRanks(lang)
        CYCLES -> AppStrings.guideCycles(lang)
    }
}

/**
 * Clean native liturgical reference guide powered directly by the bundled tables
 * `rangi_za_liturujia`, `misa_za_kawaida_za_watakatifu`, `prefasi_za_liturujia`,
 * `daraja_precedence`, `mizunguko_ya_miaka`, and `metadata_toleo`.
 */
@Composable
fun GuideScreen(
    accentColor: LiturgicalColor,
    colorMeanings: List<ColorMeaning>,
    prefaces: List<LiturgicalPreface>,
    precedenceRules: List<PrecedenceRule>,
    yearCycles: List<YearCycleEntry>,
    commons: List<CommonOfSaints> = emptyList(),
    datasetMetadata: LectionaryMetadata? = null,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val accent = seasonAccent(accentColor)
    var selectedTab by remember { mutableStateOf(GuideTab.COLORS) }
    val currentYear = remember { LocalDate.now().year }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GuideTab.entries) { tab ->
                val selected = selectedTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.labelFor(lang), maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.14f),
                        selectedLabelColor = accent,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = accent.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.testTag("guide_tab_${tab.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedTab) {
                GuideTab.COLORS -> item {
                    Column {
                        MissalSectionHeader(AppStrings.guideColorsHeader(lang))
                        MissalCard {
                            colorMeanings.forEachIndexed { index, entry ->
                                val swatch = resolveSwatchColor(entry.rangi)
                                val displayLabel = prettifyColorName(entry.rangi, lang)
                                MissalRow(
                                    title = displayLabel,
                                    subtitle = entry.maelezo,
                                    subtitleMaxLines = 4,
                                    leading = { LiturgicalDot(color = swatch, size = 14.dp) },
                                )
                                if (index != colorMeanings.lastIndex) MissalDivider(startIndent = 44.dp)
                            }
                        }
                        if (lang == AppLanguage.EN) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = AppStrings.guideDatabaseNote(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                GuideTab.COMMONS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MissalSectionHeader(AppStrings.guideCommonsHeader(lang))
                            Text(
                                text = AppStrings.guideCommonsSubtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    items(commons, key = { it.key }) { common ->
                        CommonOfSaintsCard(
                            common = common,
                            accent = accent,
                            lang = lang,
                            showEyebrow = false,
                        )
                    }
                }

                GuideTab.PREFACES -> item {
                    val grouped = prefaces.groupBy { it.kipindi }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        grouped.forEach { (seasonKey, items) ->
                            Column {
                                MissalSectionHeader(seasonKey.replace('_', ' '))
                                MissalCard {
                                    items.forEachIndexed { index, preface ->
                                        MissalRow(
                                            title = preface.prefasi,
                                            subtitle = preface.tukio,
                                            subtitleMaxLines = 4,
                                        )
                                        if (index != items.lastIndex) MissalDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                GuideTab.RULES -> item {
                    Column {
                        MissalSectionHeader(AppStrings.guideRanksHeader(lang))
                        MissalCard {
                            precedenceRules.forEachIndexed { index, rule ->
                                MissalRow(
                                    title = rule.daraja,
                                    subtitle = rule.maelezo,
                                    subtitleMaxLines = 4,
                                    leading = {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = accent.copy(alpha = 0.12f),
                                        ) {
                                            Text(
                                                text = "${rule.ngazi}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            )
                                        }
                                    },
                                )
                                if (index != precedenceRules.lastIndex) MissalDivider(startIndent = 56.dp)
                            }
                        }
                    }
                }

                GuideTab.CYCLES -> item {
                    Column {
                        MissalSectionHeader(AppStrings.guideCyclesHeader(lang))
                        MissalCard {
                            yearCycles.forEachIndexed { index, cycle ->
                                val isNow = cycle.mwaka == currentYear
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = cycle.mwaka.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isNow) accent else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    if (isNow) {
                                        LiturgicalPill(label = AppStrings.guideNow(lang), dotColor = accent)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "${AppStrings.yearCycleLabel(lang, cycle.mzungukoWaDominika)} \u00b7 ${AppStrings.weekdayCycleLabel(lang, cycle.mzungukoWaWiki)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (index != yearCycles.lastIndex) MissalDivider()
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = AppStrings.guideCyclesNote(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            if (datasetMetadata != null && datasetMetadata.version.isNotBlank()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(AppStrings.lectionaryDataVersion(lang, datasetMetadata.version))
                            if (datasetMetadata.updatedDate.isNotBlank()) {
                                append(" \u00b7 ${datasetMetadata.updatedDate}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveSwatchColor(rawKey: String): Color = when {
    rawKey.startsWith("zambarau") -> seasonAccent(LiturgicalColor.ZAMBARAU)
    rawKey.startsWith("nyeupe") -> seasonAccent(LiturgicalColor.NYEUPE)
    rawKey.startsWith("nyekundu") -> seasonAccent(LiturgicalColor.NYEKUNDU)
    rawKey.startsWith("kijani") -> seasonAccent(LiturgicalColor.KIJANI)
    rawKey.startsWith("waridi") -> seasonAccent(LiturgicalColor.WARIDI)
    rawKey.startsWith("nyeusi") -> Color(0xFF2B2B2E)
    else -> MaterialTheme.colorScheme.primary
}

private fun prettifyColorName(rawKey: String, lang: AppLanguage): String = when {
    rawKey.startsWith("zambarau") -> pickText(lang, "Zambarau", "Violet / Purple")
    rawKey.startsWith("nyeupe") -> pickText(lang, "Nyeupe / Dhahabu", "White / Gold")
    rawKey.startsWith("nyekundu") -> pickText(lang, "Nyekundu", "Red")
    rawKey.startsWith("kijani") -> pickText(lang, "Kijani", "Green")
    rawKey.startsWith("waridi") -> pickText(lang, "Waridi", "Rose")
    rawKey.startsWith("nyeusi") -> pickText(lang, "Nyeusi", "Black")
    else -> rawKey.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
