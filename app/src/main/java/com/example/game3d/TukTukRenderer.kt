package com.example.game3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.AttributeSet
import com.example.data.SriLankaGeography
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class TukTukRenderer(
    private val simulation: GameSimulation,
    private val onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shader: ShaderProgram
    private val worldStreamer = SriLankaWorldStreamer()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private val tukBaseMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var hudAccumSec = 0f

    // Smoothed camera coordinates
    private var camX = -63f
    private var camY = 5f
    private var camZ = -55f
    private var lookX = -63f
    private var lookY = 1f
    private var lookZ = -45f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        shader = ShaderProgram()
        ColomboMeshes.initAll()
        ColomboWorldMap.initGpuMeshes()
        worldStreamer.clearAll()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.35f, 260f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        simulation.step(dt)
        hudAccumSec += dt
        if (hudAccumSec >= 0.066f) { // ~15 Hz Compose HUD refresh
            hudAccumSec = 0f
            onHudTick(simulation.buildHudSnapshot())
        }

        renderScene(dt)
    }

    private fun renderScene(dt: Float) {
        val t = simulation.timeHours
        val rain = simulation.rainIntensity
        val cloud = simulation.cloudFactor
        val fog = simulation.fogFactor
        val isNight = t < 6.0f || t > 19.2f
        val isSunset = t in 17.0f..19.2f
        val isSunrise = t in 5.8f..8.2f

        var skyR = 0.45f; var skyG = 0.72f; var skyB = 0.96f
        var sunR = 1.0f; var sunG = 0.96f; var sunB = 0.88f
        var ambR = 0.38f; var ambG = 0.42f; var ambB = 0.48f

        when {
            isNight -> {
                skyR = 0.05f; skyG = 0.08f; skyB = 0.16f
                sunR = 0.24f; sunG = 0.30f; sunB = 0.48f
                ambR = 0.16f; ambG = 0.19f; ambB = 0.28f
            }
            isSunset -> {
                skyR = 0.88f; skyG = 0.46f; skyB = 0.30f
                sunR = 1.0f; sunG = 0.62f; sunB = 0.35f
                ambR = 0.35f; ambG = 0.28f; ambB = 0.32f
            }
            isSunrise -> {
                skyR = 0.84f; skyG = 0.58f; skyB = 0.46f
                sunR = 1.0f; sunG = 0.78f; sunB = 0.58f
                ambR = 0.36f; ambG = 0.34f; ambB = 0.38f
            }
        }

        val overcast = maxOf(rain * 0.6f, cloud * 0.5f)
        if (overcast > 0.05f) {
            skyR = skyR * (1f - overcast) + 0.44f * overcast
            skyG = skyG * (1f - overcast) + 0.48f * overcast
            skyB = skyB * (1f - overcast) + 0.54f * overcast
            sunR *= (1f - overcast * 0.45f)
            sunG *= (1f - overcast * 0.45f)
            sunB *= (1f - overcast * 0.40f)
        }

        if (fog > 0.05f) {
            skyR = skyR * (1f - fog * 0.55f) + 0.72f * (fog * 0.55f)
            skyG = skyG * (1f - fog * 0.55f) + 0.76f * (fog * 0.55f)
            skyB = skyB * (1f - fog * 0.55f) + 0.80f * (fog * 0.55f)
        }

        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        shader.use()

        updateCamera(dt)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)

        val sunAngle = ((t - 6f) / 12f) * PI.toFloat()
        val sunDirX = cos(sunAngle) * 0.6f
        val sunDirY = sin(sunAngle).coerceAtLeast(0.25f)
        val sunDirZ = 0.45f

        GLES20.glUniform3f(shader.uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform3f(shader.uSunColor, sunR, sunG, sunB)
        GLES20.glUniform3f(shader.uAmbientColor, ambR, ambG, ambB)
        GLES20.glUniform3f(shader.uFogColor, skyR, skyG, skyB)
        GLES20.glUniform1f(shader.uFogDensity, 0.0052f + rain * 0.007f + fog * 0.016f)
        GLES20.glUniform1f(shader.uWetness, rain)
        GLES20.glUniform3f(shader.uCameraPos, camX, camY, camZ)

        val fwdX = sin(simulation.tukHeading)
        val fwdZ = cos(simulation.tukHeading)
        val hlActive = simulation.headlightsOn || isNight || rain > 0.4f || fog > 0.55f
        GLES20.glUniform3f(
            shader.uHeadlightPos,
            simulation.tukX + fwdX * 1.1f,
            simulation.groundY + 0.85f,
            simulation.tukZ + fwdZ * 1.1f
        )
        GLES20.glUniform3f(shader.uHeadlightDir, fwdX, -0.18f, fwdZ)
        GLES20.glUniform1f(shader.uHeadlightStrength, if (hlActive) 1.0f else 0.0f)

        val focusX = if (simulation.playerInVehicle) simulation.tukX else simulation.footX
        val focusZ = if (simulation.playerInVehicle) simulation.tukZ else simulation.footZ
        val cullDistSq = if (simulation.highQuality) 135f * 135f else 92f * 92f
        val nightGlow = if (isNight || isSunset) 0.85f else 0.05f

        // 1. Detailed Colombo District Core (drawn when near Colombo)
        if (focusX in -260f..260f && focusZ in -260f..260f) {
            Matrix.setIdentityM(modelMatrix, 0)
            drawWithModel(ColomboWorldMap.terrainAndRoadsMesh, 1f, 1f, 1f, 0f)

            for (chunk in ColomboWorldMap.chunks) {
                val dx = chunk.centerX - focusX
                val dz = chunk.centerZ - focusZ
                if (dx * dx + dz * dz > cullDistSq) continue

                for (part in chunk.parts) {
                    if (part.glowsAtNight) continue
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, part.cx, part.cy - part.sy * 0.5f, part.cz)
                    Matrix.scaleM(modelMatrix, 0, part.sx, part.sy, part.sz)
                    drawWithModel(ColomboMeshes.unitBox, part.r, part.g, part.b, 0f)
                }

                for ((px, pz) in chunk.palmPositions) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, px, 0f, pz)
                    drawWithModel(ColomboMeshes.palmTree, 1f, 1f, 1f, 0f)
                }

                for ((lx, lz, rot) in chunk.lampPositions) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, lx, 0f, lz)
                    Matrix.rotateM(modelMatrix, 0, rot, 0f, 1f, 0f)
                    drawWithModel(ColomboMeshes.streetLampPole, 1f, 1f, 1f, 0f)
                    drawWithModel(ColomboMeshes.streetLampBulb, 1f, 1f, 1f, nightGlow)
                }
            }

            Matrix.setIdentityM(modelMatrix, 0)
            drawWithModel(ColomboWorldMap.nightWindowMesh, 1f, 1f, 1f, nightGlow)

            for (inter in ColomboWorldMap.intersections) {
                val dx = inter.x - focusX
                val dz = inter.z - focusZ
                if (dx * dx + dz * dz > cullDistSq) continue
                val cycle = (simulation.simClockSec + inter.phaseOffsetSec) % 24f
                drawTrafficSignalPole(inter.x + 6.5f, inter.z + 6.5f, cycle, forZAxis = true)
                drawTrafficSignalPole(inter.x - 6.5f, inter.z - 6.5f, cycle, forZAxis = false)
            }
        }

        // 2. Dynamic Streamed Sri Lanka Island Chunks (4GB RAM Bounded Pool)
        val activeChunks = worldStreamer.updateActiveChunks(focusX, focusZ, simulation.highQuality, buildGpuMeshes = true)
        for (chunk in activeChunks) {
            chunk.terrainMesh?.let { mesh ->
                Matrix.setIdentityM(modelMatrix, 0)
                drawWithModel(mesh, 1f, 1f, 1f, 0f)
            }
            for ((px, py, pz) in chunk.propPalms) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py, pz)
                drawWithModel(ColomboMeshes.palmTree, 1f, 1f, 1f, 0f)
            }
            for ((tx, ty, tz) in chunk.propTeaBushes) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, tx, ty, tz)
                drawWithModel(ColomboMeshes.teaBush, 1f, 1f, 1f, 0f)
            }
            for ((sx, sy, sz) in chunk.propStupas) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sx, sy, sz)
                drawWithModel(ColomboMeshes.stupaMonument, 1f, 1f, 1f, nightGlow * 0.25f)
            }
        }

        // 3. AI Traffic Vehicles
        for (agent in simulation.traffic) {
            val dx = agent.x - focusX
            val dz = agent.z - focusZ
            if (dx * dx + dz * dz > cullDistSq) continue
            drawTrafficVehicle(agent, hlActive)
        }

        // 4. Sri Lankan NPC Pedestrians
        for (npc in simulation.npcs) {
            val dx = npc.x - focusX
            val dz = npc.z - focusZ
            if (dx * dx + dz * dz > 75f * 75f) continue
            val isWaiting = npc.behavior == NpcBehavior.WAITING_CROSSING
            val ny = SriLankaGeography.sampleGroundHeight(npc.x, npc.z)
            drawHuman(
                x = npc.x, y = ny, z = npc.z,
                headingDeg = npc.headingRad * (180f / PI.toFloat()),
                walkPhase = if (isWaiting) 0f else npc.walkPhase,
                shirtR = npc.role.shirtR, shirtG = npc.role.shirtG, shirtB = npc.role.shirtB,
                pantsR = npc.role.pantsR, pantsG = npc.role.pantsG, pantsB = npc.role.pantsB,
                wearsSarong = npc.role.wearsSarong,
                isFemaleSaree = npc.role.isFemale,
                wearsCap = npc.role.wearsCap,
                hasBackpack = npc.role.hasBackpack,
                wavePhase = if (isWaiting) npc.wavePhase else -1f
            )
        }

        // 5. Passenger Hire States
        val pulse = 0.75f + 0.25f * sin(simulation.simClockSec * 4.5f)
        when (simulation.missionStage) {
            MissionStage.WAITING_PICKUP -> {
                val p = simulation.activePickup
                val py = SriLankaGeography.sampleGroundHeight(p.x, p.z)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x, py, p.z)
                Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
                drawWithModel(ColomboMeshes.beaconRing, 0.15f, 0.95f, 0.42f, 0.9f)
                drawHuman(
                    x = p.x, y = py, z = p.z,
                    headingDeg = 0f,
                    walkPhase = 0f,
                    shirtR = if (simulation.activePassengerFemale) 0.92f else 0.22f,
                    shirtG = if (simulation.activePassengerFemale) 0.28f else 0.64f,
                    shirtB = if (simulation.activePassengerFemale) 0.56f else 0.90f,
                    pantsR = 0.85f, pantsG = 0.65f, pantsB = 0.18f,
                    wearsSarong = !simulation.activePassengerFemale,
                    isFemaleSaree = simulation.activePassengerFemale,
                    wavePhase = simulation.simClockSec * 6.5f
                )
            }
            MissionStage.BOARDING -> {
                val py = SriLankaGeography.sampleGroundHeight(simulation.passengerAnimX, simulation.passengerAnimZ)
                drawHuman(
                    x = simulation.passengerAnimX, y = py, z = simulation.passengerAnimZ,
                    headingDeg = simulation.passengerAnimHeading * (180f / PI.toFloat()),
                    walkPhase = simulation.passengerAnimWalkPhase,
                    shirtR = if (simulation.activePassengerFemale) 0.92f else 0.22f,
                    shirtG = if (simulation.activePassengerFemale) 0.28f else 0.64f,
                    shirtB = if (simulation.activePassengerFemale) 0.56f else 0.90f,
                    pantsR = 0.85f, pantsG = 0.65f, pantsB = 0.18f,
                    wearsSarong = !simulation.activePassengerFemale,
                    isFemaleSaree = simulation.activePassengerFemale
                )
            }
            MissionStage.RIDING_TO_DROPOFF -> {
                val d = simulation.activeDropoff
                val dy = SriLankaGeography.sampleGroundHeight(d.x, d.z)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, d.x, dy, d.z)
                Matrix.scaleM(modelMatrix, 0, pulse * 1.15f, 1f, pulse * 1.15f)
                drawWithModel(ColomboMeshes.beaconRing, 0.98f, 0.78f, 0.16f, 0.95f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, d.x, dy, d.z)
                Matrix.scaleM(modelMatrix, 0, 0.45f, 18f, 0.45f)
                drawWithModel(ColomboMeshes.unitBox, 0.98f, 0.82f, 0.22f, 0.85f)
            }
            MissionStage.EXITING -> {
                val female = simulation.isExitingPassengerFemale()
                val py = SriLankaGeography.sampleGroundHeight(simulation.passengerAnimX, simulation.passengerAnimZ)
                drawHuman(
                    x = simulation.passengerAnimX, y = py, z = simulation.passengerAnimZ,
                    headingDeg = simulation.passengerAnimHeading * (180f / PI.toFloat()),
                    walkPhase = simulation.passengerAnimWalkPhase,
                    shirtR = if (female) 0.92f else 0.22f,
                    shirtG = if (female) 0.28f else 0.64f,
                    shirtB = if (female) 0.56f else 0.90f,
                    pantsR = 0.85f, pantsG = 0.65f, pantsB = 0.18f,
                    wearsSarong = !female,
                    isFemaleSaree = female
                )
            }
        }

        // 6. Player Tuk Tuk + 3D Floating GPS Waypoint Arrow
        drawPlayerTukTuk(hlActive)
        drawGpsArrow()

        // 7. On-Foot Player Driver if exited tuk tuk
        if (!simulation.playerInVehicle) {
            val fy = SriLankaGeography.sampleGroundHeight(simulation.footX, simulation.footZ)
            drawHuman(
                x = simulation.footX, y = fy, z = simulation.footZ,
                headingDeg = simulation.footHeading * (180f / PI.toFloat()),
                walkPhase = simulation.footWalkPhase,
                shirtR = 0.95f, shirtG = 0.65f, shirtB = 0.15f,
                pantsR = 0.14f, pantsG = 0.18f, pantsB = 0.24f
            )
        }

        // 8. Monsoon Rain Streaks & Wet Road Puddle Splashes
        if (rain > 0.08f) {
            for (drop in simulation.rainDrops) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, drop.x, drop.y, drop.z)
                Matrix.scaleM(modelMatrix, 0, 0.025f, 0.55f, 0.025f)
                drawWithModel(ColomboMeshes.unitBox, 0.75f, 0.86f, 0.98f, 0.45f)
            }
            for (splash in simulation.rainSplashes) {
                val s = (1.1f - splash.life).coerceIn(0.25f, 1.3f)
                val sy = SriLankaGeography.sampleGroundHeight(splash.x, splash.z)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, splash.x, sy + 0.02f, splash.z)
                Matrix.scaleM(modelMatrix, 0, s, 1f, s)
                drawWithModel(ColomboMeshes.rainSplashRing, 0.82f, 0.90f, 1.0f, 0.35f)
            }
        }
    }

    private fun drawGpsArrow() {
        val gpsDeg = simulation.gpsHeadingRad * (180f / PI.toFloat())
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, simulation.tukX, simulation.groundY + 2.25f, simulation.tukZ)
        Matrix.rotateM(modelMatrix, 0, gpsDeg, 0f, 1f, 0f)
        drawWithModel(ColomboMeshes.gpsArrow, 0.98f, 0.80f, 0.16f, 0.9f)
    }

    private fun drawTrafficSignalPole(x: Float, z: Float, cycle: Float, forZAxis: Boolean) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 0f, z)
        Matrix.scaleM(modelMatrix, 0, 0.25f, 4.2f, 0.25f)
        drawWithModel(ColomboMeshes.unitBox, 0.2f, 0.22f, 0.25f, 0f)

        val (r, g, b) = if (forZAxis) {
            when {
                cycle < 8.5f -> Triple(0.15f, 0.95f, 0.32f)
                cycle < 10.5f -> Triple(0.98f, 0.72f, 0.12f)
                else -> Triple(0.98f, 0.18f, 0.16f)
            }
        } else {
            when {
                cycle in 12f..20.5f -> Triple(0.15f, 0.95f, 0.32f)
                cycle in 20.5f..22.5f -> Triple(0.98f, 0.72f, 0.12f)
                else -> Triple(0.98f, 0.18f, 0.16f)
            }
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 3.8f, z)
        Matrix.scaleM(modelMatrix, 0, 0.55f, 0.55f, 0.55f)
        drawWithModel(ColomboMeshes.unitBox, r, g, b, 0.95f)
    }

    private fun updateCamera(dt: Float) {
        val targetX = if (simulation.playerInVehicle) simulation.tukX else simulation.footX
        val targetZ = if (simulation.playerInVehicle) simulation.tukZ else simulation.footZ
        val baseY = SriLankaGeography.sampleGroundHeight(targetX, targetZ)
        val head = if (simulation.playerInVehicle) simulation.tukHeading else simulation.footHeading
        val fwdX = sin(head)
        val fwdZ = cos(head)

        val desiredCamX: Float
        val desiredCamY: Float
        val desiredCamZ: Float
        val desiredLookX: Float
        val desiredLookY: Float
        val desiredLookZ: Float

        when {
            simulation.playerInVehicle && simulation.cameraMode == CameraMode.FIRST_PERSON -> {
                desiredCamX = targetX + fwdX * 0.06f
                desiredCamY = baseY + 1.34f + simulation.suspBounce
                desiredCamZ = targetZ + fwdZ * 0.06f
                desiredLookX = targetX + fwdX * 14f
                desiredLookY = baseY + 1.08f + simulation.suspBounce * 0.5f
                desiredLookZ = targetZ + fwdZ * 14f
            }
            simulation.cameraMode == CameraMode.OVERHEAD -> {
                desiredCamX = targetX - fwdX * 11f
                desiredCamY = baseY + 16.5f
                desiredCamZ = targetZ - fwdZ * 11f
                desiredLookX = targetX + fwdX * 6f
                desiredLookY = baseY + 0.8f
                desiredLookZ = targetZ + fwdZ * 6f
            }
            else -> {
                val dist = if (simulation.playerInVehicle) 6.8f else 4.8f
                desiredCamX = targetX - fwdX * dist
                desiredCamY = baseY + (if (simulation.playerInVehicle) 3.15f else 2.6f)
                desiredCamZ = targetZ - fwdZ * dist
                desiredLookX = targetX + fwdX * 4.5f
                desiredLookY = baseY + 1.15f
                desiredLookZ = targetZ + fwdZ * 4.5f
            }
        }

        val lerp = if (simulation.cameraMode == CameraMode.FIRST_PERSON) 1f else (dt * 7.5f).coerceAtMost(1f)
        camX += (desiredCamX - camX) * lerp
        camY += (desiredCamY - camY) * lerp
        camZ += (desiredCamZ - camZ) * lerp
        lookX += (desiredLookX - lookX) * lerp
        lookY += (desiredLookY - lookY) * lerp
        lookZ += (desiredLookZ - lookZ) * lerp
    }

    private fun drawPlayerTukTuk(hlActive: Boolean) {
        val visualHeadingDeg = simulation.tukHeading * (180f / PI.toFloat()) + simulation.driftAngleDeg
        val gy = simulation.groundY

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, simulation.tukX, gy + 0.03f, simulation.tukZ)
        Matrix.rotateM(modelMatrix, 0, visualHeadingDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.85f, 1f, 1.35f)
        drawWithModel(ColomboMeshes.shadowDisc, 1f, 1f, 1f, 0f)

        Matrix.setIdentityM(tukBaseMatrix, 0)
        Matrix.translateM(tukBaseMatrix, 0, simulation.tukX, gy + simulation.suspBounce, simulation.tukZ)
        Matrix.rotateM(tukBaseMatrix, 0, visualHeadingDeg, 0f, 1f, 0f)
        Matrix.rotateM(tukBaseMatrix, 0, simulation.pitchTiltDeg, 1f, 0f, 0f)
        Matrix.rotateM(tukBaseMatrix, 0, simulation.rollTiltDeg, 0f, 0f, 1f)

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(ColomboMeshes.tukTukPaintBody, simulation.paintR, simulation.paintG, simulation.paintB, 0f)

        if (simulation.hasDecal) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            drawWithModel(ColomboMeshes.tukTukDecalStripe, simulation.decalR, simulation.decalG, simulation.decalB, 0f)
        }

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(ColomboMeshes.tukTukInterior, 1f, 1f, 1f, 0f)

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(ColomboMeshes.tukTukSeatCushion, simulation.interiorR, simulation.interiorG, simulation.interiorB, 0f)

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 1.03f, 0.36f)
        Matrix.rotateM(modelMatrix, 0, simulation.steerVisualAngle, 0f, 1f, 0f)
        drawWithModel(ColomboMeshes.tukTukHandlebar, 1f, 1f, 1f, 0f)

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.99f, 0.60f)
        Matrix.rotateM(modelMatrix, 0, simulation.wiperAngleDeg, 0f, 0f, 1f)
        drawWithModel(ColomboMeshes.tukTukWiper, 1f, 1f, 1f, 0f)

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0.24f, 1.01f, 0.40f)
        val meterHired = simulation.missionStage == MissionStage.RIDING_TO_DROPOFF
        drawWithModel(
            ColomboMeshes.tukTukMeterGlow,
            if (meterHired) 0.15f else 0.98f,
            if (meterHired) 0.95f else 0.35f,
            0.22f,
            0.85f
        )

        if (simulation.cameraMode != CameraMode.FIRST_PERSON || !simulation.playerInVehicle) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            drawWithModel(ColomboMeshes.tukTukFrameAndRoof, 1f, 1f, 1f, 0f)
        }

        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.66f, 1.16f)
        Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
        drawWithModel(ColomboMeshes.tukTukHeadlight, 1f, 1f, 1f, if (hlActive) 1.0f else 0.1f)

        val braking = simulation.inputs.brakeReverse || simulation.inputs.handbrake
        val tailGlow = if (braking) 1.0f else if (hlActive) 0.6f else 0.08f
        for (sx in floatArrayOf(-0.48f, 0.48f)) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, sx, 0.56f, -1.16f)
            drawWithModel(ColomboMeshes.tukTukTailLight, 1f, 1f, 1f, tailGlow)
        }

        val blinkOn = ((simulation.blinkTimer * 2.5f).toInt() % 2) == 0
        if (simulation.leftIndicator && blinkOn) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, 0.58f, 0.68f, 0.92f)
            drawWithModel(ColomboMeshes.tukTukIndicator, 1f, 1f, 1f, 1.0f)
        }
        if (simulation.rightIndicator && blinkOn) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, -0.58f, 0.68f, 0.92f)
            drawWithModel(ColomboMeshes.tukTukIndicator, 1f, 1f, 1f, 1.0f)
        }

        // 3 Rotating Wheels + Customizable Rims
        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.24f, 1.06f)
        Matrix.rotateM(modelMatrix, 0, simulation.steerVisualAngle, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, simulation.wheelSpinAngle, 1f, 0f, 0f)
        drawWithModel(ColomboMeshes.tukTukTire, 1f, 1f, 1f, 0f)
        drawWithModel(ColomboMeshes.tukTukRim, simulation.wheelRimR, simulation.wheelRimG, simulation.wheelRimB, 0f)

        for (wx in floatArrayOf(-0.62f, 0.62f)) {
            System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, wx, 0.24f, -0.55f)
            Matrix.rotateM(modelMatrix, 0, simulation.wheelSpinAngle, 1f, 0f, 0f)
            drawWithModel(ColomboMeshes.tukTukTire, 1f, 1f, 1f, 0f)
            drawWithModel(ColomboMeshes.tukTukRim, simulation.wheelRimR, simulation.wheelRimG, simulation.wheelRimB, 0f)
        }

        if (simulation.playerInVehicle && simulation.cameraMode != CameraMode.FIRST_PERSON) {
            drawSeatedCharacter(
                x = 0f, y = 0.64f, z = 0.08f,
                shirtR = 0.95f, shirtG = 0.65f, shirtB = 0.15f
            )
        }

        if (simulation.missionStage == MissionStage.RIDING_TO_DROPOFF) {
            drawSeatedCharacter(
                x = 0.18f, y = 0.68f, z = -0.54f,
                shirtR = if (simulation.activePassengerFemale) 0.92f else 0.22f,
                shirtG = if (simulation.activePassengerFemale) 0.28f else 0.64f,
                shirtB = if (simulation.activePassengerFemale) 0.56f else 0.90f
            )
        }
    }

    private fun drawSeatedCharacter(x: Float, y: Float, z: Float, shirtR: Float, shirtG: Float, shirtB: Float) {
        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, x, y - 0.55f, z)
        Matrix.scaleM(modelMatrix, 0, 0.85f, 0.85f, 0.85f)
        drawWithModel(ColomboMeshes.humanTorso, shirtR, shirtG, shirtB, 0f)
        System.arraycopy(tukBaseMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, x, y - 0.55f + 1.12f, z)
        Matrix.scaleM(modelMatrix, 0, 0.85f, 0.85f, 0.85f)
        drawWithModel(ColomboMeshes.humanHead, 1f, 1f, 1f, 0f)
    }

    private fun drawTrafficVehicle(agent: TrafficAgent, hlActive: Boolean) {
        val deg = agent.headingRad * (180f / PI.toFloat())
        val ay = SriLankaGeography.sampleGroundHeight(agent.x, agent.z)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, agent.x, ay, agent.z)
        Matrix.rotateM(modelMatrix, 0, deg, 0f, 1f, 0f)
        when (agent.type) {
            TrafficType.BUS -> drawWithModel(ColomboMeshes.busBody, 1f, 1f, 1f, 0f)
            TrafficType.CAR -> drawWithModel(ColomboMeshes.carBody, agent.colorR, agent.colorG, agent.colorB, 0f)
            TrafficType.VAN -> drawWithModel(ColomboMeshes.vanBody, 1f, 1f, 1f, 0f)
            TrafficType.TRUCK -> drawWithModel(ColomboMeshes.truckBody, 1f, 1f, 1f, 0f)
            TrafficType.TUKTUK -> {
                drawWithModel(ColomboMeshes.tukTukPaintBody, agent.colorR, agent.colorG, agent.colorB, 0f)
                drawWithModel(ColomboMeshes.tukTukFrameAndRoof, 1f, 1f, 1f, 0f)
            }
            TrafficType.MOTORCYCLE -> {
                Matrix.scaleM(modelMatrix, 0, 0.65f, 0.8f, 0.85f)
                drawWithModel(ColomboMeshes.tukTukPaintBody, agent.colorR, agent.colorG, agent.colorB, 0f)
            }
        }
        val dirX = sin(agent.headingRad)
        val dirZ = cos(agent.headingRad)
        if (hlActive) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, agent.x + dirX * 1.8f, ay + 0.65f, agent.z + dirZ * 1.8f)
            Matrix.rotateM(modelMatrix, 0, deg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.9f, 0.18f, 0.15f)
            drawWithModel(ColomboMeshes.unitBox, 1f, 0.95f, 0.72f, 0.9f)
        }
        if (agent.isBraking) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, agent.x - dirX * 1.8f, ay + 0.68f, agent.z - dirZ * 1.8f)
            Matrix.rotateM(modelMatrix, 0, deg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.95f, 0.18f, 0.15f)
            drawWithModel(ColomboMeshes.unitBox, 0.98f, 0.14f, 0.12f, 0.95f)
        }
    }

    private fun drawHuman(
        x: Float, y: Float, z: Float,
        headingDeg: Float,
        walkPhase: Float,
        shirtR: Float, shirtG: Float, shirtB: Float,
        pantsR: Float, pantsG: Float, pantsB: Float,
        wearsSarong: Boolean = false,
        isFemaleSaree: Boolean = false,
        wearsCap: Boolean = false,
        hasBackpack: Boolean = false,
        wavePhase: Float = -1f
    ) {
        val swing = sin(walkPhase) * 28f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
        drawWithModel(ColomboMeshes.humanTorso, shirtR, shirtG, shirtB, 0f)

        if (isFemaleSaree) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            drawWithModel(ColomboMeshes.humanSareeSash, pantsR, pantsG, pantsB, 0f)
        }
        if (wearsSarong || isFemaleSaree) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            drawWithModel(ColomboMeshes.humanSarong, pantsR, pantsG, pantsB, 0f)
        }
        if (hasBackpack) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            drawWithModel(ColomboMeshes.humanBackpack, 1f, 1f, 1f, 0f)
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + 1.32f, z)
        Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
        drawWithModel(ColomboMeshes.humanHead, 1f, 1f, 1f, 0f)
        if (wearsCap) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 1.32f, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            drawWithModel(ColomboMeshes.humanCap, shirtR, shirtG, shirtB, 0f)
        }

        for (i in 0..1) {
            val sideX = if (i == 0) -0.11f else 0.11f
            val legAngle = if (i == 0) swing else -swing
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 0.65f, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, sideX, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, legAngle, 1f, 0f, 0f)
            drawWithModel(ColomboMeshes.humanLimb, pantsR, pantsG, pantsB, 0f)
        }

        for (i in 0..1) {
            val sideX = if (i == 0) -0.29f else 0.29f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 1.24f, z)
            Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, sideX, 0f, 0f)
            if (i == 1 && wavePhase >= 0f) {
                val waveDeg = 138f + sin(wavePhase) * 26f
                Matrix.rotateM(modelMatrix, 0, waveDeg, 0f, 0f, 1f)
            } else {
                val armAngle = if (i == 0) -swing * 0.7f else swing * 0.7f
                Matrix.rotateM(modelMatrix, 0, armAngle, 1f, 0f, 0f)
            }
            drawWithModel(ColomboMeshes.humanLimb, 0.58f, 0.40f, 0.28f, 0f)
        }
    }

    private fun drawWithModel(mesh: GpuMesh, tintR: Float, tintG: Float, tintB: Float, emissive: Float) {
        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shader.uTintColor, tintR, tintG, tintB)
        GLES20.glUniform1f(shader.uEmissive, emissive)
        mesh.draw(shader)
    }
}

class TukTukGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {
    private var rendererSet = false

    fun attachRenderer(renderer: TukTukRenderer) {
        if (rendererSet) return
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
        rendererSet = true
    }
}
