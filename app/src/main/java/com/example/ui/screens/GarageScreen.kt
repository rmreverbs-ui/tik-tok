package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CareerProfile
import com.example.data.ColomboWorldData
import com.example.data.CustomizationOption
import com.example.data.GameViewModel
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.GalleOceanTeal
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.TukTukCrimson
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    profile: CareerProfile,
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val repairCost = ((100.0 - profile.vehicleHealth).coerceAtLeast(0.0) * 8.0).roundToLong()
    val fuelCost = ((100.0 - profile.fuelPercent).coerceAtLeast(0.0) * 6.0).roundToLong()
    val isSi = AppLanguage.fromRaw(profile.language) == AppLanguage.SI

    Scaffold(
        containerColor = NightAsphalt,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NightAsphalt),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("garage_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Column {
                        Text(if (isSi) "ශ්‍රී ලංකා ගරාජය" else "SRI LANKA GARAGE", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Upgrades • Paint • Wheels • Interior • Decals", style = MaterialTheme.typography.bodyMedium, color = CeylonSaffron)
                    }
                },
                actions = {
                    Surface(
                        color = PalmEmerald.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Rs. ${profile.moneyLkr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CeylonSaffron,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SERVICE & REFUEL", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "Hull: ${profile.vehicleHealth.toInt()}% • Fuel: ${profile.fuelPercent.toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { viewModel.repairAndRefuel(repairCost, fuelCost) },
                            colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson),
                            modifier = Modifier.testTag("garage_service_button")
                        ) {
                            Icon(Icons.Filled.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (repairCost + fuelCost == 0L) "FULL" else "Rs. ${repairCost + fuelCost}")
                        }
                    }
                }
            }

            // Paint Booth
            item {
                Text("PAINT BOOTH", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ColomboWorldData.paintOptions) { paint ->
                        val selected = profile.paintColorHex.equals(paint.hex, ignoreCase = true)
                        val parsedColor = Color(android.graphics.Color.parseColor(paint.hex))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) CardSurface.copy(alpha = 0.95f) else CardSurface.copy(alpha = 0.65f)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) CeylonSaffron else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.applyPaint(paint) }
                                .testTag("paint_${paint.name.lowercase().replace(" ", "_")}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(paint.name, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text(
                                    text = if (selected) "APPLIED" else if (paint.priceLkr == 0L) "FREE" else "Rs. ${paint.priceLkr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CeylonSaffron
                                )
                            }
                        }
                    }
                }
            }

            // Wheel Rims, Interior Trim & Exterior Decals
            item {
                CustomizationCarousel(
                    title = "WHEEL STYLES",
                    options = ColomboWorldData.wheelStyles,
                    selectedId = profile.wheelStyle,
                    isSinhala = isSi,
                    tagPrefix = "wheel",
                    onSelect = { viewModel.applyCustomization("wheelStyle", it) }
                )
            }
            item {
                CustomizationCarousel(
                    title = "INTERIOR TRIM",
                    options = ColomboWorldData.interiorThemes,
                    selectedId = profile.interiorTheme,
                    isSinhala = isSi,
                    tagPrefix = "interior",
                    onSelect = { viewModel.applyCustomization("interiorTheme", it) }
                )
            }
            item {
                CustomizationCarousel(
                    title = "EXTERIOR DECALS",
                    options = ColomboWorldData.exteriorDecals,
                    selectedId = profile.exteriorDecal,
                    isSinhala = isSi,
                    tagPrefix = "decal",
                    onSelect = { viewModel.applyCustomization("exteriorDecal", it) }
                )
            }

            // Performance Upgrades (Engine, Tank, Suspension, Brakes)
            item {
                Text("PERFORMANCE UPGRADES", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UpgradeRow(
                        title = "Engine & Turbo",
                        subtitle = "+8% top speed & hill climb torque per level",
                        level = profile.engineLevel,
                        costLkr = profile.engineLevel * 850L,
                        testTag = "upgrade_engine_button",
                        onUpgrade = { viewModel.upgradePart("engineLevel", profile.engineLevel, profile.engineLevel * 850L) }
                    )
                    UpgradeRow(
                        title = "Extended Fuel Tank",
                        subtitle = "-11% fuel burn rate for long island drives",
                        level = profile.tankLevel,
                        costLkr = profile.tankLevel * 650L,
                        testTag = "upgrade_tank_button",
                        onUpgrade = { viewModel.upgradePart("tankLevel", profile.tankLevel, profile.tankLevel * 650L) }
                    )
                    UpgradeRow(
                        title = "Highland Suspension",
                        subtitle = "+7% cornering & mountain stability per level",
                        level = profile.suspensionLevel,
                        costLkr = profile.suspensionLevel * 750L,
                        testTag = "upgrade_suspension_button",
                        onUpgrade = { viewModel.upgradePart("suspensionLevel", profile.suspensionLevel, profile.suspensionLevel * 750L) }
                    )
                    UpgradeRow(
                        title = "Disc & Drum Brakes",
                        subtitle = "+14% stopping power on steep hill switchbacks",
                        level = profile.brakeLevel,
                        costLkr = profile.brakeLevel * 700L,
                        testTag = "upgrade_brakes_button",
                        onUpgrade = { viewModel.upgradePart("brakeLevel", profile.brakeLevel, profile.brakeLevel * 700L) }
                    )
                }
            }

            // Tuk Tuk Showroom
            item {
                Text("TUK TUK SHOWROOM", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
            }
            items(ColomboWorldData.tukTukCatalog) { spec ->
                val owned = profile.ownedVehicleIds.contains(spec.id)
                val equipped = profile.activeVehicleId == spec.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.border(
                        width = if (equipped) 2.dp else 0.dp,
                        color = if (equipped) CeylonSaffron else Color.Transparent,
                        shape = RoundedCornerShape(18.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.ElectricRickshaw, contentDescription = null, tint = CeylonSaffron)
                                Text(spec.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(spec.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Top Speed: ${spec.baseMaxSpeedKmh.toInt()} km/h • Handling: ${(spec.handling * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = GalleOceanTeal
                            )
                        }

                        Button(
                            onClick = { viewModel.selectOrBuyVehicle(spec) },
                            enabled = !equipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (owned) PalmEmerald else CeylonSaffron,
                                contentColor = if (owned) Color.White else NightAsphalt
                            ),
                            modifier = Modifier.testTag("vehicle_${spec.id}_button")
                        ) {
                            if (equipped) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ACTIVE")
                            } else if (owned) {
                                Text("DRIVE")
                            } else {
                                Text("Rs. ${spec.priceLkr}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizationCarousel(
    title: String,
    options: List<CustomizationOption>,
    selectedId: String,
    isSinhala: Boolean,
    tagPrefix: String,
    onSelect: (CustomizationOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(options) { opt ->
                val selected = opt.id == selectedId
                val swatch = Color(opt.colorR, opt.colorG, opt.colorB)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) CardSurface else CardSurface.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) CeylonSaffron else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(opt) }
                        .testTag("${tagPrefix}_${opt.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isSinhala) opt.sinhalaName else opt.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (selected) "APPLIED" else if (opt.priceLkr == 0L) "FREE" else "Rs. ${opt.priceLkr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CeylonSaffron
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    title: String,
    subtitle: String,
    level: Long,
    costLkr: Long,
    testTag: String,
    onUpgrade: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = GalleOceanTeal, modifier = Modifier.size(18.dp))
                    Text("$title (Lv $level/5)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onUpgrade,
                enabled = level < 5L,
                colors = ButtonDefaults.buttonColors(containerColor = GalleOceanTeal),
                modifier = Modifier.testTag(testTag)
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (level >= 5L) "MAX" else "Rs. $costLkr")
            }
        }
    }
}
