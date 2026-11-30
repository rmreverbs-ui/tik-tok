package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.TukTukAudioEngine
import com.example.data.AppLanguage
import com.example.data.CareerProfile
import com.example.data.GameViewModel
import com.example.data.GraphicsQuality
import com.example.data.LocalizationStrings
import com.example.data.WeatherMode
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.GalleOceanTeal
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.TukTukCrimson

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: CareerProfile,
    viewModel: GameViewModel,
    audioEngine: TukTukAudioEngine,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var nameInput by remember(profile.driverName) { mutableStateOf(profile.driverName) }
    val currentWeather = WeatherMode.fromRaw(profile.weatherMode)
    val currentQuality = GraphicsQuality.fromRaw(profile.graphicsQuality)
    val currentLang = AppLanguage.fromRaw(profile.language)
    val strings = LocalizationStrings.forLang(profile.language)

    Scaffold(
        containerColor = NightAsphalt,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NightAsphalt),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Text(strings.settings, style = MaterialTheme.typography.titleLarge, color = Color.White)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Translate, contentDescription = null, tint = CeylonSaffron)
                            Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = currentLang == AppLanguage.EN,
                                onClick = { viewModel.updateSettings(language = AppLanguage.EN) },
                                label = { Text(AppLanguage.EN.labelEn) },
                                modifier = Modifier.testTag("lang_en_button")
                            )
                            FilterChip(
                                selected = currentLang == AppLanguage.SI,
                                onClick = { viewModel.updateSettings(language = AppLanguage.SI) },
                                label = { Text(AppLanguage.SI.labelSi) },
                                modifier = Modifier.testTag("lang_si_button")
                            )
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("DRIVER PROFILE", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(40) },
                            label = { Text("Driver Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.updateSettings(driverName = nameInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = GalleOceanTeal),
                            modifier = Modifier.testTag("save_driver_name_button")
                        ) {
                            Text("SAVE DRIVER NAME")
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("AUDIO, AMBIENT & SINHALA VOICE", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sinhala Dialogue & GPS Voice", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = if (audioEngine.sinhalaNativeAvailable)
                                        "Native si-LK Sinhala speech active"
                                    else
                                        "Using Singlish TTS voice (install Sinhala si-LK voice in Android TTS settings for native script audio)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.voiceEnabled,
                                onCheckedChange = { viewModel.updateSettings(voiceEnabled = it) }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    audioEngine.speakSinhalaDialogue(
                                        "ආයුබෝවන්! කොහෙටද යන්න ඕනේ?",
                                        "Ayubowan! Kohetada yanna one?",
                                        isFemale = false
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GalleOceanTeal)
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Male Voice")
                            }
                            Button(
                                onClick = {
                                    audioEngine.speakSinhalaDialogue(
                                        "කරුණාකර මෙතන නවත්වන්න. ස්තූතියි!",
                                        "Karunakara methana nawaththanna. Sthuthiyi!",
                                        isFemale = true
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson)
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Female Voice")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Engine, Horn & Biome SFX", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("2-stroke engine, ocean waves, birds & rain", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = profile.sfxEnabled,
                                onCheckedChange = { viewModel.updateSettings(sfxEnabled = it) }
                            )
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardSurface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("WEATHER & 4GB RAM PERFORMANCE", style = MaterialTheme.typography.titleMedium, color = CeylonSaffron)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WeatherMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = currentWeather == mode,
                                    onClick = { viewModel.updateSettings(weatherMode = mode) },
                                    label = { Text(if (currentLang == AppLanguage.SI) mode.labelSi else mode.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GraphicsQuality.entries.forEach { quality ->
                                FilterChip(
                                    selected = currentQuality == quality,
                                    onClick = { viewModel.updateSettings(graphicsQuality = quality) },
                                    label = { Text(if (currentLang == AppLanguage.SI) quality.labelSi else quality.label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = TukTukCrimson),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("SIGN OUT GOOGLE ACCOUNT")
                }
            }
        }
    }
}
