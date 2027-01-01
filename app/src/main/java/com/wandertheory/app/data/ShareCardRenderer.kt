package com.wandertheory.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DetailMode
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.components.loadPlanBitmap
import com.wandertheory.app.ui.i18n.AppStrings
import java.io.File
import java.io.FileOutputStream

object ShareCardRenderer {

    fun renderShareCardBitmap(
        context: Context,
        plan: TravelPlan,
        strings: AppStrings,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val padding = 56f
        val innerWidth = width - padding * 2

        val highlightLines = buildHighlightLines(plan, strings)
        val hasCover = plan.imageFiles.isNotEmpty()
        val coverHeight = if (hasCover) 420f else 180f
        val highlightsHeight = (highlightLines.size * 76f).coerceAtLeast(100f)
        val totalHeight = (padding + 84f + coverHeight + 170f + 170f + 150f + highlightsHeight + 190f)
            .toInt()
            .coerceIn(1260, 2200)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Colors matching WanderGlass Dark or Daylight theme
        val bgTop = if (darkTheme) Color.parseColor("#181736") else Color.parseColor("#F5F6FF")
        val bgBottom = if (darkTheme) Color.parseColor("#0D0C21") else Color.parseColor("#E8EBFA")
        val glassFill = if (darkTheme) Color.parseColor("#CC1F1E3F") else Color.parseColor("#E6FFFFFF")
        val glassStroke = if (darkTheme) Color.parseColor("#885B5E94") else Color.parseColor("#CCD2D7F0")
        val textPrimary = if (darkTheme) Color.parseColor("#F1EFFF") else Color.parseColor("#171830")
        val textSecondary = if (darkTheme) Color.parseColor("#C6C5D5") else Color.parseColor("#5B5D7A")
        val accentPrimary = if (darkTheme) Color.parseColor("#BEC2FF") else Color.parseColor("#4951C2")
        val accentAmber = if (darkTheme) Color.parseColor("#FFB964") else Color.parseColor("#C97814")

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), totalHeight.toFloat(),
                bgTop, bgBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), totalHeight.toFloat(), bgPaint)

        // Ambient glow orbs
        val topGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.parseColor("#357D86F9") else Color.parseColor("#257D86F9")
        }
        canvas.drawCircle(width * 0.88f, 160f, 340f, topGlow)
        val bottomGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.parseColor("#24FFB964") else Color.parseColor("#22FFB964")
        }
        canvas.drawCircle(width * 0.14f, totalHeight - 160f, 300f, bottomGlow)

        // Outer glass card frame
        val frameRect = RectF(32f, 32f, width - 32f, totalHeight - 32f)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glassFill }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = glassStroke
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, framePaint)
        canvas.drawRoundRect(frameRect, 48f, 48f, strokePaint)

        var y = 96f

        // Header badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentPrimary
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("✦  ${strings.shareCardBadge}", padding + 12f, y, badgePaint)

        // Duration pill on top-right
        val durationText = plan.durationText.ifBlank { strings.bucketLabel(plan.durationBucket) }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentAmber
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val durW = pillTextPaint.measureText(durationText)
        val pillRect = RectF(width - padding - durW - 56f, y - 36f, width - padding - 12f, y + 14f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.parseColor("#33FFB964") else Color.parseColor("#22C97814")
        }
        canvas.drawRoundRect(pillRect, 99f, 99f, pillBg)
        canvas.drawText(durationText, pillRect.left + 22f, y - 2f, pillTextPaint)

        y += 38f

        // Cover image or gradient banner
        val coverRect = RectF(padding + 8f, y, width - padding - 8f, y + coverHeight)
        val coverPath = Path().apply { addRoundRect(coverRect, 36f, 36f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(coverPath)
        val coverBitmap = plan.imageFiles.firstOrNull()?.let { loadPlanBitmap(context.filesDir, it, 1200) }
        if (coverBitmap != null) {
            val srcRect = centerCropRect(coverBitmap.width, coverBitmap.height, coverRect.width(), coverRect.height())
            canvas.drawBitmap(coverBitmap, srcRect, coverRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, coverRect.top + coverHeight * 0.45f, 0f, coverRect.bottom,
                    Color.TRANSPARENT, Color.parseColor("#CC0E0D22"), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(coverRect, scrim)
        } else {
            val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    coverRect.left, coverRect.top, coverRect.right, coverRect.bottom,
                    Color.parseColor("#4B53C8"), Color.parseColor("#232248"), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(coverRect, fallback)
        }

        // Title & destination overlaid on cover bottom
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val destPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E0FF")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(ellipsize(plan.title.ifBlank { strings.appTitle }, titlePaint, innerWidth - 64f), coverRect.left + 28f, coverRect.bottom - 72f, titlePaint)
        val destLine = plan.destination.ifBlank { strings.otherDestination }
        canvas.drawText("📍 $destLine", coverRect.left + 28f, coverRect.bottom - 26f, destPaint)
        canvas.restore()

        y += coverHeight + 36f

        // Two-column summary: Planned Date & Total Budget
        val halfGap = 20f
        val tileW = (innerWidth - 16f - halfGap) / 2f
        val leftTile = RectF(padding + 8f, y, padding + 8f + tileW, y + 132f)
        val rightTile = RectF(leftTile.right + halfGap, y, width - padding - 8f, y + 132f)
        drawGlassTile(canvas, leftTile, darkTheme)
        drawGlassTile(canvas, rightTile, darkTheme)

        val tileLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 26f
        }
        val tileValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val budgetValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentAmber
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(strings.plannedDateLabel, leftTile.left + 24f, leftTile.top + 44f, tileLabelPaint)
        canvas.drawText(
            ellipsize(plan.plannedDate.formatCompact(strings), tileValPaint, tileW - 44f),
            leftTile.left + 24f,
            leftTile.top + 98f,
            tileValPaint
        )

        canvas.drawText(strings.totalBudgetLabel, rightTile.left + 24f, rightTile.top + 44f, tileLabelPaint)
        canvas.drawText(
            BudgetBreakdown.formatAmount(plan.budget.total),
            rightTile.left + 24f,
            rightTile.top + 100f,
            budgetValPaint
        )

        y += 156f

        // 4-item budget breakdown strip
        val budgetItems = listOf(
            strings.budgetTransport to plan.budget.transport,
            strings.budgetDining to plan.budget.dining,
            strings.budgetTickets to plan.budget.tickets,
            strings.budgetOther to plan.budget.other
        )
        val subGap = 14f
        val subW = (innerWidth - 16f - subGap * 3) / 4f
        val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textSecondary; textSize = 24f }
        val subValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        budgetItems.forEachIndexed { idx, (label, value) ->
            val left = padding + 8f + idx * (subW + subGap)
            val rect = RectF(left, y, left + subW, y + 110f)
            drawGlassTile(canvas, rect, darkTheme, radius = 22f)
            canvas.drawText(label, rect.left + 16f, rect.top + 40f, subLabelPaint)
            canvas.drawText(
                ellipsize(BudgetBreakdown.formatAmount(value), subValPaint, subW - 28f),
                rect.left + 16f,
                rect.top + 84f,
                subValPaint
            )
        }

        y += 144f

        // Itinerary highlights box
        val hlBoxBottom = (y + highlightsHeight + 28f).coerceAtMost(totalHeight - 165f)
        val hlRect = RectF(padding + 8f, y, width - padding - 8f, hlBoxBottom)
        drawGlassTile(canvas, hlRect, darkTheme, radius = 28f)

        var lineY = hlRect.top + 52f
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentPrimary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val contentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 28f
        }
        highlightLines.forEach { (tag, text) ->
            if (lineY > hlRect.bottom - 24f) return@forEach
            if (tag.isNotBlank()) {
                canvas.drawText("[$tag]", hlRect.left + 26f, lineY, tagPaint)
                val tagW = tagPaint.measureText("[$tag]  ")
                canvas.drawText(
                    ellipsize(text, contentPaint, hlRect.width() - 56f - tagW),
                    hlRect.left + 26f + tagW,
                    lineY,
                    contentPaint
                )
            } else {
                canvas.drawText(
                    ellipsize(text, contentPaint, hlRect.width() - 52f),
                    hlRect.left + 26f,
                    lineY,
                    contentPaint
                )
            }
            lineY += 64f
        }

        // Footer poetic slogan
        val footerY = totalHeight - 78f
        val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentPrimary
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("“${strings.sloganPrimary}”", padding + 14f, footerY, sloganPaint)
        canvas.drawText("Wander Theory · 溜达理论", width - padding - 14f, footerY, brandPaint)

        return bitmap
    }

    private fun buildHighlightLines(plan: TravelPlan, strings: AppStrings): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        if (plan.detailMode == DetailMode.STRUCTURED && plan.structuredBlocks.isNotEmpty()) {
            plan.structuredBlocks.take(6).forEach { block ->
                val text = block.content.trim()
                if (text.isNotEmpty()) {
                    list.add(block.displayTag(strings) to text)
                }
            }
        }
        if (list.isEmpty() && plan.freeTextDetail.isNotBlank()) {
            plan.freeTextDetail.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(6).forEach { line ->
                list.add("" to line)
            }
        }
        if (list.isEmpty()) {
            list.add("" to strings.sloganPrimary)
        }
        return list
    }

    private fun drawGlassTile(canvas: Canvas, rect: RectF, darkTheme: Boolean, radius: Float = 26f) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.parseColor("#B029284E") else Color.parseColor("#D9F1F3FF")
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = if (darkTheme) Color.parseColor("#66686AA8") else Color.parseColor("#AAC8CCEB")
        }
        canvas.drawRoundRect(rect, radius, radius, fill)
        canvas.drawRoundRect(rect, radius, radius, border)
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        val dstRatio = dstW / dstH
        return if (srcRatio > dstRatio) {
            val cropW = (srcH * dstRatio).toInt()
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / dstRatio).toInt()
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Boolean {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WanderTheory")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
        val dir = File(context.cacheDir, "shared_cards").apply { if (!exists()) mkdirs() }
        val file = File(dir, "wander_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareSinglePlanZip(context: Context, imagesDir: File, plan: TravelPlan) {
        val dir = File(context.cacheDir, "shared_zips").apply { if (!exists()) mkdirs() }
        val safeTitle = plan.title.replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]"), "_").ifBlank { "plan" }
        val file = File(dir, "WanderTheory_${safeTitle}.zip")
        FileOutputStream(file).use { fos ->
            ZipArchiveManager.exportPlansToZip(imagesDir, listOf(plan), fos, archiveType = "shared_plan")
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, plan.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, plan.title))
    }
}
