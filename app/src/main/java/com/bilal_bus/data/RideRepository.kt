package com.bilal_bus.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

object RideRepository {
    private val db = FirebaseFirestore.getInstance()

    // ---------- VILLAGES ----------
    suspend fun getVillages(): List<Village> {
        val snap = db.collection("villages")
            .whereEqualTo("isActive", true)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(Village::class.java)?.copy(id = doc.id)
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun addVillage(name: String, area: String) {
        val ref = db.collection("villages").document()
        val village = Village(
            id = ref.id,
            name = name.trim(),
            area = area.trim(),
            isActive = true
        )
        ref.set(village).await()
    }

    suspend fun deleteVillage(villageId: String) {
        db.collection("villages").document(villageId).delete().await()
    }

    // ---------- RATES ----------
    suspend fun getRates(): List<RateConfig> {
        val snap = db.collection("rates").get().await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(RateConfig::class.java)?.copy(vehicleType = doc.id)
        }.sortedBy { it.vehicleType }
    }

    suspend fun saveRate(vehicleType: String, baseFare: Int, perKmRate: Int, commissionPercent: Int) {
        val config = RateConfig(
            vehicleType = vehicleType,
            baseFare = baseFare,
            perKmRate = perKmRate,
            commissionPercent = commissionPercent
        )
        db.collection("rates").document(vehicleType).set(config).await()
    }

    // ---------- ADMIN: RIDERS ----------
    suspend fun getAllRiders(): List<UserProfile> {
        val snap = db.collection("users")
            .whereEqualTo("role", "rider")
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(UserProfile::class.java)?.copy(uid = doc.id)
        }
    }

    suspend fun updateRiderStatus(uid: String, newStatus: String) {
        db.collection("users").document(uid)
            .update("status", newStatus)
            .await()
    }

    suspend fun setRiderOnline(uid: String, isOnline: Boolean) {
        db.collection("users").document(uid)
            .update("isOnline", isOnline)
            .await()
    }

    // ---------- RIDES ----------
    suspend fun createRide(ride: Ride): Ride {
        val ref = db.collection("rides").document()
        val newRide = ride.copy(
            id = ref.id,
            riderId = null,
            status = "requested",
            createdAt = System.currentTimeMillis()
        )
        ref.set(newRide).await()
        return newRide
    }

    suspend fun getRequestedRides(vehicleType: String): List<Ride> {
        val snap = db.collection("rides")
            .whereEqualTo("status", "requested")
            .whereEqualTo("vehicleType", vehicleType)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(Ride::class.java)?.copy(id = doc.id)
        }.sortedByDescending { it.createdAt }
    }

    suspend fun getPassengerActiveRide(passengerId: String): Ride? {
        val snap = db.collection("rides")
            .whereEqualTo("passengerId", passengerId)
            .whereIn("status", listOf("requested", "accepted", "started"))
            .get()
            .await()
        return snap.documents.firstOrNull()?.let { doc ->
            doc.toObject(Ride::class.java)?.copy(id = doc.id)
        }
    }

    suspend fun getRiderActiveRide(riderId: String): Ride? {
        val snap = db.collection("rides")
            .whereEqualTo("riderId", riderId)
            .whereIn("status", listOf("accepted", "started"))
            .get()
            .await()
        return snap.documents.firstOrNull()?.let { doc ->
            doc.toObject(Ride::class.java)?.copy(id = doc.id)
        }
    }

    suspend fun getRiderCompletedRides(riderId: String): List<Ride> {
        val snap = db.collection("rides")
            .whereEqualTo("riderId", riderId)
            .whereEqualTo("status", "completed")
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(Ride::class.java)?.copy(id = doc.id)
        }.sortedByDescending { it.completedAt ?: it.createdAt }
    }

    suspend fun getAllRides(): List<Ride> {
        val snap = db.collection("rides")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(Ride::class.java)?.copy(id = doc.id)
        }
    }

    suspend fun acceptRide(rideId: String, rider: UserProfile) {
        db.collection("rides").document(rideId)
            .update(
                mapOf(
                    "riderId" to rider.uid,
                    "riderName" to rider.name,
                    "riderPhone" to rider.phone,
                    "status" to "accepted"
                )
            ).await()
    }

    suspend fun startRide(rideId: String, pickupLat: Double?, pickupLng: Double?) {
        val updates = mutableMapOf<String, Any>("status" to "started")
        if (pickupLat != null && pickupLng != null) {
            updates["pickupLat"] = pickupLat
            updates["pickupLng"] = pickupLng
        }
        db.collection("rides").document(rideId).update(updates).await()
    }

    suspend fun completeRide(rideId: String, dropLat: Double?, dropLng: Double?) {
        val updates = mutableMapOf<String, Any>(
            "status" to "completed",
            "completedAt" to System.currentTimeMillis()
        )
        if (dropLat != null && dropLng != null) {
            updates["dropLat"] = dropLat
            updates["dropLng"] = dropLng
        }
        db.collection("rides").document(rideId).update(updates).await()
    }

    suspend fun cancelRide(rideId: String) {
        db.collection("rides").document(rideId)
            .update("status", "cancelled")
            .await()
    }
}
