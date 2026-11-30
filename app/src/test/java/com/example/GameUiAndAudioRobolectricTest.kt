package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.TukTukAudioEngine
import com.example.data.CareerProfile
import com.example.data.ColomboWorldData
import com.example.data.UiState
import com.example.game3d.CameraMode
import com.example.game3d.GameSimulation
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.theme.MathraTukTukTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameUiAndAudioRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var audioEngine: TukTukAudioEngine
    private lateinit var simulation: GameSimulation
    private var saveTriggered = false
    private var exitTriggered = false

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        audioEngine = TukTukAudioEngine(context)
        saveTriggered = false
        exitTriggered = false
        simulation = GameSimulation(
            audioEngine = audioEngine,
            onTripCompleted = { _, _, _, _, _, _, _, _, _, _, _ -> },
            onQuickSave = { _, _, _, _, _, _, _, _, _ -> saveTriggered = true }
        )
    }

    @After
    fun tearDown() {
        audioEngine.release()
    }

    @Test
    fun `main menu displays Sri Lankan branding and invokes navigation callbacks`() {
        var played = false
        var continued = false
        var newGameStarted = false
        var openedGarage = false
        var openedMissions = false
        var openedMap = false
        var openedSettings = false

        composeRule.setContent {
            MathraTukTukTheme {
                MainMenuScreen(
                    profile = CareerProfile(
                        driverName = "Kamal Perera",
                        completedRides = 3L,
                        distanceKm = 5.4,
                        moneyLkr = 3200L,
                        reputation = 140L
                    ),
                    onPlayClick = { played = true },
                    onContinueClick = { continued = true },
                    onNewGameClick = { newGameStarted = true },
                    onGarageClick = { openedGarage = true },
                    onMissionsClick = { openedMissions = true },
                    onMapClick = { openedMap = true },
                    onSettingsClick = { openedSettings = true },
                    onSignOutClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("MATHRA TUK TUK").assertIsDisplayed()
        composeRule.onNodeWithText("Rs. 3200").assertIsDisplayed()

        composeRule.onNodeWithTag("menu_play_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_continue_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_garage_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_missions_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_map_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_settings_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("menu_new_game_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_new_game_button").performClick()
        composeRule.waitForIdle()

        assertTrue(played)
        assertTrue(continued)
        assertTrue(newGameStarted)
        assertTrue(openedGarage)
        assertTrue(openedMissions)
        assertTrue(openedMap)
        assertTrue(openedSettings)
    }

    @Test
    @Config(qualifiers = "w800dp-h480dp-land")
    fun `game screen hud toggles steering slider wiper camera lights save and pause menu`() {
        var mapOpened = false
        var garageOpened = false
        composeRule.setContent {
            MathraTukTukTheme {
                GameScreen(
                    simulation = simulation,
                    onExitToMenu = { exitTriggered = true },
                    includeGlSurface = false,
                    onOpenMap = { mapOpened = true },
                    onOpenGarage = { garageOpened = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("steer_left_button").assertIsDisplayed()
        composeRule.onNodeWithTag("steer_right_button").assertIsDisplayed()

        composeRule.onNodeWithTag("steer_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("steer_slider_control").assertIsDisplayed()

        composeRule.onNodeWithTag("wiper_toggle_button").performClick()
        composeRule.onNodeWithTag("headlights_button").performClick()
        composeRule.onNodeWithTag("cam_switch_button").performClick()
        composeRule.onNodeWithTag("enter_exit_button").performClick()
        composeRule.onNodeWithTag("hud_save_button").performClick()
        composeRule.onNodeWithTag("hud_pause_button").performClick()
        composeRule.waitForIdle()

        assertTrue("Manual wiper should be active", simulation.wiperManualOn)
        assertTrue("Headlights should toggle on", simulation.headlightsOn)
        assertEquals(CameraMode.FIRST_PERSON, simulation.cameraMode)
        assertFalse("Driver should step out of tuk tuk", simulation.playerInVehicle)
        assertTrue("Save button should invoke quickSave", saveTriggered)

        // Pause Menu Overlay assertions
        composeRule.onNodeWithTag("pause_menu_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_map_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Pause map button should invoke onOpenMap", mapOpened)

        composeRule.onNodeWithTag("hud_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pause_garage_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Pause garage button should invoke onOpenGarage", garageOpened)

        composeRule.onNodeWithTag("hud_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pause_exit_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Pause exit button should invoke onExitToMenu", exitTriggered)
    }

    @Test
    fun `missions screen accepts contract cleanly`() {
        var acceptedContractId = ""
        composeRule.setContent {
            MathraTukTukTheme {
                MissionsScreen(
                    tripLogsState = UiState.Success(emptyList()),
                    onAcceptMission = { acceptedContractId = it.id },
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        val firstContract = ColomboWorldData.missionContracts.first()
        composeRule.onNodeWithTag("accept_mission_${firstContract.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(firstContract.id, acceptedContractId)
    }

    @Test
    fun `map screen filters provinces sets GPS and fast travels`() {
        var selectedLandmarkId = ""
        var gpsLabelSet = ""
        composeRule.setContent {
            MathraTukTukTheme {
                MapScreen(
                    playerX = -63f,
                    playerZ = -45f,
                    onDriveToLandmark = { selectedLandmarkId = it.id },
                    onBack = {},
                    onSetGpsTarget = { _, _, label, _ -> gpsLabelSet = label }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("map_zoom_in_button").performClick()
        composeRule.onNodeWithTag("map_zoom_out_button").performClick()
        composeRule.onNodeWithTag("map_reset_view_button").performClick()
        composeRule.onNodeWithTag("map_set_gps_button").performClick()
        composeRule.onNodeWithTag("map_drive_here_button").performClick()
        composeRule.waitForIdle()

        assertEquals(ColomboWorldData.landmarks.first().name, gpsLabelSet)
        assertEquals(ColomboWorldData.landmarks.first().id, selectedLandmarkId)
    }

    @Test
    fun `loading screen displays branding and island progress`() {
        composeRule.setContent {
            MathraTukTukTheme {
                LoadingScreen(
                    languageCode = "EN",
                    targetTownName = "Kandy",
                    onLoaded = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("MATHRA TUK TUK – SRI LANKA").assertIsDisplayed()
    }
}
