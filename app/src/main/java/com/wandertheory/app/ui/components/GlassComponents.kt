package com.wandertheory.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wandertheory.app.ui.theme.LocalWanderPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalWanderPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.background, palette.backgroundDeep)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowTop, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.82f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.width * 0.82f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowBottom, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.88f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.88f),
                radius = size.width * 0.72f
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalWanderPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val bgColor = if (elevated) palette.glassSurfaceElevated else palette.glassSurface
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(palette.primary, palette.primaryContainer, palette.tertiary.copy(alpha = 0.65f))
        )
    } else {
        Brush.verticalGradient(
            listOf(palette.glassSpecularTop, palette.glassBorder)
        )
    }
    val borderWidth = if (highlighted) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .drawWithContent {
                drawContent()
                // Subtle luminous top specular rim
                drawLine(
                    color = palette.glassSpecularTop,
                    start = Offset(cornerRadius.toPx() * 0.6f, 1f),
                    end = Offset(size.width - cornerRadius.toPx() * 0.6f, 1f),
                    strokeWidth = 1.5f
                )
            }
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalWanderPalette.current
    val activeAccent = accentColor ?: palette.primaryContainer
    val shape = RoundedCornerShape(999.dp)
    val bgColor = if (selected) {
        if (palette.isDark) activeAccent.copy(alpha = 0.28f) else activeAccent.copy(alpha = 0.16f)
    } else {
        palette.glassSurface
    }
    val borderColor = if (selected) {
        if (palette.isDark) palette.primary else activeAccent
    } else {
        palette.glassBorder
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun GlowingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val palette = LocalWanderPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(palette.primaryContainer, palette.primary)
                )
            )
            .border(1.dp, palette.glassSpecularTop, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Text(
            text = text,
            color = palette.onPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        if (trailingIcon != null) {
            trailingIcon()
        }
    }
}

@Composable
fun PlanImage(
    imageFileName: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimensionPx: Int = 900
) {
    val context = LocalContext.current
    val palette = LocalWanderPalette.current
    var bitmap by remember(imageFileName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(imageFileName) {
        bitmap = if (imageFileName.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                loadPlanBitmap(context.filesDir, imageFileName, maxDimensionPx)?.asImageBitmap()
            }
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        palette.primaryContainer.copy(alpha = 0.25f),
                        palette.tertiary.copy(alpha = 0.18f)
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Landscape,
                contentDescription = contentDescription,
                tint = palette.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

fun loadPlanBitmap(filesDir: File, fileName: String, maxDim: Int = 900): android.graphics.Bitmap? {
    val file = File(File(filesDir, "plan_images"), fileName)
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null
        var sample = 1
        while (rawW / sample > maxDim * 2 || rawH / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (_: Exception) {
        null
    }
}
