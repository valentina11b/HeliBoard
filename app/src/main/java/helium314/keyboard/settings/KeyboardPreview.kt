// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.createBitmap
import helium314.keyboard.keyboard.KeyboardElement
import helium314.keyboard.keyboard.KeyboardLayoutSet
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.keyboard.KeyboardView
import helium314.keyboard.latin.R
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.ResourceUtils
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.delay

/** The keyboard as it looks with the current settings, drawn again whenever [version] changes. */
@Composable
fun KeyboardPreview(version: Any?, height: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(version) {
        delay(50) // skip intermediate states while a color is dragged
        runCatching { drawKeyboard(ctx) }
            .onSuccess { image = it.asImageBitmap() }
            .onFailure { Log.w("KeyboardPreview", "can't draw keyboard preview", it) }
    }
    image?.let { Image(it, null, modifier.fillMaxWidth().height(height), contentScale = ContentScale.Fit) }
}

private fun drawKeyboard(ctx: Context): Bitmap {
    val settings = Settings.getInstance()
    settings.loadSettings(ctx)
    settings.onSharedPreferenceChanged(ctx.prefs(), null) // pick up the forced theme and a changed background image
    val sv = Settings.getValues()
    val themeContext = ContextThemeWrapper(ctx, KeyboardTheme.getKeyboardTheme(ctx).mStyleId)
    val width = ResourceUtils.getKeyboardWidth(themeContext, sv)
    val keyboard = KeyboardLayoutSet.Builder(themeContext, EditorInfo(), sv)
        .setKeyboardGeometry(width, ResourceUtils.getKeyboardHeight(themeContext.resources, sv))
        .setSubtype(RichInputMethodManager.getInstance().currentSubtype)
        .build()
        .getKeyboard(KeyboardElement.ALPHABET)
    val view = KeyboardView(themeContext, null)
    view.setKeyboard(keyboard)
    view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
    view.layout(0, 0, view.measuredWidth, view.measuredHeight)

    val stripHeight = themeContext.resources.getDimensionPixelSize(R.dimen.config_suggestions_strip_height)
    val bitmap = createBitmap(view.measuredWidth, view.measuredHeight + stripHeight)
    val canvas = Canvas(bitmap)
    // like the keyboard, the image is stretched over the whole keyboard including the strip
    val background = Settings.readUserBackgroundImage(ctx, KeyboardTheme.getCurrentThemeName(ctx))
    if (background != null) {
        background.setBounds(0, 0, bitmap.width, bitmap.height)
        background.draw(canvas)
    } else {
        canvas.drawColor(sv.mColors.get(ColorType.MAIN_BACKGROUND))
    }
    canvas.translate(0f, stripHeight.toFloat())
    view.draw(canvas)
    return bitmap
}
