package com.wandertheory.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wandertheory.app.model.AppSettings
import com.wandertheory.app.model.CloudAccountState
import com.wandertheory.app.model.FilterVisibilitySettings
import com.wandertheory.app.model.GroupOption
import com.wandertheory.app.model.SyncUiStatus
import com.wandertheory.app.ui.components.GlassCard
import com.wandertheory.app.ui.components.GlassChip
import com.wandertheory.app.ui.i18n.AppLanguage
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette
import com.wandertheory.app.ui.theme.ThemeMode

@Composable
fun SettingsDataScreen(
    settings: AppSettings,
    cloudAccount: CloudAccountState,
    syncStatus: SyncUiStatus,
    onLoginClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onExportCloudZip: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDefaultGroupChange: (GroupOption) -> Unit,
    onExportAllZip: () -> Unit,
    onImportBackupZip: () -> Unit,
    onImportSharedZip: () -> Unit,
    onReplayTutorial: () -> Unit,
    onReplaySplash: () -> Unit,
    onRestoreSamples: () -> Unit,
    onBackToPlans: () -> Unit,
    onCreateClick: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header (clean title without subtitle)
            Text(
                text = strings.settingsTitle,
                color = palette.onSurface,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            // Account / Login Card at top of Settings
            if (!cloudAccount.isLoggedIn) {
                GlassCard(
                    cornerRadius = 22.dp,
                    elevated = true,
                    onClick = onLoginClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.28f else 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.accountLoginTitle,
                                    color = palette.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.accountLoginDesc,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.primaryContainer)
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = strings.accountLoginButton,
                                color = palette.onPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                val statusColor = when (syncStatus) {
                    SyncUiStatus.SYNCED -> palette.emerald
                    SyncUiStatus.ERROR -> Color(0xFFEF5350)
                    SyncUiStatus.SYNCING -> palette.primary
                    SyncUiStatus.UNLOGGED -> palette.outline
                }
                val statusLabel = when (syncStatus) {
                    SyncUiStatus.SYNCED -> strings.syncStatusSynced
                    SyncUiStatus.ERROR -> strings.syncStatusError
                    SyncUiStatus.SYNCING -> strings.syncStatusSyncing
                    SyncUiStatus.UNLOGGED -> strings.syncStatusUnlogged
                }
                GlassCard(
                    cornerRadius = 22.dp,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(statusColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (syncStatus == SyncUiStatus.SYNCING) {
                                        CircularProgressIndicator(
                                            color = statusColor,
                                            strokeWidth = 2.4.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (syncStatus == SyncUiStatus.ERROR) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = statusColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = cloudAccount.email,
                                        color = palette.onSurface,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = statusLabel,
                                        color = statusColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassChip(
                                selected = true,
                                onClick = onSyncNowClick,
                                accentColor = palette.emerald,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.authSyncNow, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            GlassChip(
                                selected = false,
                                onClick = onLogoutClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = palette.error, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.authLogout, color = palette.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Appearance & Language
            SectionLabel(strings.appearanceSection)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Language row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconBadge(Icons.Rounded.Translate, palette.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(strings.languageTitle, color = palette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(strings.languageDesc, color = palette.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassChip(
                                selected = settings.language == AppLanguage.ZH,
                                onClick = { onLanguageChange(AppLanguage.ZH) }
                            ) {
                                Text("中文", color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            GlassChip(
                                selected = settings.language == AppLanguage.EN,
                                onClick = { onLanguageChange(AppLanguage.EN) }
                            ) {
                                Text("EN", color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Theme mode row (System / Dark / Light)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.Contrast, palette.tertiary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(strings.themeTitle, color = palette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(strings.themeDesc, color = palette.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeModeChip(
                                icon = Icons.Rounded.SettingsBrightness,
                                label = strings.themeSystem,
                                selected = settings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeChip(
                                icon = Icons.Rounded.DarkMode,
                                label = strings.themeDark,
                                selected = settings.themeMode == ThemeMode.DARK,
                                onClick = { onThemeModeChange(ThemeMode.DARK) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeChip(
                                icon = Icons.Rounded.LightMode,
                                label = strings.themeLight,
                                selected = settings.themeMode == ThemeMode.LIGHT,
                                onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section 2: Default Grouping
            SectionLabel(strings.homePrefsSection)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.ViewAgenda, palette.tertiary)
                        Spacer(Modifier.width(12.dp))
                        Text(strings.defaultGroupTitle, color = palette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassChip(
                            selected = settings.groupOption == GroupOption.BY_DURATION,
                            onClick = { onDefaultGroupChange(GroupOption.BY_DURATION) }
                        ) {
                            Text(strings.groupByTime, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassChip(
                            selected = settings.groupOption == GroupOption.BY_LOCATION,
                            onClick = { onDefaultGroupChange(GroupOption.BY_LOCATION) }
                        ) {
                            Text(strings.groupByLocation, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassChip(
                            selected = settings.groupOption == GroupOption.NONE,
                            onClick = { onDefaultGroupChange(GroupOption.NONE) }
                        ) {
                            Text(strings.groupNone, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Section 3: Data Management (Cloud + Local)
            SectionLabel(strings.dataSection)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (cloudAccount.isLoggedIn) {
                        ActionSettingRow(
                            icon = Icons.Rounded.CloudDownload,
                            tint = palette.emerald,
                            title = strings.exportCloudZipTitle,
                            subtitle = strings.exportCloudZipDesc,
                            trailingIcon = Icons.Rounded.Download,
                            onClick = onExportCloudZip
                        )
                    }
                    ActionSettingRow(
                        icon = Icons.Rounded.Archive,
                        tint = palette.primary,
                        title = strings.exportAllZipTitle,
                        subtitle = strings.exportAllZipDesc,
                        trailingIcon = Icons.Rounded.Download,
                        onClick = onExportAllZip
                    )
                    ActionSettingRow(
                        icon = Icons.Rounded.Unarchive,
                        tint = palette.emerald,
                        title = strings.importBackupZipTitle,
                        subtitle = strings.importBackupZipDesc,
                        trailingIcon = Icons.Rounded.UploadFile,
                        onClick = onImportBackupZip
                    )
                    ActionSettingRow(
                        icon = Icons.Rounded.FolderShared,
                        tint = palette.tertiary,
                        title = strings.importSharedPackageTitle,
                        subtitle = strings.importSharedPackageDesc,
                        trailingIcon = Icons.Rounded.ChevronRight,
                        onClick = onImportSharedZip
                    )
                }
            }

            // Section 4: Tutorial & Sample Plans
            SectionLabel(strings.guideSection)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ActionSettingRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        tint = palette.primary,
                        title = strings.replayTutorialTitle,
                        subtitle = strings.replayTutorialDesc,
                        trailingIcon = Icons.Rounded.ChevronRight,
                        onClick = onReplayTutorial
                    )
                    ActionSettingRow(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = palette.tertiary,
                        title = strings.replaySplashTitle,
                        subtitle = strings.replaySplashDesc,
                        trailingIcon = Icons.Rounded.ChevronRight,
                        onClick = onReplaySplash
                    )
                    ActionSettingRow(
                        icon = Icons.Rounded.Restore,
                        tint = palette.emerald,
                        title = strings.restoreSamplesTitle,
                        subtitle = strings.restoreSamplesDesc,
                        trailingIcon = Icons.Rounded.ChevronRight,
                        onClick = onRestoreSamples
                    )
                }
            }
        }

        // Minimalist Bottom Bar
        MinimalistBottomBar(
            activeTab = 1,
            onPlansClick = onBackToPlans,
            onCreateClick = onCreateClick,
            onSettingsClick = {},
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalWanderPalette.current
    Text(
        text = text,
        color = palette.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalWanderPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconBadge(icon, tint)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = palette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = palette.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = palette.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeModeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) {
        palette.primaryContainer.copy(alpha = if (palette.isDark) 0.28f else 0.16f)
    } else {
        palette.glassSurfaceElevated
    }
    val border = if (selected) palette.primary else palette.glassBorder

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.primary else palette.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (selected) palette.primary else palette.onSurface,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
