package com.example.data

data class LocalizedCopy(
    val subtitle: String,
    val newGame: String,
    val continueDrive: String,
    val freeRoam: String,
    val garage: String,
    val missions: String,
    val islandMap: String,
    val settings: String,
    val pausedTitle: String,
    val resume: String,
    val saveAndExit: String,
    val languageLabel: String,
    val reputationLabel: String,
    val dailyEarningsLabel: String,
    val loadingWorld: String,
    val gpsLabel: String,
    val speedUnit: String
)

object LocalizationStrings {
    private val english = LocalizedCopy(
        subtitle = "All 9 Provinces • Island Open World 3D",
        newGame = "NEW GAME",
        continueDrive = "CONTINUE",
        freeRoam = "DRIVE",
        garage = "GARAGE",
        missions = "MISSIONS",
        islandMap = "ISLAND MAP",
        settings = "SETTINGS",
        pausedTitle = "GAME PAUSED",
        resume = "RESUME DRIVING",
        saveAndExit = "SAVE & EXIT TO MENU",
        languageLabel = "Language / භාෂාව",
        reputationLabel = "Rep",
        dailyEarningsLabel = "Today",
        loadingWorld = "Loading Sri Lanka Road Network & 3D World...",
        gpsLabel = "GPS",
        speedUnit = "km/h"
    )

    private val sinhala = LocalizedCopy(
        subtitle = "පළාත් 9ම • ශ්‍රී ලංකා ත්‍රීවීල් විවෘත ලෝකය",
        newGame = "නව ගමනක්",
        continueDrive = "ඉදිරියට යන්න",
        freeRoam = "ධාවනය කරන්න",
        garage = "ගරාජය",
        missions = "කුලී ගමන්",
        islandMap = "ශ්‍රී ලංකා සිතියම",
        settings = "සැකසුම්",
        pausedTitle = "ක්‍රීඩාව නවතා ඇත",
        resume = "නැවත ධාවනය",
        saveAndExit = "සුරැක මෙනුවට යන්න",
        languageLabel = "භාෂාව / Language",
        reputationLabel = "කීර්තිය",
        dailyEarningsLabel = "අද ආදායම",
        loadingWorld = "ශ්‍රී ලංකා මාර්ග පද්ධතිය සහ 3D ලෝකය සූදානම් වෙමින් පවතී...",
        gpsLabel = "මාර්ග උපදෙස්",
        speedUnit = "km/h"
    )

    fun forLang(langCode: String): LocalizedCopy =
        if (AppLanguage.fromRaw(langCode) == AppLanguage.SI) sinhala else english
}
