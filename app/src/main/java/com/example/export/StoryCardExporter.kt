package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import com.example.data.DisplayUnit
import com.example.data.PresetPhoto
import com.example.data.WidgetThemeStyle
import com.example.ui.components.palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object StoryCardExporter {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    suspend fun renderStoryBitmap(
        context: Context,
        entity: CountdownEntity,
        unit: DisplayUnit = DisplayUnit.DAYS
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = entity.parsedTheme
        val hasPhoto = !entity.photoPath.isNullOrBlank()
        val palette = theme.palette(hasPhoto = hasPhoto)

        val displayFont = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
        val monoFont = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        // 1. Background
        val bgBitmap = loadBackgroundBitmap(context, entity.photoPath)
        if (bgBitmap != null) {
            drawCenterCrop(canvas, bgBitmap, WIDTH, HEIGHT)
            bgBitmap.recycle()
            val overlayPaint = Paint().apply {
                color = android.graphics.Color.argb(
                    (entity.overlayAlpha.coerceIn(0f, 0.85f) * 255).roundToInt(),
                    0, 0, 0
                )
            }
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), overlayPaint)
        } else {
            val colors = palette.gradientColors.map { it.toArgb() }.toIntArray()
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                    colors, null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)
        }

        val primaryColor = palette.primaryText.toArgb()
        val secondaryColor = palette.secondaryText.toArgb()
        val badgeColor = palette.badgeBg.toArgb()
        val trackColor = palette.progressTrack.toArgb()
        val fillColor = palette.progressFill.toArgb()

        // 2. Subtle top framing pill (Category or Mode)
        val topLabel = if (entity.isCountUp) {
            "DAYS SINCE"
        } else if (entity.repeatYearly) {
            "REPEATS YEARLY"
        } else {
            entity.parsedCategory.label.uppercase()
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 32f
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        val pillWidth = pillTextPaint.measureText(topLabel) + 92f
        val pillRect = RectF(
            (WIDTH - pillWidth) / 2f,
            230f,
            (WIDTH + pillWidth) / 2f,
            306f
        )
        canvas.drawRoundRect(pillRect, 40f, 40f, pillPaint)
        canvas.drawText(topLabel, WIDTH / 2f, 279f, pillTextPaint)

        // 3. Soft center ring around Emoji
        val progress = DateUtils.computeProgress(entity)
        val ringCx = WIDTH / 2f
        val ringCy = 520f
        val ringRadius = 116f
        val ringTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val ringFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        val ringRect = RectF(
            ringCx - ringRadius,
            ringCy - ringRadius,
            ringCx + ringRadius,
            ringCy + ringRadius
        )
        canvas.drawArc(ringRect, 0f, 360f, false, ringTrackPaint)
        canvas.drawArc(ringRect, -90f, 360f * progress, false, ringFillPaint)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 96f
            textAlign = Paint.Align.CENTER
        }
        val emojiBounds = Rect()
        emojiPaint.getTextBounds(entity.emoji, 0, entity.emoji.length, emojiBounds)
        canvas.drawText(entity.emoji, ringCx, ringCy + (emojiBounds.height() / 2f) - 4f, emojiPaint)

        // 4. Big bold value & unit
        val (valueText, unitLabel) = DateUtils.formattedValueAndUnit(entity, unit)
        if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
            drawStoryFlipTiles(canvas, valueText, monoFont, yTop = 760f)
        } else {
            val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                textSize = if (valueText.length > 4) 170f else 248f
                typeface = Typeface.create(displayFont, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = -0.04f
            }
            canvas.drawText(valueText, WIDTH / 2f, 975f, numberPaint)
        }

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 48f
            typeface = Typeface.create(bodyFont, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(unitLabel.uppercase(), WIDTH / 2f, 1060f, unitPaint)

        // 5. Event title (wrapped cleanly with StaticLayout)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 72f
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val titleWidth = WIDTH - 160
        val titleLayout = StaticLayout.Builder.obtain(
            entity.title, 0, entity.title.length, titlePaint, titleWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(80f, 1145f)
        titleLayout.draw(canvas)
        canvas.restore()

        // 6. Exact target date
        val dateText = DateUtils.formattedTargetDateTime(entity)
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 36f
            typeface = Typeface.create(monoFont, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val dateY = 1165f + titleLayout.height + 54f
        canvas.drawText(dateText, WIDTH / 2f, dateY, datePaint)

        // 7. Dot Matrix grid OR Minimal Progress Bar
        val visualTop = dateY + 78f
        if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
            drawStoryDotMatrix(
                canvas = canvas,
                progress = progress,
                filledColor = fillColor,
                emptyColor = trackColor,
                top = visualTop
            )
        } else {
            val barLeft = 180f
            val barRight = WIDTH - 180f
            val barHeight = 14f
            val trackRect = RectF(barLeft, visualTop + 30f, barRight, visualTop + 30f + barHeight)
            val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
            val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
            canvas.drawRoundRect(trackRect, 7f, 7f, barTrackPaint)
            val fillRight = barLeft + (barRight - barLeft) * progress
            canvas.drawRoundRect(RectF(barLeft, visualTop + 30f, fillRight, visualTop + 30f + barHeight), 7f, 7f, barFillPaint)
        }

        // 8. Watermark
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            alpha = 185
            textSize = 32f
            typeface = Typeface.create(bodyFont, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
        }
        canvas.drawText("Made with DaysTo", WIDTH / 2f, HEIGHT - 120f, watermarkPaint)

        bitmap
    }

    private fun drawStoryFlipTiles(
        canvas: Canvas,
        rawText: String,
        monoFont: Typeface,
        yTop: Float
    ) {
        val text = if (rawText.length == 1) "0$rawText" else rawText.take(6)
        val tileW = if (text.length <= 3) 170f else 128f
        val tileH = 228f
        val gap = 20f
        val totalW = text.length * tileW + (text.length - 1) * gap
        var x = (WIDTH - totalW) / 2f

        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.parseColor("#47474C")
        }
        val hingePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#121214")
        }
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F7F5EF")
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = if (text.length <= 3) 136f else 98f
            textAlign = Paint.Align.CENTER
        }

        text.forEach { ch ->
            val rect = RectF(x, yTop, x + tileW, yTop + tileH)
            tilePaint.shader = LinearGradient(
                x, yTop, x, yTop + tileH,
                android.graphics.Color.parseColor("#343438"),
                android.graphics.Color.parseColor("#29292C"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(rect, 22f, 22f, tilePaint)
            canvas.drawRoundRect(rect, 22f, 22f, borderPaint)
            val bounds = Rect()
            val s = ch.toString()
            digitPaint.getTextBounds(s, 0, 1, bounds)
            canvas.drawText(s, x + tileW / 2f, yTop + tileH / 2f + bounds.height() / 2f, digitPaint)
            canvas.drawRect(x, yTop + tileH / 2f - 3f, x + tileW, yTop + tileH / 2f + 3f, hingePaint)
            x += tileW + gap
        }
    }

    private fun drawStoryDotMatrix(
        canvas: Canvas,
        progress: Float,
        filledColor: Int,
        emptyColor: Int,
        top: Float
    ) {
        val cols = 14
        val rows = 4
        val total = cols * rows
        val filled = (progress.coerceIn(0f, 1f) * total).roundToInt()
        val radius = 14f
        val gap = 24f
        val totalW = cols * radius * 2 + (cols - 1) * gap
        val startX = (WIDTH - totalW) / 2f + radius
        val filledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = filledColor }
        val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyColor }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val cx = startX + c * (radius * 2 + gap)
                val cy = top + r * (radius * 2 + gap)
                canvas.drawCircle(cx, cy, if (idx < filled) radius else radius * 0.85f, if (idx < filled) filledPaint else emptyPaint)
            }
        }
    }

    private fun loadBackgroundBitmap(context: Context, photoPath: String?): Bitmap? {
        if (photoPath.isNullOrBlank()) return null
        return try {
            val preset = PresetPhoto.fromPath(photoPath)
            if (preset != null) {
                BitmapFactory.decodeResource(context.resources, preset.drawableRes)
            } else {
                BitmapFactory.decodeFile(photoPath)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, dstW: Int, dstH: Int) {
        val scale = max(dstW.toFloat() / source.width, dstH.toFloat() / source.height)
        val scaledW = source.width * scale
        val scaledH = source.height * scale
        val dx = (dstW - scaledW) / 2f
        val dy = (dstH - scaledH) / 2f
        canvas.drawBitmap(source, null, RectF(dx, dy, dx + scaledW, dy + scaledH), null)
    }

    private fun androidx.compose.ui.graphics.Color.toArgb(): Int =
        android.graphics.Color.argb(
            (alpha * 255f).roundToInt(),
            (red * 255f).roundToInt(),
            (green * 255f).roundToInt(),
            (blue * 255f).roundToInt()
        )

    suspend fun saveToGallery(
        context: Context,
        entity: CountdownEntity,
        unit: DisplayUnit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderStoryBitmap(context, entity, unit)
            val fileName = "DaysTo_${entity.title.replace(Regex("[^A-Za-z0-9]"), "_").take(24)}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DaysTo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            bitmap.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun shareStoryCard(
        context: Context,
        entity: CountdownEntity,
        unit: DisplayUnit
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderStoryBitmap(context, entity, unit)
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "daysto_story_${entity.id}.png")
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${entity.emoji} ${entity.title} — Made with DaysTo")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            null
        }
    }
}
