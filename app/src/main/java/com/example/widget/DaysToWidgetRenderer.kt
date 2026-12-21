package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextUtils
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import com.example.data.DisplayUnit
import com.example.data.PresetPhoto
import com.example.data.WidgetSize
import com.example.data.WidgetThemeStyle
import com.example.ui.components.palette
import kotlin.math.max
import kotlin.math.roundToInt

object DaysToWidgetRenderer {

    fun renderWidgetBitmap(
        context: Context,
        entity: CountdownEntity?,
        size: WidgetSize
    ): Bitmap {
        val (w, h) = when (size) {
            WidgetSize.SMALL -> 420 to 420
            WidgetSize.MEDIUM -> 840 to 380
            WidgetSize.LARGE -> 760 to 760
        }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cornerRadius = 64f
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val displayFont = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
        val monoFont = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        if (entity == null) {
            val bg = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    android.graphics.Color.parseColor("#1C2029"),
                    android.graphics.Color.parseColor("#101319"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, bg)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                typeface = Typeface.create(bodyFont, Typeface.BOLD)
                textSize = 42f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("DaysTo", w / 2f, h / 2f + 12f, p)
            canvas.restore()
            return bitmap
        }

        val theme = entity.parsedTheme
        val hasPhoto = !entity.photoPath.isNullOrBlank()
        val palette = theme.palette(hasPhoto)
        val progress = DateUtils.computeProgress(entity)
        val (valueText, unitLabel) = DateUtils.formattedValueAndUnit(entity, DisplayUnit.DAYS)

        // Draw background
        val photoBitmap = loadBackground(context, entity.photoPath)
        if (photoBitmap != null) {
            val scale = max(w.toFloat() / photoBitmap.width, h.toFloat() / photoBitmap.height)
            val sw = photoBitmap.width * scale
            val sh = photoBitmap.height * scale
            canvas.drawBitmap(photoBitmap, null, RectF((w - sw) / 2f, (h - sh) / 2f, (w + sw) / 2f, (h + sh) / 2f), null)
            photoBitmap.recycle()
            canvas.drawRect(
                rect,
                Paint().apply {
                    color = android.graphics.Color.argb(
                        (entity.overlayAlpha.coerceIn(0f, 0.85f) * 255).roundToInt(),
                        0, 0, 0
                    )
                }
            )
        } else {
            val colors = palette.gradientColors.map { it.toArgb() }.toIntArray()
            canvas.drawRect(
                rect,
                Paint().apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, Shader.TileMode.CLAMP)
                }
            )
        }

        val primary = palette.primaryText.toArgb()
        val secondary = palette.secondaryText.toArgb()
        val track = palette.progressTrack.toArgb()
        val fill = palette.progressFill.toArgb()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            textSize = if (size == WidgetSize.SMALL) 34f else 44f
        }

        when (size) {
            WidgetSize.SMALL -> {
                // Top progress ring with emoji
                drawRing(canvas, 82f, 82f, 40f, progress, track, fill, 8f)
                val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 36f; textAlign = Paint.Align.CENTER }
                canvas.drawText(entity.emoji, 82f, 95f, emojiPaint)

                val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; textSize = 26f; typeface = monoFont; textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("${(progress * 100).roundToInt()}%", w - 40f, 90f, pctPaint)

                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary; typeface = Typeface.create(displayFont, Typeface.BOLD); textSize = 112f
                }
                canvas.drawText(valueText, 40f, 250f, numPaint)

                val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; typeface = bodyFont; textSize = 30f
                }
                canvas.drawText(unitLabel, 42f, 294f, unitPaint)

                val clipped = TextUtils.ellipsize(entity.title, titlePaint, w - 80f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(clipped, 40f, h - 54f, titlePaint)
            }

            WidgetSize.MEDIUM -> {
                drawRing(canvas, 96f, 114f, 44f, progress, track, fill, 8f)
                val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; textAlign = Paint.Align.CENTER }
                canvas.drawText(entity.emoji, 96f, 128f, emojiPaint)

                val clipped = TextUtils.ellipsize(entity.title, titlePaint, 390f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(clipped, 168f, 114f, titlePaint)

                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; typeface = monoFont; textSize = 26f
                }
                canvas.drawText(DateUtils.formattedTargetDateTime(entity), 168f, 158f, datePaint)

                if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                    drawDots(canvas, 56f, 250f, 480f, 70f, 14, 2, progress, fill, track)
                } else {
                    val barRect = RectF(56f, 274f, 520f, 292f)
                    canvas.drawRoundRect(barRect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track })
                    val fillRect = RectF(56f, 274f, 56f + (520f - 56f) * progress, 292f)
                    canvas.drawRoundRect(fillRect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
                }

                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary; typeface = Typeface.create(displayFont, Typeface.BOLD); textSize = 132f; textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(valueText, w - 56f, 214f, numPaint)

                val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; typeface = bodyFont; textSize = 32f; textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(unitLabel, w - 56f, 266f, unitPaint)
            }

            WidgetSize.LARGE -> {
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; typeface = monoFont; textSize = 28f
                }
                canvas.drawText(if (entity.isCountUp) "COUNT UP" else entity.parsedCategory.label.uppercase(), 56f, 88f, badgePaint)
                badgePaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("${(progress * 100).roundToInt()}%", w - 56f, 88f, badgePaint)

                drawRing(canvas, w / 2f, 224f, 78f, progress, track, fill, 10f)
                val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 68f; textAlign = Paint.Align.CENTER }
                canvas.drawText(entity.emoji, w / 2f, 248f, emojiPaint)

                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary; typeface = Typeface.create(displayFont, Typeface.BOLD); textSize = 166f; textAlign = Paint.Align.CENTER
                }
                canvas.drawText(valueText, w / 2f, 446f, numPaint)

                val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondary; typeface = bodyFont; textSize = 38f; textAlign = Paint.Align.CENTER
                }
                canvas.drawText(unitLabel.uppercase(), w / 2f, 502f, unitPaint)

                titlePaint.textAlign = Paint.Align.CENTER
                titlePaint.textSize = 50f
                val clipped = TextUtils.ellipsize(entity.title, titlePaint, w - 120f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(clipped, w / 2f, 594f, titlePaint)

                if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                    drawDots(canvas, 96f, 646f, w - 192f, 70f, 14, 3, progress, fill, track)
                } else {
                    val barRect = RectF(96f, 670f, w - 96f, 688f)
                    canvas.drawRoundRect(barRect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track })
                    val fillRect = RectF(96f, 670f, 96f + (w - 192f) * progress, 688f)
                    canvas.drawRoundRect(fillRect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
                }
            }
        }

        // Subtle crisp border stroke
        canvas.drawRoundRect(
            RectF(2f, 2f, w - 2f, h - 2f),
            cornerRadius,
            cornerRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = palette.borderColor.toArgb()
            }
        )
        canvas.restore()
        return bitmap
    }

    private fun drawRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        progress: Float,
        trackColor: Int,
        fillColor: Int,
        stroke: Float
    ) {
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(rect, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor; style = Paint.Style.STROKE; strokeWidth = stroke
        })
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0f, 1f), false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor; style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
        })
    }

    private fun drawDots(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cols: Int,
        rows: Int,
        progress: Float,
        fillColor: Int,
        emptyColor: Int
    ) {
        val total = cols * rows
        val filled = (progress.coerceIn(0f, 1f) * total).roundToInt()
        val cellW = width / cols
        val cellH = height / rows
        val radius = (minOf(cellW, cellH) * 0.34f).coerceAtLeast(3f)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        val ep = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyColor }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                canvas.drawCircle(
                    left + c * cellW + cellW / 2f,
                    top + r * cellH + cellH / 2f,
                    if (idx < filled) radius else radius * 0.85f,
                    if (idx < filled) fp else ep
                )
            }
        }
    }

    private fun loadBackground(context: Context, photoPath: String?): Bitmap? {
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

    private fun androidx.compose.ui.graphics.Color.toArgb(): Int =
        android.graphics.Color.argb(
            (alpha * 255f).roundToInt(),
            (red * 255f).roundToInt(),
            (green * 255f).roundToInt(),
            (blue * 255f).roundToInt()
        )
}
