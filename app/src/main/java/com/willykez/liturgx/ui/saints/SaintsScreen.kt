package com.willykez.liturgx.ui.saints

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.willykez.liturgx.R
import com.willykez.liturgx.core.AppLanguage
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.CommonOfSaints
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.core.Saint
import com.willykez.liturgx.ui.components.CommonReadingsList
import com.willykez.liturgx.ui.components.LiturgicalDot
import com.willykez.liturgx.ui.components.MissalCard
import com.willykez.liturgx.ui.components.MissalDivider
import com.willykez.liturgx.ui.components.MissalEmptyState
import com.willykez.liturgx.ui.components.MissalRow
import com.willykez.liturgx.ui.theme.BrandBurgundyDeep
import com.willykez.liturgx.ui.theme.BrandGoldSoft
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.SerifFont
import com.willykez.liturgx.ui.theme.seasonAccent

private enum class SaintRankFilter(val match: String?) {
    ALL(null),
    SOLEMNITY("Sikukuu Kuu"),
    FEAST("Sikukuu"),
    MEMORIAL("Kumbukumbu"),
    OPTIONAL("Kumbukumbu ya Hiari");

    fun labelFor(lang: AppLanguage): String = when (this) {
        ALL -> AppStrings.all(lang)
        SOLEMNITY -> AppStrings.filterSolemnity(lang)
        FEAST -> AppStrings.filterFeast(lang)
        MEMORIAL -> AppStrings.filterMemorial(lang)
        OPTIONAL -> AppStrings.filterOptional(lang)
    }
}

@Composable
fun SaintsScreen(
    saints: List<Saint>,
    color: LiturgicalColor,
    commons: List<CommonOfSaints> = emptyList(),
    pendingSaintId: Int? = null,
    onSaintHandled: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val accent = seasonAccent(color)
    val keyboard = LocalSoftwareKeyboardController.current
    val onBgDim = MaterialTheme.colorScheme.onSurfaceVariant

    var query by remember { mutableStateOf("") }
    var rankFilter by remember { mutableStateOf(SaintRankFilter.ALL) }
    var expandedIds by remember { mutableStateOf(setOf<Int>()) }
    val listState = rememberLazyListState()

    val commonsByKey = remember(commons) { commons.associateBy { it.key } }

    val filtered = remember(query, rankFilter, saints) {
        saints.filter { saint ->
            val matchesRank = rankFilter.match == null || saint.daraja.equals(rankFilter.match, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                saint.jina.contains(query, ignoreCase = true) ||
                saint.tarehe.contains(query, ignoreCase = true) ||
                saint.wasifu.orEmpty().contains(query, ignoreCase = true)
            matchesRank && matchesQuery
        }
    }

    LaunchedEffect(pendingSaintId, saints) {
        val id = pendingSaintId ?: return@LaunchedEffect
        query = ""
        rankFilter = SaintRankFilter.ALL
        expandedIds = expandedIds + id
        val index = saints.indexOfFirst { it.id == id }
        if (index >= 0) listState.animateScrollToItem(index)
        onSaintHandled()
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_saints_banner)
    } else null

    Column(modifier = modifier.fillMaxSize()) {
        // Sacred burgundy & antique-gold fresco hero banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = BrandBurgundyDeep,
            border = BorderStroke(1.dp, BrandGoldSoft.copy(alpha = 0.28f)),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = R.drawable.img_saints_banner,
                    contentDescription = "Calendar of Saints banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    BrandBurgundyDeep.copy(alpha = 0.88f),
                                    BrandBurgundyDeep.copy(alpha = 0.45f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = AppStrings.tabSaints(lang).uppercase(),
                        fontFamily = SansFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = BrandGoldSoft,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = filtered.firstOrNull()?.jina ?: AppStrings.tabSaints(lang),
                        fontFamily = SerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = Color(0xFFFFF8EE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = AppStrings.saintsCountLabel(lang, saints.size),
                        fontFamily = SansFont,
                        fontSize = 12.sp,
                        color = Color(0xFFE7D8C5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(AppStrings.searchSaintPlaceholder(lang)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = AppStrings.clear(lang), modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("saints_search_input"),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SaintRankFilter.entries) { filter ->
                FilterChip(
                    selected = rankFilter == filter,
                    onClick = { rankFilter = filter },
                    label = { Text(filter.labelFor(lang)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = rankFilter == filter,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.testTag("saint_filter_${filter.name.lowercase()}"),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            MissalEmptyState(
                icon = Icons.Filled.StarOutline,
                title = AppStrings.noResults(lang),
                message = AppStrings.noSaintsBody(lang),
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            ) {
                item {
                    MissalCard {
                        filtered.forEachIndexed { index, saint ->
                            val saintColor = seasonAccent(LiturgicalColor.fromSwahili(saint.rangi))
                            val expanded = saint.id in expandedIds
                            val common = saint.commonKey?.let { commonsByKey[it] }
                            val hasDetails = !saint.wasifu.isNullOrBlank() || common != null

                            Column {
                                MissalRow(
                                    title = saint.jina,
                                    subtitle = buildString {
                                        append("${saint.tarehe} \u00b7 ${saint.daraja}")
                                        if (common != null) append(" \u00b7 ${common.jina}")
                                    },
                                    subtitleMaxLines = 2,
                                    leading = { LiturgicalDot(color = saintColor, size = 9.dp) },
                                    trailing = if (hasDetails) {
                                        {
                                            Icon(
                                                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                contentDescription = AppStrings.saintBioToggle(lang, expanded),
                                                tint = onBgDim,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    } else null,
                                    onClick = if (hasDetails) {
                                        {
                                            expandedIds = if (expanded) expandedIds - saint.id else expandedIds + saint.id
                                        }
                                    } else null,
                                )
                                AnimatedVisibility(visible = expanded && hasDetails) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 39.dp, end = 16.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        saint.wasifu?.takeIf { it.isNotBlank() }?.let { bio ->
                                            Text(
                                                text = bio,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = onBgDim,
                                            )
                                        }
                                        if (common != null) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = saintColor.copy(alpha = 0.08f),
                                                border = BorderStroke(0.8.dp, saintColor.copy(alpha = 0.24f)),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${AppStrings.commonOfSaintsEyebrow(lang)} \u00b7 ${common.jina}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accent,
                                                    )
                                                    CommonReadingsList(
                                                        common = common,
                                                        accent = saintColor,
                                                        lang = lang,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (index != filtered.lastIndex) MissalDivider(startIndent = 39.dp)
                        }
                    }
                }
            }
        }
    }
}
