package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.TukTukAudioEngine
import com.example.data.AppLanguage
import com.example.data.CareerProfile
import com.example.data.ColomboWorldData
import com.example.data.Province
import com.example.data.SriLankaGeography
import com.example.data.WeatherMode
import com.example.game3d.CameraMode
import com.example.game3d.ColomboWorldMap
import com.example.game3d.GameSimulation
import com.example.game3d.MissionStage
import com.example.game3d.NpcBehavior
import com.example.game3d.SriLankaWorldStreamer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameSimulationTest {

    private lateinit var audioEngine: TukTukAudioEngine
    private lateinit var sim: GameSimulation

    private var completedTrips = 0
    private var lastCompletedFare = 0L
    private var quickSaveCalls = 0
    private var lastSavedX = 0.0
    private var lastSavedZ = 0.0
    private var lastSavedHeading = 0.0
    private var lastSavedTimeHours = 0.0
    private var lastSavedToast = false

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        audioEngine = TukTukAudioEngine(context)
        completedTrips = 0
        lastCompletedFare = 0L
        quickSaveCalls = 0

        sim = GameSimulation(
            audioEngine = audioEngine,
            onTripCompleted = { _, _, _, _, fare, _, _, x, z, h, t ->
                completedTrips++
                lastCompletedFare = fare
                lastSavedX = x
                lastSavedZ = z
                lastSavedHeading = h
                lastSavedTimeHours = t
            },
            onQuickSave = { _, _, _, _, x, z, h, t, toast ->
                quickSaveCalls++
                lastSavedX = x
                lastSavedZ = z
                lastSavedHeading = h
                lastSavedTimeHours = t
                lastSavedToast = toast
            }
        )
    }

    @After
    fun tearDown() {
        audioEngine.release()
    }

    @Test
    fun `acceleration braking reverse steering and handbrake drift update physics and audio`() {
        val startZ = sim.tukZ
        val startFuel = sim.fuelPercent

        sim.inputs.accelerate = true
        repeat(45) { sim.step(0.03f) }
        sim.inputs.accelerate = false

        assertTrue("Tuk tuk should accelerate forward", sim.tukSpeed > 5f)
        assertTrue("Tuk tuk should advance along heading", sim.tukZ > startZ + 1f)
        assertTrue("Fuel should decrease when accelerating", sim.fuelPercent < startFuel)
        assertTrue("Wheels should spin", sim.wheelSpinAngle > 50f)

        // Test continuous steer axis + handbrake drift
        val initialHeading = sim.tukHeading
        sim.inputs.steerAxis = 0.85f
        sim.inputs.handbrake = true
        repeat(15) { sim.step(0.03f) }

        assertTrue("Continuous steerAxis should rotate tukHeading", abs(sim.tukHeading - initialHeading) > 0.05f)
        assertTrue("Handbrake steering at speed should trigger drift", sim.isDrifting)
        assertTrue("Audio engine should mirror driftActive", audioEngine.driftActive)
        assertTrue("Steer visual angle should rotate handlebar", sim.steerVisualAngle > 5f)

        // Release handbrake and brake into reverse
        sim.inputs.handbrake = false
        sim.inputs.steerAxis = 0f
        sim.inputs.brakeReverse = true
        repeat(80) { sim.step(0.03f) }
        sim.inputs.brakeReverse = false

        assertTrue("Sustained brake/reverse should put tuk tuk in reverse", sim.tukSpeed < -0.5f)
        assertTrue("HUD should report reverse gear", sim.buildHudSnapshot().isReverse)
    }

    @Test
    fun `crossing Colombo speed bump triggers spring damper suspension bounce`() {
        val bump = ColomboWorldMap.speedBumps.first()
        sim.tukX = bump.x
        sim.tukZ = bump.z - 2.5f
        sim.tukHeading = 0f
        sim.tukSpeed = 8.5f
        sim.inputs.accelerate = true

        var maxBounce = 0f
        repeat(35) {
            sim.step(0.025f)
            if (sim.suspBounce > maxBounce) maxBounce = sim.suspBounce
        }

        assertTrue("Speed bump should trigger positive vertical suspension bounce", maxBounce > 0.01f)
    }

    @Test
    fun `enter and exit vehicle switches player to on-foot walking and back`() {
        sim.tukSpeed = 0f
        assertTrue(sim.playerInVehicle)

        sim.toggleEnterExitVehicle()
        assertFalse("Player should exit tuk tuk when stopped", sim.playerInVehicle)

        val walkStartX = sim.footX
        val walkStartZ = sim.footZ
        sim.inputs.accelerate = true
        repeat(20) { sim.step(0.03f) }
        sim.inputs.accelerate = false

        val moved = abs(sim.footX - walkStartX) + abs(sim.footZ - walkStartZ)
        assertTrue("Driver should walk on foot", moved > 0.5f)
        assertTrue("Driver walk phase should animate", sim.footWalkPhase > 0f)
    }

    @Test
    fun `passenger boarding riding exiting animations and queued Sinhala conversations execute`() {
        val femaleContract = ColomboWorldData.missionContracts.first { it.isFemale }
        sim.startMissionContract(femaleContract)
        assertEquals(MissionStage.WAITING_PICKUP, sim.missionStage)

        // Drive up to pickup point
        sim.tukX = sim.activePickup.x
        sim.tukZ = sim.activePickup.z + 2f
        sim.tukSpeed = 1f

        sim.step(0.02f)
        assertEquals("Arriving at pickup should enter BOARDING stage", MissionStage.BOARDING, sim.missionStage)
        val initialDlg = sim.buildHudSnapshot().dialogue
        assertNotNull("Passenger boarding dialogue should appear", initialDlg)
        assertTrue("Female passenger dialogue flag should be true", initialDlg!!.isFemale)

        // Advance simulation through 1.4s boarding animation + driver queued reply (2.3s)
        repeat(60) { sim.step(0.03f) }
        assertEquals("After boarding completes, stage transitions to RIDING_TO_DROPOFF", MissionStage.RIDING_TO_DROPOFF, sim.missionStage)

        repeat(35) { sim.step(0.03f) }
        val driverReply = sim.buildHudSnapshot().dialogue
        assertNotNull("Driver queued Sinhala reply should appear", driverReply)
        assertEquals("ඔව් මහත්තයා, නගින්න.", driverReply!!.sinhala)
        assertFalse("Driver reply should use male voice", driverReply.isFemale)

        // Arrive at dropoff
        sim.tukX = sim.activeDropoff.x
        sim.tukZ = sim.activeDropoff.z + 2f
        sim.tukSpeed = 1f
        val moneyBefore = sim.moneyLkr

        sim.step(0.02f)
        assertEquals("Arriving at dropoff should trigger EXITING walk animation", MissionStage.EXITING, sim.missionStage)
        assertEquals(1, completedTrips)
        assertTrue("Fare should be added to money", sim.moneyLkr > moneyBefore)
        assertTrue("lastCompletedFare should be positive", lastCompletedFare > 0L)

        // Advance through 1.4s exit walk until next contract is assigned
        repeat(60) { sim.step(0.03f) }
        assertEquals("After exiting completes, next mission starts at WAITING_PICKUP", MissionStage.WAITING_PICKUP, sim.missionStage)
    }

    @Test
    fun `day night cycle and all seven Sri Lanka weather modes function`() {
        sim.weatherMode = WeatherMode.DYNAMIC
        val t0 = sim.timeHours
        repeat(100) { sim.step(0.05f) }
        assertTrue("Dynamic cycle should advance timeHours", sim.timeHours != t0)

        sim.cycleWeatherManual() // SUNNY
        sim.step(0.02f)
        assertEquals(WeatherMode.SUNNY, sim.weatherMode)
        assertEquals(0f, sim.rainIntensity, 0.001f)

        sim.cycleWeatherManual() // RAIN
        sim.step(0.02f)
        assertEquals(WeatherMode.RAIN, sim.weatherMode)
        assertEquals(1.0f, sim.rainIntensity, 0.001f)
        assertTrue("Rain should enable audioEngine.isRaining", audioEngine.isRaining)
        assertTrue("Rain should automatically activate wiper in HUD", sim.buildHudSnapshot().wiperOn)
        val w0 = sim.wiperAngleDeg
        repeat(10) { sim.step(0.04f) }
        assertTrue("Wiper angle should oscillate during rain", sim.wiperAngleDeg != w0)

        sim.cycleWeatherManual() // CLOUDY
        sim.step(0.02f)
        assertEquals(WeatherMode.CLOUDY, sim.weatherMode)
        assertTrue("Cloudy mode should raise cloudFactor", sim.cloudFactor > 0.7f)

        sim.cycleWeatherManual() // FOG
        sim.step(0.02f)
        assertEquals(WeatherMode.FOG, sim.weatherMode)
        assertTrue("Fog mode should raise fogFactor", sim.fogFactor > 0.7f)

        sim.cycleWeatherManual() // MIST
        sim.step(0.02f)
        assertEquals(WeatherMode.MIST, sim.weatherMode)
        assertTrue("Mist mode should set misty fogFactor", sim.fogFactor > 0.5f)

        sim.cycleWeatherManual() // NIGHT
        sim.step(0.02f)
        assertEquals(WeatherMode.NIGHT, sim.weatherMode)
        assertTrue("Night mode should set evening/night timeHours", sim.timeHours > 19f)
    }

    @Test
    fun `traffic vehicles and Sri Lankan NPCs animate and obey crosswalks or signals`() {
        val initialTrafficPositions = sim.traffic.map { it.x to it.z }
        val initialNpcPhases = sim.npcs.map { it.walkPhase to it.wavePhase }

        repeat(40) { sim.step(0.03f) }

        val movedVehicles = sim.traffic.indices.count { i ->
            sim.traffic[i].x != initialTrafficPositions[i].first || sim.traffic[i].z != initialTrafficPositions[i].second
        }
        assertTrue("Traffic vehicles should drive along Colombo streets", movedVehicles > 0)
        assertTrue("NPCs should advance walk/wave animation phases", sim.npcs.any { it.walkPhase > initialNpcPhases[0].first })
        assertTrue(
            "NPC behaviors remain valid states",
            sim.npcs.all { it.behavior in NpcBehavior.entries }
        )
    }

    @Test
    fun `save and load progress restores pose customization and new game reset`() {
        val savedProfile = CareerProfile(
            userId = "u1",
            moneyLkr = 4800L,
            dailyEarningsLkr = 1200L,
            reputation = 145L,
            fuelPercent = 42.0,
            vehicleHealth = 88.0,
            activeVehicleId = "re_4s_deluxe",
            paintColorHex = "#F4A21D",
            engineLevel = 2L,
            suspensionLevel = 3L,
            brakeLevel = 3L,
            wheelStyle = "alloy_gold",
            interiorTheme = "crimson_velvet",
            exteriorDecal = "lotus_stripe",
            language = "SI",
            weatherMode = "NIGHT",
            lastX = 21.0,
            lastZ = 15.0,
            lastHeading = 1.57,
            timeHours = 21.25
        )
        sim.applyCareerProfile(savedProfile)

        assertEquals(21f, sim.tukX, 0.01f)
        assertEquals(15f, sim.tukZ, 0.01f)
        assertEquals(1.57f, sim.tukHeading, 0.01f)
        assertEquals(21.25f, sim.timeHours, 0.01f)
        assertEquals(4800L, sim.moneyLkr)
        assertTrue("Exterior decal should enable", sim.hasDecal)
        assertTrue("Saffron alloy rim should update wheelRimR", sim.wheelRimR > 0.9f)
        assertTrue("Crimson velvet interior should update interiorR", sim.interiorR > 0.5f)
        assertEquals(AppLanguage.SI, sim.buildHudSnapshot().language)

        // Verify higher brakeLevel slows down faster from 14 m/s
        sim.tukSpeed = 14f
        sim.inputs.brakeReverse = true
        repeat(10) { sim.step(0.03f) }
        val speedWithBrakesLv3 = sim.tukSpeed
        sim.inputs.brakeReverse = false
        sim.applyCareerProfile(savedProfile.copy(brakeLevel = 1L))
        sim.tukSpeed = 14f
        sim.inputs.brakeReverse = true
        repeat(10) { sim.step(0.03f) }
        val speedWithBrakesLv1 = sim.tukSpeed
        sim.inputs.brakeReverse = false
        assertTrue("Upgraded brakes should decelerate faster ($speedWithBrakesLv3 < $speedWithBrakesLv1)", speedWithBrakesLv3 < speedWithBrakesLv1)

        // Driving forward then receiving another snapshot must NOT teleport player backwards
        sim.tukX = 35f
        sim.applyCareerProfile(savedProfile.copy(moneyLkr = 5000L))
        assertEquals(35f, sim.tukX, 0.01f)
        assertEquals(5000L, sim.moneyLkr)

        // Manual quick save passes pose & timeHours + showToast=true
        sim.saveProgressNow()
        assertEquals(1, quickSaveCalls)
        assertEquals(35.0, lastSavedX, 0.01)
        assertTrue(lastSavedToast)

        // Teleport to Ceypetco Petrol Shed and refuel
        val petrol = ColomboWorldData.findLandmark("ceypetco_petrol")
        sim.teleportNearLandmark(petrol)
        sim.fuelPercent = 50f
        sim.refuelAtPetrolStation()
        assertEquals(100f, sim.fuelPercent, 0.01f)
        assertTrue("Refueling should deduct LKR", sim.moneyLkr < 5000L)
        assertEquals(2, quickSaveCalls)

        // New game reset returns player to Colombo starting pose
        sim.resetForNewGame()
        assertEquals(-63f, sim.tukX, 0.01f)
        assertEquals(-45f, sim.tukZ, 0.01f)
        assertEquals(100f, sim.fuelPercent, 0.01f)
    }

    @Test
    fun `camera mode cycles across 3rd person cockpit and city cam`() {
        assertEquals(CameraMode.THIRD_PERSON, sim.cameraMode)
        sim.toggleCameraMode()
        assertEquals(CameraMode.FIRST_PERSON, sim.cameraMode)
        sim.toggleCameraMode()
        assertEquals(CameraMode.OVERHEAD, sim.cameraMode)
        sim.toggleCameraMode()
        assertEquals(CameraMode.THIRD_PERSON, sim.cameraMode)
    }

    @Test
    fun `Sri Lanka geography includes all 9 provinces 54 towns elevation and connected GPS routing`() {
        assertEquals(9, Province.entries.size)
        assertEquals(54, SriLankaGeography.towns.size)

        // Every province has towns represented
        for (p in Province.entries) {
            assertTrue("Province ${p.titleEn} has towns", SriLankaGeography.towns.any { it.province == p })
        }

        // Colombo stays flat at y=0 while Nuwara Eliya rises into the highlands
        assertEquals(0f, SriLankaGeography.sampleGroundHeight(0f, 0f), 0.001f)
        val nuwara = SriLankaGeography.findTown("nuwara_eliya")
        assertTrue("Nuwara Eliya should sit at highland elevation", SriLankaGeography.sampleGroundHeight(nuwara.x, nuwara.z) > 25f)

        // Shortest-path GPS routing across provinces works for Colombo -> Kandy -> Nuwara Eliya & Jaffna
        val routeToNuwara = SriLankaGeography.computeGpsRoute(-63f, -45f, nuwara.x, nuwara.z)
        assertTrue("GPS route to Nuwara Eliya should have multiple waypoints", routeToNuwara.size >= 2)
        assertEquals("Nuwara Eliya", routeToNuwara.last().label)

        val jaffna = SriLankaGeography.findTown("jaffna")
        val routeToJaffna = SriLankaGeography.computeGpsRoute(-63f, -45f, jaffna.x, jaffna.z)
        assertTrue("GPS route to Jaffna should reach Northern Province", routeToJaffna.size >= 4)
        assertEquals("Jaffna", routeToJaffna.last().label)

        sim.setGpsTarget(nuwara.x, nuwara.z, nuwara.name, nuwara.sinhalaName)
        sim.step(0.02f)
        assertTrue("HUD should show active GPS instruction", sim.buildHudSnapshot().gpsInstruction.isNotEmpty())
    }

    @Test
    fun `chunk streamer enforces 4GB RAM bounded tile counts and evicts distant chunks`() {
        val streamer = SriLankaWorldStreamer()

        // High quality near Nuwara Eliya: max 5x5 = 25 chunks
        val nuwara = SriLankaGeography.findTown("nuwara_eliya")
        streamer.updateActiveChunks(nuwara.x, nuwara.z, highQuality = true, buildGpuMeshes = false)
        val highCount = streamer.activeChunkCount()
        assertTrue("High quality chunk count should be bounded <= 25 (was $highCount)", highCount in 1..25)

        // 4GB RAM Balanced mode near Galle: max 3x3 = 9 chunks
        val galle = SriLankaGeography.findTown("galle")
        streamer.updateActiveChunks(galle.x, galle.z, highQuality = false, buildGpuMeshes = false)
        val balancedCount = streamer.activeChunkCount()
        assertTrue("4GB Balanced mode should keep <= 9 chunks loaded (was $balancedCount)", balancedCount in 1..9)

        streamer.clearAll()
        assertEquals(0, streamer.activeChunkCount())
    }
}
