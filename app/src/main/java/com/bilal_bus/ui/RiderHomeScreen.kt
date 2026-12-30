package com.bilal_bus.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal_bus.data.Ride
import com.bilal_bus.data.RideRepository
import com.bilal_bus.data.UserProfile
import com.bilal_bus.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun RiderHomeScreen(
    rider: UserProfile,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isOnline by remember { mutableStateOf(rider.isOnline) }
    var activeRide by remember { mutableStateOf<Ride?>(null) }
    var requestedRides by remember { mutableStateOf<List<Ride>>(emptyList()) }
    var completedRides by remember { mutableStateOf<List<Ride>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val totalEarned = completedRides.sumOf { it.estimatedFare }

    fun refreshData() {
        scope.launch {
            isLoading = true
            try {
                activeRide = RideRepository.getRiderActiveRide(rider.uid)
                completedRides = RideRepository.getRiderCompletedRides(rider.uid)
                requestedRides = if (isOnline && activeRide == null) {
                    RideRepository.getRequestedRides(rider.vehicleType)
                } else {
                    emptyList()
                }
                message = null
            } catch (e: Exception) {
                message = e.localizedMessage ?: "Data load nahi ho saka."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { refreshData() }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Rider Panel", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${rider.name} (${rider.vehicleType})", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { refreshData() }) { Text("Refresh") }
                    TextButton(onClick = onSignOut) { Text("Logout") }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (!message.isNullOrBlank()) {
                item {
                    Text(message ?: "", color = MaterialTheme.colorScheme.primary)
                }
            }

            // Online / Offline Toggle
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isOnline) "Aap Online Hain" else "Aap Offline Hain",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isOnline) "Nayi rides aa sakti hain" else "Online karein rides dekhne ke liye",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = isOnline,
                            onCheckedChange = { checked ->
                                isOnline = checked
                                scope.launch {
                                    RideRepository.setRiderOnline(rider.uid, checked)
                                    refreshData()
                                }
                            }
                        )
                    }
                }
            }

            // Earnings Summary
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Mukammal Rides", style = MaterialTheme.typography.bodySmall)
                            Text("${completedRides.size}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Cash", style = MaterialTheme.typography.bodySmall)
                            Text("Rs $totalEarned", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Active Ride Card
            val current = activeRide
            if (current != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Active Ride", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Passenger: ${current.passengerName}")
                            Text("Phone: ${current.passengerPhone}")
                            Text("Rasta: ${current.pickupVillage} → ${current.dropVillage}")
                            Text("Kiraya: Rs ${current.estimatedFare}")
                            Text("Status: ${current.status.uppercase()}")

                            Button(
                                onClick = { LocationHelper.openDialer(context, current.passengerPhone) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Passenger ko Call Karein")
                            }

                            if (current.status == "accepted") {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val loc = LocationHelper.getCurrentLatLng(context)
                                            RideRepository.startRide(current.id, loc?.first, loc?.second)
                                            message = "Ride start ho gayi (Pickup save ho gaya)."
                                            refreshData()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Pickup / Ride Start Karein")
                                }
                            } else if (current.status == "started") {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val loc = LocationHelper.getCurrentLatLng(context)
                                            RideRepository.completeRide(current.id, loc?.first, loc?.second)
                                            message = "Ride mukammal ho gayi (Drop save ho gaya)."
                                            refreshData()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Drop / Ride Complete Karein")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        RideRepository.cancelRide(current.id)
                                        message = "Ride cancel ho gayi."
                                        refreshData()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Ride Cancel Karein")
                            }
                        }
                    }
                }
            } else if (isOnline) {
                item {
                    Text(
                        text = "Nayi Ride Requests",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (requestedRides.isEmpty()) {
                    item {
                        Text("Abhi koi nayi ${rider.vehicleType} ride request nahi hai.")
                    }
                } else {
                    items(requestedRides, key = { it.id }) { req ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${req.pickupVillage} → ${req.dropVillage}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Passenger: ${req.passengerName}")
                                Text("Andazan Kiraya: Rs ${req.estimatedFare}")
                                Button(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                RideRepository.acceptRide(req.id, rider)
                                                message = "Ride accept ho gayi!"
                                                refreshData()
                                            } catch (e: Exception) {
                                                message = e.localizedMessage ?: "Ride accept nahi ho saki."
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Accept Ride")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
