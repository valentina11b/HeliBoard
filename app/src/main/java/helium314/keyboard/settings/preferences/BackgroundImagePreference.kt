// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.preferences

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.FileUtils
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.settings.dialogs.InfoDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackgroundImageRow(themeName: String, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var hasImage by remember { mutableStateOf(Settings.getCustomBackgroundFile(ctx, themeName, false).exists()) }
    var showErrorDialog by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun changed() {
        hasImage = Settings.getCustomBackgroundFile(ctx, themeName, false).exists()
        onChanged()
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            // a separate landscape image would no longer match
            Settings.getCustomBackgroundFile(ctx, themeName, true).delete()
            if (!withContext(Dispatchers.IO) { setBackgroundImage(ctx, uri, themeName, false) })
                showErrorDialog = true
            changed()
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp)
    ) {
        Text(stringResource(R.string.background_image), Modifier.weight(1f))
        if (hasImage)
            TextButton(onClick = {
                Settings.getCustomBackgroundFile(ctx, themeName, false).delete()
                Settings.getCustomBackgroundFile(ctx, themeName, true).delete()
                Settings.clearCachedBackgroundImages()
                KeyboardSwitcher.getInstance().setThemeNeedsReload()
                changed()
            }) { Text(stringResource(R.string.delete)) }
        TextButton(onClick = {
            launcher.launch(imageOnlyRequest)
        }) { Text(stringResource(R.string.choose_image)) }
    }
    if (showErrorDialog)
        InfoDialog(stringResource(R.string.file_read_error)) { showErrorDialog = false }
}

/** Opens the system photo picker (gallery) instead of the file browser. */
val imageOnlyRequest = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

private fun setBackgroundImage(ctx: Context, uri: Uri, themeName: String, isLandscape: Boolean): Boolean {
    val imageFile = Settings.getCustomBackgroundFile(ctx, themeName, isLandscape)
    FileUtils.copyContentUriToNewFile(uri, ctx, imageFile)
    KeyboardSwitcher.getInstance().setThemeNeedsReload()
    try {
        BitmapFactory.decodeFile(imageFile.absolutePath)
    } catch (_: Exception) {
        imageFile.delete()
        return false
    }
    Settings.clearCachedBackgroundImages()
    return true
}
