package com.willykez.liturgx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LiturgicalColor
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.sharing.ShareCardRenderer
import com.willykez.liturgx.ui.theme.SansFont
import com.willykez.liturgx.ui.theme.seasonAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardDialog(
    dateText: String,
    seasonText: String,
    kindLabel: String,
    citation: String,
    passage: String,
    responseText: String?,
    liturgicalColor: LiturgicalColor,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val accent = seasonAccent(liturgicalColor)
    var cardTheme by remember { mutableStateOf(CardTheme.SANCTUARY) }
    var cardFormat by remember { mutableStateOf(CardFormat.STORY) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = AppStrings.shareCardTitle(lang),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_share_card")) {
                    Icon(Icons.Filled.Close, contentDescription = AppStrings.close(lang))
                }
            }

            Spacer(Modifier.height(6.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
            ) {
                CardTheme.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = cardTheme == option,
                        onClick = { cardTheme = option },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = CardTheme.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = accent.copy(alpha = 0.14f),
                            activeContentColor = accent,
                            activeBorderColor = accent.copy(alpha = 0.35f),
                            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        label = {
                            Text(
                                text = option.labelFor(lang),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        icon = {},
                        modifier = Modifier.testTag("card_theme_${option.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
            ) {
                CardFormat.entries.forEachIndexed { index, fmt ->
                    SegmentedButton(
                        selected = cardFormat == fmt,
                        onClick = { cardFormat = fmt },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = CardFormat.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = accent.copy(alpha = 0.14f),
                            activeContentColor = accent,
                            activeBorderColor = accent.copy(alpha = 0.35f),
                            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        label = {
                            Text(
                                text = fmt.labelFor(lang),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("card_format_${fmt.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                LiturgicalCard(
                    dateText = dateText,
                    seasonText = seasonText,
                    kindLabel = kindLabel,
                    citation = citation,
                    passage = passage,
                    responseText = responseText,
                    liturgicalColor = liturgicalColor,
                    cardTheme = cardTheme,
                    cardFormat = cardFormat,
                    language = lang,
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.10f),
                modifier = Modifier.testTag("card_resolution_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HighQuality,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = cardFormat.resolutionTag,
                        fontFamily = SansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        color = accent,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            ImageSaveShareButtons(
                accent = accent,
                fileName = sanitizeFileName("LiturgX_${cardTheme.name}_${cardFormat.name}_${kindLabel}_$citation") + ".png",
                getBitmap = {
                    withContext(Dispatchers.IO) {
                        ShareCardRenderer.renderSingleCard(
                            context = context,
                            dateText = dateText,
                            seasonText = seasonText,
                            kindLabel = kindLabel,
                            citation = citation,
                            passage = passage,
                            responseText = responseText,
                            liturgicalColor = liturgicalColor,
                            cardTheme = cardTheme,
                            cardFormat = cardFormat,
                            language = lang,
                        )
                    }
                },
                modifier = Modifier.widthIn(max = 460.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
