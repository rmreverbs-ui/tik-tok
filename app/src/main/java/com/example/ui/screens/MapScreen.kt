package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ColomboLandmark
import com.example.data.ColomboWorldData
import com.example.data.GpsWaypoint
import com.example.data.LandmarkType
import com.example.data.Province
import com.example.data.RoadCategory
import com.example.data.SriLankaGeography
import com.example.game3d.ColomboWorldMap
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.GalleOceanTeal
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TukTukCrimson

private data class MapTargetEntry(
    val id: String,
    val name: String,
    val sinhalaName: String,
    val subtitle: String,
    val province: Province,
    val x: Float,
    val z: Float,
    val description: String,
    val landmarkRef: ColomboLandmark? = null,
    val badgeText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    playerX: Float,
    playerZ: Float,
    onDriveToLandmark: (ColomboLandmark) -> Unit,
    onBack: () -> Unit,
    languageCode: String = "EN",
    gpsWaypoints: List<GpsWaypoint> = emptyList(),
    onSetGpsTarget: (x: Float, z: Float, label: String, sinhalaLabel: String) -> Unit = { _, _, _, _ -> },
    onFastTravelCoords: (x: Float, z: Float, label: String) -> Unit = { _, _, _ -> }
) {
    BackHandler { onBack() }

    val isSi = AppLanguage.fromRaw(languageCode) == AppLanguage.SI

    val allEntries = remember {
        val lmList = ColomboWorldData.landmarks.map { lm ->
            MapTargetEntry(
                id = lm.id,
                name = lm.name,
                sinhalaName = lm.sinhalaName,
                subtitle = "${lm.district} • ${lm.province.titleEn}",
                province = lm.province,
                x = lm.x,
                z = lm.z,
                description = lm.description,
                landmarkRef = lm,
                badgeText = lm.type.name
            )
        }
        val townList = SriLankaGeography.towns.map { town ->
            val tags = buildList {
                add(town.biome.name.replace('_', ' '))
                if (town.hasGarage) add("GARAGE")
                if (town.hasWaterfall) add("WATERFALL")
                if (town.hasRailwayCrossing) add("RAIL")
            }.joinToString(" • ")
            MapTargetEntry(
                id = "town_${town.id}",
                name = town.name,
                sinhalaName = town.sinhalaName,
                subtitle = "${town.province.titleEn} • Elev ${(town.elevationY * 45f).toInt()}m",
                province = town.province,
                x = town.x,
                z = town.z,
                description = town.description,
                landmarkRef = null,
                badgeText = tags
            )
        }
        // Keep Colombo Landmarks first so first() remains fort_station for quick access & tests
        lmList + townList
    }

    var selectedProvince by remember { mutableStateOf<Province?>(null) }
    val filteredEntries = remember(selectedProvince, allEntries) {
        if (selectedProvince == null) allEntries
        else allEntries.filter { it.province == selectedProvince }
    }
    var selected by remember { mutableStateOf(allEntries.first()) }

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panZ by remember { mutableFloatStateOf(0f) }

    Scaffold(
        containerColor = NightAsphalt,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NightAsphalt),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("map_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isSi) "ශ්‍රී ලංකා සිතියම (පළාත් 9ම)" else "SRI LANKA ISLAND MAP",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Stylized Sri Lanka-inspired island map (fictionalized game scale)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CeylonSaffron,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth > 620.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SriLankaMapCanvas(
                        playerX = playerX,
                        playerZ = playerZ,
                        selected = selected,
                        selectedProvince = selectedProvince,
                        gpsWaypoints = gpsWaypoints,
                        zoomScale = zoomScale,
                        panX = panX,
                        panZ = panZ,
                        onGestureTransform = { zoomDelta, dx, dz ->
                            zoomScale = (zoomScale * zoomDelta).coerceIn(0.85f, 6.5f)
                            panX = (panX + dx).coerceIn(-650f, 650f)
                            panZ = (panZ + dz).coerceIn(-900f, 900f)
                        },
                        onZoomIn = { zoomScale = (zoomScale * 1.4f).coerceAtMost(6.5f) },
                        onZoomOut = { zoomScale = (zoomScale / 1.4f).coerceAtLeast(0.85f) },
                        onResetView = {
                            zoomScale = 1.0f
                            panX = 0f
                            panZ = 0f
                        },
                        modifier = Modifier.weight(1.05f).fillMaxHeight()
                    )
                    MapDirectoryPanel(
                        entries = filteredEntries,
                        selected = selected,
                        selectedProvince = selectedProvince,
                        onProvinceSelected = { selectedProvince = it },
                        onSelectEntry = { entry ->
                            selected = entry
                            // Center map view gently on newly selected city when zoomed in
                            if (zoomScale > 1.3f) {
                                panX = -(entry.x - 240f)
                                panZ = -(entry.z + 320f)
                            }
                        },
                        onSetGps = { entry ->
                            onSetGpsTarget(entry.x, entry.z, entry.name, entry.sinhalaName)
                        },
                        onFastTravel = { entry ->
                            val lm = entry.landmarkRef
                            if (lm != null) {
                                onDriveToLandmark(lm)
                            } else {
                                onFastTravelCoords(entry.x, entry.z, entry.name)
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                val mapHeight = (maxHeight * 0.36f).coerceIn(145.dp, 240.dp)
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SriLankaMapCanvas(
                        playerX = playerX,
                        playerZ = playerZ,
                        selected = selected,
                        selectedProvince = selectedProvince,
                        gpsWaypoints = gpsWaypoints,
                        zoomScale = zoomScale,
                        panX = panX,
                        panZ = panZ,
                        onGestureTransform = { zoomDelta, dx, dz ->
                            zoomScale = (zoomScale * zoomDelta).coerceIn(0.85f, 6.5f)
                            panX = (panX + dx).coerceIn(-650f, 650f)
                            panZ = (panZ + dz).coerceIn(-900f, 900f)
                        },
                        onZoomIn = { zoomScale = (zoomScale * 1.4f).coerceAtMost(6.5f) },
                        onZoomOut = { zoomScale = (zoomScale / 1.4f).coerceAtLeast(0.85f) },
                        onResetView = {
                            zoomScale = 1.0f
                            panX = 0f
                            panZ = 0f
                        },
                        modifier = Modifier.fillMaxWidth().height(mapHeight)
                    )
                    MapDirectoryPanel(
                        entries = filteredEntries,
                        selected = selected,
                        selectedProvince = selectedProvince,
                        onProvinceSelected = { selectedProvince = it },
                        onSelectEntry = { selected = it },
                        onSetGps = { entry ->
                            onSetGpsTarget(entry.x, entry.z, entry.name, entry.sinhalaName)
                        },
                        onFastTravel = { entry ->
                            val lm = entry.landmarkRef
                            if (lm != null) {
                                onDriveToLandmark(lm)
                            } else {
                                onFastTravelCoords(entry.x, entry.z, entry.name)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SriLankaMapCanvas(
    playerX: Float,
    playerZ: Float,
    selected: MapTargetEntry,
    selectedProvince: Province?,
    gpsWaypoints: List<GpsWaypoint>,
    zoomScale: Float,
    panX: Float,
    panZ: Float,
    onGestureTransform: (zoomDelta: Float, dx: Float, dz: Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A324B))
            .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onGestureTransform(zoom, pan.x * 0.6f, pan.y * 0.6f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val worldCenterX = 225f - panX / zoomScale.coerceAtLeast(0.8f)
            val worldCenterZ = -310f - panZ / zoomScale.coerceAtLeast(0.8f)
            val baseSpanX = 860f
            val baseSpanZ = 1800f
            val scale = minOf(w / baseSpanX, h / baseSpanZ) * zoomScale

            fun mapX(wx: Float): Float = w * 0.5f + (wx - worldCenterX) * scale
            fun mapZ(wz: Float): Float = h * 0.5f + (wz - worldCenterZ) * scale

            // Sri Lanka island silhouette polygon
            val outline = SriLankaGeography.coastOutline
            if (outline.isNotEmpty()) {
                val path = Path().apply {
                    moveTo(mapX(outline.first().first), mapZ(outline.first().second))
                    for (i in 1 until outline.size) {
                        lineTo(mapX(outline[i].first), mapZ(outline[i].second))
                    }
                    close()
                }
                drawPath(path = path, color = Color(0xFF1A4332))
                drawPath(path = path, color = Color(0xFF38BDF8).copy(alpha = 0.45f), style = Stroke(width = 3f))
            }

            // Central highland elevation shading zone
            drawCircle(
                color = Color(0xFF2F5E38).copy(alpha = 0.55f),
                radius = 125f * scale,
                center = Offset(mapX(245f), mapZ(-20f))
            )

            // Colombo core street grid (becomes crisp as player zooms in)
            if (zoomScale >= 1.3f) {
                val strokeW = (1.5f * zoomScale).coerceAtMost(4f)
                for (c in ColomboWorldMap.roadCoords) {
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(mapX(c), mapZ(-125f)),
                        end = Offset(mapX(c), mapZ(125f)),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(mapX(-125f), mapZ(c)),
                        end = Offset(mapX(125f), mapZ(c)),
                        strokeWidth = strokeW
                    )
                }
            }

            // Connected inter-city road network across all 9 provinces
            for (seg in SriLankaGeography.roads) {
                val a = SriLankaGeography.findTown(seg.fromId)
                val b = SriLankaGeography.findTown(seg.toId)
                val roadColor = when (seg.category) {
                    RoadCategory.HIGHWAY -> CeylonSaffron
                    RoadCategory.MAIN_ROAD -> Color(0xFFCBD5E1)
                    RoadCategory.COASTAL_ROAD -> Color(0xFF38BDF8)
                    RoadCategory.MOUNTAIN_ROAD -> Color(0xFFFB923C)
                    RoadCategory.VILLAGE_ROAD -> Color(0xFF86EFAC)
                    RoadCategory.DIRT_ROAD -> Color(0xFFA16207)
                }
                val roadW = when (seg.category) {
                    RoadCategory.HIGHWAY -> 3.6f
                    RoadCategory.MAIN_ROAD -> 2.4f
                    else -> 1.8f
                }
                drawLine(
                    color = roadColor.copy(alpha = 0.82f),
                    start = Offset(mapX(a.x), mapZ(a.z)),
                    end = Offset(mapX(b.x), mapZ(b.z)),
                    strokeWidth = roadW,
                    cap = StrokeCap.Round
                )
            }

            // Active GPS route polyline
            if (gpsWaypoints.isNotEmpty()) {
                var prev = Offset(mapX(playerX), mapZ(playerZ))
                for (wp in gpsWaypoints) {
                    val next = Offset(mapX(wp.x), mapZ(wp.z))
                    drawLine(
                        color = SignalGreen,
                        start = prev,
                        end = next,
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(SignalGreen, radius = 4f, center = next)
                    prev = next
                }
            }

            // All 54 towns
            for (town in SriLankaGeography.towns) {
                if (selectedProvince != null && town.province != selectedProvince) continue
                val tx = mapX(town.x)
                val tz = mapZ(town.z)
                val accent = Color(town.province.accentHex)
                if (selected.x == town.x && selected.z == town.z) {
                    drawCircle(CeylonSaffron.copy(alpha = 0.35f), radius = 16f, center = Offset(tx, tz))
                }
                drawCircle(accent, radius = if (town.hasGarage) 6.5f else 4.5f, center = Offset(tx, tz))
            }

            // Colombo detailed landmarks
            for (lm in ColomboWorldData.landmarks) {
                val lx = mapX(lm.x)
                val lz = mapZ(lm.z)
                val color = when (lm.type) {
                    LandmarkType.PETROL -> TukTukCrimson
                    LandmarkType.BEACH -> GalleOceanTeal
                    LandmarkType.HOSPITAL -> Color.White
                    else -> CeylonSaffron
                }
                if (lm.id == selected.id) {
                    drawCircle(color.copy(alpha = 0.35f), radius = 18f, center = Offset(lx, lz))
                }
                drawCircle(color, radius = 5.5f, center = Offset(lx, lz))
            }

            // Player position marker
            val px = mapX(playerX)
            val pz = mapZ(playerZ)
            drawCircle(PalmEmerald.copy(alpha = 0.32f), radius = 15f, center = Offset(px, pz))
            drawCircle(PalmEmerald, radius = 8f, center = Offset(px, pz))
            drawCircle(Color.White, radius = 3.5f, center = Offset(px, pz))
        }

        // Top-left road legend
        Surface(
            color = NightAsphalt.copy(alpha = 0.78f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
        ) {
            Text(
                text = "Gold: Expressway • Blue: Coast • Orange: Hill • Green: GPS",
                fontSize = 10.sp,
                color = Color.LightGray,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Bottom-right zoom controls (48dp touch targets)
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onZoomIn,
                color = NightAsphalt.copy(alpha = 0.86f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp).testTag("map_zoom_in_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom In", tint = Color.White)
                }
            }
            Surface(
                onClick = onZoomOut,
                color = NightAsphalt.copy(alpha = 0.86f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp).testTag("map_zoom_out_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom Out", tint = Color.White)
                }
            }
            Surface(
                onClick = onResetView,
                color = GalleOceanTeal.copy(alpha = 0.9f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp).testTag("map_reset_view_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "Reset Map View", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MapDirectoryPanel(
    entries: List<MapTargetEntry>,
    selected: MapTargetEntry,
    selectedProvince: Province?,
    onProvinceSelected: (Province?) -> Unit,
    onSelectEntry: (MapTargetEntry) -> Unit,
    onSetGps: (MapTargetEntry) -> Unit,
    onFastTravel: (MapTargetEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Province filter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedProvince == null,
                onClick = { onProvinceSelected(null) },
                label = { Text("All (54 Towns)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TukTukCrimson,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("province_filter_all")
            )
            Province.entries.forEach { province ->
                FilterChip(
                    selected = selectedProvince == province,
                    onClick = { onProvinceSelected(province) },
                    label = { Text(province.titleEn.removeSuffix(" Province")) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(province.accentHex),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("province_filter_${province.name.lowercase()}")
                )
            }
        }

        // Selected location card with GPS Route & Fast Travel
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.name} (${selected.sinhalaName})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected.badgeText.isNotEmpty()) {
                        Surface(
                            color = CeylonSaffron.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = selected.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = CeylonSaffron,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(selected.subtitle, style = MaterialTheme.typography.labelSmall, color = CeylonSaffron)
                Text(selected.description, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSetGps(selected) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("map_set_gps_button")
                    ) {
                        Icon(Icons.Filled.Route, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SET GPS", color = SignalGreen, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = { onFastTravel(selected) },
                        colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("map_drive_here_button")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("FAST TRAVEL", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Towns & landmarks directory
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries, key = { it.id }) { entry ->
                val isSel = entry.id == selected.id
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSel) CardSurface else CardSurface.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(if (isSel) 1.5.dp else 0.dp, CeylonSaffron, RoundedCornerShape(12.dp))
                        .clickable { onSelectEntry(entry) }
                        .testTag("map_entry_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = Color(entry.province.accentHex)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.name} • ${entry.sinhalaName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(entry.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                        }
                    }
                }
            }
        }
    }
}
