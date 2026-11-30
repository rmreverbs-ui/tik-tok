package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.TukTukAudioEngine
import com.example.data.CareerProfile
import com.example.data.CareerRepository
import com.example.data.GameViewModel
import com.example.data.SriLankaGeography
import com.example.data.UiState
import com.example.game3d.GameSimulation
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.MathraTukTukTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface AppDestination {
    data object Menu : AppDestination
    data class Loading(val townName: String) : AppDestination
    data object Play : AppDestination
    data object Garage : AppDestination
    data object Missions : AppDestination
    data object Map : AppDestination
    data object Settings : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MathraTukTukTheme {
                MathraAppRoot()
            }
        }
    }
}

@Composable
fun MathraAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGameHost(
                currentUserId = user.uid,
                defaultDriverName = user.displayName ?: "Kamal Perera"
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    defaultDriverName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    repository = CareerRepository(db),
                    currentUserId = currentUserId,
                    defaultDriverName = defaultDriverName
                )
            }
        }
    )

    val careerState by viewModel.careerState.collectAsStateWithLifecycle()
    val tripLogsState by viewModel.tripLogsState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val audioEngine = remember { TukTukAudioEngine(context) }
    DisposableEffect(audioEngine) {
        audioEngine.startAudioLoop()
        onDispose { audioEngine.release() }
    }

    val simulation = remember(viewModel, audioEngine) {
        GameSimulation(
            audioEngine = audioEngine,
            onTripCompleted = { pickup, dropoff, passenger, distM, fareLkr, fuelPct, healthPct, lastX, lastZ, lastHeading, timeHrs ->
                viewModel.completeTrip(
                    pickupZone = pickup,
                    dropoffZone = dropoff,
                    passengerName = passenger,
                    distanceMeters = distM,
                    fareLkr = fareLkr,
                    rating = 5L,
                    fuelPercent = fuelPct,
                    vehicleHealth = healthPct,
                    lastX = lastX,
                    lastZ = lastZ,
                    lastHeading = lastHeading,
                    timeHours = timeHrs
                )
            },
            onQuickSave = { money, deltaKm, fuelPct, healthPct, lastX, lastZ, lastHeading, timeHrs, showToast ->
                viewModel.saveSessionProgress(
                    moneyLkr = money,
                    distanceDeltaKm = deltaKm,
                    fuelPercent = fuelPct,
                    vehicleHealth = healthPct,
                    lastX = lastX,
                    lastZ = lastZ,
                    lastHeading = lastHeading,
                    timeHours = timeHrs,
                    showSavedToast = showToast
                )
            }
        )
    }

    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Menu) }
    var returnToPlayAfterSubScreen by remember { mutableStateOf(false) }

    LaunchedEffect(destination) {
        audioEngine.isDrivingActive = (destination == AppDestination.Play)
    }

    LaunchedEffect(careerState) {
        val profile = (careerState as? UiState.Success)?.data
        if (profile != null) {
            simulation.applyCareerProfile(profile)
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val activeProfile: CareerProfile? = (careerState as? UiState.Success)?.data

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val fullScreen = destination == AppDestination.Play || destination is AppDestination.Loading
        Box(modifier = Modifier.fillMaxSize().padding(if (fullScreen) PaddingValues() else innerPadding)) {
            when (val state = careerState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CeylonSaffron)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.message)
                    }
                }
                is UiState.Success -> {
                    val profile = activeProfile ?: state.data
                    when (val dest = destination) {
                        AppDestination.Menu -> {
                            returnToPlayAfterSubScreen = false
                            MainMenuScreen(
                                profile = profile,
                                onPlayClick = {
                                    val town = SriLankaGeography.findNearestTown(simulation.tukX, simulation.tukZ)
                                    destination = AppDestination.Loading(town.name)
                                },
                                onContinueClick = {
                                    val town = SriLankaGeography.findNearestTown(simulation.tukX, simulation.tukZ)
                                    destination = AppDestination.Loading(town.name)
                                },
                                onNewGameClick = {
                                    viewModel.resetNewGameCareer {
                                        simulation.resetForNewGame()
                                        destination = AppDestination.Loading("Colombo")
                                    }
                                },
                                onGarageClick = {
                                    returnToPlayAfterSubScreen = false
                                    destination = AppDestination.Garage
                                },
                                onMissionsClick = {
                                    returnToPlayAfterSubScreen = false
                                    destination = AppDestination.Missions
                                },
                                onMapClick = {
                                    returnToPlayAfterSubScreen = false
                                    destination = AppDestination.Map
                                },
                                onSettingsClick = {
                                    returnToPlayAfterSubScreen = false
                                    destination = AppDestination.Settings
                                },
                                onSignOutClick = {
                                    audioEngine.isDrivingActive = false
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                        is AppDestination.Loading -> LoadingScreen(
                            languageCode = profile.language,
                            targetTownName = dest.townName,
                            onLoaded = { destination = AppDestination.Play }
                        )
                        AppDestination.Play -> GameScreen(
                            simulation = simulation,
                            onExitToMenu = {
                                viewModel.saveSessionProgress(
                                    moneyLkr = simulation.moneyLkr,
                                    distanceDeltaKm = 0.0,
                                    fuelPercent = simulation.fuelPercent.toDouble(),
                                    vehicleHealth = simulation.healthPercent.toDouble(),
                                    lastX = simulation.tukX.toDouble(),
                                    lastZ = simulation.tukZ.toDouble(),
                                    lastHeading = simulation.tukHeading.toDouble(),
                                    timeHours = simulation.timeHours.toDouble(),
                                    showSavedToast = true
                                )
                                destination = AppDestination.Menu
                            },
                            onOpenMap = {
                                returnToPlayAfterSubScreen = true
                                destination = AppDestination.Map
                            },
                            onOpenGarage = {
                                returnToPlayAfterSubScreen = true
                                destination = AppDestination.Garage
                            }
                        )
                        AppDestination.Garage -> GarageScreen(
                            profile = profile,
                            viewModel = viewModel,
                            onBack = {
                                destination = if (returnToPlayAfterSubScreen) AppDestination.Play else AppDestination.Menu
                            }
                        )
                        AppDestination.Missions -> MissionsScreen(
                            tripLogsState = tripLogsState,
                            playerReputation = profile.reputation,
                            onAcceptMission = { contract ->
                                simulation.startMissionContract(contract)
                                val pickupTown = SriLankaGeography.findNearestTown(
                                    simulation.activePickup.x,
                                    simulation.activePickup.z
                                )
                                destination = AppDestination.Loading(pickupTown.name)
                            },
                            onBack = { destination = AppDestination.Menu }
                        )
                        AppDestination.Map -> MapScreen(
                            playerX = simulation.tukX,
                            playerZ = simulation.tukZ,
                            languageCode = profile.language,
                            gpsWaypoints = simulation.gpsWaypoints,
                            onDriveToLandmark = { landmark ->
                                simulation.teleportNearLandmark(landmark)
                                destination = AppDestination.Loading(landmark.name)
                            },
                            onSetGpsTarget = { x, z, label, siLabel ->
                                simulation.setGpsTarget(x, z, label, siLabel)
                                destination = AppDestination.Play
                            },
                            onFastTravelCoords = { x, z, label ->
                                simulation.teleportToCoordinates(x, z)
                                destination = AppDestination.Loading(label)
                            },
                            onBack = {
                                destination = if (returnToPlayAfterSubScreen) AppDestination.Play else AppDestination.Menu
                            }
                        )
                        AppDestination.Settings -> SettingsScreen(
                            profile = profile,
                            viewModel = viewModel,
                            audioEngine = audioEngine,
                            onSignOut = {
                                audioEngine.isDrivingActive = false
                                signOutUser(credentialManager, scope)
                            },
                            onBack = { destination = AppDestination.Menu }
                        )
                    }
                }
            }
        }
    }
}
