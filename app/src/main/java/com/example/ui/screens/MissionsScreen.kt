package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ColomboWorldData
import com.example.data.MissionContract
import com.example.data.TripLog
import com.example.data.UiState
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.TukTukCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionsScreen(
    tripLogsState: UiState<List<TripLog>>,
    onAcceptMission: (MissionContract) -> Unit,
    onBack: () -> Unit,
    playerReputation: Long = 100L
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = NightAsphalt,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NightAsphalt),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("missions_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Column {
                        Text("SRI LANKA HIRE MISSIONS", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("City & inter-province routes • Your Rep: $playerReputation", style = MaterialTheme.typography.bodyMedium, color = CeylonSaffron)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("AVAILABLE TAXI CONTRACTS", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
            }
            items(ColomboWorldData.missionContracts) { contract ->
                val pickup = ColomboWorldData.findLandmark(contract.pickupLandmarkId)
                val dropoff = ColomboWorldData.findLandmark(contract.dropoffLandmarkId)
                val unlocked = playerReputation >= contract.requiredReputation
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null, tint = TukTukCrimson)
                                Text(contract.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (contract.requiredReputation > 0L) {
                                    Surface(
                                        color = if (unlocked) PalmEmerald.copy(alpha = 0.25f) else TukTukCrimson.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Rep ${contract.requiredReputation}+",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unlocked) Color.White else CeylonSaffron,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(color = PalmEmerald.copy(alpha = 0.25f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "+Rs. ${contract.bonusLkr} Bonus",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CeylonSaffron,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${contract.passengerName} (${contract.passengerRole}) • ${pickup.name} -> ${dropoff.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.LightGray
                            )
                        }

                        Text(
                            text = "\"${contract.requestSinhala}\" (${contract.requestEnglish})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CeylonSaffron
                        )

                        Button(
                            onClick = { onAcceptMission(contract) },
                            enabled = unlocked,
                            colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_mission_${contract.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (unlocked) "ACCEPT & DRIVE" else "REQUIRES REP ${contract.requiredReputation}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text("COMPLETED TRIP HISTORY", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
            }

            when (tripLogsState) {
                is UiState.Loading -> {
                    item { CircularProgressIndicator(color = CeylonSaffron) }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = tripLogsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    if (tripLogsState.data.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                                Text(
                                    text = "No completed rides yet. Accept a contract above and pick up your first passenger!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(tripLogsState.data) { trip ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${trip.pickupZone} -> ${trip.dropoffZone}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${trip.passengerName} • ${trip.distanceMeters}m",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "+Rs. ${trip.fareLkr}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CeylonSaffron,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Star, contentDescription = null, tint = CeylonSaffron, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("${trip.rating}/5", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
