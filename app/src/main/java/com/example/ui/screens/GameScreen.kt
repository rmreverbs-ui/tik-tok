package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.LocalizationStrings
import com.example.data.SriLankaGeography
import com.example.game3d.ColomboWorldMap
import com.example.game3d.GameSimulation
import com.example.game3d.HudSnapshot
import com.example.game3d.MissionStage
import com.example.game3d.TukTukGLSurfaceView
import com.example.game3d.TukTukRenderer
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.GalleOceanTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TukTukCrimson
import kotlin.math.PI
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    simulation: GameSimulation,
    onExitToMenu: () -> Unit,
    includeGlSurface: Boolean = true,
    onOpenMap: () -> Unit = {},
    onOpenGarage: () -> Unit = {}
) {
    var hud by remember { mutableStateOf(simulation.buildHudSnapshot()) }
    var useSteerSlider by remember { mutableStateOf(false) }
    var showPauseOverlay by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef by remember { mutableStateOf<TukTukGLSurfaceView?>(null) }
    val strings = LocalizationStrings.forLang(hud.language.code)

    BackHandler {
        showPauseOverlay = !showPauseOverlay
    }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(NightAsphalt)) {
        // 3D OpenGL ES Viewport
        if (includeGlSurface) {
            AndroidView(
                factory = { ctx ->
                    TukTukGLSurfaceView(ctx).apply {
                        attachRenderer(
                            TukTukRenderer(simulation) { snapshot ->
                                hud = snapshot
                            }
                        )
                        glViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Telemetry, GPS & Mini-map Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: Speed, Money/Rep, Weather/Time, Province/Elev, Fuel & Hull
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = NightAsphalt.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${hud.speedKmh}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color.White
                                )
                                Column {
                                    Text(
                                        text = when {
                                            hud.driftActive -> "DRIFT"
                                            hud.isReverse -> "REV"
                                            else -> strings.speedUnit
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hud.isReverse) SignalRed else CeylonSaffron
                                    )
                                    Text(
                                        text = "${hud.nearbyLandmarkName} • ${hud.elevationMeters}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.LightGray,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            color = PalmEmerald.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text(
                                    text = "Rs. ${hud.moneyLkr}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "${strings.reputationLabel} ${hud.reputation} • +${hud.dailyEarningsLkr}",
                                    fontSize = 9.sp,
                                    color = CeylonSaffron
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                simulation.cycleWeatherManual()
                                simulation.step(0.016f)
                                hud = simulation.buildHudSnapshot()
                            },
                            color = NightAsphalt.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("weather_cycle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.WbSunny, contentDescription = "Weather", tint = CeylonSaffron, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${hud.timeLabel} • ${hud.weatherLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Fuel, Hull & Province Badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = NightAsphalt.copy(alpha = 0.76f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.width(196.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("FUEL", style = MaterialTheme.typography.labelSmall, color = CeylonSaffron)
                                    LinearProgressIndicator(
                                        progress = { (hud.fuelPercent / 100f).coerceIn(0f, 1f) },
                                        color = if (hud.fuelPercent < 20f) SignalRed else CeylonSaffron,
                                        trackColor = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("HULL", style = MaterialTheme.typography.labelSmall, color = SignalGreen)
                                    LinearProgressIndicator(
                                        progress = { (hud.healthPercent / 100f).coerceIn(0f, 1f) },
                                        color = if (hud.healthPercent < 35f) SignalRed else SignalGreen,
                                        trackColor = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }

                        Surface(
                            color = NightAsphalt.copy(alpha = 0.74f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = hud.currentProvinceName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Center: Active Taxi Mission & GPS Turn Guidance Bar
                val stageText = when (hud.missionStage) {
                    MissionStage.WAITING_PICKUP -> "PICKUP: ${hud.pickupName}"
                    MissionStage.BOARDING -> "BOARDING: ${hud.passengerName}..."
                    MissionStage.RIDING_TO_DROPOFF -> "DROP OFF: ${hud.dropoffName}"
                    MissionStage.EXITING -> "ARRIVED: PASSENGER EXITING"
                }
                val stageColor = when (hud.missionStage) {
                    MissionStage.WAITING_PICKUP, MissionStage.BOARDING -> SignalGreen
                    MissionStage.RIDING_TO_DROPOFF, MissionStage.EXITING -> CeylonSaffron
                }

                Surface(
                    color = NightAsphalt.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .border(1.dp, stageColor, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stageText,
                            style = MaterialTheme.typography.labelLarge,
                            color = stageColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${hud.passengerName} • ${hud.targetDistanceM}m • Fare Rs. ${hud.currentFareLkr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1
                        )
                        if (hud.gpsInstruction.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Navigation, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "${strings.gpsLabel}: ${hud.gpsInstruction}",
                                    fontSize = 10.sp,
                                    color = SignalGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right: Live Mini-Map + Quick Save + Pause Menu
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    IslandMiniMap(hud = hud)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { showPauseOverlay = true },
                            color = NightAsphalt.copy(alpha = 0.82f),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).testTag("hud_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Pause, contentDescription = "Pause Menu", tint = Color.White)
                            }
                        }
                        Surface(
                            onClick = { simulation.saveProgressNow() },
                            color = GalleOceanTeal.copy(alpha = 0.88f),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).testTag("hud_save_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Save, contentDescription = "Save Progress", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Middle Banners: Sinhala Voice Dialogue & Ceypetco Refuel Prompt
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(visible = hud.atPetrolStation && hud.fuelPercent < 98f) {
                    Button(
                        onClick = { simulation.refuelAtPetrolStation() },
                        colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("refuel_station_button")
                    ) {
                        Icon(Icons.Filled.LocalGasStation, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("REFUEL FULL TANK AT CEYPETCO")
                    }
                }

                AnimatedVisibility(visible = hud.dialogue != null) {
                    hud.dialogue?.let { dlg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NightAsphalt.copy(alpha = 0.90f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .border(1.dp, CeylonSaffron.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Sinhala Voice",
                                    tint = CeylonSaffron,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = dlg.speakerLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CeylonSaffron
                                    )
                                    Text(
                                        text = dlg.sinhala,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${dlg.singlish}  •  \"${dlg.english}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.LightGray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Touch Driving Controls (Landscape & Portrait Ergonomic)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWideControls = maxWidth >= 600.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Cluster: Steering + Utility Toggles
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isWideControls) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HudToggleChip(
                                    label = "CAM",
                                    subLabel = hud.cameraMode.label,
                                    active = false,
                                    icon = Icons.Filled.Videocam,
                                    testTag = "cam_switch_button",
                                    onClick = {
                                        simulation.toggleCameraMode()
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = if (hud.playerInVehicle) "EXIT" else "ENTER",
                                    subLabel = if (hud.playerInVehicle) "Walk" else if (hud.nearVehicleForEnter) "Board" else "Far",
                                    active = !hud.playerInVehicle,
                                    icon = if (hud.playerInVehicle) Icons.AutoMirrored.Filled.DirectionsWalk else Icons.Filled.ElectricRickshaw,
                                    testTag = "enter_exit_button",
                                    onClick = {
                                        simulation.toggleEnterExitVehicle()
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = "STEER",
                                    subLabel = if (useSteerSlider) "Slide" else "Btns",
                                    active = useSteerSlider,
                                    icon = Icons.Filled.Tune,
                                    testTag = "steer_mode_button",
                                    onClick = {
                                        useSteerSlider = !useSteerSlider
                                        simulation.inputs.steerAxis = 0f
                                        simulation.inputs.steerLeft = false
                                        simulation.inputs.steerRight = false
                                    }
                                )
                                HudToggleChip(
                                    label = "<",
                                    subLabel = "L",
                                    active = hud.leftIndicatorOn,
                                    icon = null,
                                    testTag = "left_indicator_button",
                                    onClick = {
                                        simulation.leftIndicator = !simulation.leftIndicator
                                        if (simulation.leftIndicator) simulation.rightIndicator = false
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = ">",
                                    subLabel = "R",
                                    active = hud.rightIndicatorOn,
                                    icon = null,
                                    testTag = "right_indicator_button",
                                    onClick = {
                                        simulation.rightIndicator = !simulation.rightIndicator
                                        if (simulation.rightIndicator) simulation.leftIndicator = false
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudToggleChip(
                                    label = "CAM",
                                    subLabel = hud.cameraMode.label,
                                    active = false,
                                    icon = Icons.Filled.Videocam,
                                    testTag = "cam_switch_button",
                                    onClick = {
                                        simulation.toggleCameraMode()
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = if (hud.playerInVehicle) "EXIT" else "ENTER",
                                    subLabel = if (hud.playerInVehicle) "Walk" else "Board",
                                    active = !hud.playerInVehicle,
                                    icon = if (hud.playerInVehicle) Icons.AutoMirrored.Filled.DirectionsWalk else Icons.Filled.ElectricRickshaw,
                                    testTag = "enter_exit_button",
                                    onClick = {
                                        simulation.toggleEnterExitVehicle()
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudToggleChip(
                                    label = "STEER",
                                    subLabel = if (useSteerSlider) "Slide" else "Btns",
                                    active = useSteerSlider,
                                    icon = Icons.Filled.Tune,
                                    testTag = "steer_mode_button",
                                    onClick = {
                                        useSteerSlider = !useSteerSlider
                                        simulation.inputs.steerAxis = 0f
                                        simulation.inputs.steerLeft = false
                                        simulation.inputs.steerRight = false
                                    }
                                )
                                HudToggleChip(
                                    label = "<",
                                    subLabel = "L",
                                    active = hud.leftIndicatorOn,
                                    icon = null,
                                    testTag = "left_indicator_button",
                                    onClick = {
                                        simulation.leftIndicator = !simulation.leftIndicator
                                        if (simulation.leftIndicator) simulation.rightIndicator = false
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = ">",
                                    subLabel = "R",
                                    active = hud.rightIndicatorOn,
                                    icon = null,
                                    testTag = "right_indicator_button",
                                    onClick = {
                                        simulation.rightIndicator = !simulation.rightIndicator
                                        if (simulation.rightIndicator) simulation.leftIndicator = false
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                            }
                        }

                        if (useSteerSlider) {
                            SteerSliderControl(
                                testTag = "steer_slider_control",
                                modifier = Modifier.size(width = if (isWideControls) 188.dp else 148.dp, height = 64.dp),
                                onSteerChanged = { axis -> simulation.inputs.steerAxis = axis }
                            )
                        } else {
                            val btnW = if (isWideControls) 88.dp else 68.dp
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HoldTouchButton(
                                    label = "LEFT",
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    bgColor = Color(0xCC1E293B),
                                    testTag = "steer_left_button",
                                    modifier = Modifier.size(width = btnW, height = 64.dp),
                                    onHoldChanged = { simulation.inputs.steerLeft = it }
                                )
                                HoldTouchButton(
                                    label = "RIGHT",
                                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                                    bgColor = Color(0xCC1E293B),
                                    testTag = "steer_right_button",
                                    modifier = Modifier.size(width = btnW, height = 64.dp),
                                    onHoldChanged = { simulation.inputs.steerRight = it }
                                )
                            }
                        }
                    }

                    // Right Cluster: Wiper, Lights, Horn, Handbrake, Brake/Reverse, Accelerator
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isWideControls) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HudToggleChip(
                                    label = "WIPER",
                                    subLabel = if (hud.wiperOn) "ON" else "OFF",
                                    active = hud.wiperOn,
                                    icon = Icons.Filled.CleaningServices,
                                    testTag = "wiper_toggle_button",
                                    onClick = {
                                        simulation.wiperManualOn = !simulation.wiperManualOn
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = "LIGHTS",
                                    subLabel = if (hud.headlightsOn) "ON" else "AUTO",
                                    active = hud.headlightsOn,
                                    icon = Icons.Filled.FlashlightOn,
                                    testTag = "headlights_button",
                                    onClick = {
                                        simulation.headlightsOn = !simulation.headlightsOn
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HoldTouchButton(
                                    label = "HORN",
                                    icon = Icons.Filled.Campaign,
                                    bgColor = CeylonSaffron.copy(alpha = 0.85f),
                                    contentColor = NightAsphalt,
                                    testTag = "horn_button",
                                    modifier = Modifier.size(width = 72.dp, height = 50.dp),
                                    onHoldChanged = { simulation.inputs.horn = it }
                                )
                                HoldTouchButton(
                                    label = "H-BRK",
                                    icon = null,
                                    bgColor = Color(0xCCF59E0B),
                                    contentColor = NightAsphalt,
                                    testTag = "handbrake_button",
                                    modifier = Modifier.size(width = 70.dp, height = 50.dp),
                                    onHoldChanged = { simulation.inputs.handbrake = it }
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudToggleChip(
                                    label = "WIPER",
                                    subLabel = if (hud.wiperOn) "ON" else "OFF",
                                    active = hud.wiperOn,
                                    icon = Icons.Filled.CleaningServices,
                                    testTag = "wiper_toggle_button",
                                    onClick = {
                                        simulation.wiperManualOn = !simulation.wiperManualOn
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                                HudToggleChip(
                                    label = "LIGHTS",
                                    subLabel = if (hud.headlightsOn) "ON" else "AUTO",
                                    active = hud.headlightsOn,
                                    icon = Icons.Filled.FlashlightOn,
                                    testTag = "headlights_button",
                                    onClick = {
                                        simulation.headlightsOn = !simulation.headlightsOn
                                        hud = simulation.buildHudSnapshot()
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HoldTouchButton(
                                    label = "HORN",
                                    icon = Icons.Filled.Campaign,
                                    bgColor = CeylonSaffron.copy(alpha = 0.85f),
                                    contentColor = NightAsphalt,
                                    testTag = "horn_button",
                                    modifier = Modifier.size(width = 64.dp, height = 48.dp),
                                    onHoldChanged = { simulation.inputs.horn = it }
                                )
                                HoldTouchButton(
                                    label = "H-BRK",
                                    icon = null,
                                    bgColor = Color(0xCCF59E0B),
                                    contentColor = NightAsphalt,
                                    testTag = "handbrake_button",
                                    modifier = Modifier.size(width = 64.dp, height = 48.dp),
                                    onHoldChanged = { simulation.inputs.handbrake = it }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isWideControls) 10.dp else 6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            HoldTouchButton(
                                label = "BRAKE\nREV",
                                icon = null,
                                bgColor = TukTukCrimson.copy(alpha = 0.88f),
                                testTag = "brake_reverse_button",
                                modifier = Modifier.size(width = if (isWideControls) 84.dp else 66.dp, height = 64.dp),
                                onHoldChanged = { simulation.inputs.brakeReverse = it }
                            )
                            HoldTouchButton(
                                label = "GAS",
                                icon = null,
                                bgColor = PalmEmerald.copy(alpha = 0.92f),
                                testTag = "accelerate_button",
                                modifier = Modifier.size(width = if (isWideControls) 92.dp else 72.dp, height = if (isWideControls) 84.dp else 74.dp),
                                onHoldChanged = { simulation.inputs.accelerate = it }
                            )
                        }
                    }
                }
            }
        }

        // In-Game Pause Menu Overlay
        if (showPauseOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .testTag("pause_menu_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.88f)
                        .border(1.5.dp, CeylonSaffron.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.pausedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${hud.currentProvinceName} • ${hud.nearbyLandmarkName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CeylonSaffron
                        )
                        Button(
                            onClick = { showPauseOverlay = false },
                            colors = ButtonDefaults.buttonColors(containerColor = PalmEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.resume, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {
                                showPauseOverlay = false
                                onOpenMap()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_map_button")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.islandMap, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {
                                showPauseOverlay = false
                                onOpenGarage()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_garage_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.garage, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showPauseOverlay = false
                                onExitToMenu()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button")
                        ) {
                            Text(strings.saveAndExit, color = TukTukCrimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SteerSliderControl(
    testTag: String,
    modifier: Modifier = Modifier,
    onSteerChanged: (Float) -> Unit
) {
    var knobFrac by remember { mutableFloatStateOf(0f) } // -1f..1f (visual left..right)
    var trackWidthPx by remember { mutableFloatStateOf(188f) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xCC1E293B))
            .border(1.5.dp, CeylonSaffron.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .testTag(testTag)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        knobFrac = 0f
                        onSteerChanged(0f)
                    },
                    onDragCancel = {
                        knobFrac = 0f
                        onSteerChanged(0f)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        knobFrac = (knobFrac + (dragAmount / (trackWidthPx * 0.42f))).coerceIn(-1f, 1f)
                        onSteerChanged(-knobFrac) // +1 is steerLeft, -1 is steerRight
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "◄   DRAG TO STEER   ►",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.45f)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset((knobFrac * (trackWidthPx * 0.34f)).roundToInt(), 0) }
                .size(width = 52.dp, height = 52.dp)
                .clip(CircleShape)
                .background(CeylonSaffron)
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.ElectricRickshaw,
                contentDescription = "Steer Knob",
                tint = NightAsphalt,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun HoldTouchButton(
    label: String,
    icon: ImageVector?,
    bgColor: Color,
    contentColor: Color = Color.White,
    testTag: String,
    modifier: Modifier = Modifier,
    onHoldChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) bgColor.copy(alpha = 1f) else bgColor.copy(alpha = 0.78f))
            .border(
                width = if (pressed) 2.dp else 1.dp,
                color = if (pressed) Color.White else Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HudToggleChip(
    label: String,
    subLabel: String,
    active: Boolean,
    icon: ImageVector?,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) GalleOceanTeal else NightAsphalt.copy(alpha = 0.78f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subLabel, fontSize = 9.sp, color = Color.White.copy(alpha = 0.75f))
            }
        }
    }
}

@Composable
private fun IslandMiniMap(hud: HudSnapshot) {
    Box(
        modifier = Modifier
            .size(98.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD9111827))
            .border(1.5.dp, CeylonSaffron.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inColombo = hud.playerX in -138f..138f && hud.playerZ in -138f..138f

            if (inColombo) {
                fun mapX(wx: Float) = ((wx + 135f) / 270f) * w
                fun mapZ(wz: Float) = ((wz + 135f) / 270f) * h

                drawRect(Color(0xFF0E4D6B), topLeft = Offset.Zero, size = Size(w * 0.10f, h))
                for (c in ColomboWorldMap.roadCoords) {
                    val mx = mapX(c)
                    val mz = mapZ(c)
                    drawLine(Color(0xFF4B5563), Offset(mx, 0f), Offset(mx, h), strokeWidth = 2.5f)
                    drawLine(Color(0xFF4B5563), Offset(0f, mz), Offset(w, mz), strokeWidth = 2.5f)
                }

                for (dot in hud.trafficDots) {
                    drawCircle(
                        color = if (dot.isBus) TukTukCrimson else Color(0xFF93C5FD),
                        radius = if (dot.isBus) 2.5f else 1.8f,
                        center = Offset(mapX(dot.x), mapZ(dot.z))
                    )
                }

                val targetColor = if (hud.missionStage == MissionStage.WAITING_PICKUP || hud.missionStage == MissionStage.BOARDING) SignalGreen else CeylonSaffron
                drawCircle(
                    color = targetColor.copy(alpha = 0.35f),
                    radius = 9f,
                    center = Offset(mapX(hud.targetX), mapZ(hud.targetZ))
                )
                drawCircle(
                    color = targetColor,
                    radius = 4.5f,
                    center = Offset(mapX(hud.targetX), mapZ(hud.targetZ))
                )

                val px = mapX(hud.playerX)
                val pz = mapZ(hud.playerZ)
                val deg = -hud.playerHeadingRad * (180f / PI.toFloat())
                rotate(degrees = deg, pivot = Offset(px, pz)) {
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(px - 3.5f, pz - 4.5f),
                        size = Size(7f, 9f)
                    )
                }
            } else {
                // Local island radar centered around player (+/- 190m)
                val range = 190f
                fun rX(wx: Float) = w * 0.5f + ((wx - hud.playerX) / (range * 2f)) * w
                fun rZ(wz: Float) = h * 0.5f + ((wz - hud.playerZ) / (range * 2f)) * h

                for (seg in SriLankaGeography.roads) {
                    val a = SriLankaGeography.findTown(seg.fromId)
                    val b = SriLankaGeography.findTown(seg.toId)
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(rX(a.x), rZ(a.z)),
                        end = Offset(rX(b.x), rZ(b.z)),
                        strokeWidth = 2.5f
                    )
                }

                for (town in SriLankaGeography.towns) {
                    val tx = rX(town.x)
                    val tz = rZ(town.z)
                    if (tx in 0f..w && tz in 0f..h) {
                        drawCircle(Color(town.province.accentHex), radius = 3.5f, center = Offset(tx, tz))
                    }
                }

                val targetColor = if (hud.missionStage == MissionStage.WAITING_PICKUP || hud.missionStage == MissionStage.BOARDING) SignalGreen else CeylonSaffron
                val tx = rX(hud.targetX).coerceIn(4f, w - 4f)
                val tz = rZ(hud.targetZ).coerceIn(4f, h - 4f)
                drawLine(targetColor.copy(alpha = 0.6f), Offset(w * 0.5f, h * 0.5f), Offset(tx, tz), strokeWidth = 1.8f)
                drawCircle(targetColor, radius = 4.5f, center = Offset(tx, tz))

                val deg = -hud.playerHeadingRad * (180f / PI.toFloat())
                rotate(degrees = deg, pivot = Offset(w * 0.5f, h * 0.5f)) {
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.5f - 3.5f, h * 0.5f - 4.5f),
                        size = Size(7f, 9f)
                    )
                }
            }
        }
    }
}
