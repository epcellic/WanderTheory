package com.wandertheory.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DateMode
import com.wandertheory.app.model.DetailMode
import com.wandertheory.app.model.DurationBucket
import com.wandertheory.app.model.ItineraryBlock
import com.wandertheory.app.model.ItineraryTag
import com.wandertheory.app.model.PlannedDate
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.components.GlassCard
import com.wandertheory.app.ui.components.GlassChip
import com.wandertheory.app.ui.components.GlowingPrimaryButton
import com.wandertheory.app.ui.components.PlanImage
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditorScreen(
    initialPlan: TravelPlan?,
    onImportImageUri: (android.net.Uri) -> String?,
    onSave: (TravelPlan) -> Unit,
    onCancel: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    val isEditing = initialPlan != null

    var title by remember(initialPlan?.id) { mutableStateOf(initialPlan?.title ?: "") }
    var destination by remember(initialPlan?.id) { mutableStateOf(initialPlan?.destination ?: "") }
    var durationText by remember(initialPlan?.id) { mutableStateOf(initialPlan?.durationText ?: "") }
    var durationBucket by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.durationBucket ?: DurationBucket.SHORT_1_3)
    }

    var dateMode by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.plannedDate?.mode ?: DateMode.SPECIFIC_DAY)
    }
    var startDate by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.plannedDate?.startDate ?: "2027-05-01")
    }
    var endDate by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.plannedDate?.endDate ?: "2027-05-03")
    }
    var planYear by remember(initialPlan?.id) {
        mutableIntStateOf(initialPlan?.plannedDate?.year ?: 2027)
    }
    var planMonth by remember(initialPlan?.id) {
        mutableIntStateOf(initialPlan?.plannedDate?.month ?: 5)
    }

    var transportText by remember(initialPlan?.id) {
        mutableStateOf(formatNumInput(initialPlan?.budget?.transport ?: 0.0))
    }
    var diningText by remember(initialPlan?.id) {
        mutableStateOf(formatNumInput(initialPlan?.budget?.dining ?: 0.0))
    }
    var ticketsText by remember(initialPlan?.id) {
        mutableStateOf(formatNumInput(initialPlan?.budget?.tickets ?: 0.0))
    }
    var otherText by remember(initialPlan?.id) {
        mutableStateOf(formatNumInput(initialPlan?.budget?.other ?: 0.0))
    }

    val imageFiles = remember(initialPlan?.id) {
        mutableStateListOf<String>().apply {
            addAll(initialPlan?.imageFiles ?: emptyList())
        }
    }

    var detailMode by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.detailMode ?: DetailMode.STRUCTURED)
    }
    val blocks = remember(initialPlan?.id) {
        mutableStateListOf<ItineraryBlock>().apply {
            val initBlocks = initialPlan?.structuredBlocks
            if (!initBlocks.isNullOrEmpty()) {
                addAll(initBlocks)
            } else {
                add(ItineraryBlock(tag = ItineraryTag.TRANSPORT, content = ""))
                add(ItineraryBlock(tag = ItineraryTag.DESTINATION, content = ""))
                add(ItineraryBlock(tag = ItineraryTag.DINING, content = ""))
            }
        }
    }
    var freeTextDetail by remember(initialPlan?.id) {
        mutableStateOf(initialPlan?.freeTextDetail ?: "")
    }

    // Active date picker dialog target: null / "start" / "end"
    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            val savedName = onImportImageUri(uri)
            if (savedName != null) {
                imageFiles.add(savedName)
            }
        }
    }

    val currentBudget = BudgetBreakdown(
        transport = transportText.toDoubleOrNull() ?: 0.0,
        dining = diningText.toDoubleOrNull() ?: 0.0,
        tickets = ticketsText.toDoubleOrNull() ?: 0.0,
        other = otherText.toDoubleOrNull() ?: 0.0
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.glassBorder,
        focusedTextColor = palette.onSurface,
        unfocusedTextColor = palette.onSurface,
        focusedLabelColor = palette.primary,
        unfocusedLabelColor = palette.onSurfaceVariant,
        cursorColor = palette.primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable(onClick = onCancel),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.cancel,
                        tint = palette.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isEditing) strings.editPlanTitle else strings.newPlanTitle,
                    color = palette.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            GlowingPrimaryButton(
                text = strings.save,
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        onShowMessage(strings.validationNeedTitle)
                        return@GlowingPrimaryButton
                    }
                    val now = System.currentTimeMillis()
                    val cleanBlocks = blocks.filter { it.content.isNotBlank() || it.customTagLabel.isNotBlank() }
                    val result = TravelPlan(
                        id = initialPlan?.id ?: UUID.randomUUID().toString(),
                        title = trimmedTitle,
                        destination = destination.trim(),
                        durationText = durationText.trim(),
                        durationBucket = durationBucket,
                        plannedDate = PlannedDate(
                            mode = dateMode,
                            startDate = startDate,
                            endDate = if (endDate < startDate) startDate else endDate,
                            year = planYear,
                            month = planMonth
                        ),
                        budget = currentBudget,
                        imageFiles = imageFiles.toList(),
                        detailMode = detailMode,
                        structuredBlocks = cleanBlocks,
                        freeTextDetail = freeTextDetail.trim(),
                        isVisited = initialPlan?.isVisited ?: false,
                        createdAt = initialPlan?.createdAt ?: now,
                        updatedAt = now
                    )
                    onSave(result)
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Multi-photo Reference Images
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.referencePhotos,
                        color = palette.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.referencePhotosHint,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        imageFiles.forEachIndexed { idx, fileName ->
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (idx == 0) 1.5.dp else 1.dp,
                                        color = if (idx == 0) palette.primary else palette.glassBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                PlanImage(
                                    imageFileName = fileName,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    maxDimensionPx = 500
                                )

                                // Cover badge on first photo
                                if (idx == 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.primaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = strings.coverBadge,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Delete button
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xBB0E0D22))
                                        .clickable { imageFiles.removeAt(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.delete,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                // Reorder left/right arrows
                                if (imageFiles.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color(0x990E0D22))
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        if (idx > 0) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = strings.moveLeft,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable {
                                                        val item = imageFiles.removeAt(idx)
                                                        imageFiles.add(idx - 1, item)
                                                    }
                                            )
                                        }
                                        if (idx < imageFiles.lastIndex) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = strings.moveRight,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable {
                                                        val item = imageFiles.removeAt(idx)
                                                        imageFiles.add(idx + 1, item)
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Add photos card
                        Box(
                            modifier = Modifier
                                .size(108.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.glassSurfaceElevated)
                                .border(1.dp, palette.primary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .clickable { imagePickerLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.addPhotos,
                                    tint = palette.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.addPhotos,
                                    color = palette.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Plan Name & Destination
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.planNameLabel) },
                        placeholder = { Text(strings.planNamePlaceholder, color = palette.outline) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text(strings.destinationLabel) },
                        placeholder = { Text(strings.destinationPlaceholder, color = palette.outline) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Time Allocation (预算时间)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.durationSectionTitle,
                        color = palette.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text(strings.durationInputLabel) },
                        placeholder = { Text(strings.durationInputPlaceholder, color = palette.outline) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.durationBucketLabel,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DurationBucket.entries.forEach { bucket ->
                            GlassChip(
                                selected = durationBucket == bucket,
                                onClick = { durationBucket = bucket }
                            ) {
                                Text(
                                    text = strings.bucketLabel(bucket),
                                    color = palette.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Planned Date (Specific Day / Date Range / Specific Month)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.plannedDateTitle,
                        color = palette.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassChip(
                            selected = dateMode == DateMode.SPECIFIC_DAY,
                            onClick = { dateMode = DateMode.SPECIFIC_DAY }
                        ) {
                            Text(strings.dateModeDay, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassChip(
                            selected = dateMode == DateMode.DATE_RANGE,
                            onClick = { dateMode = DateMode.DATE_RANGE }
                        ) {
                            Text(strings.dateModeRange, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassChip(
                            selected = dateMode == DateMode.SPECIFIC_MONTH,
                            onClick = { dateMode = DateMode.SPECIFIC_MONTH }
                        ) {
                            Text(strings.dateModeMonth, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassChip(
                            selected = dateMode == DateMode.UNSPECIFIED,
                            onClick = { dateMode = DateMode.UNSPECIFIED }
                        ) {
                            Text(strings.dateModeNone, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    AnimatedContent(
                        targetState = dateMode,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 })
                        },
                        label = "dateModeAnim"
                    ) { mode ->
                        when (mode) {
                            DateMode.SPECIFIC_DAY -> {
                                DateSelectorButton(
                                    label = strings.selectDate,
                                    value = startDate.replace('-', '.'),
                                    onClick = { activeDatePickerTarget = "start" }
                                )
                            }
                            DateMode.DATE_RANGE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DateSelectorButton(
                                        label = strings.startDateLabel,
                                        value = startDate.replace('-', '.'),
                                        onClick = { activeDatePickerTarget = "start" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DateSelectorButton(
                                        label = strings.endDateLabel,
                                        value = endDate.replace('-', '.'),
                                        onClick = { activeDatePickerTarget = "end" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            DateMode.SPECIFIC_MONTH -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.yearLabel,
                                            color = palette.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.glassSurfaceElevated)
                                                    .border(1.dp, palette.glassBorder, CircleShape)
                                                    .clickable { planYear = (planYear - 1).coerceAtLeast(2024) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = planYear.toString(),
                                                color = palette.onSurface,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.glassSurfaceElevated)
                                                    .border(1.dp, palette.glassBorder, CircleShape)
                                                    .clickable { planYear = (planYear + 1).coerceAtMost(2040) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        for (row in 0 until 3) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                for (col in 0 until 4) {
                                                    val m = row * 4 + col + 1
                                                    val selected = planMonth == m
                                                    val label = if (strings.isChinese) "${m}月" else monthShortName(m)
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(
                                                                if (selected) palette.primaryContainer.copy(alpha = if (palette.isDark) 0.34f else 0.18f)
                                                                else palette.glassSurfaceElevated
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (selected) palette.primary else palette.glassBorder,
                                                                RoundedCornerShape(12.dp)
                                                            )
                                                            .clickable { planMonth = m }
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            color = if (selected) palette.primary else palette.onSurface,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            DateMode.UNSPECIFIED -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.glassSurfaceElevated)
                                        .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = strings.dateModeNoneHint,
                                        color = palette.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Budget Breakdown (路费 / 餐费 / 门票费 / 其他消费)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.budgetTitle,
                            color = palette.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.budgetTotal} ${BudgetBreakdown.formatAmount(currentBudget.total)}",
                            color = palette.tertiary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BudgetInputField(
                            label = strings.budgetTransport,
                            value = transportText,
                            onValueChange = { transportText = sanitizeDecimal(it) },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        BudgetInputField(
                            label = strings.budgetDining,
                            value = diningText,
                            onValueChange = { diningText = sanitizeDecimal(it) },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BudgetInputField(
                            label = strings.budgetTickets,
                            value = ticketsText,
                            onValueChange = { ticketsText = sanitizeDecimal(it) },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        BudgetInputField(
                            label = strings.budgetOther,
                            value = otherText,
                            onValueChange = { otherText = sanitizeDecimal(it) },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 6. Itinerary Details (Structured Drag-to-Sort vs. Free Text)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.itineraryTitle,
                            color = palette.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassChip(
                                selected = detailMode == DetailMode.STRUCTURED,
                                onClick = { detailMode = DetailMode.STRUCTURED }
                            ) {
                                Text(
                                    strings.modeStructured,
                                    color = palette.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            GlassChip(
                                selected = detailMode == DetailMode.FREE_TEXT,
                                onClick = { detailMode = DetailMode.FREE_TEXT }
                            ) {
                                Text(
                                    strings.modeFreeText,
                                    color = palette.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = detailMode,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 8 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 8 })
                        },
                        label = "detailModeAnim"
                    ) { mode ->
                    if (mode == DetailMode.STRUCTURED) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Quick add tags: Transport / Destination / Dining / Custom
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAddTagButton(strings.tagTransport) {
                                blocks.add(ItineraryBlock(tag = ItineraryTag.TRANSPORT))
                            }
                            QuickAddTagButton(strings.tagDestination) {
                                blocks.add(ItineraryBlock(tag = ItineraryTag.DESTINATION))
                            }
                            QuickAddTagButton(strings.tagDining) {
                                blocks.add(ItineraryBlock(tag = ItineraryTag.DINING))
                            }
                            QuickAddTagButton(strings.tagCustom) {
                                blocks.add(ItineraryBlock(tag = ItineraryTag.CUSTOM))
                            }
                        }

                        Text(
                            text = strings.dragSortHint,
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp
                        )

                        // Draggable structured block cards
                        val stepPx = with(LocalDensity.current) { 96.dp.toPx() }
                        var draggedId by remember { mutableStateOf<String?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            blocks.forEachIndexed { index, block ->
                                val isDragged = draggedId == block.id
                                val liftScale by animateFloatAsState(
                                    targetValue = if (isDragged) 1.03f else 1f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "dragScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragged) 5f else 0f)
                                        .scale(liftScale)
                                        .offset {
                                            IntOffset(0, if (isDragged) dragOffsetY.roundToInt() else 0)
                                        }
                                        .shadow(if (isDragged) 14.dp else 0.dp, RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isDragged) palette.glassSurfaceStrong else palette.glassSurfaceElevated
                                        )
                                        .border(
                                            width = if (isDragged) 1.5.dp else 1.dp,
                                            color = if (isDragged) palette.primary else palette.glassBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                // Long-press drag handle
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(palette.primaryContainer.copy(alpha = 0.18f))
                                                        .pointerInput(block.id) {
                                                            detectDragGesturesAfterLongPress(
                                                                onDragStart = {
                                                                    draggedId = block.id
                                                                    dragOffsetY = 0f
                                                                },
                                                                onDragEnd = {
                                                                    draggedId = null
                                                                    dragOffsetY = 0f
                                                                },
                                                                onDragCancel = {
                                                                    draggedId = null
                                                                    dragOffsetY = 0f
                                                                },
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    dragOffsetY += dragAmount.y
                                                                    val curIdx = blocks.indexOfFirst { it.id == block.id }
                                                                    if (curIdx >= 0) {
                                                                        if (dragOffsetY > stepPx && curIdx < blocks.lastIndex) {
                                                                            val moved = blocks.removeAt(curIdx)
                                                                            blocks.add(curIdx + 1, moved)
                                                                            dragOffsetY -= stepPx
                                                                        } else if (dragOffsetY < -stepPx && curIdx > 0) {
                                                                            val moved = blocks.removeAt(curIdx)
                                                                            blocks.add(curIdx - 1, moved)
                                                                            dragOffsetY += stepPx
                                                                        }
                                                                    }
                                                                }
                                                            )
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DragIndicator,
                                                        contentDescription = null,
                                                        tint = palette.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                if (block.tag == ItineraryTag.CUSTOM) {
                                                    OutlinedTextField(
                                                        value = block.customTagLabel,
                                                        onValueChange = { updated ->
                                                            blocks[index] = block.copy(customTagLabel = updated)
                                                        },
                                                        placeholder = {
                                                            Text(strings.customTagPlaceholder, fontSize = 12.sp, color = palette.outline)
                                                        },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(10.dp),
                                                        colors = fieldColors,
                                                        modifier = Modifier.width(120.dp)
                                                    )
                                                } else {
                                                    val tagColor = when (block.tag) {
                                                        ItineraryTag.TRANSPORT -> palette.primary
                                                        ItineraryTag.DESTINATION -> palette.tertiary
                                                        ItineraryTag.DINING -> palette.emerald
                                                        ItineraryTag.CUSTOM -> palette.secondary
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(tagColor.copy(alpha = 0.2f))
                                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = block.displayTag(strings),
                                                            color = tagColor,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            // Move up/down + delete buttons
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (index > 0) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = null,
                                                        tint = palette.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clickable {
                                                                val moved = blocks.removeAt(index)
                                                                blocks.add(index - 1, moved)
                                                            }
                                                    )
                                                }
                                                if (index < blocks.lastIndex) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        tint = palette.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clickable {
                                                                val moved = blocks.removeAt(index)
                                                                blocks.add(index + 1, moved)
                                                            }
                                                    )
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.delete,
                                                    tint = palette.error,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clickable { blocks.removeAt(index) }
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = block.content,
                                            onValueChange = { updated ->
                                                blocks[index] = block.copy(content = updated)
                                            },
                                            placeholder = {
                                                Text(strings.blockContentPlaceholder, fontSize = 13.sp, color = palette.outline)
                                            },
                                            minLines = 2,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = fieldColors,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        }
                    } else {
                        OutlinedTextField(
                            value = freeTextDetail,
                            onValueChange = { freeTextDetail = it },
                            placeholder = { Text(strings.freeTextPlaceholder, color = palette.outline) },
                            minLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // Material3 DatePickerDialog for Specific Day / Date Range
    val target = activeDatePickerTarget
    if (target != null) {
        val currentStr = if (target == "end") endDate else startDate
        val initialMillis = parseIsoDateToUtcMillis(currentStr)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val picked = pickerState.selectedDateMillis
                    if (picked != null) {
                        val formatted = formatUtcMillisToIsoDate(picked)
                        if (target == "start") {
                            startDate = formatted
                            if (endDate < startDate) endDate = startDate
                        } else {
                            endDate = formatted
                            if (endDate < startDate) startDate = endDate
                        }
                    }
                    activeDatePickerTarget = null
                }) {
                    Text(strings.confirm, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePickerTarget = null }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelectorButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWanderPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glassSurfaceElevated)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, color = palette.onSurfaceVariant, fontSize = 11.sp)
            Text(value, color = palette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun BudgetInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    colors: androidx.compose.material3.TextFieldColors,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        prefix = { Text("¥") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = colors,
        modifier = modifier
    )
}

@Composable
private fun QuickAddTagButton(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalWanderPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.24f else 0.14f))
            .border(1.dp, palette.primary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            color = palette.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatNumInput(value: Double): String {
    if (value == 0.0) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

private fun sanitizeDecimal(input: String): String {
    var hasDot = false
    return buildString {
        for (c in input) {
            if (c.isDigit()) {
                append(c)
            } else if (c == '.' && !hasDot) {
                hasDot = true
                append(c)
            }
        }
    }
}

private fun parseIsoDateToUtcMillis(iso: String): Long? {
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(iso)?.time
    }.getOrNull()
}

private fun formatUtcMillisToIsoDate(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}

private fun monthShortName(month: Int): String {
    val names = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return names.getOrElse((month - 1).coerceIn(0, 11)) { "May" }
}
