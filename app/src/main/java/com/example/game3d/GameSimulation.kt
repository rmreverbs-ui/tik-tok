package com.example.game3d

import com.example.audio.TukTukAudioEngine
import com.example.data.AppLanguage
import com.example.data.BiomeType
import com.example.data.CareerProfile
import com.example.data.ColomboLandmark
import com.example.data.ColomboWorldData
import com.example.data.GpsWaypoint
import com.example.data.IslandTown
import com.example.data.MissionContract
import com.example.data.SriLankaGeography
import com.example.data.WeatherMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class CameraMode(val label: String) {
    THIRD_PERSON("3rd Person"),
    FIRST_PERSON("Cockpit"),
    OVERHEAD("City Cam")
}

enum class TrafficType { BUS, CAR, VAN, TRUCK, TUKTUK, MOTORCYCLE }

enum class NpcRole(
    val label: String,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val pantsR: Float,
    val pantsG: Float,
    val pantsB: Float,
    val isFemale: Boolean = false,
    val wearsSarong: Boolean = false,
    val wearsCap: Boolean = false,
    val hasBackpack: Boolean = false
) {
    MAN("Sri Lankan Man", 0.22f, 0.52f, 0.78f, 0.16f, 0.24f, 0.34f, wearsSarong = true),
    WOMAN("Saree Lady", 0.88f, 0.24f, 0.48f, 0.92f, 0.68f, 0.18f, isFemale = true),
    STUDENT("School Student", 0.96f, 0.97f, 0.98f, 0.14f, 0.24f, 0.45f, hasBackpack = true),
    POLICE("SL Police", 0.62f, 0.54f, 0.36f, 0.32f, 0.28f, 0.18f, wearsCap = true),
    SHOPKEEPER("Shopkeeper", 0.85f, 0.45f, 0.18f, 0.22f, 0.22f, 0.26f, wearsSarong = true),
    TOURIST("Tourist", 0.24f, 0.72f, 0.62f, 0.78f, 0.70f, 0.52f, wearsCap = true, hasBackpack = true),
    ELDERLY("Elder", 0.90f, 0.88f, 0.82f, 0.45f, 0.35f, 0.26f, wearsSarong = true)
}

enum class NpcBehavior {
    WALKING,
    WAITING_CROSSING,
    CROSSING
}

enum class MissionStage {
    WAITING_PICKUP,
    BOARDING,
    RIDING_TO_DROPOFF,
    EXITING
}

data class DialogueBanner(
    val speakerLabel: String,
    val sinhala: String,
    val singlish: String,
    val english: String,
    val isFemale: Boolean,
    val remainingSec: Float
)

data class QueuedDialogue(
    var delaySec: Float,
    val speakerLabel: String,
    val sinhala: String,
    val singlish: String,
    val english: String,
    val isFemale: Boolean
)

data class TrafficAgent(
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speedMs: Float,
    val maxSpeedMs: Float,
    val type: TrafficType,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    var wheelAngle: Float = 0f,
    var isBraking: Boolean = false,
    var turnCooldownSec: Float = 0f,
    val agentId: Int = 0
)

data class NpcAgent(
    var x: Float,
    var z: Float,
    var headingRad: Float,
    val speedMs: Float,
    val role: NpcRole,
    var walkPhase: Float = 0f,
    var behavior: NpcBehavior = NpcBehavior.WALKING,
    var wavePhase: Float = 0f
)

data class RainDrop(
    var x: Float,
    var y: Float,
    var z: Float,
    val speedY: Float
)

data class RainSplash(
    var x: Float,
    var z: Float,
    var life: Float
)

data class MiniMapDot(
    val x: Float,
    val z: Float,
    val isBus: Boolean
)

data class HudSnapshot(
    val speedKmh: Int = 0,
    val isReverse: Boolean = false,
    val fuelPercent: Float = 100f,
    val healthPercent: Float = 100f,
    val moneyLkr: Long = 2500L,
    val dailyEarningsLkr: Long = 0L,
    val reputation: Long = 100L,
    val headlightsOn: Boolean = false,
    val wiperOn: Boolean = false,
    val driftActive: Boolean = false,
    val leftIndicatorOn: Boolean = false,
    val rightIndicatorOn: Boolean = false,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val playerInVehicle: Boolean = true,
    val nearVehicleForEnter: Boolean = true,
    val atPetrolStation: Boolean = false,
    val missionStage: MissionStage = MissionStage.WAITING_PICKUP,
    val passengerName: String = "",
    val passengerRole: String = "",
    val pickupName: String = "",
    val dropoffName: String = "",
    val targetX: Float = 0f,
    val targetZ: Float = 0f,
    val targetDistanceM: Int = 0,
    val gpsInstruction: String = "",
    val currentFareLkr: Long = 0L,
    val dialogue: DialogueBanner? = null,
    val weatherLabel: String = "Tropical Sun",
    val timeLabel: String = "10:30 AM",
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerHeadingRad: Float = 0f,
    val tukX: Float = 0f,
    val tukZ: Float = 0f,
    val trafficDots: List<MiniMapDot> = emptyList(),
    val nearbyLandmarkName: String = "Colombo",
    val currentProvinceName: String = "Western Province",
    val elevationMeters: Int = 0,
    val language: AppLanguage = AppLanguage.EN
)

class ControlInputs {
    @Volatile var steerLeft = false
    @Volatile var steerRight = false
    @Volatile var steerAxis = 0f // -1f = right, +1f = left
    @Volatile var accelerate = false
    @Volatile var brakeReverse = false
    @Volatile var handbrake = false
    @Volatile var horn = false
}

class GameSimulation(
    private val audioEngine: TukTukAudioEngine,
    private val onTripCompleted: (
        pickup: String,
        dropoff: String,
        passenger: String,
        distanceM: Long,
        fareLkr: Long,
        fuelPct: Double,
        healthPct: Double,
        lastX: Double,
        lastZ: Double,
        lastHeading: Double,
        timeHours: Double
    ) -> Unit,
    private val onQuickSave: (
        moneyLkr: Long,
        distanceDeltaKm: Double,
        fuelPct: Double,
        healthPct: Double,
        lastX: Double,
        lastZ: Double,
        lastHeading: Double,
        timeHours: Double,
        showToast: Boolean
    ) -> Unit
) {
    val inputs = ControlInputs()

    // Player Tuk Tuk physics & spring-damper suspension state
    var tukX = -63f
    var tukZ = -45f
    var groundY = 0f
    var tukHeading = 0f // radians, 0 = +Z
    var tukSpeed = 0f   // m/s
    var steerVisualAngle = 0f
    var wheelSpinAngle = 0f
    var pitchTiltDeg = 0f
    private var pitchTiltVel = 0f
    var rollTiltDeg = 0f
    private var rollTiltVel = 0f
    var suspBounce = 0f
    private var suspBounceVel = 0f
    var driftAngleDeg = 0f
    var isDrifting = false
    private var speedBumpCooldownSec = 0f

    // Driver on-foot state
    var playerInVehicle = true
    var footX = -63f
    var footZ = -45f
    var footHeading = 0f
    var footWalkPhase = 0f

    // Vehicle cosmetics & toggles
    var paintR = 0.85f
    var paintG = 0.17f
    var paintB = 0.17f
    var wheelRimR = 0.72f
    var wheelRimG = 0.74f
    var wheelRimB = 0.78f
    var interiorR = 0.28f
    var interiorG = 0.18f
    var interiorB = 0.12f
    var hasDecal = false
    var decalR = 1f
    var decalG = 1f
    var decalB = 1f
    var headlightsOn = false
    var wiperManualOn = false
    var wiperAngleDeg = 0f
    private var wiperPhase = 0f
    var leftIndicator = false
    var rightIndicator = false
    var cameraMode = CameraMode.THIRD_PERSON
    var blinkTimer = 0f

    // Career / upgrades synced from profile
    var moneyLkr = 2500L
    var dailyEarningsLkr = 0L
    var reputation = 100L
    var fuelPercent = 100f
    var healthPercent = 100f
    var appLanguage = AppLanguage.EN
    private var maxSpeedMs = 19f
    private var accelRate = 12.5f
    private var brakeForceMult = 1.0f
    private var handlingMult = 1.0f
    private var suspensionLevelNum = 1
    private var fuelBurnMult = 1.0f
    private var isElectricVehicle = false
    private var pendingDistanceKm = 0.0
    private var saveTimer = 0f
    private var hasRestoredSavedPose = false

    // Environment & Weather
    var weatherMode = WeatherMode.DYNAMIC
    var highQuality = true
    var timeHours = 10.5f // 0..24
    var rainIntensity = 0f
    var cloudFactor = 0f
    var fogFactor = 0f
    var simClockSec = 0f
    var currentTown: IslandTown = SriLankaGeography.findTown("colombo")

    // Pooled entities
    val traffic = ArrayList<TrafficAgent>(16)
    val npcs = ArrayList<NpcAgent>(28)
    val rainDrops = ArrayList<RainDrop>(180)
    val rainSplashes = ArrayList<RainSplash>(36)

    // Mission, GPS & Passenger Entry/Exit Animation State
    var missionStage = MissionStage.WAITING_PICKUP
    var activePickup: ColomboLandmark = ColomboWorldData.findLandmark("fort_station")
    var activeDropoff: ColomboLandmark = ColomboWorldData.findLandmark("galle_face")
    var customGpsPoint: Pair<Float, Float>? = null
    var customGpsLabel: String? = null
    var gpsWaypoints: List<GpsWaypoint> = emptyList()
    var gpsHeadingRad = 0f
    private var lastSpokenGpsTown: String = ""
    var activePassengerName = "Ruwan Bandara"
    var activePassengerRole = "Office Worker"
    var activePassengerFemale = false
    var activeMissionBonus = 350L
    var activeTripDistanceM = 0L
    var currentFareLkr = 150L
    private var midRideSpoken = false
    private var missionIndex = 0
    private var activeDialogue: DialogueBanner? = null
    private val dialogueQueue = ArrayList<QueuedDialogue>()

    var passengerAnimX = 0f
    var passengerAnimZ = 0f
    var passengerAnimHeading = 0f
    var passengerAnimWalkPhase = 0f
    var passengerAnimProgress = 0f
    private var exitStartX = 0f
    private var exitStartZ = 0f
    private var exitTargetX = 0f
    private var exitTargetZ = 0f
    private var exitPassengerFemale = false

    init {
        ColomboWorldMap.buildWorldData()
        initTrafficPool()
        initNpcPool()
        initRainPool()
        assignMissionFromContract(ColomboWorldData.missionContracts.first(), announce = false)
        recomputeGpsRoute()
    }

    fun applyCareerProfile(profile: CareerProfile) {
        if (!hasRestoredSavedPose) {
            tukX = profile.lastX.toFloat().coerceIn(SriLankaGeography.ISLAND_MIN_X, SriLankaGeography.ISLAND_MAX_X)
            tukZ = profile.lastZ.toFloat().coerceIn(SriLankaGeography.ISLAND_MIN_Z, SriLankaGeography.ISLAND_MAX_Z)
            tukHeading = profile.lastHeading.toFloat()
            groundY = SriLankaGeography.sampleGroundHeight(tukX, tukZ)
            footX = tukX
            footZ = tukZ
            footHeading = tukHeading
            timeHours = profile.timeHours.toFloat().coerceIn(0f, 23.99f)
            hasRestoredSavedPose = true
            recomputeGpsRoute()
        }

        moneyLkr = profile.moneyLkr
        dailyEarningsLkr = profile.dailyEarningsLkr
        reputation = profile.reputation
        fuelPercent = profile.fuelPercent.toFloat().coerceIn(5f, 100f)
        healthPercent = profile.vehicleHealth.toFloat().coerceIn(10f, 100f)
        weatherMode = WeatherMode.fromRaw(profile.weatherMode)
        highQuality = profile.graphicsQuality == "HIGH"
        appLanguage = AppLanguage.fromRaw(profile.language)
        audioEngine.voiceEnabled = profile.voiceEnabled
        audioEngine.sfxEnabled = profile.sfxEnabled

        val spec = ColomboWorldData.findSpec(profile.activeVehicleId)
        isElectricVehicle = spec.id == "colombo_etuk"
        audioEngine.isElectric = isElectricVehicle

        val engineMult = 1f + (profile.engineLevel - 1) * 0.08f
        maxSpeedMs = (spec.baseMaxSpeedKmh / 3.6f) * engineMult
        accelRate = spec.baseAccel * engineMult
        brakeForceMult = 1f + (profile.brakeLevel - 1).coerceIn(0L, 4L) * 0.14f
        suspensionLevelNum = profile.suspensionLevel.toInt().coerceIn(1, 5)
        handlingMult = spec.handling + (profile.suspensionLevel - 1) * 0.07f
        fuelBurnMult = (1f / spec.fuelEfficiency) * (1f - (profile.tankLevel - 1) * 0.11f)

        parseHexColor(profile.paintColorHex)
        val wheel = ColomboWorldData.findWheelStyle(profile.wheelStyle)
        wheelRimR = wheel.colorR; wheelRimG = wheel.colorG; wheelRimB = wheel.colorB
        val interior = ColomboWorldData.findInteriorTheme(profile.interiorTheme)
        interiorR = interior.colorR; interiorG = interior.colorG; interiorB = interior.colorB
        val decal = ColomboWorldData.findExteriorDecal(profile.exteriorDecal)
        hasDecal = decal.id != "none"
        decalR = decal.colorR; decalG = decal.colorG; decalB = decal.colorB
    }

    fun resetForNewGame() {
        tukX = -63f
        tukZ = -45f
        tukHeading = 0f
        tukSpeed = 0f
        groundY = 0f
        footX = tukX
        footZ = tukZ
        playerInVehicle = true
        fuelPercent = 100f
        healthPercent = 100f
        moneyLkr = 2500L
        dailyEarningsLkr = 0L
        timeHours = 8.0f
        customGpsPoint = null
        customGpsLabel = null
        assignMissionFromContract(ColomboWorldData.missionContracts.first(), announce = true)
        recomputeGpsRoute()
    }

    private fun parseHexColor(hex: String) {
        try {
            val clean = hex.removePrefix("#")
            if (clean.length >= 6) {
                paintR = clean.substring(0, 2).toInt(16) / 255f
                paintG = clean.substring(2, 4).toInt(16) / 255f
                paintB = clean.substring(4, 6).toInt(16) / 255f
            }
        } catch (_: Exception) {
        }
    }

    fun startMissionContract(contract: MissionContract) {
        customGpsPoint = null
        customGpsLabel = null
        assignMissionFromContract(contract, announce = true)
        recomputeGpsRoute()
    }

    fun setGpsTarget(x: Float, z: Float, label: String, sinhalaLabel: String) {
        customGpsPoint = x to z
        customGpsLabel = label
        recomputeGpsRoute()
        audioEngine.speakNavigationCue(
            englishText = "Route set to $label",
            sinhalaText = "$sinhalaLabel වෙත මාර්ගය සකසන ලදී.",
            singlishText = "$label wetha margaya sakasana ladi.",
            language = appLanguage
        )
    }

    fun teleportNearLandmark(landmark: ColomboLandmark) {
        teleportToCoordinates(landmark.x, landmark.z + 10f)
    }

    fun teleportToCoordinates(x: Float, z: Float) {
        tukX = x.coerceIn(SriLankaGeography.ISLAND_MIN_X, SriLankaGeography.ISLAND_MAX_X)
        tukZ = z.coerceIn(SriLankaGeography.ISLAND_MIN_Z, SriLankaGeography.ISLAND_MAX_Z)
        groundY = SriLankaGeography.sampleGroundHeight(tukX, tukZ)
        tukSpeed = 0f
        playerInVehicle = true
        footX = tukX
        footZ = tukZ
        currentTown = SriLankaGeography.findNearestTown(tukX, tukZ)
        recomputeGpsRoute()
    }

    fun saveProgressNow() {
        onQuickSave(
            moneyLkr,
            pendingDistanceKm,
            fuelPercent.toDouble(),
            healthPercent.toDouble(),
            tukX.toDouble(),
            tukZ.toDouble(),
            tukHeading.toDouble(),
            timeHours.toDouble(),
            true
        )
        pendingDistanceKm = 0.0
        saveTimer = 0f
    }

    private fun assignMissionFromContract(contract: MissionContract, announce: Boolean) {
        activePickup = ColomboWorldData.findLandmark(contract.pickupLandmarkId)
        activeDropoff = ColomboWorldData.findLandmark(contract.dropoffLandmarkId)
        activePassengerName = contract.passengerName
        activePassengerRole = contract.passengerRole
        activePassengerFemale = contract.isFemale
        activeMissionBonus = contract.bonusLkr
        missionStage = MissionStage.WAITING_PICKUP
        passengerAnimProgress = 0f
        midRideSpoken = false
        val dx = activeDropoff.x - activePickup.x
        val dz = activeDropoff.z - activePickup.z
        activeTripDistanceM = (sqrt(dx * dx + dz * dz) * 8f).toLong().coerceAtLeast(600L)
        currentFareLkr = 150L + (activeTripDistanceM / 10L) + activeMissionBonus
        if (announce) {
            dialogueQueue.clear()
            showDialogue(
                speaker = "${contract.passengerName} (${contract.passengerRole})",
                sinhala = contract.requestSinhala,
                singlish = contract.requestSinglish,
                english = contract.requestEnglish,
                isFemale = contract.isFemale
            )
        }
    }

    private fun assignNextHire() {
        val eligible = ColomboWorldData.missionContracts.filter { it.requiredReputation <= reputation }
        val pool = eligible.ifEmpty { ColomboWorldData.missionContracts }
        missionIndex = (missionIndex + 1) % pool.size
        assignMissionFromContract(pool[missionIndex], announce = false)
        recomputeGpsRoute()
    }

    private fun recomputeGpsRoute() {
        val (tx, tz) = getCurrentTargetCoords()
        gpsWaypoints = SriLankaGeography.computeGpsRoute(tukX, tukZ, tx, tz)
    }

    private fun getCurrentTargetCoords(): Pair<Float, Float> {
        val custom = customGpsPoint
        if (custom != null) return custom
        return when (missionStage) {
            MissionStage.WAITING_PICKUP, MissionStage.BOARDING -> activePickup.x to activePickup.z
            MissionStage.RIDING_TO_DROPOFF, MissionStage.EXITING -> activeDropoff.x to activeDropoff.z
        }
    }

    fun toggleCameraMode() {
        cameraMode = when (cameraMode) {
            CameraMode.THIRD_PERSON -> CameraMode.FIRST_PERSON
            CameraMode.FIRST_PERSON -> CameraMode.OVERHEAD
            CameraMode.OVERHEAD -> CameraMode.THIRD_PERSON
        }
    }

    fun toggleEnterExitVehicle() {
        if (playerInVehicle) {
            if (abs(tukSpeed) < 3.5f) {
                playerInVehicle = false
                footX = tukX + cos(tukHeading) * 1.4f
                footZ = tukZ - sin(tukHeading) * 1.4f
                footHeading = tukHeading
                tukSpeed = 0f
            }
        } else {
            val dx = footX - tukX
            val dz = footZ - tukZ
            if (dx * dx + dz * dz < 20f) {
                playerInVehicle = true
            }
        }
    }

    fun refuelAtPetrolStation() {
        val (sx, sz) = ColomboWorldData.findNearestPetrolOrTownStation(tukX, tukZ)
        val distSq = (tukX - sx) * (tukX - sx) + (tukZ - sz) * (tukZ - sz)
        if (distSq < 280f && fuelPercent < 99f) {
            val needed = ((100f - fuelPercent) * 6f).toLong().coerceAtLeast(50L)
            if (moneyLkr >= needed) {
                moneyLkr -= needed
                fuelPercent = 100f
                healthPercent = (healthPercent + 15f).coerceAtMost(100f)
                audioEngine.triggerCoinChime()
                onQuickSave(
                    moneyLkr,
                    pendingDistanceKm,
                    fuelPercent.toDouble(),
                    healthPercent.toDouble(),
                    tukX.toDouble(),
                    tukZ.toDouble(),
                    tukHeading.toDouble(),
                    timeHours.toDouble(),
                    true
                )
                pendingDistanceKm = 0.0
                showDialogue(
                    speaker = "Ceypetco Attendant",
                    sinhala = "ටැංකිය සම්පූර්ණයි! ස්තූතියි!",
                    singlish = "Tankiya sampurnai! Sthuthiyi!",
                    english = "Full tank ready, thank you! Drive safe.",
                    isFemale = false
                )
            }
        }
    }

    fun cycleWeatherManual() {
        val entries = WeatherMode.entries
        val nextIdx = (entries.indexOf(weatherMode) + 1) % entries.size
        weatherMode = entries[nextIdx]
    }

    private fun showDialogue(
        speaker: String,
        sinhala: String,
        singlish: String,
        english: String,
        isFemale: Boolean,
        queueAdd: Boolean = false
    ) {
        activeDialogue = DialogueBanner(speaker, sinhala, singlish, english, isFemale, 4.4f)
        audioEngine.speakSinhalaDialogue(sinhala, singlish, isFemale, queueAdd = queueAdd)
    }

    private fun queueConversation(
        firstSpeaker: String,
        firstSinhala: String,
        firstSinglish: String,
        firstEnglish: String,
        firstFemale: Boolean,
        replySpeaker: String,
        replySinhala: String,
        replySinglish: String,
        replyEnglish: String,
        replyFemale: Boolean
    ) {
        dialogueQueue.clear()
        showDialogue(firstSpeaker, firstSinhala, firstSinglish, firstEnglish, firstFemale, queueAdd = false)
        dialogueQueue.add(
            QueuedDialogue(
                delaySec = 2.3f,
                speakerLabel = replySpeaker,
                sinhala = replySinhala,
                singlish = replySinglish,
                english = replyEnglish,
                isFemale = replyFemale
            )
        )
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simClockSec += dt
        blinkTimer += dt
        if (speedBumpCooldownSec > 0f) speedBumpCooldownSec = (speedBumpCooldownSec - dt).coerceAtLeast(0f)

        currentTown = SriLankaGeography.findNearestTown(tukX, tukZ)
        updateWeatherAndTime(dt)
        updateWiper(dt)
        if (playerInVehicle) {
            stepTukTukPhysics(dt)
        } else {
            stepOnFoot(dt)
        }
        groundY = SriLankaGeography.sampleGroundHeight(tukX, tukZ)
        stepTraffic(dt)
        stepNpcs(dt)
        stepRain(dt)
        stepMissionLogic(dt)
        stepGpsGuidance()
        stepDialogueQueue(dt)

        // Audio telemetry + biome ambient
        audioEngine.speedNorm = (abs(tukSpeed) / maxSpeedMs).coerceIn(0f, 1f)
        audioEngine.throttleActive = playerInVehicle && inputs.accelerate && fuelPercent > 0.5f
        audioEngine.hornActive = inputs.horn
        audioEngine.isRaining = rainIntensity > 0.2f
        audioEngine.indicatorActive = leftIndicator || rightIndicator
        audioEngine.driftActive = isDrifting
        audioEngine.ambientBiome = currentTown.biome

        // Periodic quick save every 20 seconds of driving
        saveTimer += dt
        if (saveTimer > 20f && pendingDistanceKm > 0.05) {
            saveTimer = 0f
            onQuickSave(
                moneyLkr,
                pendingDistanceKm,
                fuelPercent.toDouble(),
                healthPercent.toDouble(),
                tukX.toDouble(),
                tukZ.toDouble(),
                tukHeading.toDouble(),
                timeHours.toDouble(),
                false
            )
            pendingDistanceKm = 0.0
        }
    }

    private fun updateWeatherAndTime(dt: Float) {
        val hillMist = if (currentTown.biome == BiomeType.TEA_HIGHLANDS) 0.35f else 0f
        when (weatherMode) {
            WeatherMode.DYNAMIC -> {
                timeHours = (timeHours + dt * 0.06f) % 24f
                val wave = sin(simClockSec * 0.045f)
                rainIntensity = if (wave > 0.45f) ((wave - 0.45f) / 0.55f).coerceIn(0f, 1f) else 0f
                cloudFactor = if (wave > 0.1f) ((wave - 0.1f) * 0.7f).coerceIn(0f, 0.7f) else 0f
                fogFactor = hillMist
            }
            WeatherMode.SUNNY -> {
                timeHours = 11.5f
                rainIntensity = 0f
                cloudFactor = 0f
                fogFactor = hillMist * 0.4f
            }
            WeatherMode.RAIN -> {
                timeHours = 15.5f
                rainIntensity = 1.0f
                cloudFactor = 0.85f
                fogFactor = 0.25f + hillMist
            }
            WeatherMode.CLOUDY -> {
                timeHours = 14.0f
                rainIntensity = 0f
                cloudFactor = 0.90f
                fogFactor = 0.15f + hillMist
            }
            WeatherMode.FOG -> {
                timeHours = 6.2f
                rainIntensity = 0f
                cloudFactor = 0.55f
                fogFactor = 0.85f
            }
            WeatherMode.MIST -> {
                timeHours = 7.4f
                rainIntensity = 0.08f
                cloudFactor = 0.65f
                fogFactor = 0.72f
            }
            WeatherMode.NIGHT -> {
                timeHours = 22.0f
                rainIntensity = 0.15f
                cloudFactor = 0.3f
                fogFactor = hillMist
            }
        }
    }

    private fun updateWiper(dt: Float) {
        val active = wiperManualOn || rainIntensity > 0.15f
        if (active) {
            wiperPhase += dt * (4.2f + rainIntensity * 1.8f)
            wiperAngleDeg = sin(wiperPhase) * 52f
        } else {
            wiperAngleDeg += (-48f - wiperAngleDeg) * (dt * 6f).coerceAtMost(1f)
        }
    }

    private fun stepTukTukPhysics(dt: Float) {
        val buttonSteer = (if (inputs.steerLeft) 1f else 0f) - (if (inputs.steerRight) 1f else 0f)
        val steerInput = (buttonSteer + inputs.steerAxis).coerceIn(-1f, 1f)
        steerVisualAngle += (steerInput * 30f - steerVisualAngle) * (dt * 11f).coerceAtMost(1f)

        val effectiveMaxSpeed = maxSpeedMs * (0.65f + 0.35f * (healthPercent / 100f))
        val prevSpeed = tukSpeed

        if (inputs.accelerate && fuelPercent > 0.1f) {
            tukSpeed += accelRate * dt
            if (tukSpeed > effectiveMaxSpeed) tukSpeed = effectiveMaxSpeed
            fuelPercent = (fuelPercent - dt * 0.18f * fuelBurnMult).coerceAtLeast(0f)
        } else if (inputs.brakeReverse) {
            if (tukSpeed > 0.8f) {
                tukSpeed -= accelRate * 1.95f * brakeForceMult * dt
            } else {
                tukSpeed -= accelRate * 0.65f * dt
                val maxRev = -6.5f
                if (tukSpeed < maxRev) tukSpeed = maxRev
            }
        } else {
            val drag = if (inputs.handbrake) 15f * brakeForceMult else 4.0f
            if (abs(tukSpeed) < drag * dt) {
                tukSpeed = 0f
            } else {
                tukSpeed -= sign(tukSpeed) * drag * dt
            }
        }

        if (inputs.handbrake && abs(tukSpeed) > 1f) {
            tukSpeed -= sign(tukSpeed) * 11f * brakeForceMult * dt
        }

        val speedNorm = (abs(tukSpeed) / maxSpeedMs).coerceIn(0f, 1f)
        val speedFactor = (abs(tukSpeed) / 6.2f).coerceIn(0f, 1f)
        val dirSign = if (tukSpeed >= -0.1f) 1f else -1f
        val wetGrip = 1f - rainIntensity * 0.12f
        val driftBoost = if (inputs.handbrake && abs(tukSpeed) > 3.5f) 1.55f else 1.0f
        val highSpeedStabilize = 1.0f - speedNorm * 0.22f
        val turnRate = steerInput * 2.25f * handlingMult * speedFactor * dirSign * driftBoost * wetGrip * highSpeedStabilize
        tukHeading += turnRate * dt

        isDrifting = abs(steerInput) > 0.35f && abs(tukSpeed) > 4.2f && (inputs.handbrake || rainIntensity > 0.6f)
        val targetDriftDeg = if (isDrifting) steerInput * 17f * dirSign else 0f
        driftAngleDeg += (targetDriftDeg - driftAngleDeg) * (dt * 7.5f).coerceAtMost(1f)

        val travelHeading = tukHeading - driftAngleDeg * (PI.toFloat() / 180f) * 0.45f
        val vx = sin(travelHeading) * tukSpeed
        val vz = cos(travelHeading) * tukSpeed
        val nextX = (tukX + vx * dt).coerceIn(SriLankaGeography.ISLAND_MIN_X, SriLankaGeography.ISLAND_MAX_X)
        val nextZ = (tukZ + vz * dt).coerceIn(SriLankaGeography.ISLAND_MIN_Z, SriLankaGeography.ISLAND_MAX_Z)

        // Resolve Colombo core building collisions
        var resolvedX = nextX
        var resolvedZ = nextZ
        var collided = false
        val radius = 1.05f
        if (resolvedX in -135f..135f && resolvedZ in -135f..135f) {
            for (box in ColomboWorldMap.colliders) {
                if (resolvedX + radius > box.minX && resolvedX - radius < box.maxX &&
                    resolvedZ + radius > box.minZ && resolvedZ - radius < box.maxZ
                ) {
                    collided = true
                    val penLeft = abs((resolvedX + radius) - box.minX)
                    val penRight = abs(box.maxX - (resolvedX - radius))
                    val penTop = abs((resolvedZ + radius) - box.minZ)
                    val penBot = abs(box.maxZ - (resolvedZ - radius))
                    val minPen = minOf(penLeft, penRight, penTop, penBot)
                    when (minPen) {
                        penLeft -> resolvedX = box.minX - radius
                        penRight -> resolvedX = box.maxX + radius
                        penTop -> resolvedZ = box.minZ - radius
                        else -> resolvedZ = box.maxZ + radius
                    }
                }
            }
        }

        if (collided && abs(tukSpeed) > 4.5f) {
            healthPercent = (healthPercent - abs(tukSpeed) * 0.35f).coerceAtLeast(10f)
            tukSpeed *= -0.25f
            suspBounceVel += 0.7f
            audioEngine.triggerSuspensionBump()
        }

        if (speedBumpCooldownSec <= 0f && abs(tukSpeed) > 2.2f) {
            for (bump in ColomboWorldMap.speedBumps) {
                val bdx = resolvedX - bump.x
                val bdz = resolvedZ - bump.z
                if (bdx * bdx + bdz * bdz < 3.6f) {
                    val kick = (abs(tukSpeed) * 0.14f).coerceIn(0.45f, 1.55f)
                    suspBounceVel += kick
                    pitchTiltVel += 24f
                    speedBumpCooldownSec = 0.85f
                    audioEngine.triggerSuspensionBump()
                    break
                }
            }
        }

        val movedDist = sqrt((resolvedX - tukX) * (resolvedX - tukX) + (resolvedZ - tukZ) * (resolvedZ - tukZ))
        pendingDistanceKm += movedDist / 1000.0
        tukX = resolvedX
        tukZ = resolvedZ
        footX = tukX
        footZ = tukZ

        wheelSpinAngle += (tukSpeed / 0.24f) * dt * (180f / PI.toFloat())
        val accelDelta = (tukSpeed - prevSpeed) / dt
        val targetPitch = (-accelDelta * 0.34f).coerceIn(-5.5f, 5.5f)
        val targetRoll = (-steerInput * speedNorm * 8.2f).coerceIn(-9f, 9f)
        val roadChatter = sin(simClockSec * 22f) * speedNorm * 0.006f

        val springK = 74f + suspensionLevelNum * 8f
        val damping = 10.5f + suspensionLevelNum * 1.2f

        val pitchAcc = (targetPitch - pitchTiltDeg) * springK - pitchTiltVel * damping
        pitchTiltVel += pitchAcc * dt
        pitchTiltDeg = (pitchTiltDeg + pitchTiltVel * dt).coerceIn(-7.5f, 7.5f)

        val rollAcc = (targetRoll - rollTiltDeg) * springK - rollTiltVel * damping
        rollTiltVel += rollAcc * dt
        rollTiltDeg = (rollTiltDeg + rollTiltVel * dt).coerceIn(-10.5f, 10.5f)

        val bounceAcc = (roadChatter - suspBounce) * springK - suspBounceVel * (damping * 0.85f)
        suspBounceVel += bounceAcc * dt
        suspBounce = (suspBounce + suspBounceVel * dt).coerceIn(-0.08f, 0.24f)
    }

    private fun stepOnFoot(dt: Float) {
        val buttonSteer = (if (inputs.steerLeft) 1f else 0f) - (if (inputs.steerRight) 1f else 0f)
        val steerInput = (buttonSteer + inputs.steerAxis).coerceIn(-1f, 1f)
        footHeading += steerInput * 2.8f * dt
        val walkSpeed = when {
            inputs.accelerate -> 5.2f
            inputs.brakeReverse -> -2.8f
            else -> 0f
        }
        if (abs(walkSpeed) > 0.1f) {
            val nx = (footX + sin(footHeading) * walkSpeed * dt).coerceIn(SriLankaGeography.ISLAND_MIN_X, SriLankaGeography.ISLAND_MAX_X)
            val nz = (footZ + cos(footHeading) * walkSpeed * dt).coerceIn(SriLankaGeography.ISLAND_MIN_Z, SriLankaGeography.ISLAND_MAX_Z)
            var blocked = false
            if (nx in -135f..135f && nz in -135f..135f) {
                for (box in ColomboWorldMap.colliders) {
                    if (nx + 0.45f > box.minX && nx - 0.45f < box.maxX &&
                        nz + 0.45f > box.minZ && nz - 0.45f < box.maxZ
                    ) {
                        blocked = true
                        break
                    }
                }
            }
            if (!blocked) {
                footX = nx
                footZ = nz
            }
            footWalkPhase += dt * 9f
        }
    }

    fun isGreenLightForAxis(inter: TrafficIntersection, movingAlongZ: Boolean): Boolean {
        val cycle = (simClockSec + inter.phaseOffsetSec) % 24f
        return if (movingAlongZ) cycle < 10f else (cycle in 12f..22f)
    }

    private fun stepTraffic(dt: Float) {
        for (i in traffic.indices) {
            val agent = traffic[i]
            if (agent.turnCooldownSec > 0f) {
                agent.turnCooldownSec = (agent.turnCooldownSec - dt).coerceAtLeast(0f)
            }

            val dirX = sin(agent.headingRad)
            val dirZ = cos(agent.headingRad)
            val alongZ = abs(dirZ) > abs(dirX)

            var shouldStop = false
            for (inter in ColomboWorldMap.intersections) {
                val dx = inter.x - agent.x
                val dz = inter.z - agent.z
                val forwardDot = dx * dirX + dz * dirZ
                val perpDist = abs(dx * dirZ - dz * dirX)
                if (perpDist < 4.5f && forwardDot in 5.8f..12.5f) {
                    if (!isGreenLightForAxis(inter, alongZ)) {
                        shouldStop = true
                        break
                    }
                }
                if (agent.turnCooldownSec <= 0f && abs(dx) < 2.8f && abs(dz) < 2.8f) {
                    val hash = ((agent.agentId + (inter.x.toInt() + inter.z.toInt())) and 3)
                    if (hash == 0) {
                        val turnRight = ((agent.agentId + inter.x.toInt()) and 1) == 0
                        agent.headingRad += if (turnRight) -(PI.toFloat() / 2f) else (PI.toFloat() / 2f)
                        val ndx = sin(agent.headingRad)
                        val ndz = cos(agent.headingRad)
                        val laneLeftX = -ndz * 2.5f
                        val laneLeftZ = ndx * 2.5f
                        agent.x = inter.x + laneLeftX + ndx * 3.2f
                        agent.z = inter.z + laneLeftZ + ndz * 3.2f
                        agent.turnCooldownSec = 6.0f
                    } else {
                        agent.turnCooldownSec = 4.0f
                    }
                }
            }

            val pdx = tukX - agent.x
            val pdz = tukZ - agent.z
            val pFwd = pdx * dirX + pdz * dirZ
            val pPerp = abs(pdx * dirZ - pdz * dirX)
            if (pPerp < 2.2f && pFwd in 1.5f..8.5f) {
                shouldStop = true
            }

            if (!shouldStop) {
                for (j in traffic.indices) {
                    if (i == j) continue
                    val other = traffic[j]
                    val odx = other.x - agent.x
                    val odz = other.z - agent.z
                    val oFwd = odx * dirX + odz * dirZ
                    val oPerp = abs(odx * dirZ - odz * dirX)
                    if (oPerp < 2.0f && oFwd in 1.8f..9.5f) {
                        shouldStop = true
                        break
                    }
                }
            }

            agent.isBraking = shouldStop
            val targetSpeed = if (shouldStop) 0f else agent.maxSpeedMs
            agent.speedMs += (targetSpeed - agent.speedMs) * (dt * 4.2f).coerceAtMost(1f)
            agent.x += sin(agent.headingRad) * agent.speedMs * dt
            agent.z += cos(agent.headingRad) * agent.speedMs * dt
            agent.wheelAngle += (agent.speedMs / 0.35f) * dt * (180f / PI.toFloat())

            if (agent.x > 125f) agent.x = -125f
            if (agent.x < -125f) agent.x = 125f
            if (agent.z > 125f) agent.z = -125f
            if (agent.z < -125f) agent.z = 125f

            if (playerInVehicle) {
                val bdx = tukX - agent.x
                val bdz = tukZ - agent.z
                val distSq = bdx * bdx + bdz * bdz
                val minSep = if (agent.type == TrafficType.BUS) 2.6f else 2.0f
                if (distSq < minSep * minSep && distSq > 0.001f) {
                    val d = sqrt(distSq)
                    tukX += (bdx / d) * (minSep - d)
                    tukZ += (bdz / d) * (minSep - d)
                    if (abs(tukSpeed) > 4f) {
                        healthPercent = (healthPercent - 2.5f).coerceAtLeast(10f)
                        tukSpeed *= 0.35f
                        audioEngine.triggerSuspensionBump()
                    }
                }
            }
        }
    }

    private fun stepNpcs(dt: Float) {
        for (npc in npcs) {
            npc.wavePhase += dt * 4.5f
            val dirX = sin(npc.headingRad)
            val dirZ = cos(npc.headingRad)
            val movingAlongZ = abs(dirZ) > abs(dirX)

            var waitingAtCrosswalk = false
            for (inter in ColomboWorldMap.intersections) {
                val dx = inter.x - npc.x
                val dz = inter.z - npc.z
                val fwd = dx * dirX + dz * dirZ
                if (fwd in 5.8f..7.2f && abs(dx * dirZ - dz * dirX) < 8.5f) {
                    if (!isGreenLightForAxis(inter, movingAlongZ)) {
                        waitingAtCrosswalk = true
                        break
                    }
                }
            }

            if (waitingAtCrosswalk) {
                npc.behavior = NpcBehavior.WAITING_CROSSING
            } else {
                val insideCrosswalk = ColomboWorldMap.roadCoords.any { rc ->
                    abs(npc.x - rc) < 5.5f || abs(npc.z - rc) < 5.5f
                }
                npc.behavior = if (insideCrosswalk) NpcBehavior.CROSSING else NpcBehavior.WALKING
                npc.x += dirX * npc.speedMs * dt
                npc.z += dirZ * npc.speedMs * dt
                npc.walkPhase += dt * 6.5f
                if (npc.x > 118f || npc.x < -118f || npc.z > 118f || npc.z < -118f) {
                    npc.headingRad += PI.toFloat()
                }
            }
        }
    }

    private fun stepRain(dt: Float) {
        if (rainIntensity < 0.05f) return
        val px = if (playerInVehicle) tukX else footX
        val pz = if (playerInVehicle) tukZ else footZ
        for (drop in rainDrops) {
            drop.y -= drop.speedY * dt
            if (drop.y < groundY) {
                drop.x = px + (Random.nextFloat() - 0.5f) * 34f
                drop.z = pz + (Random.nextFloat() - 0.5f) * 34f
                drop.y = groundY + 11f + Random.nextFloat() * 5f
            }
        }
        for (splash in rainSplashes) {
            splash.life -= dt * (1.8f + rainIntensity)
            if (splash.life <= 0f) {
                splash.x = px + (Random.nextFloat() - 0.5f) * 26f
                splash.z = pz + (Random.nextFloat() - 0.5f) * 26f
                splash.life = 0.6f + Random.nextFloat() * 0.5f
            }
        }
    }

    private fun stepGpsGuidance() {
        val nextWp = gpsWaypoints.firstOrNull { wp ->
            val dx = wp.x - tukX
            val dz = wp.z - tukZ
            dx * dx + dz * dz > 400f
        } ?: gpsWaypoints.lastOrNull()

        if (nextWp != null) {
            gpsHeadingRad = atan2(nextWp.x - tukX, nextWp.z - tukZ)
            val dx = nextWp.x - tukX
            val dz = nextWp.z - tukZ
            if (dx * dx + dz * dz < 1600f && lastSpokenGpsTown != nextWp.label) {
                lastSpokenGpsTown = nextWp.label
                audioEngine.speakNavigationCue(
                    englishText = "Approaching ${nextWp.label} via ${nextWp.roadCategory.label}",
                    sinhalaText = "${nextWp.sinhalaLabel} වෙත ළඟා වෙමින් පවතී.",
                    singlishText = "${nextWp.label} wetha langa wemin pawathi.",
                    language = appLanguage
                )
            }
        }
    }

    private fun stepMissionLogic(dt: Float) {
        if (!playerInVehicle) return

        when (missionStage) {
            MissionStage.WAITING_PICKUP -> {
                val dx = tukX - activePickup.x
                val dz = tukZ - activePickup.z
                if (dx * dx + dz * dz < 85f && abs(tukSpeed) < 6.5f) {
                    missionStage = MissionStage.BOARDING
                    passengerAnimX = activePickup.x
                    passengerAnimZ = activePickup.z
                    passengerAnimProgress = 0f
                    passengerAnimWalkPhase = 0f
                    midRideSpoken = false

                    queueConversation(
                        firstSpeaker = activePassengerName,
                        firstSinhala = "ආයුබෝවන්! කොහෙටද යන්න ඕනේ? ${activeDropoff.sinhalaName}ට ගාණ කීයද?",
                        firstSinglish = "Ayubowan! Kohetada yanna one? ${activeDropoff.name} ta gana keeyada?",
                        firstEnglish = "Hello! Going to ${activeDropoff.name} — how much is the fare?",
                        firstFemale = activePassengerFemale,
                        replySpeaker = "Driver (You)",
                        replySinhala = "ඔව් මහත්තයා, නගින්න.",
                        replySinglish = "Ow mahaththaya, naginna.",
                        replyEnglish = "Yes, please hop in!",
                        replyFemale = false
                    )
                    recomputeGpsRoute()
                }
            }
            MissionStage.BOARDING -> {
                tukSpeed *= 0.85f
                passengerAnimProgress = (passengerAnimProgress + dt / 1.35f).coerceIn(0f, 1f)
                val doorX = tukX - cos(tukHeading) * 0.65f
                val doorZ = tukZ + sin(tukHeading) * 0.65f
                passengerAnimX = activePickup.x + (doorX - activePickup.x) * passengerAnimProgress
                passengerAnimZ = activePickup.z + (doorZ - activePickup.z) * passengerAnimProgress
                passengerAnimHeading = atan2(doorX - activePickup.x, doorZ - activePickup.z)
                passengerAnimWalkPhase += dt * 10f
                if (passengerAnimProgress >= 1f) {
                    missionStage = MissionStage.RIDING_TO_DROPOFF
                }
            }
            MissionStage.RIDING_TO_DROPOFF -> {
                val dx = tukX - activeDropoff.x
                val dz = tukZ - activeDropoff.z
                val distSq = dx * dx + dz * dz
                val totalDx = activeDropoff.x - activePickup.x
                val totalDz = activeDropoff.z - activePickup.z
                val halfSq = (totalDx * totalDx + totalDz * totalDz) * 0.25f

                if (!midRideSpoken && distSq < halfSq) {
                    midRideSpoken = true
                    queueConversation(
                        firstSpeaker = activePassengerName,
                        firstSinhala = "ටිකක් ඉක්මනට යමුද?",
                        firstSinglish = "Tikak ikmanata yamuda?",
                        firstEnglish = "Can we go a bit faster?",
                        firstFemale = activePassengerFemale,
                        replySpeaker = "Driver (You)",
                        replySinhala = "හරි මහත්තයා, යමු.",
                        replySinglish = "Hari mahaththaya, yamu.",
                        replyEnglish = "Sure, let's move!",
                        replyFemale = false
                    )
                }

                if (distSq < 95f && abs(tukSpeed) < 7.0f) {
                    val earned = currentFareLkr
                    moneyLkr += earned
                    dailyEarningsLkr += earned
                    reputation += if (activeTripDistanceM > 2000L) 20L else 10L
                    audioEngine.triggerCoinChime()

                    exitStartX = tukX - cos(tukHeading) * 0.65f
                    exitStartZ = tukZ + sin(tukHeading) * 0.65f
                    exitTargetX = activeDropoff.x
                    exitTargetZ = activeDropoff.z
                    exitPassengerFemale = activePassengerFemale
                    passengerAnimX = exitStartX
                    passengerAnimZ = exitStartZ
                    passengerAnimProgress = 0f
                    passengerAnimWalkPhase = 0f
                    missionStage = MissionStage.EXITING

                    queueConversation(
                        firstSpeaker = "$activePassengerName • +Rs. $earned",
                        firstSinhala = "කරුණාකර මෙතන නවත්වන්න. ස්තූතියි!",
                        firstSinglish = "Karunakara methana nawaththanna. Sthuthiyi!",
                        firstEnglish = "Please stop here. Thank you!",
                        firstFemale = activePassengerFemale,
                        replySpeaker = "Driver (You)",
                        replySinhala = "ස්තූතියි! පරිස්සමින් බහින්න.",
                        replySinglish = "Sthuthiyi! Parissamin bahinna.",
                        replyEnglish = "Thank you! Step out safely.",
                        replyFemale = false
                    )

                    onTripCompleted(
                        activePickup.name,
                        activeDropoff.name,
                        activePassengerName,
                        activeTripDistanceM,
                        earned,
                        fuelPercent.toDouble(),
                        healthPercent.toDouble(),
                        tukX.toDouble(),
                        tukZ.toDouble(),
                        tukHeading.toDouble(),
                        timeHours.toDouble()
                    )
                    pendingDistanceKm = 0.0
                }
            }
            MissionStage.EXITING -> {
                tukSpeed *= 0.85f
                passengerAnimProgress = (passengerAnimProgress + dt / 1.35f).coerceIn(0f, 1f)
                passengerAnimX = exitStartX + (exitTargetX - exitStartX) * passengerAnimProgress
                passengerAnimZ = exitStartZ + (exitTargetZ - exitStartZ) * passengerAnimProgress
                passengerAnimHeading = atan2(exitTargetX - exitStartX, exitTargetZ - exitStartZ)
                passengerAnimWalkPhase += dt * 9f
                if (passengerAnimProgress >= 1f) {
                    assignNextHire()
                }
            }
        }
    }

    private fun stepDialogueQueue(dt: Float) {
        activeDialogue?.let { d ->
            val rem = d.remainingSec - dt
            activeDialogue = if (rem <= 0f) null else d.copy(remainingSec = rem)
        }
        val iter = dialogueQueue.iterator()
        while (iter.hasNext()) {
            val q = iter.next()
            q.delaySec -= dt
            if (q.delaySec <= 0f) {
                showDialogue(
                    speaker = q.speakerLabel,
                    sinhala = q.sinhala,
                    singlish = q.singlish,
                    english = q.english,
                    isFemale = q.isFemale,
                    queueAdd = true
                )
                iter.remove()
            }
        }
    }

    fun isExitingPassengerFemale(): Boolean = exitPassengerFemale

    fun buildHudSnapshot(): HudSnapshot {
        val px = if (playerInVehicle) tukX else footX
        val pz = if (playerInVehicle) tukZ else footZ
        val pHead = if (playerInVehicle) tukHeading else footHeading

        val (tx, tz) = getCurrentTargetCoords()
        val tdx = tx - px
        val tdz = tz - pz
        val targetDistM = (sqrt(tdx * tdx + tdz * tdz) * 5f).toInt()

        val (petrolX, petrolZ) = ColomboWorldData.findNearestPetrolOrTownStation(tukX, tukZ)
        val atPetrol = ((tukX - petrolX) * (tukX - petrolX) + (tukZ - petrolZ) * (tukZ - petrolZ)) < 280f

        val nearestLandmark = if (px in -135f..135f && pz in -135f..135f) {
            ColomboWorldData.landmarks.minByOrNull { lm ->
                (lm.x - px) * (lm.x - px) + (lm.z - pz) * (lm.z - pz)
            }?.district ?: "Colombo"
        } else {
            if (appLanguage == AppLanguage.SI) currentTown.sinhalaName else currentTown.name
        }

        val weatherText = when {
            rainIntensity > 0.35f -> if (appLanguage == AppLanguage.SI) "මෝසම් වැස්ස" else "Monsoon Rain"
            fogFactor > 0.55f -> if (appLanguage == AppLanguage.SI) "මීදුම" else "Mist / Fog"
            cloudFactor > 0.65f -> if (appLanguage == AppLanguage.SI) "වලාකුළු" else "Cloudy"
            timeHours < 6.5f || timeHours > 19.2f -> if (appLanguage == AppLanguage.SI) "රාත්‍රිය" else "Island Night"
            timeHours in 16.8f..19.2f -> if (appLanguage == AppLanguage.SI) "හිරු බැස යෑම" else "Golden Sunset"
            timeHours in 6.5f..8.5f -> if (appLanguage == AppLanguage.SI) "හිරු උදාව" else "Sunrise"
            else -> if (appLanguage == AppLanguage.SI) "හිරු එළිය" else "Tropical Sun"
        }

        val nextWp = gpsWaypoints.firstOrNull()
        val gpsText = when {
            customGpsLabel != null -> "GPS -> $customGpsLabel (${targetDistM}m)"
            nextWp != null -> "${nextWp.roadCategory.label} -> ${if (appLanguage == AppLanguage.SI) nextWp.sinhalaLabel else nextWp.label}"
            else -> "${targetDistM}m"
        }

        val hr24 = timeHours.toInt() % 24
        val min = ((timeHours - timeHours.toInt()) * 60).toInt().coerceIn(0, 59)
        val amPm = if (hr24 >= 12) "PM" else "AM"
        val hr12 = when {
            hr24 == 0 -> 12
            hr24 > 12 -> hr24 - 12
            else -> hr24
        }
        val timeText = String.format("%d:%02d %s", hr12, min, amPm)
        val nearTuk = ((footX - tukX) * (footX - tukX) + (footZ - tukZ) * (footZ - tukZ)) < 20f

        return HudSnapshot(
            speedKmh = abs(tukSpeed * 3.6f).toInt(),
            isReverse = tukSpeed < -0.5f,
            fuelPercent = fuelPercent,
            healthPercent = healthPercent,
            moneyLkr = moneyLkr,
            dailyEarningsLkr = dailyEarningsLkr,
            reputation = reputation,
            headlightsOn = headlightsOn,
            wiperOn = wiperManualOn || rainIntensity > 0.15f,
            driftActive = isDrifting,
            leftIndicatorOn = leftIndicator,
            rightIndicatorOn = rightIndicator,
            cameraMode = cameraMode,
            playerInVehicle = playerInVehicle,
            nearVehicleForEnter = nearTuk,
            atPetrolStation = atPetrol && playerInVehicle,
            missionStage = missionStage,
            passengerName = activePassengerName,
            passengerRole = activePassengerRole,
            pickupName = activePickup.name,
            dropoffName = customGpsLabel ?: activeDropoff.name,
            targetX = tx,
            targetZ = tz,
            targetDistanceM = targetDistM,
            gpsInstruction = gpsText,
            currentFareLkr = currentFareLkr,
            dialogue = activeDialogue,
            weatherLabel = weatherText,
            timeLabel = timeText,
            playerX = px,
            playerZ = pz,
            playerHeadingRad = pHead,
            tukX = tukX,
            tukZ = tukZ,
            trafficDots = traffic.map { MiniMapDot(it.x, it.z, it.type == TrafficType.BUS) },
            nearbyLandmarkName = nearestLandmark,
            currentProvinceName = if (appLanguage == AppLanguage.SI) currentTown.province.titleSi else currentTown.province.titleEn,
            elevationMeters = (groundY * 45f).toInt(),
            language = appLanguage
        )
    }

    private fun initTrafficPool() {
        traffic.clear()
        val coords = ColomboWorldMap.roadCoords
        val specs = listOf(
            Triple(TrafficType.BUS, 10.5f, Triple(0.85f, 0.16f, 0.16f)),
            Triple(TrafficType.VAN, 11.5f, Triple(0.95f, 0.74f, 0.12f)),
            Triple(TrafficType.CAR, 13.5f, Triple(0.24f, 0.50f, 0.78f)),
            Triple(TrafficType.TUKTUK, 11.0f, Triple(0.18f, 0.65f, 0.36f)),
            Triple(TrafficType.TRUCK, 9.2f, Triple(0.20f, 0.48f, 0.68f)),
            Triple(TrafficType.CAR, 14.0f, Triple(0.88f, 0.88f, 0.90f)),
            Triple(TrafficType.BUS, 10.0f, Triple(0.16f, 0.42f, 0.78f)),
            Triple(TrafficType.MOTORCYCLE, 15.0f, Triple(0.18f, 0.18f, 0.22f)),
            Triple(TrafficType.TUKTUK, 10.5f, Triple(0.88f, 0.24f, 0.22f)),
            Triple(TrafficType.CAR, 13.0f, Triple(0.68f, 0.20f, 0.26f)),
            Triple(TrafficType.VAN, 11.2f, Triple(0.95f, 0.76f, 0.14f)),
            Triple(TrafficType.CAR, 13.2f, Triple(0.22f, 0.62f, 0.56f)),
            Triple(TrafficType.TUKTUK, 10.8f, Triple(0.92f, 0.64f, 0.14f)),
            Triple(TrafficType.TRUCK, 9.5f, Triple(0.62f, 0.32f, 0.20f))
        )
        for ((i, s) in specs.withIndex()) {
            val road = coords[i % coords.size]
            val alongZ = i % 2 == 0
            val dirPositive = (i / 2) % 2 == 0
            val laneOffset = if (dirPositive) 2.5f else -2.5f
            val posAlong = -100f + (i * 17f) % 200f
            val (x, z, head) = if (alongZ) {
                Triple(road - laneOffset, posAlong, if (dirPositive) 0f else PI.toFloat())
            } else {
                Triple(posAlong, road + laneOffset, if (dirPositive) (PI / 2f).toFloat() else (-PI / 2f).toFloat())
            }
            traffic.add(
                TrafficAgent(
                    x = x,
                    z = z,
                    headingRad = head,
                    speedMs = s.second,
                    maxSpeedMs = s.second,
                    type = s.first,
                    colorR = s.third.first,
                    colorG = s.third.second,
                    colorB = s.third.third,
                    agentId = i
                )
            )
        }
    }

    private fun initNpcPool() {
        npcs.clear()
        val roles = NpcRole.entries
        val coords = ColomboWorldMap.roadCoords
        for (i in 0 until 24) {
            val role = roles[i % roles.size]
            val road = coords[i % coords.size]
            val side = if (i % 2 == 0) 7.1f else -7.1f
            val walkZ = i % 3 != 0
            val posAlong = -95f + (i * 19f) % 190f
            val (x, z, head) = if (walkZ) {
                Triple(road + side, posAlong, if (i % 2 == 0) 0f else PI.toFloat())
            } else {
                Triple(posAlong, road + side, if (i % 2 == 0) (PI / 2f).toFloat() else (-PI / 2f).toFloat())
            }
            npcs.add(
                NpcAgent(
                    x = x,
                    z = z,
                    headingRad = head,
                    speedMs = if (role == NpcRole.ELDERLY) 0.9f else 1.45f,
                    role = role,
                    walkPhase = i * 0.6f,
                    wavePhase = i * 0.9f
                )
            )
        }
    }

    private fun initRainPool() {
        rainDrops.clear()
        for (i in 0 until 160) {
            rainDrops.add(
                RainDrop(
                    x = (Random.nextFloat() - 0.5f) * 34f,
                    y = Random.nextFloat() * 14f,
                    z = (Random.nextFloat() - 0.5f) * 34f,
                    speedY = 18f + Random.nextFloat() * 6f
                )
            )
        }
        rainSplashes.clear()
        for (i in 0 until 32) {
            rainSplashes.add(
                RainSplash(
                    x = (Random.nextFloat() - 0.5f) * 26f,
                    z = (Random.nextFloat() - 0.5f) * 26f,
                    life = Random.nextFloat()
                )
            )
        }
    }
}
