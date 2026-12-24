package com.willykez.liturgx.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.willykez.liturgx.core.AppStrings
import com.willykez.liturgx.core.LocalAppLanguage
import com.willykez.liturgx.data.sharing.ImageShareUtils
import com.willykez.liturgx.data.sharing.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class BusyAction { NONE, SAVE, SHARE }

fun sanitizeFileName(name: String): String =
    name.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').take(80)

@Composable
fun ImageSaveShareButtons(
    accent: Color,
    fileName: String,
    getBitmap: suspend () -> Bitmap,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(BusyAction.NONE) }
    var saved by remember { mutableStateOf(false) }

    fun performSave() {
        busy = BusyAction.SAVE
        scope.launch {
            val bitmap = runCatching { getBitmap() }.getOrNull()
            val uri = if (bitmap != null) {
                withContext(Dispatchers.IO) { MediaStoreSaver.saveImage(context, bitmap, fileName) }
            } else null
            busy = BusyAction.NONE
            if (uri != null) {
                saved = true
                Toast.makeText(context, AppStrings.savedToPictures(lang), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, AppStrings.saveImageFailed(lang), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) performSave() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = {
                if (busy != BusyAction.NONE) return@OutlinedButton
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) performSave() else saveLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    performSave()
                }
            },
            enabled = busy == BusyAction.NONE,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
            modifier = Modifier
                .weight(1f)
                .testTag("card_save_button"),
        ) {
            if (busy == BusyAction.SAVE) {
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
                    busy == BusyAction.SAVE -> AppStrings.saving(lang)
                    saved -> AppStrings.saved(lang)
                    else -> AppStrings.save(lang)
                },
                maxLines = 1,
            )
        }

        Button(
            onClick = {
                if (busy != BusyAction.NONE) return@Button
                busy = BusyAction.SHARE
                scope.launch {
                    val bitmap = runCatching { getBitmap() }.getOrNull()
                    val uri = if (bitmap != null) {
                        withContext(Dispatchers.IO) { ImageShareUtils.saveBitmapToCache(context, bitmap) }
                    } else null
                    busy = BusyAction.NONE
                    if (uri != null) {
                        ImageShareUtils.shareImageUri(context, uri)
                    } else {
                        Toast.makeText(context, AppStrings.prepareImageFailed(lang), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = busy == BusyAction.NONE,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent),
            modifier = Modifier
                .weight(1f)
                .testTag("card_share_button"),
        ) {
            if (busy == BusyAction.SHARE) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Filled.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (busy == BusyAction.SHARE) AppStrings.preparing(lang) else AppStrings.share(lang), maxLines = 1)
        }
    }
}
