package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CareerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = com.google.firebase.Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCareerProfile(userId: String): Flow<CareerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val docRef = db.collection("users").document(userId).collection("career").document("main")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CareerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTripLogs(userId: String): Flow<List<TripLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val colRef = db.collection("users").document(userId).collection("trip_logs")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TripLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureCareerProfile(userId: String, defaultDriverName: String): Result<Unit> {
        val docPath = "users/$userId/career/main"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId).collection("career").document("main")
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDriverName.trim().take(40).ifBlank { "Kamal Perera" }
                val payload = mapOf(
                    "userId" to userId,
                    "driverName" to safeName,
                    "moneyLkr" to 2500L,
                    "totalEarningsLkr" to 2500L,
                    "dailyEarningsLkr" to 0L,
                    "reputation" to 100L,
                    "completedRides" to 0L,
                    "distanceKm" to 0.0,
                    "activeVehicleId" to "classic_bajaj",
                    "ownedVehicleIds" to listOf("classic_bajaj"),
                    "paintColorHex" to "#D92B2B",
                    "engineLevel" to 1L,
                    "tankLevel" to 1L,
                    "suspensionLevel" to 1L,
                    "brakeLevel" to 1L,
                    "wheelStyle" to "classic_steel",
                    "interiorTheme" to "quilted_tan",
                    "exteriorDecal" to "none",
                    "fuelPercent" to 100.0,
                    "vehicleHealth" to 100.0,
                    "voiceEnabled" to true,
                    "sfxEnabled" to true,
                    "language" to "EN",
                    "weatherMode" to "DYNAMIC",
                    "graphicsQuality" to "HIGH",
                    "lastX" to -63.0,
                    "lastZ" to -45.0,
                    "lastHeading" to 0.0,
                    "timeHours" to 10.5,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCareerFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val docPath = "users/$userId/career/main"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val safeUpdates = fields.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(userId)
                .collection("career").document("main")
                .update(safeUpdates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedTrip(
        userId: String,
        pickupZone: String,
        dropoffZone: String,
        passengerName: String,
        distanceMeters: Long,
        fareLkr: Long,
        rating: Long,
        newMoneyLkr: Long,
        newTotalEarningsLkr: Long,
        newDailyEarningsLkr: Long,
        newReputation: Long,
        newCompletedRides: Long,
        newDistanceKm: Double,
        fuelPercent: Double,
        vehicleHealth: Double,
        lastX: Double,
        lastZ: Double,
        lastHeading: Double,
        timeHours: Double
    ): Result<Unit> {
        val tripRef = db.collection("users").document(userId).collection("trip_logs").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val tripPayload = mapOf(
                "userId" to userId,
                "pickupZone" to pickupZone.take(80).ifBlank { "Colombo" },
                "dropoffZone" to dropoffZone.take(80).ifBlank { "Colombo" },
                "passengerName" to passengerName.take(50).ifBlank { "Passenger" },
                "distanceMeters" to distanceMeters.coerceIn(0L, 1_000_000L),
                "fareLkr" to fareLkr.coerceIn(0L, 1_000_000L),
                "rating" to rating.coerceIn(1L, 5L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val profileUpdates = mapOf(
                "moneyLkr" to newMoneyLkr.coerceIn(0L, 100_000_000L),
                "totalEarningsLkr" to newTotalEarningsLkr.coerceIn(0L, 1_000_000_000L),
                "dailyEarningsLkr" to newDailyEarningsLkr.coerceIn(0L, 100_000_000L),
                "reputation" to newReputation.coerceIn(0L, 1_000_000L),
                "completedRides" to newCompletedRides.coerceIn(0L, 1_000_000L),
                "distanceKm" to newDistanceKm.coerceIn(0.0, 10_000_000.0),
                "fuelPercent" to fuelPercent.coerceIn(0.0, 100.0),
                "vehicleHealth" to vehicleHealth.coerceIn(0.0, 100.0),
                "lastX" to lastX.coerceIn(-1500.0, 1500.0),
                "lastZ" to lastZ.coerceIn(-1500.0, 1500.0),
                "lastHeading" to lastHeading.coerceIn(-100.0, 100.0),
                "timeHours" to timeHours.coerceIn(0.0, 24.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(tripRef, tripPayload)
            batch.update(
                db.collection("users").document(userId).collection("career").document("main"),
                profileUpdates
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, tripRef.path)
            Result.failure(e)
        }
    }
}
