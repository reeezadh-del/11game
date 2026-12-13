package com.example.game.model

import androidx.compose.runtime.Immutable

enum class GraphicsQuality(val labelEn: String, val labelFa: String) {
    ULTRA("ULTRA RAY-GLOW", "فوق‌العاده (اولترا)"),
    HIGH("HIGH", "بالا"),
    BALANCED("BALANCED", "متعادل")
}

enum class TimeOfDayMode(val labelEn: String, val labelFa: String) {
    SUNSET("VICE SUNSET", "غروب نئونی"),
    NEON_NIGHT("MIDNIGHT NEON", "شب نئونی"),
    TROPICAL_DAY("MIAMI NOON", "روز آفتابی"),
    DYNAMIC_CYCLE("DYNAMIC CYCLE", "چرخه پویا")
}

enum class WeatherMode(val labelEn: String, val labelFa: String) {
    CLEAR("CLEAR COAST", "صاف ساحلی"),
    TROPICAL_RAIN("NEON RAIN", "باران نئونی")
}

enum class CameraMode(val labelEn: String, val labelFa: String) {
    CHASE_3D("3D CHASE", "تعقیب سه‌بعدی"),
    ACTION_HIGH("ACTION SKY", "نمای اکشن بالا"),
    HOOD_CAM("TURBO HOOD", "نمای کاپوت")
}

enum class VehicleBodyStyle {
    SUPERCAR,
    COUPE,
    SUV,
    INTERCEPTOR
}

@Immutable
data class VehicleSpec(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
    val bodyStyle: VehicleBodyStyle,
    val maxSpeed: Float,
    val acceleration: Float,
    val handling: Float,
    val primaryColor: FloatArray,
    val accentColor: FloatArray,
    val underglowColor: FloatArray,
    val unlockCost: Int
) {
    override fun equals(other: Any?): Boolean = other is VehicleSpec && id == other.id
    override fun hashCode(): Int = id.hashCode()
}

enum class MissionType {
    CHECKPOINT_RUN,
    DRIFT_KING,
    HEAT_ESCAPE,
    TURBO_TOUR
}

@Immutable
data class MissionSpec(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
    val type: MissionType,
    val rewardCash: Int,
    val timeLimitSec: Float
)

@Immutable
data class RadioStation(
    val id: Int,
    val nameEn: String,
    val nameFa: String,
    val freq: String,
    val bpm: Int
)

enum class MinimapEntityType {
    TRAFFIC,
    POLICE,
    PARKED_CAR,
    MISSION_BEACON
}

@Immutable
data class MinimapBlip(
    val x: Float,
    val z: Float,
    val type: MinimapEntityType
)

class ControlInput {
    @Volatile var steerX: Float = 0f
    @Volatile var walkY: Float = 0f
    @Volatile var throttle: Float = 0f
    @Volatile var brakeDrift: Float = 0f
    @Volatile var nitroPressed: Boolean = false
    @Volatile var toggleEnterExitRequested: Boolean = false
}

@Immutable
data class GameHudState(
    val speedKmh: Int = 0,
    val nitroLevel: Float = 1f,
    val isNitroActive: Boolean = false,
    val isDrifting: Boolean = false,
    val healthPercent: Float = 1f,
    val cash: Int = 2500,
    val wantedStars: Int = 0,
    val wantedCooldown: Float = 0f,
    val isOnFoot: Boolean = false,
    val currentVehicleNameEn: String = "Inferno V12",
    val currentVehicleNameFa: String = "اینفرنو V12",
    val nearbyVehicleNameEn: String? = null,
    val nearbyVehicleNameFa: String? = null,
    val activeMission: MissionSpec? = null,
    val missionTimerSec: Float = 0f,
    val missionProgress: Int = 0,
    val missionTarget: Int = 0,
    val driftScore: Int = 0,
    val currentDriftChain: Int = 0,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerHeadingRad: Float = 0f,
    val minimapBlips: List<MinimapBlip> = emptyList(),
    val districtNameEn: String = "Ocean Drive",
    val districtNameFa: String = "بلوار اوشن درایو",
    val bannerMessageEn: String? = null,
    val bannerMessageFa: String? = null,
    val fps: Int = 60
)

object GameCatalog {
    val vehicles = listOf(
        VehicleSpec(
            id = "inferno_v12",
            nameEn = "Inferno V12",
            nameFa = "اینفرنو V12",
            subtitleEn = "Twin-Turbo Hypercar",
            subtitleFa = "هایپرکار تویین‌توربو",
            bodyStyle = VehicleBodyStyle.SUPERCAR,
            maxSpeed = 62f,
            acceleration = 34f,
            handling = 3.1f,
            primaryColor = floatArrayOf(1.0f, 0.16f, 0.56f),
            accentColor = floatArrayOf(0.0f, 0.94f, 1.0f),
            underglowColor = floatArrayOf(1.0f, 0.18f, 0.62f),
            unlockCost = 0
        ),
        VehicleSpec(
            id = "vice_banshee",
            nameEn = "Vice Banshee GT",
            nameFa = "وایس بنشی GT",
            subtitleEn = "Neon Drift Coupe",
            subtitleFa = "کوپه دریفت نئونی",
            bodyStyle = VehicleBodyStyle.COUPE,
            maxSpeed = 57f,
            acceleration = 31f,
            handling = 3.55f,
            primaryColor = floatArrayOf(0.05f, 0.88f, 0.98f),
            accentColor = floatArrayOf(1.0f, 0.72f, 0.0f),
            underglowColor = floatArrayOf(0.0f, 0.94f, 1.0f),
            unlockCost = 0
        ),
        VehicleSpec(
            id = "sandstorm_x",
            nameEn = "Leonida Sandstorm",
            nameFa = "لئونیدا سنداستورم",
            subtitleEn = "Armored Coastal SUV",
            subtitleFa = "شاسی‌بلند زرهی ساحلی",
            bodyStyle = VehicleBodyStyle.SUV,
            maxSpeed = 49f,
            acceleration = 26f,
            handling = 2.65f,
            primaryColor = floatArrayOf(1.0f, 0.62f, 0.08f),
            accentColor = floatArrayOf(0.15f, 0.15f, 0.2f),
            underglowColor = floatArrayOf(1.0f, 0.72f, 0.0f),
            unlockCost = 1500
        ),
        VehicleSpec(
            id = "interceptor_gt",
            nameEn = "Vice Interceptor",
            nameFa = "رهگیر وایس",
            subtitleEn = "High-Speed Pursuit Unit",
            subtitleFa = "واحد تعقیب پرسرعت",
            bodyStyle = VehicleBodyStyle.INTERCEPTOR,
            maxSpeed = 64f,
            acceleration = 36f,
            handling = 3.3f,
            primaryColor = floatArrayOf(0.12f, 0.14f, 0.22f),
            accentColor = floatArrayOf(0.95f, 0.96f, 1.0f),
            underglowColor = floatArrayOf(0.18f, 0.48f, 1.0f),
            unlockCost = 3000
        )
    )

    val missions = listOf(
        MissionSpec(
            id = "neon_courier",
            titleEn = "Neon Express Run",
            titleFa = "پیک سریع نئونی",
            descEn = "Race through 6 glowing coastal & downtown checkpoints before the clock hits zero.",
            descFa = "پیش از پایان زمان از ۶ ایستگاه نئونی در ساحل و مرکز شهر عبور کن.",
            type = MissionType.CHECKPOINT_RUN,
            rewardCash = 1800,
            timeLimitSec = 75f
        ),
        MissionSpec(
            id = "sunset_drift",
            titleEn = "Sunset Drift King",
            titleFa = "سلطان دریفت غروب",
            descEn = "Hold high-speed drifts along Ocean Drive to rack up 2,500 style points.",
            descFa = "با دریفت‌های سریع در بلوار ساحلی ۲۵۰۰ امتیاز سبک جمع کن.",
            type = MissionType.DRIFT_KING,
            rewardCash = 2200,
            timeLimitSec = 80f
        ),
        MissionSpec(
            id = "heat_escape",
            titleEn = "3-Star Heat Escape",
            titleFa = "فرار از تعقیب سه‌ستاره",
            descEn = "Evade a 3-Star pursuit and reach the Marina Safe Zone!",
            descFa = "از دست خودروهای تعقیب فرار کن و به منطقه امن مارینا برس!",
            type = MissionType.HEAT_ESCAPE,
            rewardCash = 3000,
            timeLimitSec = 95f
        ),
        MissionSpec(
            id = "turbo_tour",
            titleEn = "Leonida Turbo Tour",
            titleFa = "تور توربو لئونیدا",
            descEn = "Visit 5 iconic city landmarks across Beach Pier, Downtown, and Palm Plaza.",
            descFa = "از ۵ نقطه نمادین شهر از اسکله ساحلی تا برج مرکزی عبور کن.",
            type = MissionType.TURBO_TOUR,
            rewardCash = 2500,
            timeLimitSec = 90f
        )
    )

    val radioStations = listOf(
        RadioStation(0, "VICE SYNTH FM", "رادیو سینت‌ویو وایس", "98.6 FM", 118),
        RadioStation(1, "OCEAN DRIVE CHILL", "رادیو ساحل اوشن", "103.2 FM", 96),
        RadioStation(2, "NIGHTRUNNER BASS", "رادیو نایت‌رانر", "107.9 FM", 132),
        RadioStation(3, "RADIO OFF", "خاموش", "---", 0)
    )
}
