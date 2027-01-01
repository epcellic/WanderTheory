package com.wandertheory.app.data

import android.content.Context
import com.wandertheory.app.model.BudgetBreakdown
import com.wandertheory.app.model.DateMode
import com.wandertheory.app.model.DetailMode
import com.wandertheory.app.model.DurationBucket
import com.wandertheory.app.model.ItineraryBlock
import com.wandertheory.app.model.ItineraryTag
import com.wandertheory.app.model.PlannedDate
import com.wandertheory.app.model.TravelPlan
import java.io.File

object SampleDataSeeder {

    val SAMPLE_IDS = setOf(
        "sample-zhoushan-coast",
        "sample-chuanxi-snow",
        "sample-kyoto-autumn",
        "sample-xinjiang-kanas"
    )

    private val assetImages = listOf(
        "coast_sunset.jpg",
        "chuanxi_snow.jpg",
        "kyoto_autumn.jpg",
        "splash_horizon.jpg"
    )

    fun ensureSampleImagesCopied(context: Context): File {
        val imagesDir = File(context.filesDir, "plan_images").apply {
            if (!exists()) mkdirs()
        }
        assetImages.forEach { fileName ->
            val target = File(imagesDir, fileName)
            if (!target.exists()) {
                runCatching {
                    context.assets.open("sample_images/$fileName").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
        }
        return imagesDir
    }

    fun buildStitchSamplePlans(): List<TravelPlan> {
        val baseTime = 1798800000000L
        return listOf(
            TravelPlan(
                id = "sample-zhoushan-coast",
                title = "东海海岸日落骑行",
                destination = "舟山",
                durationText = "6小时",
                durationBucket = DurationBucket.WITHIN_ONE_DAY,
                plannedDate = PlannedDate(
                    mode = DateMode.SPECIFIC_DAY,
                    startDate = "2027-04-18",
                    endDate = "2027-04-18",
                    year = 2027,
                    month = 4
                ),
                budget = BudgetBreakdown(
                    transport = 45.0,
                    dining = 85.0,
                    tickets = 30.0,
                    other = 20.0
                ),
                imageFiles = listOf("coast_sunset.jpg"),
                detailMode = DetailMode.STRUCTURED,
                structuredBlocks = listOf(
                    ItineraryBlock(
                        id = "b-zs-1",
                        tag = ItineraryTag.TRANSPORT,
                        content = "租用海岸公路车，沿朱家尖环岛绿道向南骑行约 28 公里"
                    ),
                    ItineraryBlock(
                        id = "b-zs-2",
                        tag = ItineraryTag.DESTINATION,
                        content = "大青山观景台停靠，17:30 守候东海落日与海面金光"
                    ),
                    ItineraryBlock(
                        id = "b-zs-3",
                        tag = ItineraryTag.DINING,
                        content = "返程去沈家门渔港吃一碗现煮海鲜面与烤鱿鱼"
                    )
                ),
                freeTextDetail = "午后两点出发，带防风薄外套、墨镜和补水壶。沿着最美环海公路慢骑，累了就在礁石边听海发呆。",
                createdAt = baseTime,
                updatedAt = baseTime
            ),
            TravelPlan(
                id = "sample-chuanxi-snow",
                title = "川西四姑娘山轻徒步",
                destination = "阿坝",
                durationText = "3天2夜",
                durationBucket = DurationBucket.SHORT_1_3,
                plannedDate = PlannedDate(
                    mode = DateMode.SPECIFIC_MONTH,
                    startDate = "2027-05-01",
                    endDate = "2027-05-03",
                    year = 2027,
                    month = 5
                ),
                budget = BudgetBreakdown(
                    transport = 780.0,
                    dining = 560.0,
                    tickets = 320.0,
                    other = 800.0
                ),
                imageFiles = listOf("chuanxi_snow.jpg"),
                detailMode = DetailMode.STRUCTURED,
                structuredBlocks = listOf(
                    ItineraryBlock(
                        id = "b-cx-1",
                        tag = ItineraryTag.TRANSPORT,
                        content = "成都茶店子拼车/自驾经映秀巴朗山隧道，约 4 小时抵达四姑娘山镇"
                    ),
                    ItineraryBlock(
                        id = "b-cx-2",
                        tag = ItineraryTag.DESTINATION,
                        content = "双桥沟乘观光车看红杉林与布达拉峰；次日长坪沟木栈道轻徒步"
                    ),
                    ItineraryBlock(
                        id = "b-cx-3",
                        tag = ItineraryTag.DINING,
                        content = "藏式牦牛肉汤锅、酥油茶，备少量路餐巧克力与氧气瓶"
                    )
                ),
                freeTextDetail = "高海拔注意防晒与保暖，第一晚别洗头，放慢节奏适应 3200m 海拔。",
                createdAt = baseTime + 1000,
                updatedAt = baseTime + 1000
            ),
            TravelPlan(
                id = "sample-kyoto-autumn",
                title = "京都秋日枫叶漫步",
                destination = "日本京都",
                durationText = "5天4夜",
                durationBucket = DurationBucket.MEDIUM_4_7,
                plannedDate = PlannedDate(
                    mode = DateMode.DATE_RANGE,
                    startDate = "2027-11-12",
                    endDate = "2027-11-16",
                    year = 2027,
                    month = 11
                ),
                budget = BudgetBreakdown(
                    transport = 2800.0,
                    dining = 1950.0,
                    tickets = 820.0,
                    other = 1280.0
                ),
                imageFiles = listOf("kyoto_autumn.jpg", "splash_horizon.jpg"),
                detailMode = DetailMode.STRUCTURED,
                structuredBlocks = listOf(
                    ItineraryBlock(
                        id = "b-ky-1",
                        tag = ItineraryTag.TRANSPORT,
                        content = "关西机场 Haruka 特急直达京都站，市内以公交与步行漫游为主"
                    ),
                    ItineraryBlock(
                        id = "b-ky-2",
                        tag = ItineraryTag.DESTINATION,
                        content = "清水寺夜枫 & 岚山小火车看保津川红叶，清晨逛哲学之道"
                    ),
                    ItineraryBlock(
                        id = "b-ky-3",
                        tag = ItineraryTag.DINING,
                        content = "先斗町烧肉、鸭川旁咖啡馆与宇治抹茶甜点"
                    )
                ),
                freeTextDetail = "Day 1：抵达京都，入住鸭川旁民宿，傍晚逛先斗町。\nDay 2：清晨岚山竹林小径，午后搭乘小火车看保津川红叶。\nDay 3：清水寺与哲学之道慢行，晚上赏夜枫。",
                createdAt = baseTime + 2000,
                updatedAt = baseTime + 2000
            ),
            TravelPlan(
                id = "sample-xinjiang-kanas",
                title = "北疆禾木喀纳斯环线",
                destination = "阿勒泰",
                durationText = "9天8夜",
                durationBucket = DurationBucket.LONG_7_PLUS,
                plannedDate = PlannedDate(
                    mode = DateMode.DATE_RANGE,
                    startDate = "2027-09-20",
                    endDate = "2027-09-28",
                    year = 2027,
                    month = 9
                ),
                budget = BudgetBreakdown(
                    transport = 4600.0,
                    dining = 2400.0,
                    tickets = 1200.0,
                    other = 3000.0
                ),
                imageFiles = listOf("splash_horizon.jpg", "chuanxi_snow.jpg"),
                detailMode = DetailMode.FREE_TEXT,
                structuredBlocks = listOf(
                    ItineraryBlock(
                        id = "b-xj-1",
                        tag = ItineraryTag.TRANSPORT,
                        content = "飞抵阿勒泰/乌鲁木齐后租 SUV 环线自驾，日均车程控制在 4 小时内"
                    ),
                    ItineraryBlock(
                        id = "b-xj-2",
                        tag = ItineraryTag.DESTINATION,
                        content = "喀纳斯三湾晨雾、禾木小木屋观星、白哈巴村与五彩滩落日"
                    ),
                    ItineraryBlock(
                        id = "b-xj-3",
                        tag = ItineraryTag.DINING,
                        content = "布尔津烤狗鱼、手抓羊肉、奶茶配包尔萨克"
                    )
                ),
                freeTextDetail = "九月下旬白桦林全黄，早晚温差大需备轻羽绒。\n重点留两天住禾木老村，清晨上哈登观景台看晨雾炊烟，夜里看银河。",
                createdAt = baseTime + 3000,
                updatedAt = baseTime + 3000
            )
        )
    }
}
