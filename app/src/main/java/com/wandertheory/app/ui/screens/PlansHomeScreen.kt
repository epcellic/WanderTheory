package com.wandertheory.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wandertheory.app.model.AppSettings
import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DurationBucket
import com.wandertheory.app.model.FilterVisibilitySettings
import com.wandertheory.app.model.GroupOption
import com.wandertheory.app.model.SortOption
import com.wandertheory.app.model.SyncUiStatus
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.components.GlassCard
import com.wandertheory.app.ui.components.GlassChip
import com.wandertheory.app.ui.components.GlowingPrimaryButton
import com.wandertheory.app.ui.components.PlanImage
import com.wandertheory.app.ui.i18n.AppStrings
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette
import kotlin.math.roundToInt

@Composable
fun PlansHomeScreen(
    plans: List<TravelPlan>,
    settings: AppSettings,
    syncStatus: SyncUiStatus,
    tutorialStep: Int?, // null = off, 0..4 = active step
    onSyncClick: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onGroupChange: (GroupOption) -> Unit,
    onFilterVisibilityChange: (FilterVisibilitySettings) -> Unit,
    onPlanClick: (TravelPlan) -> Unit,
    onDeletePlans: (Set<String>) -> Unit,
    onSetPlansVisited: (Set<String>, Boolean) -> Unit,
    onClearSamplePlans: () -> Unit,
    onCreateClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onTutorialNext: () -> Unit,
    onTutorialSkip: () -> Unit,
    onTutorialDemoPreviewPlan: (TravelPlan) -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    var selectedDurationFilter by remember { mutableStateOf<DurationBucket?>(null) }
    var isFilterDropdownOpen by remember { mutableStateOf(false) }
    var selectedPlanIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var isVisitedExpanded by remember { mutableStateOf(false) }
    val isSelectionMode = selectedPlanIds.isNotEmpty()

    BackHandler(enabled = isSelectionMode) {
        selectedPlanIds = emptySet()
    }

    val activePlans = remember(plans) { plans.filterNot { it.isVisited } }
    val visitedPlans = remember(plans, settings.sortOption) {
        val v = plans.filter { it.isVisited }
        when (settings.sortOption) {
            SortOption.BY_DATE -> v.sortedBy { it.plannedDate.sortKey() }
            SortOption.BY_NAME -> v.sortedBy { it.title.lowercase() }
        }
    }

    val filteredPlans = remember(activePlans, selectedDurationFilter, settings.sortOption) {
        val base = if (selectedDurationFilter == null) {
            activePlans
        } else {
            activePlans.filter { it.durationBucket == selectedDurationFilter }
        }
        when (settings.sortOption) {
            SortOption.BY_DATE -> base.sortedBy { it.plannedDate.sortKey() }
            SortOption.BY_NAME -> base.sortedBy { it.title.lowercase() }
        }
    }

    val groupedSections: List<Pair<String, List<TravelPlan>>> = remember(
        filteredPlans,
        settings.groupOption,
        strings
    ) {
        when (settings.groupOption) {
            GroupOption.BY_DURATION -> {
                DurationBucket.entries.mapNotNull { bucket ->
                    val items = filteredPlans.filter { it.durationBucket == bucket }
                    if (items.isEmpty()) null else strings.bucketLabel(bucket) to items
                }
            }
            GroupOption.BY_LOCATION -> {
                filteredPlans
                    .groupBy { it.destination.trim().ifBlank { strings.otherDestination } }
                    .entries
                    .sortedBy { it.key }
                    .map { it.key to it.value }
            }
            GroupOption.NONE -> {
                if (filteredPlans.isEmpty()) emptyList()
                else listOf(strings.allPlansGroup to filteredPlans)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Minimalist top header (morphs smoothly into Multi-Select bar when long-pressed)
            item(key = "home_header") {
                AnimatedContent(
                    targetState = isSelectionMode,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { -it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 4 })
                    },
                    label = "headerMode"
                ) { selecting ->
                    if (selecting) {
                        val allVisibleIds = buildSet {
                            filteredPlans.forEach { add(it.id) }
                            if (isVisitedExpanded) visitedPlans.forEach { add(it.id) }
                        }
                        val allSelected = allVisibleIds.isNotEmpty() && selectedPlanIds.containsAll(allVisibleIds)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(palette.glassSurface)
                                        .border(1.dp, palette.glassBorder, CircleShape)
                                        .clickable { selectedPlanIds = emptySet() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.cancel,
                                        tint = palette.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = String.format(strings.selectedCountFormat, selectedPlanIds.size),
                                    color = palette.onSurface,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            GlassChip(
                                selected = allSelected,
                                onClick = {
                                    selectedPlanIds = if (allSelected) emptySet() else allVisibleIds
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (allSelected) strings.deselectAll else strings.selectAll,
                                    color = palette.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.homeHeading,
                                color = palette.onSurface,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Sync Status Button (Green=Synced, Red=Offline/Error, Spinner=Syncing)
                                HomeSyncStatusButton(
                                    status = syncStatus,
                                    onClick = onSyncClick
                                )

                                val filterHighlighted = isFilterDropdownOpen || selectedDurationFilter != null || tutorialStep == 0
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (filterHighlighted) {
                                                palette.primaryContainer.copy(alpha = if (palette.isDark) 0.30f else 0.16f)
                                            } else {
                                                palette.glassSurface
                                            }
                                        )
                                        .border(
                                            width = if (tutorialStep == 0) 1.6.dp else 1.dp,
                                            color = if (filterHighlighted) palette.primary else palette.glassBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { isFilterDropdownOpen = !isFilterDropdownOpen },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = strings.filterCustomize,
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Minimalist 3-row dropdown panel toggled by top-right button
            item(key = "filter_bar") {
                AnimatedVisibility(
                    visible = isFilterDropdownOpen && !isSelectionMode,
                    enter = fadeIn(tween(220)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
                ) {
                    GlassCard(
                        cornerRadius = 20.dp,
                        elevated = true,
                        highlighted = tutorialStep == 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Row 1: Sort (By Time / By Name)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.filterRowSort,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                GlassChip(
                                    selected = settings.sortOption == SortOption.BY_DATE,
                                    onClick = { onSortChange(SortOption.BY_DATE) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        strings.sortByTime,
                                        color = palette.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                GlassChip(
                                    selected = settings.sortOption == SortOption.BY_NAME,
                                    onClick = { onSortChange(SortOption.BY_NAME) }
                                ) {
                                    Icon(
                                        Icons.Rounded.SortByAlpha,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        strings.sortByName,
                                        color = palette.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Row 2: Group (By Duration / By Location / Flat)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.filterRowGroup,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                GlassChip(
                                    selected = settings.groupOption == GroupOption.BY_DURATION,
                                    onClick = { onGroupChange(GroupOption.BY_DURATION) },
                                    accentColor = palette.tertiary
                                ) {
                                    Icon(
                                        Icons.Rounded.Timelapse,
                                        contentDescription = null,
                                        tint = palette.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        strings.groupByTime,
                                        color = palette.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                GlassChip(
                                    selected = settings.groupOption == GroupOption.BY_LOCATION,
                                    onClick = { onGroupChange(GroupOption.BY_LOCATION) },
                                    accentColor = palette.tertiary
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = palette.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        strings.groupByLocation,
                                        color = palette.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                GlassChip(
                                    selected = settings.groupOption == GroupOption.NONE,
                                    onClick = { onGroupChange(GroupOption.NONE) },
                                    accentColor = palette.tertiary
                                ) {
                                    Icon(
                                        Icons.Rounded.ViewAgenda,
                                        contentDescription = null,
                                        tint = palette.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        strings.groupNone,
                                        color = palette.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Row 3: Duration Filter & Others
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.filterRowDuration,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                GlassChip(
                                    selected = selectedDurationFilter == null,
                                    onClick = { selectedDurationFilter = null }
                                ) {
                                    Text(
                                        strings.allDurations,
                                        color = palette.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                DurationBucket.entries.forEach { bucket ->
                                    GlassChip(
                                        selected = selectedDurationFilter == bucket,
                                        onClick = {
                                            selectedDurationFilter =
                                                if (selectedDurationFilter == bucket) null else bucket
                                        }
                                    ) {
                                        Text(
                                            strings.bucketLabel(bucket),
                                            color = palette.onSurface,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (groupedSections.isEmpty()) {
                item(key = "empty_state") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(top = 24.dp),
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = strings.emptyPlansTitle,
                                color = palette.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.emptyPlansDesc,
                                color = palette.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                groupedSections.forEach { (sectionTitle, sectionPlans) ->
                    item(key = "header_$sectionTitle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = tween(220),
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                                .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sectionTitle,
                                color = palette.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.glassSurface)
                                    .border(1.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${sectionPlans.size} ${strings.itemCountUnit}",
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    items(sectionPlans, key = { it.id }) { plan ->
                        val isSpotlightCard = (tutorialStep == 1 &&
                            (plan.id == "sample-kyoto-autumn" || plan == filteredPlans.firstOrNull())) ||
                            tutorialStep == 2
                        val isSelected = plan.id in selectedPlanIds
                        PlanListCard(
                            plan = plan,
                            strings = strings,
                            highlighted = isSpotlightCard || isSelected,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedPlanIds = if (isSelected) {
                                        selectedPlanIds - plan.id
                                    } else {
                                        selectedPlanIds + plan.id
                                    }
                                } else {
                                    onPlanClick(plan)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedPlanIds = if (isSelected) {
                                    selectedPlanIds - plan.id
                                } else {
                                    selectedPlanIds + plan.id
                                }
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(260),
                                fadeOutSpec = tween(180),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        )
                    }
                }
            }

            // Collapsible "已去过" (Visited) Storage Drawer at the bottom of Home
            if (visitedPlans.isNotEmpty()) {
                item(key = "visited_drawer_header") {
                    val chevronAngle by animateFloatAsState(
                        targetValue = if (isVisitedExpanded) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "visitedChevron"
                    )
                    GlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { isVisitedExpanded = !isVisitedExpanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.outline.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = strings.visitedSectionTitle,
                                            color = palette.onSurface,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.outline.copy(alpha = 0.22f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${visitedPlans.size} ${strings.itemCountUnit}",
                                                color = palette.onSurfaceVariant,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isVisitedExpanded) {
                                            strings.visitedDrawerHintExpanded
                                        } else {
                                            strings.visitedDrawerHintCollapsed
                                        },
                                        color = palette.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronAngle)
                            )
                        }
                    }
                }

                if (isVisitedExpanded) {
                    items(visitedPlans, key = { "visited_${it.id}" }) { plan ->
                        val isSelected = plan.id in selectedPlanIds
                        PlanListCard(
                            plan = plan,
                            strings = strings,
                            highlighted = isSelected,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedPlanIds = if (isSelected) {
                                        selectedPlanIds - plan.id
                                    } else {
                                        selectedPlanIds + plan.id
                                    }
                                } else {
                                    onPlanClick(plan)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedPlanIds = if (isSelected) {
                                    selectedPlanIds - plan.id
                                } else {
                                    selectedPlanIds + plan.id
                                }
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(240),
                                fadeOutSpec = tween(180),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        )
                    }
                }
            }
        }

        // Floating Bottom Bar: morphs smoothly into Multi-Select Delete Bar when selecting
        AnimatedContent(
            targetState = isSelectionMode,
            transitionSpec = {
                (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(220))) togetherWith
                    (slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(150)))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            label = "bottomBarMode"
        ) { selecting ->
            if (selecting) {
                val selectedPlans = plans.filter { it.id in selectedPlanIds }
                val allSelectedAreVisited = selectedPlans.isNotEmpty() && selectedPlans.all { it.isVisited }
                MultiSelectActionBar(
                    selectedCount = selectedPlanIds.size,
                    allSelectedAreVisited = allSelectedAreVisited,
                    onToggleVisited = {
                        val ids = selectedPlanIds
                        selectedPlanIds = emptySet()
                        onSetPlansVisited(ids, !allSelectedAreVisited)
                    },
                    onDeleteClick = { showBatchDeleteConfirm = true }
                )
            } else {
                MinimalistBottomBar(
                    activeTab = 0,
                    highlightCreate = tutorialStep == 3,
                    highlightSettings = tutorialStep == 4,
                    onPlansClick = {},
                    onCreateClick = onCreateClick,
                    onSettingsClick = onOpenSettings
                )
            }
        }

        // Animated Opaque Interactive Tutorial Overlay (all 4 steps animated!)
        AnimatedVisibility(
            visible = tutorialStep != null && !isSelectionMode,
            enter = fadeIn(tween(260)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        ) {
            val activeStep = tutorialStep ?: 0
            val sampleForPreview = plans.firstOrNull { it.id == "sample-kyoto-autumn" } ?: plans.firstOrNull()
            InteractiveTutorialCard(
                step = activeStep,
                onActionClick = {
                    when (activeStep) {
                        0 -> {
                            isFilterDropdownOpen = true
                            val nextGroup = if (settings.groupOption == GroupOption.BY_DURATION) {
                                GroupOption.BY_LOCATION
                            } else {
                                GroupOption.BY_DURATION
                            }
                            onGroupChange(nextGroup)
                            onTutorialNext()
                        }
                        1 -> {
                            if (sampleForPreview != null) {
                                onTutorialDemoPreviewPlan(sampleForPreview)
                            } else {
                                onTutorialNext()
                            }
                        }
                        2 -> {
                            onClearSamplePlans()
                            onTutorialNext()
                        }
                        else -> onTutorialNext()
                    }
                },
                onNext = onTutorialNext,
                onSkip = onTutorialSkip
            )
        }
    }

    if (showBatchDeleteConfirm && selectedPlanIds.isNotEmpty()) {
        val count = selectedPlanIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = if (palette.isDark) Color(0xFF171633) else Color.White,
            titleContentColor = palette.onSurface,
            textContentColor = palette.onSurfaceVariant,
            title = {
                Text(
                    text = String.format(strings.batchDeleteConfirmTitle, count),
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text(strings.batchDeleteConfirmDesc) },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = selectedPlanIds
                    showBatchDeleteConfirm = false
                    selectedPlanIds = emptySet()
                    onDeletePlans(toDelete)
                }) {
                    Text(strings.delete, color = palette.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(strings.cancel, color = palette.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun HomeSyncStatusButton(
    status: SyncUiStatus,
    onClick: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current

    val accentColor by animateColorAsState(
        targetValue = when (status) {
            SyncUiStatus.SYNCED -> Color(0xFF2E9E7B)   // Green: synced
            SyncUiStatus.ERROR -> Color(0xFFEF5350)    // Red: offline / failed / unreachable
            SyncUiStatus.SYNCING -> palette.primary    // Spinner: syncing
            SyncUiStatus.UNLOGGED -> palette.outline   // Muted: not logged in
        },
        animationSpec = tween(220),
        label = "syncStatusColor"
    )
    val bgColor = when (status) {
        SyncUiStatus.SYNCED -> Color(0xFF2E9E7B).copy(alpha = if (palette.isDark) 0.24f else 0.14f)
        SyncUiStatus.ERROR -> Color(0xFFEF5350).copy(alpha = if (palette.isDark) 0.26f else 0.15f)
        SyncUiStatus.SYNCING -> palette.primaryContainer.copy(alpha = if (palette.isDark) 0.26f else 0.15f)
        SyncUiStatus.UNLOGGED -> palette.glassSurface
    }
    val borderColor = if (status == SyncUiStatus.UNLOGGED) palette.glassBorder else accentColor.copy(alpha = 0.85f)

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.2.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            SyncUiStatus.SYNCING -> {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(18.dp)
                )
            }
            SyncUiStatus.SYNCED -> {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = strings.syncStatusSynced,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            SyncUiStatus.ERROR -> {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = strings.syncStatusError,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            SyncUiStatus.UNLOGGED -> {
                Icon(
                    imageVector = Icons.Rounded.CloudQueue,
                    contentDescription = strings.syncStatusUnlogged,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun MultiSelectActionBar(
    selectedCount: Int,
    allSelectedAreVisited: Boolean,
    onToggleVisited: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    val pillShape = RoundedCornerShape(999.dp)
    val barBg = if (palette.isDark) Color(0xFF171633) else Color(0xFFFFFFFF)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 16.dp, shape = pillShape)
            .clip(pillShape)
            .background(barBg)
            .border(1.2.dp, palette.glassBorder, pillShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Move to / Restore from "已去过"
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.emerald)
                .clickable(onClick = onToggleVisited)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (allSelectedAreVisited) Icons.Rounded.Undo else Icons.Rounded.CheckCircleOutline,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (allSelectedAreVisited) strings.restoreFromVisited else strings.moveToVisited,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Batch delete button
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(999.dp))
                .background(if (palette.isDark) Color(0xFFD94A5A) else Color(0xFFCC2E3E))
                .clickable(onClick = onDeleteClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = String.format(strings.deleteSelectedFormat, selectedCount),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlanListCard(
    plan: TravelPlan,
    strings: AppStrings,
    highlighted: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    val visited = plan.isVisited
    val cardShape = RoundedCornerShape(22.dp)

    Box(modifier = modifier.fillMaxWidth()) {
        GlassCard(
            cornerRadius = 22.dp,
            highlighted = highlighted,
            contentPadding = PaddingValues(12.dp),
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (visited) 0.72f else 1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = isSelectionMode,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.6f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) palette.primary else palette.outline,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    PlanImage(
                        imageFileName = plan.imageFiles.firstOrNull(),
                        contentDescription = plan.title,
                        modifier = Modifier.fillMaxSize(),
                        maxDimensionPx = 400
                    )
                    if (plan.imageFiles.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xAA0E0D22))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "+${plan.imageFiles.size - 1}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = plan.title.ifBlank { strings.appTitle },
                            color = palette.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (visited) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.outline.copy(alpha = 0.35f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = strings.visitedBadge,
                                    color = palette.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (plan.durationText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.24f else 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = plan.durationText,
                                    color = palette.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val destPart = plan.destination.ifBlank { strings.otherDestination }
                    Text(
                        text = "${plan.plannedDate.formatDisplay(strings)} · $destPart",
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = BudgetBreakdown.formatAmount(plan.budget.total),
                            color = if (visited) palette.onSurfaceVariant else palette.tertiary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Full-card gray translucent veil overlay representing a visited destination
        if (visited) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape)
                    .background(
                        if (palette.isDark) Color(0x52808496) else Color(0x4A6B7082)
                    )
            )
        }
    }
}

@Composable
fun MinimalistBottomBar(
    activeTab: Int, // 0 = plans, 1 = settings
    highlightCreate: Boolean = false,
    highlightSettings: Boolean = false,
    onPlansClick: () -> Unit,
    onCreateClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    val pillShape = RoundedCornerShape(999.dp)

    // Animated pulse ring for Step 3 ('+') and Step 4 ('Settings')
    val infinite = rememberInfiniteTransition(label = "navPulse")
    val ringProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringProgress"
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 14.dp, shape = pillShape)
            .clip(pillShape)
            .background(palette.navBarBackground)
            .border(1.dp, palette.glassBorder, pillShape)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Plans
        NavBarTabItem(
            icon = Icons.Rounded.Map,
            label = strings.navPlans,
            selected = activeTab == 0,
            highlighted = false,
            pulseScale = 1f,
            onClick = onPlansClick,
            modifier = Modifier.weight(1f)
        )

        // Center: Glowing '+' Quick Create button with animated sonar ring when highlighted
        Box(
            modifier = Modifier.size(62.dp),
            contentAlignment = Alignment.Center
        ) {
            if (highlightCreate) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = (size.minDimension / 2f) * (0.72f + 0.32f * ringProgress)
                    drawCircle(
                        color = palette.tertiary.copy(alpha = (1f - ringProgress) * 0.85f),
                        radius = radius,
                        style = Stroke(width = 4f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .scale(if (highlightCreate) breatheScale else 1f)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(palette.primaryContainer, palette.primary))
                    )
                    .border(
                        width = if (highlightCreate) 2.5.dp else 1.dp,
                        color = if (highlightCreate) palette.tertiary else palette.glassSpecularTop,
                        shape = CircleShape
                    )
                    .clickable(onClick = onCreateClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.navNewPlan,
                    tint = palette.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Right: Settings
        NavBarTabItem(
            icon = Icons.Rounded.Settings,
            label = strings.navSettings,
            selected = activeTab == 1,
            highlighted = highlightSettings,
            pulseScale = if (highlightSettings) breatheScale else 1f,
            onClick = onSettingsClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NavBarTabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    highlighted: Boolean,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    val tint by animateColorAsState(
        targetValue = when {
            highlighted -> palette.tertiary
            selected -> palette.primary
            else -> palette.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "tabTint"
    )

    Column(
        modifier = modifier
            .scale(pulseScale)
            .clip(RoundedCornerShape(16.dp))
            .let { base ->
                if (highlighted) {
                    base
                        .background(palette.tertiary.copy(alpha = 0.16f))
                        .border(1.2.dp, palette.tertiary.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                } else base
            }
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected || highlighted) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun InteractiveTutorialCard(
    step: Int,
    onActionClick: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current

    // Continuous gentle bobbing animation for the directional pointer badge
    val infinite = rememberInfiniteTransition(label = "tutorialPointer")
    val bobPx by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobPx"
    )

    val cardShape = RoundedCornerShape(24.dp)
    // 100% solid opaque card background (zero see-through!)
    val cardBg = if (palette.isDark) Color(0xFF171633) else Color(0xFFFFFFFF)
    val borderBrush = Brush.linearGradient(
        listOf(palette.primary, palette.primaryContainer, palette.tertiary.copy(alpha = 0.8f))
    )

    val pointsUp = step <= 2
    val arrowAlign = when (step) {
        0 -> Alignment.End
        1, 2 -> Alignment.CenterHorizontally
        3 -> Alignment.CenterHorizontally
        else -> Alignment.End
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated upward bouncing pointer cue for Step 1 (Filters) & Step 2 (Sample Cards)
        AnimatedVisibility(
            visible = pointsUp,
            enter = fadeIn(tween(220)) + expandVertically(),
            exit = fadeOut(tween(150)) + shrinkVertically()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 4.dp),
                contentAlignment = when (arrowAlign) {
                    Alignment.Start -> Alignment.CenterStart
                    Alignment.End -> Alignment.CenterEnd
                    else -> Alignment.Center
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset { IntOffset(0, bobPx.roundToInt()) }
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.tertiary)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Main 100% Opaque Card with animated step-by-step transitions
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 20.dp, shape = cardShape)
                .clip(cardShape)
                .background(cardBg)
                .border(1.5.dp, borderBrush, cardShape)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(strings.tutorialStepIndicator, step + 1),
                        color = palette.tertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.tutorialSkip,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Animated step title & description swap with directional slide + fade
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val enterSlide = slideInHorizontally(
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 }
                        val exitSlide = slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) { fullWidth -> if (forward) -fullWidth / 3 else fullWidth / 3 }
                        (enterSlide + fadeIn(tween(260))) togetherWith (exitSlide + fadeOut(tween(180)))
                    },
                    label = "tutorialStepContent"
                ) { targetStep ->
                    val (title, desc) = when (targetStep) {
                        0 -> strings.tutorialStep1Title to strings.tutorialStep1Desc
                        1 -> strings.tutorialStep2Title to strings.tutorialStep2Desc
                        2 -> strings.tutorialStep3DeleteTitle to strings.tutorialStep3DeleteDesc
                        3 -> strings.tutorialStep3Title to strings.tutorialStep3Desc
                        else -> strings.tutorialStep4Title to strings.tutorialStep4Desc
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = title,
                            color = palette.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = desc,
                            color = palette.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Morphing animated progress dots + action button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(5) { idx ->
                            val dotWidth by animateDpAsState(
                                targetValue = if (idx == step) 20.dp else 6.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "dotW$idx"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (idx == step) palette.primary else palette.outline.copy(alpha = 0.45f),
                                animationSpec = tween(240),
                                label = "dotC$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(dotWidth)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(dotColor)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(visible = step < 4) {
                            Text(
                                text = strings.tutorialNext,
                                color = palette.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(onClick = onNext)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }

                        val actionLabel = when (step) {
                            0 -> strings.tutorialStep1Action
                            1 -> strings.tutorialStep2Action
                            2 -> strings.tutorialStep3DeleteAction
                            3 -> strings.tutorialStep3Action
                            else -> strings.tutorialStep4Action
                        }
                        GlowingPrimaryButton(
                            text = actionLabel,
                            onClick = onActionClick
                        )
                    }
                }
            }
        }

        // Animated downward bouncing pointer cue for Step 3 (Center '+') & Step 4 (Settings)
        AnimatedVisibility(
            visible = !pointsUp,
            enter = fadeIn(tween(220)) + expandVertically(),
            exit = fadeOut(tween(150)) + shrinkVertically()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 4.dp),
                contentAlignment = when (arrowAlign) {
                    Alignment.End -> Alignment.CenterEnd
                    else -> Alignment.Center
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset { IntOffset(0, bobPx.roundToInt()) }
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.tertiary)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FilterVisibilityDialog(
    visibility: FilterVisibilitySettings,
    onChange: (FilterVisibilitySettings) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF171633) else Color.White,
        titleContentColor = palette.onSurface,
        textContentColor = palette.onSurfaceVariant,
        title = { Text(strings.filterDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterToggleRow(
                    label = strings.hideAllFilterBar,
                    checked = visibility.hideAllFilters,
                    onCheckedChange = { onChange(visibility.copy(hideAllFilters = it)) }
                )
                FilterToggleRow(
                    label = strings.hideSortOption,
                    checked = visibility.hideSortControls,
                    onCheckedChange = { onChange(visibility.copy(hideSortControls = it)) }
                )
                FilterToggleRow(
                    label = strings.hideGroupOption,
                    checked = visibility.hideGroupControls,
                    onCheckedChange = { onChange(visibility.copy(hideGroupControls = it)) }
                )
                FilterToggleRow(
                    label = strings.hideDurationChips,
                    checked = visibility.hideDurationFilterChips,
                    onCheckedChange = { onChange(visibility.copy(hideDurationFilterChips = it)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.done, color = palette.primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun FilterToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalWanderPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.emerald
            )
        )
    }
}
