package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PanchangCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observePreferences(): Flow<UserPreferencesDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserPreferencesDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun savePreferences(
        cityName: String,
        region: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        tradition: LunarTradition,
        themeMode: AppThemeMode
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanCity = cityName.trim().take(80).ifBlank { "New Delhi" }
            val cleanRegion = region.trim().take(80)
            val cleanTz = timeZoneId.trim().take(64).ifBlank { "Asia/Kolkata" }
            val clampedLat = latitude.coerceIn(-90.0, 90.0)
            val clampedLon = longitude.coerceIn(-180.0, 180.0)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "cityName" to cleanCity,
                        "region" to cleanRegion,
                        "latitude" to clampedLat,
                        "longitude" to clampedLon,
                        "timeZoneId" to cleanTz,
                        "tradition" to tradition.name,
                        "themeMode" to themeMode.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "cityName" to cleanCity,
                        "region" to cleanRegion,
                        "latitude" to clampedLat,
                        "longitude" to clampedLon,
                        "timeZoneId" to cleanTz,
                        "tradition" to tradition.name,
                        "themeMode" to themeMode.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAlarms(): Flow<List<PanchangAlarmDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alarms"
        emitAll(
            db.collection("users").document(uid).collection("alarms")
                .orderBy("triggerEpochMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PanchangAlarmDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createAlarm(
        category: AlarmCategory,
        targetIndex: Int,
        targetName: String,
        leadMinutes: Int,
        triggerEpochMillis: Long,
        transitionEpochMillis: Long,
        repeatNext: Boolean,
        cityName: String,
        note: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alarms"
        return try {
            val uid = requireUserId()
            val validLead = if (leadMinutes in listOf(0, 15, 30, 60)) leadMinutes else 15
            val validIndex = targetIndex.coerceIn(0, 26)
            val cleanName = targetName.trim().take(60)
            require(cleanName.isNotBlank()) { "Target name must not be blank" }
            require(triggerEpochMillis > 0L && transitionEpochMillis > 0L) { "Trigger timestamp must be positive" }

            val docRef = db.collection("users").document(uid).collection("alarms").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "category" to category.name,
                "targetIndex" to validIndex,
                "targetName" to cleanName,
                "leadMinutes" to validLead,
                "triggerEpochMillis" to triggerEpochMillis,
                "transitionEpochMillis" to transitionEpochMillis,
                "enabled" to true,
                "repeatNext" to repeatNext,
                "cityName" to cityName.trim().take(80).ifBlank { "New Delhi" },
                "note" to note.trim().take(160),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setAlarmEnabled(alarmId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alarms/$alarmId"
        return try {
            val uid = requireUserId()
            require(alarmId.isNotBlank()) { "Alarm ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("alarms").document(alarmId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAlarm(alarmId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alarms/$alarmId"
        return try {
            val uid = requireUserId()
            require(alarmId.isNotBlank()) { "Alarm ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("alarms").document(alarmId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedLocations(): Flow<List<SavedLocationDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/locations"
        emitAll(
            db.collection("users").document(uid).collection("locations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedLocationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveLocation(
        cityName: String,
        region: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/locations"
        return try {
            val uid = requireUserId()
            val cleanCity = cityName.trim().take(80)
            require(cleanCity.isNotBlank()) { "City name cannot be blank" }
            val safeDocId = cleanCity.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(64).ifBlank { "loc" }
            val docRef = db.collection("users").document(uid).collection("locations").document(safeDocId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "cityName" to cleanCity,
                    "region" to region.trim().take(80),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "timeZoneId" to timeZoneId.trim().take(64).ifBlank { "Asia/Kolkata" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLocation(locationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/locations/$locationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("locations").document(locationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedKundalis(): Flow<List<SavedKundaliDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/kundalis"
        emitAll(
            db.collection("users").document(uid).collection("kundalis")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedKundaliDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveKundali(
        personName: String,
        birthEpochMillis: Long,
        birthTimeZoneId: String,
        cityName: String,
        latitude: Double,
        longitude: Double,
        lagnaSign: String,
        moonSign: String,
        nakshatraName: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/kundalis"
        return try {
            val uid = requireUserId()
            val cleanName = personName.trim().take(80)
            require(cleanName.isNotBlank()) { "Name must not be blank" }
            val docRef = db.collection("users").document(uid).collection("kundalis").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "personName" to cleanName,
                    "birthEpochMillis" to birthEpochMillis,
                    "birthTimeZoneId" to birthTimeZoneId.trim().take(64).ifBlank { "Asia/Kolkata" },
                    "cityName" to cityName.trim().take(80).ifBlank { "New Delhi" },
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "lagnaSign" to lagnaSign.trim().take(40),
                    "moonSign" to moonSign.trim().take(40),
                    "nakshatraName" to nakshatraName.trim().take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteKundali(kundaliId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/kundalis/$kundaliId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("kundalis").document(kundaliId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeBookmarks(): Flow<List<DevotionalBookmarkDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DevotionalBookmarkDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun toggleBookmark(
        itemId: String,
        category: String,
        title: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        val safeId = itemId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$safeId"
        return try {
            val uid = requireUserId()
            require(safeId.isNotBlank()) { "Bookmark item ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeId)
            docPath = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val safeCategory = if (category in listOf("AARTI", "CHALISA", "MANTRA")) category else "AARTI"
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "itemId" to safeId,
                        "category" to safeCategory,
                        "title" to title.trim().take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlyBookmarked) OperationType.DELETE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
