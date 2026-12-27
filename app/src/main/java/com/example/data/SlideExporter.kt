package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.slidePaletteFor
import java.io.File
import java.io.FileOutputStream

object SlideExporter {

    fun buildShareScript(deck: AdDeck): String = buildString {
        appendLine(deck.title.uppercase())
        appendLine("${deck.brandName} • ${deck.platformEnum.label} • ${deck.toneEnum.label}")
        if (deck.tagline.isNotBlank()) {
            appendLine("\"${deck.tagline}\"")
        }
        appendLine()
        deck.slides.forEachIndexed { index, slide ->
            appendLine("— SLIDE ${index + 1}/${deck.slides.size} [${slide.layoutEnum.label.uppercase()}] —")
            if (slide.kicker.isNotBlank()) appendLine(slide.kicker)
            appendLine(slide.headline)
            if (slide.subheadline.isNotBlank()) appendLine(slide.subheadline)
            slide.bullets.forEach { bullet -> appendLine("• $bullet") }
            if (slide.cta.isNotBlank()) appendLine("CTA: ${slide.cta}")
            if (slide.speakerNote.isNotBlank()) appendLine("Note: ${slide.speakerNote}")
            appendLine()
        }
    }.trim()

    fun shareTextScript(context: Context, deck: AdDeck) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, deck.title)
            putExtra(Intent.EXTRA_TEXT, buildShareScript(deck))
        }
        context.startActivity(Intent.createChooser(intent, "Share ad presentation script"))
    }

    fun shareSlideCard(
        context: Context,
        deck: AdDeck,
        slide: AdSlide,
        slideIndex: Int,
        visualBitmap: Bitmap? = null,
    ) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = slidePaletteFor(deck.themeId)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.background.toArgb() }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Accent bar & subtle decorative geometric block
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
        canvas.drawRect(0f, 0f, width.toFloat(), 18f, accentPaint)

        val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryAccent.copy(alpha = 0.14f).toArgb()
        }
        canvas.drawCircle(width - 110f, height - 120f, 220f, secondaryPaint)

        val displayFont = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
        val monoFont = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        val pad = 84f
        var cursorY = 92f

        // Header: Brand + Slide index
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted.toArgb()
            textSize = 28f
            typeface = monoFont
            letterSpacing = 0.08f
        }
        canvas.drawText(deck.brandName.uppercase(), pad, cursorY, monoPaint)
        val idxText = "%02d / %02d".format(slideIndex + 1, deck.slides.size)
        val idxWidth = monoPaint.measureText(idxText)
        canvas.drawText(idxText, width - pad - idxWidth, cursorY, monoPaint)
        cursorY += 54f

        // Optional generated hero image
        if (visualBitmap != null) {
            val imgHeight = 420f
            val rect = RectF(pad, cursorY, width - pad, cursorY + imgHeight)
            val path = android.graphics.Path().apply {
                addRoundRect(rect, 32f, 32f, android.graphics.Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
            val srcRect = centerCropRect(visualBitmap.width, visualBitmap.height, rect.width(), rect.height())
            canvas.drawBitmap(visualBitmap, srcRect, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            cursorY += imgHeight + 56f
        } else {
            cursorY += 40f
        }

        // Kicker pill
        if (slide.kicker.isNotBlank()) {
            val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                textSize = 26f
                typeface = monoFont
                letterSpacing = 0.1f
            }
            canvas.drawText(slide.kicker.uppercase(), pad, cursorY, kickerPaint)
            cursorY += 44f
        }

        // Headline
        val contentWidth = (width - pad * 2).toInt()
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onBackground.toArgb()
            textSize = if (visualBitmap != null) 70f else 88f
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val headlineLayout = StaticLayout.Builder.obtain(
            slide.headline,
            0,
            slide.headline.length,
            headlinePaint,
            contentWidth,
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.04f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(pad, cursorY)
        headlineLayout.draw(canvas)
        canvas.restore()
        cursorY += headlineLayout.height + 36f

        // Subheadline
        if (slide.subheadline.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.muted.toArgb()
                textSize = 36f
                typeface = bodyFont
            }
            val subLayout = StaticLayout.Builder.obtain(
                slide.subheadline,
                0,
                slide.subheadline.length,
                subPaint,
                contentWidth,
            ).setLineSpacing(4f, 1.2f)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(pad, cursorY)
            subLayout.draw(canvas)
            canvas.restore()
            cursorY += subLayout.height + 40f
        }

        // Bullets
        val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onBackground.toArgb()
            textSize = 31f
            typeface = bodyFont
        }
        slide.bullets.take(3).forEach { bullet ->
            canvas.drawCircle(pad + 12f, cursorY - 10f, 8f, accentPaint)
            canvas.drawText(bullet, pad + 38f, cursorY, bulletPaint)
            cursorY += 54f
        }

        // CTA Pill at bottom
        if (slide.cta.isNotBlank()) {
            val ctaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onAccent.toArgb()
                textSize = 32f
                typeface = Typeface.create(bodyFont, Typeface.BOLD)
            }
            val ctaW = ctaTextPaint.measureText(slide.cta) + 84f
            val ctaH = 92f
            val ctaTop = height - 180f
            val ctaRect = RectF(pad, ctaTop, pad + ctaW, ctaTop + ctaH)
            canvas.drawRoundRect(ctaRect, 46f, 46f, accentPaint)
            val textY = ctaRect.centerY() - (ctaTextPaint.descent() + ctaTextPaint.ascent()) / 2f
            canvas.drawText(slide.cta, ctaRect.left + 42f, textY, ctaTextPaint)
        }

        val dir = File(context.cacheDir, "slides").apply { mkdirs() }
        val file = File(dir, "addeck_slide_${slideIndex + 1}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${deck.brandName} — ${slide.headline}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share slide card"))
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
        val srcAspect = srcW.toFloat() / srcH.toFloat()
        val dstAspect = dstW / dstH
        return if (srcAspect > dstAspect) {
            val cropW = (srcH * dstAspect).toInt()
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / dstAspect).toInt()
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }
}
