package com.example.ui.card

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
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
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

const val DEFAULT_APP_SHARE_URL = "https://ais-pre-bw7m6n2lqf465vwgzxn36z-354080487033.asia-southeast1.run.app"
const val APP_DEEP_LINK_URI = "sunnyquant://gift?to=Sunny&vip=SQ1214"

data class BirthdayCardConfig(
    val recipientName: String = "SUNNY",
    val birthdayDate: String = "DECEMBER 14",
    val customNote: String = "To a disciplined trader — may your setups be clean, your risk tight, and your wins consistent.",
    val attachedAppUrl: String = DEFAULT_APP_SHARE_URL
) {
    val effectiveQrPayload: String
        get() = attachedAppUrl.trim().ifBlank { DEFAULT_APP_SHARE_URL }

    val serialCode: String
        get() {
            val clean = recipientName.trim().uppercase().filter { it.isLetterOrDigit() }.take(8).ifBlank { "SUNNY" }
            return "SQ-1214-$clean-VIP"
        }
}

object BirthdayCardQrExporter {

    /**
     * Generates a real ISO/IEC 18004 scannable QR code bitmap using ZXing.
     */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        foregroundColor: Int = Color.parseColor("#08090D"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        val payload = content.trim().ifBlank { DEFAULT_APP_SHARE_URL }
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Renders a print-ready 1080x1620 obsidian-and-gold digital birthday card PNG
     * complete with Sunny's portrait, personal note, and scannable app QR code.
     */
    suspend fun renderDigitalBirthdayCardPoster(
        context: Context,
        config: BirthdayCardConfig,
        sunnyPhotoPath: String?
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = 1080
        val height = 1620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Luxury Obsidian Gradient Backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#131724"),
                    Color.parseColor("#08090D"),
                    Color.parseColor("#17130B"),
                    Color.parseColor("#090D16")
                ),
                floatArrayOf(0f, 0.38f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Decorative Holographic Rings behind Portrait
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val portraitCenterX = width / 2f
        val portraitCenterY = 470f
        for (i in 1..4) {
            ringPaint.color = Color.argb((38 - i * 6).coerceAtLeast(10), 212, 175, 55)
            canvas.drawCircle(portraitCenterX, portraitCenterY, 175f + i * 52f, ringPaint)
        }

        // 3. Outer Metallic Gold Foil Double Frame
        val goldShader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                Color.parseColor("#9A7B2C"),
                Color.parseColor("#F5D78E"),
                Color.parseColor("#38BDF8"),
                Color.parseColor("#D4AF37"),
                Color.parseColor("#9A7B2C")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = goldShader
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 44f, 44f, framePaint)
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(90, 212, 175, 55)
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 32f, 32f, innerFramePaint)

        // 4. Top VIP Pill Header
        val pillRect = RectF(260f, 92f, width - 260f, 152f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A1F2E") }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#D4AF37")
        }
        canvas.drawRoundRect(pillRect, 30f, 30f, pillBg)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillBorder)

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5D78E")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText(
            "VIP EDITION • ${config.birthdayDate.uppercase()}",
            width / 2f,
            132f,
            pillTextPaint
        )

        // 5. Circular Gold-Rimmed Portrait
        val portraitRadius = 175f
        val portraitBitmap = loadPortraitBitmap(context, sunnyPhotoPath)
        if (portraitBitmap != null) {
            val scaledShader = createCenterCropShader(
                bitmap = portraitBitmap,
                centerX = portraitCenterX,
                centerY = portraitCenterY,
                radius = portraitRadius
            )
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = scaledShader }
            canvas.drawCircle(portraitCenterX, portraitCenterY, portraitRadius, photoPaint)
            portraitBitmap.recycle()
        } else {
            val fallbackCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#181D2B") }
            canvas.drawCircle(portraitCenterX, portraitCenterY, portraitRadius, fallbackCircle)
        }
        val portraitRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            shader = goldShader
        }
        canvas.drawCircle(portraitCenterX, portraitCenterY, portraitRadius + 6f, portraitRimPaint)

        // 6. Gold Foil Headline
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            shader = goldShader
            letterSpacing = 0.06f
        }
        val cleanName = config.recipientName.trim().uppercase().ifBlank { "SUNNY" }
        canvas.drawText("HAPPY BIRTHDAY,", width / 2f, 742f, titlePaint)
        canvas.drawText(cleanName, width / 2f, 816f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.10f
        }
        canvas.drawText("SUNNYQUANT 3D • LIFETIME QUANT TERMINAL", width / 2f, 868f, subtitlePaint)

        // 7. Personal Birthday Note (Wrapped)
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8ECF4")
            textSize = 33f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val noteText = "“${config.customNote.trim()}”"
        val noteWidth = width - 190
        val noteLayout = StaticLayout.Builder
            .obtain(noteText, 0, noteText.length, notePaint, noteWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1f)
            .setMaxLines(4)
            .build()
        canvas.save()
        canvas.translate(95f, 922f)
        noteLayout.draw(canvas)
        canvas.restore()

        // 8. Scannable QR Gift Pass Panel (Bottom)
        val qrPanelRect = RectF(90f, 1140f, width - 90f, 1510f)
        val qrPanelBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#101420") }
        val qrPanelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(140, 212, 175, 55)
        }
        canvas.drawRoundRect(qrPanelRect, 32f, 32f, qrPanelBg)
        canvas.drawRoundRect(qrPanelRect, 32f, 32f, qrPanelBorder)

        val qrSize = 286
        val qrBitmap = generateQrBitmap(
            content = config.effectiveQrPayload,
            sizePx = qrSize,
            foregroundColor = Color.parseColor("#08090D"),
            backgroundColor = Color.WHITE
        )
        val qrLeft = 132f
        val qrTop = 1182f
        val qrFrameRect = RectF(qrLeft - 10f, qrTop - 10f, qrLeft + qrSize + 10f, qrTop + qrSize + 10f)
        val qrWhitePad = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(qrFrameRect, 20f, 20f, qrWhitePad)
        if (qrBitmap != null) {
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
            qrBitmap.recycle()
        }

        // Right side metadata inside QR panel
        val textStartX = 468f
        val scanHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5D78E")
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SCAN TO OPEN APP", textStartX, 1234f, scanHeadingPaint)

        val scanSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B5BFCE")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val scanBody = "Point your Vivo / Android camera at this QR code to launch or download SunnyQuant 3D."
        val scanBodyLayout = StaticLayout.Builder
            .obtain(scanBody, 0, scanBody.length, scanSubPaint, 470)
            .setLineSpacing(6f, 1f)
            .setMaxLines(3)
            .build()
        canvas.save()
        canvas.translate(textStartX, 1256f)
        scanBodyLayout.draw(canvas)
        canvas.restore()

        val serialLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7D8799")
            textSize = 21f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText("LIFETIME FOUNDER KEY", textStartX, 1408f, serialLabelPaint)

        val serialValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(config.serialCode, textStartX, 1446f, serialValuePaint)

        bitmap
    }

    /**
     * Saves the digital birthday card PNG into Pictures/SunnyQuant using MediaStore (zero permissions on Android 10+).
     */
    suspend fun saveCardToGallery(
        context: Context,
        bitmap: Bitmap,
        recipientName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val safeName = recipientName.trim().lowercase().filter { it.isLetterOrDigit() }.ifBlank { "sunny" }
            val fileName = "SunnyQuant_Birthday_${safeName}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SunnyQuant")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create MediaStore entry"))

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Saved to Pictures/SunnyQuant/$fileName")
            } else {
                val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Result.success("Card exported — tap Share to save on older Android")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exports the digital birthday card PNG to app cache and opens the Android Share Sheet (WhatsApp, Vivo Share, etc.).
     */
    suspend fun shareCardImage(
        context: Context,
        bitmap: Bitmap,
        config: BirthdayCardConfig
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "sunnyquant_birthday_card.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Happy Birthday ${config.recipientName}! Scan the QR code on this card or open SunnyQuant 3D: ${config.effectiveQrPayload}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Digital Birthday Card & QR").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun loadPortraitBitmap(context: Context, sunnyPhotoPath: String?): Bitmap? {
        return try {
            if (!sunnyPhotoPath.isNullOrBlank() && File(sunnyPhotoPath).exists()) {
                BitmapFactory.decodeFile(sunnyPhotoPath)
            } else {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_sunny_portrait_placeholder_1797083424303)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createCenterCropShader(
        bitmap: Bitmap,
        centerX: Float,
        centerY: Float,
        radius: Float
    ): BitmapShader {
        val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val diameter = radius * 2f
        val scale = maxOf(diameter / bitmap.width.toFloat(), diameter / bitmap.height.toFloat())
        val dx = centerX - (bitmap.width * scale) / 2f
        val dy = centerY - (bitmap.height * scale) / 2f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        shader.setLocalMatrix(matrix)
        return shader
    }
}
