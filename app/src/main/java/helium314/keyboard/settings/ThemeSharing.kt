// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File

/** A color theme file that also carries the theme's background image. */
@Serializable
private data class SharedTheme(val colors: String, val backgroundImage: String? = null)

/** File content for the theme [themeName]: its colors and, if set, its background image. */
fun themeFileContent(ctx: Context, themeName: String, colorString: String): String {
    val image = Settings.getCustomBackgroundFile(ctx, themeName, false).takeIf { it.isFile }
        ?.let { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) }
    return Json.encodeToString(SharedTheme(colorString, image))
}

/** Opens the Android share menu with the theme file. */
fun shareTheme(ctx: Context, themeName: String, colorString: String) {
    val dir = File(ctx.filesDir, "shared_themes").apply { deleteRecursively(); mkdirs() }
    val safeName = themeName.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").ifBlank { "theme" }
    val file = File(dir, "$safeName.json")
    file.writeText(themeFileContent(ctx, themeName, colorString))
    val uri = FileProvider.getUriForFile(ctx, ctx.getString(R.string.clipboard_provider_authority), file)
    val intent = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(intent, themeName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Splits a loaded file into the colors and the background image, or returns null for a colors-only file. */
fun readSharedTheme(content: String): Pair<String, ByteArray?>? = try {
    val theme = Json.decodeFromString<SharedTheme>(content)
    theme.colors to theme.backgroundImage?.let { Base64.decode(it, Base64.DEFAULT) }
} catch (_: SerializationException) { null } catch (_: IllegalArgumentException) { null }

/** Stores [image] as the background image of the newly loaded theme [themeName]. */
fun saveLoadedBackground(ctx: Context, themeName: String, image: ByteArray) {
    Settings.getCustomBackgroundFile(ctx, themeName, false).writeBytes(image)
    Settings.clearCachedBackgroundImages()
    KeyboardSwitcher.getInstance().setThemeNeedsReload()
}
