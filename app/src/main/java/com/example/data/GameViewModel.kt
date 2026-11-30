package com.example.data

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class GameViewModel(
    private val repository: CareerRepository,
    private val currentUserId: String,
    defaultDriverName: String
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val careerState: StateFlow<UiState<CareerProfile>> = repository.observeCareerProfile(currentUserId)
        .map<CareerProfile?, UiState<CareerProfile>> { profile ->
            UiState.Success(profile ?: CareerProfile(userId = currentUserId, driverName = defaultDriverName))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing career profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load career profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val tripLogsState: StateFlow<UiState<List<TripLog>>> = repository.observeTripLogs(currentUserId)
        .map<List<TripLog>, UiState<List<TripLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing trip logs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load trip logs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureCareerProfile(currentUserId, defaultDriverName)
            result.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Cloud save sync error"
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun saveSessionProgress(
        moneyLkr: Long,
        distanceDeltaKm: Double,
        fuelPercent: Double,
        vehicleHealth: Double,
        lastX: Double,
        lastZ: Double,
        lastHeading: Double,
        timeHours: Double,
        showSavedToast: Boolean = false
    ) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val updates = mapOf(
                "moneyLkr" to moneyLkr.coerceIn(0L, 100_000_000L),
                "distanceKm" to (current.distanceKm + distanceDeltaKm).coerceIn(0.0, 10_000_000.0),
                "fuelPercent" to fuelPercent.coerceIn(0.0, 100.0),
                "vehicleHealth" to vehicleHealth.coerceIn(0.0, 100.0),
                "lastX" to lastX.coerceIn(-1500.0, 1500.0),
                "lastZ" to lastZ.coerceIn(-1500.0, 1500.0),
                "lastHeading" to lastHeading.coerceIn(-100.0, 100.0),
                "timeHours" to timeHours.coerceIn(0.0, 24.0)
            )
            repository.updateCareerFields(currentUserId, updates)
                .onSuccess {
                    if (showSavedToast) {
                        _statusBanner.value = "Progress saved to cloud!"
                    }
                }
                .onFailure {
                    _statusBanner.value = "Sync warning: ${it.localizedMessage}"
                }
        }
    }

    fun resetNewGameCareer(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val resetFields = mapOf(
                "moneyLkr" to 2500L,
                "dailyEarningsLkr" to 0L,
                "fuelPercent" to 100.0,
                "vehicleHealth" to 100.0,
                "lastX" to -63.0,
                "lastZ" to -45.0,
                "lastHeading" to 0.0,
                "timeHours" to 8.0
            )
            repository.updateCareerFields(currentUserId, resetFields)
                .onSuccess {
                    _statusBanner.value = "Started fresh Colombo shift!"
                    onComplete()
                }
                .onFailure {
                    _statusBanner.value = "Could not reset shift: ${it.localizedMessage}"
                }
        }
    }

    fun completeTrip(
        pickupZone: String,
        dropoffZone: String,
        passengerName: String,
        distanceMeters: Long,
        fareLkr: Long,
        rating: Long,
        fuelPercent: Double,
        vehicleHealth: Double,
        lastX: Double,
        lastZ: Double,
        lastHeading: Double,
        timeHours: Double
    ) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val repGain = if (distanceMeters > 2000L) 20L else 10L
            repository.recordCompletedTrip(
                userId = currentUserId,
                pickupZone = pickupZone,
                dropoffZone = dropoffZone,
                passengerName = passengerName,
                distanceMeters = distanceMeters,
                fareLkr = fareLkr,
                rating = rating,
                newMoneyLkr = current.moneyLkr + fareLkr,
                newTotalEarningsLkr = current.totalEarningsLkr + fareLkr,
                newDailyEarningsLkr = current.dailyEarningsLkr + fareLkr,
                newReputation = (current.reputation + repGain).coerceAtMost(1_000_000L),
                newCompletedRides = current.completedRides + 1L,
                newDistanceKm = current.distanceKm + (distanceMeters / 1000.0),
                fuelPercent = fuelPercent,
                vehicleHealth = vehicleHealth,
                lastX = lastX,
                lastZ = lastZ,
                lastHeading = lastHeading,
                timeHours = timeHours
            ).onFailure {
                _statusBanner.value = "Failed to save trip reward: ${it.localizedMessage}"
            }
        }
    }

    fun selectOrBuyVehicle(spec: TukTukSpec) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            if (current.ownedVehicleIds.contains(spec.id)) {
                repository.updateCareerFields(
                    currentUserId,
                    mapOf("activeVehicleId" to spec.id)
                ).onSuccess {
                    _statusBanner.value = "Switched to ${spec.name}"
                }
            } else {
                if (current.moneyLkr < spec.priceLkr) {
                    _statusBanner.value = "Need Rs. ${spec.priceLkr - current.moneyLkr} more to buy ${spec.name}"
                    return@launch
                }
                val nextOwned = (current.ownedVehicleIds + spec.id).distinct().take(10)
                repository.updateCareerFields(
                    currentUserId,
                    mapOf(
                        "moneyLkr" to (current.moneyLkr - spec.priceLkr),
                        "ownedVehicleIds" to nextOwned,
                        "activeVehicleId" to spec.id,
                        "paintColorHex" to spec.defaultHex
                    )
                ).onSuccess {
                    _statusBanner.value = "Purchased ${spec.name}!"
                }.onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Purchase failed"
                }
            }
        }
    }

    fun applyPaint(option: PaintOption) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        if (current.paintColorHex.equals(option.hex, ignoreCase = true)) return
        viewModelScope.launch {
            if (current.moneyLkr < option.priceLkr) {
                _statusBanner.value = "Insufficient LKR for ${option.name} paint"
                return@launch
            }
            repository.updateCareerFields(
                currentUserId,
                mapOf(
                    "moneyLkr" to (current.moneyLkr - option.priceLkr),
                    "paintColorHex" to option.hex
                )
            ).onSuccess {
                _statusBanner.value = "Painted ${option.name}!"
            }
        }
    }

    fun applyCustomization(fieldKey: String, option: CustomizationOption) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        val currentVal = when (fieldKey) {
            "wheelStyle" -> current.wheelStyle
            "interiorTheme" -> current.interiorTheme
            "exteriorDecal" -> current.exteriorDecal
            else -> ""
        }
        if (currentVal == option.id) return
        viewModelScope.launch {
            if (current.moneyLkr < option.priceLkr) {
                _statusBanner.value = "Need Rs. ${option.priceLkr} for ${option.name}"
                return@launch
            }
            repository.updateCareerFields(
                currentUserId,
                mapOf(
                    "moneyLkr" to (current.moneyLkr - option.priceLkr),
                    fieldKey to option.id
                )
            ).onSuccess {
                _statusBanner.value = "Applied ${option.name}!"
            }
        }
    }

    fun upgradePart(partKey: String, currentLevel: Long, costLkr: Long) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        if (currentLevel >= 5L) {
            _statusBanner.value = "Already at maximum Level 5"
            return
        }
        if (current.moneyLkr < costLkr) {
            _statusBanner.value = "Need Rs. $costLkr for upgrade"
            return
        }
        viewModelScope.launch {
            repository.updateCareerFields(
                currentUserId,
                mapOf(
                    "moneyLkr" to (current.moneyLkr - costLkr),
                    partKey to (currentLevel + 1L)
                )
            ).onSuccess {
                _statusBanner.value = "Upgraded to Level ${currentLevel + 1}!"
            }
        }
    }

    fun repairAndRefuel(repairCostLkr: Long, fuelCostLkr: Long) {
        val current = (careerState.value as? UiState.Success)?.data ?: return
        val totalCost = repairCostLkr + fuelCostLkr
        if (totalCost <= 0L) {
            _statusBanner.value = "Tuk tuk is already 100% fueled & repaired!"
            return
        }
        if (current.moneyLkr < totalCost) {
            _statusBanner.value = "Need Rs. $totalCost for full service"
            return
        }
        viewModelScope.launch {
            repository.updateCareerFields(
                currentUserId,
                mapOf(
                    "moneyLkr" to (current.moneyLkr - totalCost),
                    "fuelPercent" to 100.0,
                    "vehicleHealth" to 100.0
                )
            ).onSuccess {
                _statusBanner.value = "Full service complete! Tank 100%, Hull 100%."
            }
        }
    }

    fun updateSettings(
        driverName: String? = null,
        voiceEnabled: Boolean? = null,
        sfxEnabled: Boolean? = null,
        language: AppLanguage? = null,
        weatherMode: WeatherMode? = null,
        graphicsQuality: GraphicsQuality? = null
    ) {
        viewModelScope.launch {
            val updates = mutableMapOf<String, Any>()
            driverName?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let { updates["driverName"] = it }
            voiceEnabled?.let { updates["voiceEnabled"] = it }
            sfxEnabled?.let { updates["sfxEnabled"] = it }
            language?.let { updates["language"] = it.code }
            weatherMode?.let { updates["weatherMode"] = it.name }
            graphicsQuality?.let { updates["graphicsQuality"] = it.name }
            if (updates.isNotEmpty()) {
                repository.updateCareerFields(currentUserId, updates).onFailure {
                    _statusBanner.value = "Could not save settings: ${it.localizedMessage}"
                }
            }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
