package com.willykez.liturgx.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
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
import com.willykez.liturgx.core.CommonOfSaints
import com.willykez.liturgx.core.ReadingPresenter
import com.willykez.liturgx.ui.theme.SerifFont
import org.json.JSONArray
import org.json.JSONObject

/**
 * Refined notice card displayed when a fixed-date Solemnity (St. Joseph, Annunciation,
 * Immaculate Conception) is transferred to or from the active liturgical date per GNLYC §60.
 */
@Composable
fun TransferredSolemnityBanner(
    note: String,
    isTransferredOut: Boolean,
    accent: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transferred_notice_card"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (isTransferredOut) 0.08f else 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTransferredOut) {
                        AppStrings.transferredOutBadge(lang).uppercase()
                    } else {
                        AppStrings.transferredSolemnityBadge(lang).uppercase()
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Expandable Common of Saints mass readings block reused across DailyReadingsView,
 * SaintsScreen, and GuideScreen.
 */
@Composable
fun CommonOfSaintsCard(
    common: CommonOfSaints,
    accent: Color,
    lang: AppLanguage,
    initiallyExpanded: Boolean = false,
    showEyebrow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(common.key) { mutableStateOf(initiallyExpanded) }
    val onBg = MaterialTheme.colorScheme.onSurface
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    MissalCard(
        onClick = { expanded = !expanded },
        modifier = modifier.testTag("common_of_saints_card_${common.key}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (showEyebrow) {
                    Text(
                        text = AppStrings.commonOfSaintsEyebrow(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = common.jina,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = SerifFont),
                    color = onBg,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = AppStrings.commonReadingsToggle(lang, expanded),
                tint = onBgDim,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                common.maelezo?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = onBgDim,
                    )
                }
                CommonReadingsList(common = common, accent = accent, lang = lang)
            }
        }
    }
}

@Composable
fun CommonReadingsList(
    common: CommonOfSaints,
    accent: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val entries = listOfNotNull(
        common.somoLaKwanza?.takeIf { it.isNotBlank() }?.let {
            ReadingPresenter.labelFor("SOMO_LA_KWANZA", lang) to it
        },
        common.wimboLaKatikati?.takeIf { it.isNotBlank() }?.let {
            ReadingPresenter.labelFor("WIMBO", lang) to it
        },
        common.shangilio?.takeIf { it.isNotBlank() && !it.trimStart().startsWith("[") }?.let {
            ReadingPresenter.labelFor("SHANGILIO", lang) to it
        },
        common.injili?.takeIf { it.isNotBlank() }?.let {
            ReadingPresenter.labelFor("INJILI", lang) to it
        },
    )
    val altOptions = remember(common.machaguoMengineJson) {
        parseAlternativeReadings(common.machaguoMengineJson)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        entries.forEach { (label, citation) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Text(
                    text = citation,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = SerifFont),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
        if (altOptions.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = AppStrings.guideAltOptionsLabel(lang).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            altOptions.forEach { (label, citation) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    Text(
                        text = citation,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = SerifFont),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

private fun parseAlternativeReadings(rawJson: String?): List<Pair<String, String>> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching {
        val result = mutableListOf<Pair<String, String>>()
        val trimmed = rawJson.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("lebo")
                    .ifBlank { obj.optString("jina") }
                    .ifBlank { obj.optString("aina") }
                    .ifBlank { "Option ${i + 1}" }
                val refs = listOfNotNull(
                    obj.optString("SOMO_LA_KWANZA").takeIf { it.isNotBlank() },
                    obj.optString("WIMBO_WA_KATIKATI").takeIf { it.isNotBlank() },
                    obj.optString("SHANGILIO").takeIf { it.isNotBlank() },
                    obj.optString("INJILI").takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (refs.isNotBlank()) result += title to refs
            }
        } else if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.opt(k)
                when (v) {
                    is String -> if (v.isNotBlank()) result += k.replace('_', ' ') to v
                    is JSONArray -> {
                        val parts = (0 until v.length()).mapNotNull { idx ->
                            v.optString(idx).takeIf { it.isNotBlank() }
                        }
                        if (parts.isNotEmpty()) result += k.replace('_', ' ') to parts.joinToString("; ")
                    }
                }
            }
        }
        result
    }.getOrDefault(emptyList())
}
