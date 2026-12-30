package com.bilal_bus.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal_bus.data.RateConfig
import com.bilal_bus.data.Ride
import com.bilal_bus.data.RideRepository
import com.bilal_bus.data.UserProfile
import com.bilal_bus.data.Village
import com.bilal_bus.util.LocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassengerHomeScreen(
    user: UserProfile,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var villages by remember { mutableStateOf<List<Village>>(emptyList()) }
    var rates by remember { mutableStateOf<List<RateConfig>>(emptyList()) }
    var activeRide by remember { mutableStateOf<Ride?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    var pickupVillage by remember { mutableStateOf("") }
    var dropVillage by remember { mutableStateOf("") }
    var pickupExpanded by remember { mutableStateOf(false) }
    var dropExpanded by remember { mutableStateOf(false) }
    var selectedVehicle by remember { mutableStateOf("Bike") }

    val vehicleOptions = listOf("Bike", "Rickshaw", "Car")
    val estimatedFare = rates.find { it.vehicleType == selectedVehicle }?.baseFare ?: 50

    fun refreshData() {
        scope.launch {
            isLoading = true
            try {
                villages = RideRepository.getVillages()
                rates = RideRepository.getRates()
                activeRide = RideRepository.getPassengerActiveRide(user.uid)
                if (pickupVillage.isBlank() && villages.isNotEmpty()) {
                    pickupVillage = villages.first().name
                }
                if (dropVillage.isBlank() && villages.size > 1) {
                    dropVillage = villages[1].name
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
                    Text("Bilal Bus", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Salam, ${user.name}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { refreshData() }) { Text("Refresh") }
                    TextButton(onClick = onSignOut) { Text("Logout") }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!message.isNullOrBlank()) {
                Text(message ?: "", color = MaterialTheme.colorScheme.primary)
            }

            val ride = activeRide
            if (ride != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Aap ki Active Ride",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Rasta: ${ride.pickupVillage} → ${ride.dropVillage}")
                        Text("Gaari: ${ride.vehicleType}")
                        Text("Andazan Kiraya: Rs ${ride.estimatedFare}")
                        Text("Status: ${ride.status.uppercase()}")

                        if (ride.riderId != null) {
                            HorizontalDivider()
                            Text("Rider: ${ride.riderName}", fontWeight = FontWeight.Bold)
                            Text("Phone: ${ride.riderPhone}")
                            Button(
                                onClick = {
                                    LocationHelper.openDialer(context, ride.riderPhone)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Rider ko Call Karein")
                            }
                        } else {
                            Text("Qareebi rider ke accept karne ka intezar hai...")
                        }

                        if (ride.status in listOf("requested", "accepted")) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        RideRepository.cancelRide(ride.id)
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
            } else {
                Text("Nayi Ride Book Karein", fontSize = 20.sp, fontWeight = FontWeight.Bold)

                if (villages.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Abhi Admin ne gaon/stops ki list add nahi ki. Barah-e-karam baad mein check karein.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    // Pickup dropdown
                    ExposedDropdownMenuBox(
                        expanded = pickupExpanded,
                        onExpandedChange = { pickupExpanded = !pickupExpanded }
                    ) {
                        OutlinedTextField(
                            value = pickupVillage,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Kahan se (Pickup)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = pickupExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = pickupExpanded,
                            onDismissRequest = { pickupExpanded = false }
                        ) {
                            villages.forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v.name) },
                                    onClick = {
                                        pickupVillage = v.name
                                        pickupExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Drop dropdown
                    ExposedDropdownMenuBox(
                        expanded = dropExpanded,
                        onExpandedChange = { dropExpanded = !dropExpanded }
                    ) {
                        OutlinedTextField(
                            value = dropVillage,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Kahan tak (Drop)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropExpanded,
                            onDismissRequest = { dropExpanded = false }
                        ) {
                            villages.forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v.name) },
                                    onClick = {
                                        dropVillage = v.name
                                        dropExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Gaari ki Qisam:", fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vehicleOptions.forEach { type ->
                            FilterChip(
                                selected = selectedVehicle == type,
                                onClick = { selectedVehicle = type },
                                label = { Text(type) }
                            )
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Shuruati Kiraya (Base Fare): Rs $estimatedFare",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Final kiraya safar aur rider ke sath mutabiq hoga (Cash payment).",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (pickupVillage.isBlank() || dropVillage.isBlank()) {
                                message = "Pickup aur Drop dono select karein."
                                return@Button
                            }
                            if (pickupVillage == dropVillage) {
                                message = "Pickup aur Drop alag-alag honay chahiye."
                                return@Button
                            }
                            scope.launch {
                                isLoading = true
                                try {
                                    val loc = LocationHelper.getCurrentLatLng(context)
                                    val newRide = Ride(
                                        passengerId = user.uid,
                                        passengerName = user.name,
                                        passengerPhone = user.phone,
                                        vehicleType = selectedVehicle,
                                        pickupVillage = pickupVillage,
                                        dropVillage = dropVillage,
                                        estimatedFare = estimatedFare,
                                        pickupLat = loc?.first,
                                        pickupLng = loc?.second
                                    )
                                    activeRide = RideRepository.createRide(newRide)
                                    message = "Ride request bhej di gayi hai!"
                                } catch (e: Exception) {
                                    message = e.localizedMessage ?: "Ride book nahi ho saki."
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Ride Book Karein", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
