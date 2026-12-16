package com.junebug.emulator.app.debug

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.junebug.emulator.R
import java.io.File
import java.io.FileOutputStream

/** Debug-only surfaces for capturing original brand and launcher artwork. */
class DesignAssetPreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(24, 34, 53)
        window.navigationBarColor = Color.rgb(24, 34, 53)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        if (intent.getStringExtra("mode") == "icons") {
            exportLegacyIcons()
            val preview = IconPreviewView()
            setContentView(preview)
            preview.post {
                val bitmap = Bitmap.createBitmap(preview.width * 2, preview.height * 2, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.scale(2f, 2f)
                preview.draw(canvas)
                save(bitmap, "launcher-preview-sheet.png")
            }
        } else {
            val canvas =
                FrameLayout(this).apply {
                    setBackgroundColor(Color.rgb(24, 34, 53))
                }
            val logo =
                ImageView(this).apply {
                    setImageResource(R.drawable.junebug_brand_header)
                    contentDescription = "Junebug logo"
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
            canvas.addView(
                logo,
                FrameLayout.LayoutParams(dp(330), dp(78), Gravity.CENTER),
            )
            setContentView(canvas)
        }
    }

    private fun exportLegacyIcons() {
        val densities =
            listOf(
                "mdpi" to 48,
                "hdpi" to 72,
                "xhdpi" to 96,
                "xxhdpi" to 144,
                "xxxhdpi" to 192,
            )
        for ((density, size) in densities) {
            save(renderLegacyIcon(size, false), "legacy-$density.png")
            save(renderLegacyIcon(size, true), "legacy-$density-round.png")
        }
    }

    private fun renderLegacyIcon(
        size: Int,
        round: Boolean,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 34, 53)
                style = Paint.Style.FILL
            }
        if (round) {
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            canvas.save()
            val mask =
                Path().apply {
                    addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
                }
            canvas.clipPath(mask)
            drawVector(canvas, R.drawable.junebug_launcher_foreground, 0, 0, size)
            canvas.restore()
        } else {
            canvas.drawColor(paint.color)
            drawVector(canvas, R.drawable.junebug_launcher_foreground, 0, 0, size)
        }
        return bitmap
    }

    private fun drawVector(
        canvas: Canvas,
        resource: Int,
        left: Int,
        top: Int,
        size: Int,
    ) {
        val drawable = getDrawable(resource)?.mutate() ?: return
        drawable.setBounds(left, top, left + size, top + size)
        drawable.draw(canvas)
    }

    private fun save(
        bitmap: Bitmap,
        name: String,
    ) {
        val directory = File(filesDir, "icon-previews")
        directory.mkdirs()
        FileOutputStream(File(directory, name)).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    private inner class IconPreviewView : View(this@DesignAssetPreviewActivity) {
        private val background = Color.rgb(24, 34, 53)
        private val previewBoard = Color.rgb(13, 20, 33)
        private val labelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
        private val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(222, 246, 124)
                textSize = 38f
                textAlign = Paint.Align.CENTER
                typeface =
                    android.graphics.Typeface.create(
                        "sans-serif-medium",
                        android.graphics.Typeface.NORMAL,
                    )
            }

        init {
            contentDescription = "Launcher icon previews"
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(previewBoard)
            canvas.drawText(
                "Junebug adaptive icon",
                width / 2f,
                68f,
                titlePaint,
            )
            val previews =
                listOf(
                    "Circle" to Mask.CIRCLE,
                    "Squircle" to Mask.SQUIRCLE,
                    "Rounded square" to Mask.ROUNDED,
                    "Teardrop" to Mask.TEARDROP,
                    "Monochrome" to Mask.MONOCHROME,
                )
            val size = minOf(width * 0.29f, height * 0.145f)
            val columns =
                listOf(width * 0.28f, width * 0.72f, width * 0.28f, width * 0.72f, width * 0.5f)
            val rows =
                listOf(height * 0.28f, height * 0.28f, height * 0.53f, height * 0.53f, height * 0.78f)
            previews.forEachIndexed { index, preview ->
                drawPreview(
                    canvas,
                    columns[index],
                    rows[index],
                    size,
                    preview.first,
                    preview.second,
                )
            }
        }

        private fun drawPreview(
            canvas: Canvas,
            centerX: Float,
            centerY: Float,
            size: Float,
            label: String,
            mask: Mask,
        ) {
            val left = centerX - size / 2
            val top = centerY - size / 2
            val bounds = RectF(left, top, left + size, top + size)
            val path =
                when (mask) {
                    Mask.CIRCLE, Mask.MONOCHROME -> {
                        Path().apply {
                            addCircle(centerX, centerY, size / 2, Path.Direction.CW)
                        }
                    }
                    Mask.SQUIRCLE -> {
                        Path().apply {
                            addRoundRect(bounds, size * 0.38f, size * 0.38f, Path.Direction.CW)
                        }
                    }
                    Mask.ROUNDED -> {
                        Path().apply {
                            addRoundRect(bounds, size * 0.22f, size * 0.22f, Path.Direction.CW)
                        }
                    }
                    Mask.TEARDROP -> {
                        Path().apply {
                            moveTo(centerX, top)
                            cubicTo(
                                left + size * 0.18f,
                                top,
                                left,
                                top + size * 0.16f,
                                left,
                                top + size * 0.5f,
                            )
                            cubicTo(
                                left,
                                top + size * 0.82f,
                                left + size * 0.18f,
                                top + size,
                                centerX,
                                top + size,
                            )
                            cubicTo(
                                left + size * 0.82f,
                                top + size,
                                left + size,
                                top + size * 0.82f,
                                left + size,
                                top + size * 0.5f,
                            )
                            cubicTo(
                                left + size,
                                top + size * 0.18f,
                                left + size * 0.82f,
                                top,
                                centerX,
                                top,
                            )
                            close()
                        }
                    }
                }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawColor(background)
            val resource =
                if (mask == Mask.MONOCHROME) {
                    R.drawable.junebug_launcher_monochrome
                } else {
                    R.drawable.junebug_launcher_foreground
                }
            drawVector(
                canvas,
                resource,
                left.toInt(),
                top.toInt(),
                size.toInt(),
            )
            canvas.restore()
            canvas.drawText(label, centerX, top + size + 30f, labelPaint)
        }
    }

    private enum class Mask { CIRCLE, SQUIRCLE, ROUNDED, TEARDROP, MONOCHROME }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
