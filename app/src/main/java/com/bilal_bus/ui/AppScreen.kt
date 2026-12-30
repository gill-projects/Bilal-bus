package com.bilal_bus.ui

sealed class AppScreen {
    data object Loading : AppScreen()
    data object Login : AppScreen()
    data object RoleSelection : AppScreen()
    data object AdminDashboard : AppScreen()
    data object PassengerHome : AppScreen()
    data object RiderPending : AppScreen()
    data object RiderBlocked : AppScreen()
    data object RiderHome : AppScreen()
}

fun resolveStartScreen(email: String?, role: String?, status: String?): AppScreen {
    if (email == null) return AppScreen.Login
    if (email.equals("muhammadsarwarcka@gmail.com", ignoreCase = true)) {
        return AppScreen.AdminDashboard
    }
    return when (role) {
        "passenger" -> AppScreen.PassengerHome
        "rider" -> when (status) {
            "approved" -> AppScreen.RiderHome
            "blocked" -> AppScreen.RiderBlocked
            else -> AppScreen.RiderPending
        }
        else -> AppScreen.RoleSelection
    }
}

