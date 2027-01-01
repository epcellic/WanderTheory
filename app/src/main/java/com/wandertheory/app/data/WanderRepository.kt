package com.wandertheory.app.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.wandertheory.app.model.AppSettings
import com.wandertheory.app.model.CloudAccountState
import com.wandertheory.app.model.FilterVisibilitySettings
import com.wandertheory.app.model.GroupOption
import com.wandertheory.app.model.SortOption
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.i18n.AppLanguage
import com.wandertheory.app.ui.theme.ThemeMode
import java.io.File
import java.util.UUID

class WanderRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("wander_theory_prefs", Context.MODE_PRIVATE)
    private val plansFile: File = File(context.filesDir, "wander_plans.json")
    private val tombstonesFile: File = File(context.filesDir, "wander_tombstones.json")
    val imagesDir: File = File(context.filesDir, "plan_images").apply {
        if (!exists()) mkdirs()
    }

    fun loadCloudAccount(): CloudAccountState {
        val dirtySet = prefs.getStringSet("cloud_dirty_ids", emptySet())?.toSet() ?: emptySet()
        val savedUrl = prefs.getString("cloud_server_url", "")?.trim().orEmpty()
        return CloudAccountState(
            serverUrl = savedUrl.ifEmpty { CloudSyncClient.DEFAULT_SERVER_URL },
            email = prefs.getString("cloud_email", "") ?: "",
            authToken = prefs.getString("cloud_auth_token", "") ?: "",
            lastSyncSeq = prefs.getLong("cloud_last_sync_seq", 0L),
            dirtyPlanIds = dirtySet,
            lastSyncedAt = prefs.getLong("cloud_last_synced_at", 0L)
        )
    }

    fun saveCloudAccount(account: CloudAccountState) {
        prefs.edit()
            .putString("cloud_server_url", account.serverUrl)
            .putString("cloud_email", account.email)
            .putString("cloud_auth_token", account.authToken)
            .putLong("cloud_last_sync_seq", account.lastSyncSeq)
            .putStringSet("cloud_dirty_ids", account.dirtyPlanIds)
            .putLong("cloud_last_synced_at", account.lastSyncedAt)
            .apply()
    }

    fun loadTombstones(): List<TravelPlan> {
        if (!tombstonesFile.exists()) return emptyList()
        return runCatching {
            PlanJsonSerializer.decodeArchiveOrList(tombstonesFile.readText(Charsets.UTF_8))
                .filter { it.deletedAt != null }
        }.getOrDefault(emptyList())
    }

    fun saveTombstones(tombstones: List<TravelPlan>) {
        tombstonesFile.writeText(PlanJsonSerializer.encodePlansList(tombstones), Charsets.UTF_8)
    }

    fun loadSettings(): AppSettings {
        val alreadySeeded = prefs.getBoolean("has_seeded_samples", false)
        // For existing installs upgrading from the previous build, avoid re-showing onboarding again
        val defaultOnboarded = !prefs.contains("has_seen_welcome") && alreadySeeded
        return AppSettings(
            language = AppLanguage.fromString(prefs.getString("language", null)),
            themeMode = ThemeMode.fromString(prefs.getString("theme_mode", ThemeMode.SYSTEM.name)),
            sortOption = SortOption.fromString(prefs.getString("sort_option", SortOption.BY_DATE.name)),
            groupOption = GroupOption.fromString(prefs.getString("group_option", GroupOption.BY_DURATION.name)),
            filterVisibility = FilterVisibilitySettings(
                hideAllFilters = prefs.getBoolean("hide_all_filters", false),
                hideSortControls = prefs.getBoolean("hide_sort_controls", false),
                hideGroupControls = prefs.getBoolean("hide_group_controls", false),
                hideDurationFilterChips = prefs.getBoolean("hide_duration_chips", false)
            ),
            hasSeenWelcome = prefs.getBoolean("has_seen_welcome", defaultOnboarded),
            hasCompletedTutorial = prefs.getBoolean("has_completed_tutorial", defaultOnboarded),
            hasSeededSamples = alreadySeeded
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("language", settings.language.name)
            .putString("theme_mode", settings.themeMode.name)
            .putString("sort_option", settings.sortOption.name)
            .putString("group_option", settings.groupOption.name)
            .putBoolean("hide_all_filters", settings.filterVisibility.hideAllFilters)
            .putBoolean("hide_sort_controls", settings.filterVisibility.hideSortControls)
            .putBoolean("hide_group_controls", settings.filterVisibility.hideGroupControls)
            .putBoolean("hide_duration_chips", settings.filterVisibility.hideDurationFilterChips)
            .putBoolean("has_seen_welcome", settings.hasSeenWelcome)
            .putBoolean("has_completed_tutorial", settings.hasCompletedTutorial)
            .putBoolean("has_seeded_samples", settings.hasSeededSamples)
            .apply()
    }

    fun loadPlansOrSeedInitial(): Pair<List<TravelPlan>, AppSettings> {
        var settings = loadSettings()
        SampleDataSeeder.ensureSampleImagesCopied(context)

        if (!plansFile.exists() && !settings.hasSeededSamples) {
            val samples = SampleDataSeeder.buildStitchSamplePlans()
            savePlans(samples)
            settings = settings.copy(hasSeededSamples = true)
            saveSettings(settings)
            return samples to settings
        }

        val plans = if (plansFile.exists()) {
            runCatching {
                PlanJsonSerializer.decodeArchiveOrList(plansFile.readText(Charsets.UTF_8))
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return plans to settings
    }

    fun restoreSamplePlans(existing: List<TravelPlan>): List<TravelPlan> {
        SampleDataSeeder.ensureSampleImagesCopied(context)
        val samples = SampleDataSeeder.buildStitchSamplePlans()
        val sampleIds = samples.map { it.id }.toSet()
        val keptCustom = existing.filterNot { it.id in sampleIds }
        val merged = samples + keptCustom
        savePlans(merged)
        return merged
    }

    fun savePlans(plans: List<TravelPlan>) {
        plansFile.writeText(PlanJsonSerializer.encodePlansList(plans), Charsets.UTF_8)
    }

    fun copyUriToLocalImage(uri: Uri): String? {
        return runCatching {
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val mime = context.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
                ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp") }
                ?: "jpg"
            val fileName = "img_${UUID.randomUUID().toString().take(8)}_${System.currentTimeMillis() % 100000}.$ext"
            val outFile = File(imagesDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            fileName
        }.getOrNull()
    }
}
