package com.wandertheory.app.data

import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DateMode
import com.wandertheory.app.model.DetailMode
import com.wandertheory.app.model.DurationBucket
import com.wandertheory.app.model.ItineraryBlock
import com.wandertheory.app.model.ItineraryTag
import com.wandertheory.app.model.PlannedDate
import com.wandertheory.app.model.TravelPlan
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object PlanJsonSerializer {

    fun encodeArchive(plans: List<TravelPlan>, archiveType: String = "backup"): String {
        val root = JSONObject().apply {
            put("format", "wander-theory-archive")
            put("version", 1)
            put("type", archiveType)
            put("exportedAt", System.currentTimeMillis())
            put("plans", JSONArray().apply {
                plans.filter { it.deletedAt == null }.forEach { put(planToJson(it)) }
            })
        }
        return root.toString(2)
    }

    fun encodePlansList(plans: List<TravelPlan>): String {
        val array = JSONArray()
        plans.forEach { array.put(planToJson(it)) }
        return array.toString(2)
    }

    fun decodeArchiveOrList(jsonText: String): List<TravelPlan> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            List(array.length()) { idx -> jsonToPlan(array.getJSONObject(idx)) }
        } else {
            val obj = JSONObject(trimmed)
            when {
                obj.has("plans") -> {
                    val array = obj.getJSONArray("plans")
                    List(array.length()) { idx -> jsonToPlan(array.getJSONObject(idx)) }
                }
                obj.has("plan") -> {
                    listOf(jsonToPlan(obj.getJSONObject("plan")))
                }
                else -> {
                    listOf(jsonToPlan(obj))
                }
            }
        }
    }

    fun planToJson(plan: TravelPlan): JSONObject {
        return JSONObject().apply {
            put("id", plan.id)
            put("title", plan.title)
            put("destination", plan.destination)
            put("durationText", plan.durationText)
            put("durationBucket", plan.durationBucket.name)
            put("plannedDate", JSONObject().apply {
                put("mode", plan.plannedDate.mode.name)
                put("startDate", plan.plannedDate.startDate)
                put("endDate", plan.plannedDate.endDate)
                put("year", plan.plannedDate.year)
                put("month", plan.plannedDate.month)
            })
            put("budget", JSONObject().apply {
                put("transport", plan.budget.transport)
                put("dining", plan.budget.dining)
                put("tickets", plan.budget.tickets)
                put("other", plan.budget.other)
            })
            put("imageFiles", JSONArray().apply {
                plan.imageFiles.forEach { put(it) }
            })
            put("detailMode", plan.detailMode.name)
            put("structuredBlocks", JSONArray().apply {
                plan.structuredBlocks.forEach { block ->
                    put(JSONObject().apply {
                        put("id", block.id)
                        put("tag", block.tag.name)
                        put("customTagLabel", block.customTagLabel)
                        put("content", block.content)
                    })
                }
            })
            put("freeTextDetail", plan.freeTextDetail)
            put("isVisited", plan.isVisited)
            if (plan.deletedAt != null) {
                put("deletedAt", plan.deletedAt)
            }
            put("createdAt", plan.createdAt)
            put("updatedAt", plan.updatedAt)
        }
    }

    fun jsonToPlan(obj: JSONObject): TravelPlan {
        val dateObj = obj.optJSONObject("plannedDate")
        val plannedDate = if (dateObj != null) {
            PlannedDate(
                mode = DateMode.fromString(dateObj.optString("mode")),
                startDate = dateObj.optString("startDate", "2027-05-01"),
                endDate = dateObj.optString("endDate", "2027-05-03"),
                year = dateObj.optInt("year", 2027),
                month = dateObj.optInt("month", 5)
            )
        } else {
            PlannedDate()
        }

        val budgetObj = obj.optJSONObject("budget")
        val budget = if (budgetObj != null) {
            BudgetBreakdown(
                transport = budgetObj.optDouble("transport", 0.0),
                dining = budgetObj.optDouble("dining", 0.0),
                tickets = budgetObj.optDouble("tickets", 0.0),
                other = budgetObj.optDouble("other", 0.0)
            )
        } else {
            BudgetBreakdown()
        }

        val imagesArr = obj.optJSONArray("imageFiles")
        val imageFiles = buildList {
            if (imagesArr != null) {
                for (i in 0 until imagesArr.length()) {
                    val raw = imagesArr.optString(i)
                    if (raw.isNotBlank()) add(raw.substringAfterLast('/'))
                }
            }
        }

        val blocksArr = obj.optJSONArray("structuredBlocks")
        val blocks = buildList {
            if (blocksArr != null) {
                for (i in 0 until blocksArr.length()) {
                    val b = blocksArr.optJSONObject(i) ?: continue
                    add(
                        ItineraryBlock(
                            id = b.optString("id").ifBlank { UUID.randomUUID().toString() },
                            tag = ItineraryTag.fromString(b.optString("tag")),
                            customTagLabel = b.optString("customTagLabel", ""),
                            content = b.optString("content", "")
                        )
                    )
                }
            }
        }

        return TravelPlan(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            title = obj.optString("title", ""),
            destination = obj.optString("destination", ""),
            durationText = obj.optString("durationText", ""),
            durationBucket = DurationBucket.fromString(obj.optString("durationBucket")),
            plannedDate = plannedDate,
            budget = budget,
            imageFiles = imageFiles,
            detailMode = DetailMode.fromString(obj.optString("detailMode")),
            structuredBlocks = blocks,
            freeTextDetail = obj.optString("freeTextDetail", ""),
            isVisited = obj.optBoolean("isVisited", false),
            deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null,
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
