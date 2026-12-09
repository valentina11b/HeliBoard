// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.dialogs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import helium314.keyboard.settings.preferences.imageOnlyRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.get
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.toColorInt
import com.github.skydoves.colorpicker.compose.AlphaSlider
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.previewDark
import helium314.keyboard.settings.isWideScreen

@Composable
fun ColorPickerDialog(
    onDismissRequest: () -> Unit,
    initialColor: Int,
    title: String,
    showDefault: Boolean,
    onDefault: () -> Unit,
    onColorChanged: (Int) -> Unit = {},
    preview: (@Composable () -> Unit)? = null,
    backgroundImage: Bitmap? = null,
    onConfirmed: (Int) -> Unit,
) {
    val ctx = LocalContext.current
    // null shows the color wheel, otherwise colors are picked from this image
    var sourceImage by remember { mutableStateOf<Bitmap?>(null) }
    var pickedPoint by remember { mutableStateOf<Offset?>(null) }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) loadScaledBitmap(ctx, uri)?.let { sourceImage = it; pickedPoint = null }
    }
    val controller = rememberColorPickerController()
    val wheelPaint = Paint().apply {
        alpha = 0.5f
        style = PaintingStyle.Stroke
        strokeWidth = 5f
        color = Color.White
    }
    controller.wheelPaint = wheelPaint
    val barHeight = 35.dp
    val initialString = initialColor.toUInt().toString(16)
    var textValue by remember { mutableStateOf(TextFieldValue(initialString, TextRange(initialString.length))) }
    var currentColor by remember { mutableStateOf(Color(initialColor)) }
    fun setColorFromImage(color: Int) {
        val hex = color.toUInt().toString(16)
        textValue = TextFieldValue(hex, TextRange(hex.length))
        currentColor = Color(color)
        controller.selectByColor(Color(color), false)
        onColorChanged(color)
    }
    @Composable fun imagePicker(image: Bitmap) {
        val imageBitmap = remember(image) { image.asImageBitmap() }
        fun pick(offset: Offset, size: IntSize) {
            val x = (offset.x / size.width * image.width).toInt().coerceIn(0, image.width - 1)
            val y = (offset.y / size.height * image.height).toInt().coerceIn(0, image.height - 1)
            pickedPoint = Offset(offset.x / size.width, offset.y / size.height)
            setColorFromImage(image[x, y])
        }
        Image(
            imageBitmap, null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .padding(10.dp)
                .heightIn(max = 300.dp)
                .aspectRatio(image.width.toFloat() / image.height)
                .pointerInput(image) { detectTapGestures { pick(it, size) } }
                .pointerInput(image) { detectDragGestures { change, _ -> pick(change.position, size) } }
                .drawWithContent {
                    drawContent()
                    val point = pickedPoint ?: return@drawWithContent
                    val center = Offset(point.x * size.width, point.y * size.height)
                    drawCircle(Color.Black, 14.dp.toPx(), center, style = Stroke(4.dp.toPx()))
                    drawCircle(Color.White, 14.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                }
        )
    }
    @Composable fun sourceButtons() {
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { sourceImage = null }) { Text(stringResource(R.string.color_source_wheel)) }
            if (backgroundImage != null)
                TextButton(onClick = { sourceImage = backgroundImage; pickedPoint = null }) { Text(stringResource(R.string.color_source_background)) }
            TextButton(onClick = { imageLauncher.launch(imageOnlyRequest) }) { Text(stringResource(R.string.color_source_image)) }
        }
    }
    val useWideLayout = isWideScreen()
    @Composable fun topBar() {
        Row {
            Surface(
                color = Color(initialColor),
                modifier = Modifier.fillMaxWidth(0.5f)
                    .padding(start = 10.dp)
                    .height(barHeight)
            ) { }
            Surface(
                color = currentColor,
                modifier = Modifier.fillMaxWidth()
                    .padding(end = 10.dp)
                    .height(barHeight)
            ) { }
        }
    }
    @Composable fun picker() {
        sourceImage?.let { imagePicker(it); return }
        HsvColorPicker(
            modifier = Modifier
                .size(300.dp)
                .padding(10.dp),
            controller = controller,
            onColorChanged = {
                if (it.fromUser)
                    textValue = TextFieldValue(it.hexCode, selection = TextRange(it.hexCode.length))
                currentColor = it.color
                onColorChanged(it.color.toArgb())
            },
            initialColor = Color(initialColor),
        )
    }
    @Composable fun slidersAndTextField() {
        if (sourceImage == null) AlphaSlider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .height(barHeight),
            controller = controller,
            initialColor = Color(initialColor),
            wheelPaint = wheelPaint
        )
        if (sourceImage == null) BrightnessSlider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .height(barHeight),
            controller = controller,
            initialColor = Color(initialColor),
            wheelPaint = wheelPaint
        )
        TextField(
            value = textValue,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password, // todo: KeyboardType.Password is a crappy way of avoiding suggestions... is there really no way in compose?
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDismissRequest(); onConfirmed(controller.selectedColor.value.toArgb()) }),
            onValueChange = {
                textValue = it
                val androidColor = runCatching { "#${it.text}".toColorInt() }.getOrNull()
                if (androidColor != null)
                    controller.selectByColor(Color(androidColor), false)
            }
        )
    }
    ThreeButtonAlertDialog(
        onDismissRequest = onDismissRequest,
        onConfirmed = { onConfirmed(controller.selectedColor.value.toArgb()) },
        title = { Text(title) },
        content = { Column {
            preview?.invoke()
            sourceButtons()
            if (useWideLayout)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    picker()
                    Column {
                        topBar()
                        slidersAndTextField()
                    }
                }
            else
                Column {
                    topBar()
                    picker()
                    slidersAndTextField()
                }
        } },
        neutralButtonText = if (showDefault) stringResource(R.string.button_default) else null,
        onNeutral = onDefault,
        properties = DialogProperties(usePlatformDefaultWidth = !useWideLayout)
    )
}

/** Decodes the image at [uri] at most about screen size, enough to pick colors from. */
private fun loadScaledBitmap(ctx: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxSize = ctx.resources.displayMetrics.widthPixels
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}.getOrNull()

@Preview
@Composable
private fun Preview() {
    Theme(previewDark) {
        ColorPickerDialog({}, -0x0f4488aa, "color name", true, {}) {}
    }
}

// for some reason this is cut of while both previews are shown
@Preview(device = "spec:orientation=landscape,width=400dp,height=780dp")
@Composable
private fun WidePreview() {
    Theme(previewDark) {
        ColorPickerDialog({}, -0x0f4488aa, "color name", true, {}) {}
    }
}
