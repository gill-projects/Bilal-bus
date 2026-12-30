package com.bilal_bus.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object AuthRepository {
    const val ADMIN_EMAIL = "muhammadsarwarcka@gmail.com"

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun currentUser() = auth.currentUser

    fun isAdmin(email: String?): Boolean {
        return email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        val snap = db.collection("users").document(uid).get().await()
        return snap.toObject(UserProfile::class.java)?.copy(uid = uid)
    }

    suspend fun createPassenger(uid: String, name: String, email: String, phone: String): UserProfile {
        val profile = UserProfile(
            uid = uid,
            name = name,
            email = email.lowercase(),
            phone = phone.trim(),
            role = "passenger",
            status = "active"
        )
        db.collection("users").document(uid).set(profile).await()
        return profile
    }

    suspend fun registerRider(
        uid: String,
        name: String,
        email: String,
        phone: String,
        vehicleType: String,
        vehicleNumber: String,
        cnicNumber: String
    ): UserProfile {
        val profile = UserProfile(
            uid = uid,
            name = name,
            email = email.lowercase(),
            phone = phone.trim(),
            role = "rider",
            status = "pending",
            vehicleType = vehicleType,
            vehicleNumber = vehicleNumber.trim().uppercase(),
            isOnline = false
        )
        db.collection("users").document(uid).set(profile).await()

        // CNIC private subcollection mein (sirf khud ya Admin dekh sakega)
        db.collection("users").document(uid)
            .collection("private").document("docs")
            .set(mapOf("cnicNumber" to cnicNumber.trim()))
            .await()

        return profile
    }

    fun signOut() {
        auth.signOut()
    }
}

