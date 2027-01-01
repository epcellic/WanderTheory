package com.wandertheory.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.scale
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
    val bgTop by animateColorAsState(palette.background, tween(320), label = "bgTop")
    val bgBottom by animateColorAsState(palette.backgroundDeep, tween(320), label = "bgBottom")

    // Subtle slow breathing ambient nebula drift
    val infinite = rememberInfiniteTransition(label = "ambient")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(bgTop, bgBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenter = Offset(size.width * (0.82f + 0.06f * drift), size.height * (0.07f + 0.03f * drift))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowTop, Color.Transparent),
                    center = topCenter,
                    radius = size.width * 0.84f
                ),
                center = topCenter,
                radius = size.width * 0.84f
            )
            val bottomCenter = Offset(size.width * (0.14f - 0.05f * drift), size.height * (0.88f - 0.03f * drift))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowBottom, Color.Transparent),
                    center = bottomCenter,
                    radius = size.width * 0.74f
                ),
                center = bottomCenter,
                radius = size.width * 0.74f
            )
        }
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalWanderPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val bgColor by animateColorAsState(
        targetValue = if (elevated) palette.glassSurfaceElevated else palette.glassSurface,
        animationSpec = tween(220),
        label = "cardBg"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteractive = onClick != null || onLongClick != null
    val pressScale by animateFloatAsState(
        targetValue = if (isInteractive && isPressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardPress"
    )

    // Animated pulsing spotlight glow when highlighted during tutorial
    val infinite = rememberInfiniteTransition(label = "highlightPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                palette.primary.copy(alpha = pulse),
                palette.primaryContainer,
                palette.tertiary.copy(alpha = 0.5f + 0.5f * pulse)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(palette.glassSpecularTop, palette.glassBorder)
        )
    }
    val borderWidth = if (highlighted) (1.6f + 0.8f * pulse).dp else 1.dp

    Box(
        modifier = modifier
            .scale(pressScale)
            .clip(shape)
            .background(bgColor)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = palette.glassSpecularTop,
                    start = Offset(cornerRadius.toPx() * 0.6f, 1f),
                    end = Offset(size.width - cornerRadius.toPx() * 0.6f, 1f),
                    strokeWidth = 1.5f
                )
            }
            .let { base ->
                if (onLongClick != null) {
                    base.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick
                    )
                } else if (onClick != null) {
                    base.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else base
            }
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
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) activeAccent.copy(alpha = 0.28f) else activeAccent.copy(alpha = 0.16f)
        } else {
            palette.glassSurface
        },
        animationSpec = tween(180),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) palette.primary else activeAccent
        } else {
            palette.glassBorder
        },
        animationSpec = tween(180),
        label = "chipBorder"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "chipScale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(palette.primaryContainer, palette.primary)
                )
            )
            .border(1.dp, palette.glassSpecularTop, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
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
