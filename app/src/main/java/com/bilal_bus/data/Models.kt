package com.bilal_bus.data

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "passenger",     // "passenger" | "rider"
    val status: String = "active",      // passenger: "active" | rider: "pending" | "approved" | "blocked"
    val vehicleType: String = "",       // "Bike" | "Rickshaw" | "Car"
    val vehicleNumber: String = "",
    val isOnline: Boolean = false
)

data class Village(
    val id: String = "",
    val name: String = "",
    val area: String = "",
    val isActive: Boolean = true
)

data class RateConfig(
    val vehicleType: String = "",       // Document ID e.g. "Bike"
    val baseFare: Int = 0,
    val perKmRate: Int = 0,
    val commissionPercent: Int = 10
)

data class Ride(
    val id: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val riderId: String? = null,
    val riderName: String = "",
    val riderPhone: String = "",
    val vehicleType: String = "",
    val pickupVillage: String = "",
    val dropVillage: String = "",
    val estimatedFare: Int = 0,
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val dropLat: Double? = null,
    val dropLng: Double? = null,
    val status: String = "requested",   // "requested" | "accepted" | "started" | "completed" | "cancelled"
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

