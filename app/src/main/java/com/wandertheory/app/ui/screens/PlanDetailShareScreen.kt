package com.wandertheory.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DetailMode
import com.wandertheory.app.model.ItineraryTag
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.components.GlassCard
import com.wandertheory.app.ui.components.GlowingPrimaryButton
import com.wandertheory.app.ui.components.PlanImage
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette

@Composable
fun PlanDetailShareScreen(
    plan: TravelPlan,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleVisited: () -> Unit,
    onDelete: () -> Unit,
    onSaveShareCard: () -> Unit,
    onShareCardImage: () -> Unit,
    onExportShareZip: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewPhotoFile by remember { mutableStateOf<String?>(null) }
    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(plan.id) { cardVisible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = palette.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = plan.title.ifBlank { strings.detailTitle },
                    color = palette.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (plan.isVisited) palette.emerald.copy(alpha = 0.24f) else palette.glassSurface)
                        .border(
                            1.dp,
                            if (plan.isVisited) palette.emerald else palette.glassBorder,
                            CircleShape
                        )
                        .clickable(onClick = onToggleVisited),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (plan.isVisited) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                        contentDescription = if (plan.isVisited) strings.restoreFromVisited else strings.moveToVisited,
                        tint = if (plan.isVisited) palette.emerald else palette.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editPlanTitle,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable { showDeleteConfirm = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = palette.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Crafted WanderGlass Share Card Preview (animated spring entrance!)
            AnimatedVisibility(
                visible = cardVisible,
                enter = fadeIn(tween(320)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + slideInVertically(tween(300)) { it / 10 }
            ) {
            GlassCard(
                cornerRadius = 26.dp,
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Card Header Badge + Duration Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.shareCardBadge,
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.tertiary.copy(alpha = 0.18f))
                                .border(1.dp, palette.tertiary.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = plan.durationText.ifBlank { strings.bucketLabel(plan.durationBucket) },
                                color = palette.tertiary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Cover Hero Image
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = plan.imageFiles.isNotEmpty()) {
                                previewPhotoFile = plan.imageFiles.firstOrNull()
                            }
                    ) {
                        PlanImage(
                            imageFileName = plan.imageFiles.firstOrNull(),
                            contentDescription = plan.title,
                            modifier = Modifier.fillMaxSize(),
                            maxDimensionPx = 1000
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.35f to Color.Transparent,
                                        1.0f to Color(0xCC0E0D22)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = plan.title,
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFBEC2FF),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = plan.destination.ifBlank { strings.otherDestination },
                                    color = Color(0xFFE0E0FF),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // Multi-photo gallery strip if > 1 image
                    if (plan.imageFiles.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${plan.imageFiles.size} ${strings.photoGalleryCount}",
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                plan.imageFiles.forEach { file ->
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                                            .clickable { previewPhotoFile = file }
                                    ) {
                                        PlanImage(
                                            imageFileName = file,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            maxDimensionPx = 400
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Date & Total Budget Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatBox(
                            label = strings.plannedDateLabel,
                            value = plan.plannedDate.formatCompact(strings),
                            valueColor = palette.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatBox(
                            label = strings.totalBudgetLabel,
                            value = BudgetBreakdown.formatAmount(plan.budget.total),
                            valueColor = palette.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 4-Item Budget Breakdown Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniBudgetTile(strings.budgetTransport, plan.budget.transport, Modifier.weight(1f))
                        MiniBudgetTile(strings.budgetDining, plan.budget.dining, Modifier.weight(1f))
                        MiniBudgetTile(strings.budgetTickets, plan.budget.tickets, Modifier.weight(1f))
                        MiniBudgetTile(strings.budgetOther, plan.budget.other, Modifier.weight(1f))
                    }

                    // Itinerary Highlights
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.glassSurface)
                            .border(1.dp, palette.glassBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (plan.detailMode == DetailMode.STRUCTURED && plan.structuredBlocks.isNotEmpty()) {
                            plan.structuredBlocks.forEach { block ->
                                val tagColor = when (block.tag) {
                                    ItineraryTag.TRANSPORT -> palette.primary
                                    ItineraryTag.DESTINATION -> palette.tertiary
                                    ItineraryTag.DINING -> palette.emerald
                                    ItineraryTag.CUSTOM -> palette.secondary
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tagColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = block.displayTag(strings),
                                            color = tagColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = block.content,
                                        color = palette.onSurface,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else if (plan.freeTextDetail.isNotBlank()) {
                            Text(
                                text = plan.freeTextDetail,
                                color = palette.onSurface,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        } else {
                            Text(
                                text = strings.sloganPrimary,
                                color = palette.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Footer slogan + QR icon emblem
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.sloganPrimary,
                                color = palette.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Wander Theory · 溜达理论",
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.glassSurface)
                                .border(1.dp, palette.glassBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Share & Export Action Buttons
            }
            AnimatedVisibility(
                visible = cardVisible,
                enter = fadeIn(tween(380, delayMillis = 90)) + slideInVertically(tween(340, delayMillis = 90)) { it / 4 }
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlowingPrimaryButton(
                text = strings.saveShareCard,
                onClick = onSaveShareCard,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = onShareCardImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.shareCardImage,
                            color = palette.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                GlassCard(
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = onExportShareZip,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = palette.tertiary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.exportShareZip,
                            color = palette.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Move into / Restore from "已去过" full-width frosted button
            GlassCard(
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = onToggleVisited,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (plan.isVisited) Icons.Rounded.Undo else Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = palette.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (plan.isVisited) strings.restoreFromVisited else strings.moveToVisited,
                        color = palette.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            }
            }
        }
    }

    // Delete confirm dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.glassSurfaceStrong,
            titleContentColor = palette.onSurface,
            textContentColor = palette.onSurfaceVariant,
            title = { Text(strings.deletePlanConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deletePlanConfirmDesc) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text(strings.delete, color = palette.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel, color = palette.onSurfaceVariant)
                }
            }
        )
    }

    // Fullscreen photo lightbox
    val photoToView = previewPhotoFile
    if (photoToView != null) {
        Dialog(
            onDismissRequest = { previewPhotoFile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE090818))
                    .clickable { previewPhotoFile = null },
                contentAlignment = Alignment.Center
            ) {
                PlanImage(
                    imageFileName = photoToView,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    maxDimensionPx = 1600,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA1E1D3B))
                        .clickable { previewPhotoFile = null },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, color = palette.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniBudgetTile(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = palette.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = BudgetBreakdown.formatAmount(amount),
            color = palette.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
