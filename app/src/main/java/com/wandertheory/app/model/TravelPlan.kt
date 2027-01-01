package com.wandertheory.app.model

import com.wandertheory.app.ui.i18n.AppLanguage
import com.wandertheory.app.ui.i18n.AppStrings
import com.wandertheory.app.ui.theme.ThemeMode
import java.util.Locale
import java.util.UUID

enum class DurationBucket(val order: Int) {
    WITHIN_ONE_DAY(0),
    SHORT_1_3(1),
    MEDIUM_4_7(2),
    LONG_7_PLUS(3);

    companion object {
        fun fromString(value: String?): DurationBucket =
            entries.firstOrNull { it.name == value } ?: SHORT_1_3
    }
}

enum class DateMode {
    SPECIFIC_DAY,
    DATE_RANGE,
    SPECIFIC_MONTH,
    UNSPECIFIED;

    companion object {
        fun fromString(value: String?): DateMode =
            entries.firstOrNull { it.name == value } ?: SPECIFIC_DAY
    }
}

data class PlannedDate(
    val mode: DateMode = DateMode.SPECIFIC_DAY,
    val startDate: String = "2027-05-01", // yyyy-MM-dd
    val endDate: String = "2027-05-03",   // yyyy-MM-dd
    val year: Int = 2027,
    val month: Int = 5
) {
    fun sortKey(): String = when (mode) {
        DateMode.SPECIFIC_DAY -> startDate
        DateMode.DATE_RANGE -> startDate
        DateMode.SPECIFIC_MONTH -> String.format(Locale.US, "%04d-%02d-01", year, month)
        DateMode.UNSPECIFIED -> "9999-99-99"
    }

    fun formatDisplay(strings: AppStrings): String = when (mode) {
        DateMode.SPECIFIC_DAY -> {
            val formatted = startDate.replace('-', '.')
            "$formatted (${strings.dateModeDayShort})"
        }
        DateMode.DATE_RANGE -> {
            val startFmt = startDate.replace('-', '.')
            val endParts = endDate.split('-')
            val startParts = startDate.split('-')
            val endFmt = if (endParts.size == 3 && startParts.size == 3 && endParts[0] == startParts[0]) {
                "${endParts[1]}.${endParts[2]}"
            } else {
                endDate.replace('-', '.')
            }
            "$startFmt – $endFmt"
        }
        DateMode.SPECIFIC_MONTH -> {
            if (strings.isChinese) {
                "${year}年${month}月 (${strings.dateModeMonthShort})"
            } else {
                val monthNames = arrayOf(
                    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
                )
                val m = monthNames.getOrElse((month - 1).coerceIn(0, 11)) { "May" }
                "$m $year (${strings.dateModeMonthShort})"
            }
        }
        DateMode.UNSPECIFIED -> strings.dateUnsetDisplay
    }

    fun formatCompact(strings: AppStrings): String = when (mode) {
        DateMode.SPECIFIC_DAY -> startDate.replace('-', '.')
        DateMode.DATE_RANGE -> {
            val startFmt = startDate.replace('-', '.')
            val endParts = endDate.split('-')
            val startParts = startDate.split('-')
            val endFmt = if (endParts.size == 3 && startParts.size == 3 && endParts[0] == startParts[0]) {
                "${endParts[1]}.${endParts[2]}"
            } else {
                endDate.replace('-', '.')
            }
            "$startFmt–$endFmt"
        }
        DateMode.SPECIFIC_MONTH -> {
            if (strings.isChinese) "${year}年${month}月"
            else String.format(Locale.US, "%04d.%02d", year, month)
        }
        DateMode.UNSPECIFIED -> strings.dateUnsetCompact
    }
}

data class BudgetBreakdown(
    val transport: Double = 0.0,
    val dining: Double = 0.0,
    val tickets: Double = 0.0,
    val other: Double = 0.0
) {
    val total: Double
        get() = transport + dining + tickets + other

    companion object {
        fun formatAmount(amount: Double): String {
            return if (amount % 1.0 == 0.0) {
                String.format(Locale.US, "¥%,.0f", amount)
            } else {
                String.format(Locale.US, "¥%,.2f", amount)
            }
        }
    }
}

enum class DetailMode {
    STRUCTURED,
    FREE_TEXT;

    companion object {
        fun fromString(value: String?): DetailMode =
            entries.firstOrNull { it.name == value } ?: STRUCTURED
    }
}

enum class ItineraryTag {
    TRANSPORT,
    DESTINATION,
    DINING,
    CUSTOM;

    companion object {
        fun fromString(value: String?): ItineraryTag =
            entries.firstOrNull { it.name == value } ?: DESTINATION
    }
}

data class ItineraryBlock(
    val id: String = UUID.randomUUID().toString(),
    val tag: ItineraryTag = ItineraryTag.DESTINATION,
    val customTagLabel: String = "",
    val content: String = ""
) {
    fun displayTag(strings: AppStrings): String = when (tag) {
        ItineraryTag.TRANSPORT -> strings.tagTransport
        ItineraryTag.DESTINATION -> strings.tagDestination
        ItineraryTag.DINING -> strings.tagDining
        ItineraryTag.CUSTOM -> customTagLabel.ifBlank { strings.tagCustom }
    }
}

data class TravelPlan(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val destination: String = "",
    val durationText: String = "",
    val durationBucket: DurationBucket = DurationBucket.SHORT_1_3,
    val plannedDate: PlannedDate = PlannedDate(),
    val budget: BudgetBreakdown = BudgetBreakdown(),
    val imageFiles: List<String> = emptyList(),
    val detailMode: DetailMode = DetailMode.STRUCTURED,
    val structuredBlocks: List<ItineraryBlock> = emptyList(),
    val freeTextDetail: String = "",
    val isVisited: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class SortOption {
    BY_DATE,
    BY_NAME;

    companion object {
        fun fromString(value: String?): SortOption =
            entries.firstOrNull { it.name == value } ?: BY_DATE
    }
}

enum class GroupOption {
    BY_DURATION,
    BY_LOCATION,
    NONE;

    companion object {
        fun fromString(value: String?): GroupOption =
            entries.firstOrNull { it.name == value } ?: BY_DURATION
    }
}

data class FilterVisibilitySettings(
    val hideAllFilters: Boolean = false,
    val hideSortControls: Boolean = false,
    val hideGroupControls: Boolean = false,
    val hideDurationFilterChips: Boolean = false
)

data class AppSettings(
    val language: AppLanguage = AppLanguage.ZH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sortOption: SortOption = SortOption.BY_DATE,
    val groupOption: GroupOption = GroupOption.BY_DURATION,
    val filterVisibility: FilterVisibilitySettings = FilterVisibilitySettings(),
    val hasSeenWelcome: Boolean = false,
    val hasCompletedTutorial: Boolean = false,
    val hasSeededSamples: Boolean = false
)

enum class SyncUiStatus {
    UNLOGGED,
    SYNCED,
    SYNCING,
    ERROR
}

data class CloudAccountState(
    val serverUrl: String = "",
    val email: String = "",
    val authToken: String = "",
    val lastSyncSeq: Long = 0L,
    val dirtyPlanIds: Set<String> = emptySet(),
    val lastSyncedAt: Long = 0L
) {
    val isLoggedIn: Boolean
        get() = serverUrl.isNotBlank() && authToken.isNotBlank() && email.isNotBlank()
}
