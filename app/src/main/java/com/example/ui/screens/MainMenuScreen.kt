package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CareerProfile
import com.example.data.ColomboWorldData
import com.example.data.LocalizationStrings
import com.example.data.SriLankaGeography
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.GalleOceanTeal
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.TukTukCrimson

@Composable
fun MainMenuScreen(
    profile: CareerProfile,
    onPlayClick: () -> Unit,
    onContinueClick: () -> Unit,
    onNewGameClick: () -> Unit = onPlayClick,
    onGarageClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onMapClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val activeSpec = ColomboWorldData.findSpec(profile.activeVehicleId)
    val strings = LocalizationStrings.forLang(profile.language)
    val currentTown = SriLankaGeography.findNearestTown(profile.lastX.toFloat(), profile.lastZ.toFloat())
    var showNewGameConfirm by remember { mutableStateOf(false) }
    val hasProgress = profile.completedRides > 0 || profile.distanceKm > 0.1

    if (showNewGameConfirm) {
        AlertDialog(
            onDismissRequest = { showNewGameConfirm = false },
            containerColor = CardSurface,
            title = { Text("Start New Shift?", color = Color.White) },
            text = {
                Text(
                    "Resets your tuk tuk to Colombo Fort with Rs. 2,500 starting cash and 100% fuel/hull (your unlocked vehicles and lifetime stats stay saved).",
                    color = Color.LightGray
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewGameConfirm = false
                        onNewGameClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson),
                    modifier = Modifier.testTag("confirm_new_game_button")
                ) {
                    Text(strings.newGame)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGameConfirm = false }) {
                    Text("Cancel", color = CeylonSaffron)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(NightAsphalt)) {
        Image(
            painter = painterResource(id = R.drawable.img_colombo_hero),
            contentDescription = "Sri Lanka Tuk Tuk open world backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xE80D1117),
                            Color(0xBF0D1117),
                            Color(0xA60D1117)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(20.dp)
        ) {
            val isWide = maxWidth > 620.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        BrandHeader(strings.subtitle, currentTown.name, currentTown.province.titleEn, onSignOutClick)
                        DriverStatsCard(profile, activeSpec.name, strings)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuButtonsGrid(
                            hasProgress = hasProgress,
                            strings = strings,
                            onPlayClick = onPlayClick,
                            onContinueClick = onContinueClick,
                            onNewGameRequest = {
                                if (hasProgress) showNewGameConfirm = true else onNewGameClick()
                            },
                            onGarageClick = onGarageClick,
                            onMissionsClick = onMissionsClick,
                            onMapClick = onMapClick,
                            onSettingsClick = onSettingsClick
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BrandHeader(strings.subtitle, currentTown.name, currentTown.province.titleEn, onSignOutClick)
                    DriverStatsCard(profile, activeSpec.name, strings)
                    MenuButtonsGrid(
                        hasProgress = hasProgress,
                        strings = strings,
                        onPlayClick = onPlayClick,
                        onContinueClick = onContinueClick,
                        onNewGameRequest = {
                            if (hasProgress) showNewGameConfirm = true else onNewGameClick()
                        },
                        onGarageClick = onGarageClick,
                        onMissionsClick = onMissionsClick,
                        onMapClick = onMapClick,
                        onSettingsClick = onSettingsClick
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(
    subtitle: String,
    townName: String,
    provinceName: String,
    onSignOutClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                color = TukTukCrimson,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MATHRA TUK TUK",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = "$townName • $provinceName",
                style = MaterialTheme.typography.titleMedium,
                color = CeylonSaffron
            )
        }
        IconButton(
            onClick = onSignOutClick,
            modifier = Modifier.size(48.dp).testTag("sign_out_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = "Sign out",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun DriverStatsCard(
    profile: CareerProfile,
    vehicleName: String,
    strings: com.example.data.LocalizedCopy
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.88f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = profile.driverName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = vehicleName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = PalmEmerald.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Rs. ${profile.moneyLkr}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CeylonSaffron,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip("Rides", "${profile.completedRides}")
                StatChip("Dist", String.format("%.1f km", profile.distanceKm))
                StatChip(strings.reputationLabel, "${profile.reputation}")
                StatChip(strings.dailyEarningsLabel, "Rs.${profile.dailyEarningsLkr}")
                StatChip("Fuel", "${profile.fuelPercent.toInt()}%")
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun MenuButtonsGrid(
    hasProgress: Boolean,
    strings: com.example.data.LocalizedCopy,
    onPlayClick: () -> Unit,
    onContinueClick: () -> Unit,
    onNewGameRequest: () -> Unit,
    onGarageClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onMapClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onPlayClick,
            colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson, contentColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.weight(1f).height(60.dp).testTag("menu_play_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.freeRoam, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onContinueClick,
            colors = ButtonDefaults.buttonColors(containerColor = CeylonSaffron, contentColor = NightAsphalt),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.weight(1f).height(60.dp).testTag("menu_continue_button")
        ) {
            Icon(Icons.Filled.Explore, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
                if (hasProgress) strings.continueDrive else "FREE ROAM",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SecondaryMenuTile(
            label = strings.garage,
            icon = Icons.Filled.Build,
            accent = GalleOceanTeal,
            testTag = "menu_garage_button",
            modifier = Modifier.weight(1f),
            onClick = onGarageClick
        )
        SecondaryMenuTile(
            label = strings.missions,
            icon = Icons.Filled.Flag,
            accent = PalmEmerald,
            testTag = "menu_missions_button",
            modifier = Modifier.weight(1f),
            onClick = onMissionsClick
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SecondaryMenuTile(
            label = strings.islandMap,
            icon = Icons.Filled.Map,
            accent = CeylonSaffron,
            testTag = "menu_map_button",
            modifier = Modifier.weight(1f),
            onClick = onMapClick
        )
        SecondaryMenuTile(
            label = strings.settings,
            icon = Icons.Filled.Settings,
            accent = Color(0xFF9AA7B8),
            testTag = "menu_settings_button",
            modifier = Modifier.weight(1f),
            onClick = onSettingsClick
        )
    }

    SecondaryMenuTile(
        label = strings.newGame,
        icon = Icons.Filled.Refresh,
        accent = TukTukCrimson,
        testTag = "menu_new_game_button",
        modifier = Modifier.fillMaxWidth(),
        onClick = onNewGameRequest
    )
}

@Composable
private fun SecondaryMenuTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = CardSurface.copy(alpha = 0.92f),
            contentColor = Color.White
        ),
        modifier = modifier.height(54.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
