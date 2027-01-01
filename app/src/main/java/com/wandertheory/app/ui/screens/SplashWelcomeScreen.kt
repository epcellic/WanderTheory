package com.wandertheory.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wandertheory.app.ui.components.GlassCard
import com.wandertheory.app.ui.components.GlowingPrimaryButton
import com.wandertheory.app.ui.components.PlanImage
import com.wandertheory.app.ui.i18n.AppLanguage
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette

@Composable
fun SplashWelcomeScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onEnterHome: () -> Unit,
    onImportSharedZip: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed atmospheric horizon image from Stitch
        PlanImage(
            imageFileName = "splash_horizon.jpg",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            maxDimensionPx = 1400,
            modifier = Modifier.fillMaxSize()
        )

        // Luminous dark or light frosted gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = if (palette.isDark) {
                            arrayOf(
                                0.0f to Color(0xAA0E0D22),
                                0.42f to Color(0x700E0D22),
                                0.72f to Color(0xDF0E0D22),
                                1.0f to Color(0xFA090818)
                            )
                        } else {
                            arrayOf(
                                0.0f to Color(0x88F3F4FC),
                                0.38f to Color(0x55F3F4FC),
                                0.70f to Color(0xE8F3F4FC),
                                1.0f to Color(0xFAF3F4FC)
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Brand + Language switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(palette.primaryContainer.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isChinese) "溜达理论 · Wander Theory" else "Wander Theory · 溜达理论",
                        color = palette.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleLanguage)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.ZH) "中 / EN" else "EN / 中",
                        color = palette.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom hero content
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(520)) + slideInVertically(tween(520)) { it / 5 }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Badge pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.26f else 0.16f))
                            .border(1.dp, palette.primary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = strings.splashBadge,
                            color = palette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = strings.sloganPrimary,
                        color = palette.onSurface,
                        fontSize = 30.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = strings.sloganSecondary,
                        color = palette.onSurfaceVariant,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = strings.splashDesc,
                        color = palette.onSurfaceVariant,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )

                    Spacer(Modifier.height(18.dp))

                    // Feature highlight pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeatureMiniPill(
                            icon = Icons.Rounded.PhotoLibrary,
                            label = strings.splashPillPhotos,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureMiniPill(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = strings.splashPillBudget,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureMiniPill(
                            icon = Icons.Rounded.FolderZip,
                            label = strings.splashPillZip,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // Primary CTA
                    Box(modifier = Modifier.fillMaxWidth()) {
                        GlowingPrimaryButton(
                            text = strings.startMyPlans,
                            onClick = onEnterHome,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Secondary CTA: Import shared zip directly
                    GlassCard(
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                        onClick = onImportSharedZip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Unarchive,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.importSharedZip,
                                color = palette.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureMiniPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.tertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = palette.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
