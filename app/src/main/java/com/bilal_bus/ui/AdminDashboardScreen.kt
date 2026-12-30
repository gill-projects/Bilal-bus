package com.bilal_bus.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal_bus.data.RateConfig
import com.bilal_bus.data.Ride
import com.bilal_bus.data.RideRepository
import com.bilal_bus.data.UserProfile
import com.bilal_bus.data.Village
import com.bilal_bus.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun AdminDashboardScreen(
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Riders", "Villages", "Rates", "Rides")

    var riders by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var villages by remember { mutableStateOf<List<Village>>(emptyList()) }
    var rates by remember { mutableStateOf<List<RateConfig>>(emptyList()) }
    var rides by remember { mutableStateOf<List<Ride>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Add village fields
    var villageName by remember { mutableStateOf("") }
    var villageArea by remember { mutableStateOf("") }

    // Rate fields
    var selectedVehicle by remember { mutableStateOf("Bike") }
    var baseFare by remember { mutableStateOf("50") }
    var perKmRate by remember { mutableStateOf("20") }
    var commissionPercent by remember { mutableStateOf("10") }

    fun refreshAll() {
        scope.launch {
            isLoading = true
            try {
                riders = RideRepository.getAllRiders()
                villages = RideRepository.getVillages()
                rates = RideRepository.getRates()
                rides = RideRepository.getAllRides()
                statusMessage = null
            } catch (e: Exception) {
                statusMessage = e.localizedMessage ?: "Data load nahi ho saka."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { refreshAll() }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Admin Panel", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { refreshAll() }) { Text("Refresh") }
                    TextButton(onClick = onSignOut) { Text("Logout") }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage ?: "",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            when (selectedTab) {
                // ---------------- RIDERS TAB ----------------
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (riders.isEmpty()) {
                        item { Text("Abhi koi rider registered nahi hai.") }
                    }
                    items(riders, key = { it.uid }) { rider ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${rider.name} (${rider.vehicleType})",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Phone: ${rider.phone}")
                                Text("Gaari: ${rider.vehicleNumber}")
                                Text("Status: ${rider.status.uppercase()}")

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rider.status != "approved") {
                                        Button(onClick = {
                                            scope.launch {
                                                RideRepository.updateRiderStatus(rider.uid, "approved")
                                                statusMessage = "${rider.name} approve ho gaya."
                                                refreshAll()
                                            }
                                        }) {
                                            Text("Approve")
                                        }
                                    }
                                    if (rider.status != "blocked") {
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                RideRepository.updateRiderStatus(rider.uid, "blocked")
                                                statusMessage = "${rider.name} block ho gaya."
                                                refreshAll()
                                            }
                                        }) {
                                            Text("Block")
                                        }
                                    }
                                    TextButton(onClick = {
                                        LocationHelper.openDialer(context, rider.phone)
                                    }) {
                                        Text("Call")
                                    }
                                }
                            }
                        }
                    }
                }

                // ---------------- VILLAGES TAB ----------------
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Naya Gaon / Stop Add Karein", fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = villageName,
                                    onValueChange = { villageName = it },
                                    label = { Text("Gaon / Adda ka Naam") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = villageArea,
                                    onValueChange = { villageArea = it },
                                    label = { Text("Ilaqa / Chowk (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (villageName.isBlank()) {
                                            statusMessage = "Gaon ka naam likhein."
                                            return@Button
                                        }
                                        scope.launch {
                                            RideRepository.addVillage(villageName, villageArea)
                                            villageName = ""
                                            villageArea = ""
                                            statusMessage = "Gaon add ho gaya."
                                            refreshAll()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Add Karein")
                                }
                            }
                        }
                    }

                    items(villages, key = { it.id }) { village ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(village.name, fontWeight = FontWeight.Bold)
                                    if (village.area.isNotBlank()) {
                                        Text(village.area, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        RideRepository.deleteVillage(village.id)
                                        refreshAll()
                                    }
                                }) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }

                // ---------------- RATES TAB ----------------
                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Kiraya & Commission Set Karein", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Bike", "Rickshaw", "Car").forEach { type ->
                                        FilterChip(
                                            selected = selectedVehicle == type,
                                            onClick = {
                                                selectedVehicle = type
                                                rates.find { it.vehicleType == type }?.let {
                                                    baseFare = it.baseFare.toString()
                                                    perKmRate = it.perKmRate.toString()
                                                    commissionPercent = it.commissionPercent.toString()
                                                }
                                            },
                                            label = { Text(type) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = baseFare,
                                    onValueChange = { baseFare = it },
                                    label = { Text("Base Fare (Rs)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = perKmRate,
                                    onValueChange = { perKmRate = it },
                                    label = { Text("Per Km Rate (Rs)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = commissionPercent,
                                    onValueChange = { commissionPercent = it },
                                    label = { Text("Admin Commission (%)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            RideRepository.saveRate(
                                                vehicleType = selectedVehicle,
                                                baseFare = baseFare.toIntOrNull() ?: 50,
                                                perKmRate = perKmRate.toIntOrNull() ?: 20,
                                                commissionPercent = commissionPercent.toIntOrNull() ?: 10
                                            )
                                            statusMessage = "$selectedVehicle rate save ho gaya."
                                            refreshAll()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Rate Save Karein")
                                }
                            }
                        }
                    }

                    items(rates, key = { it.vehicleType }) { rate ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(rate.vehicleType, fontWeight = FontWeight.Bold)
                                Text("Base: Rs ${rate.baseFare} | Per Km: Rs ${rate.perKmRate} | Commission: ${rate.commissionPercent}%")
                            }
                        }
                    }
                }

                // ---------------- RIDES TAB ----------------
                3 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (rides.isEmpty()) {
                        item { Text("Abhi koi ride record nahi hai.") }
                    }
                    items(rides, key = { it.id }) { ride ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${ride.pickupVillage} → ${ride.dropVillage}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Passenger: ${ride.passengerName} (${ride.passengerPhone})")
                                Text("Rider: ${ride.riderName.ifBlank { "Waiting..." }}")
                                Text("Gaari: ${ride.vehicleType} | Rs ${ride.estimatedFare} | ${ride.status.uppercase()}")

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (ride.pickupLat != null && ride.pickupLng != null) {
                                        TextButton(onClick = {
                                            LocationHelper.openInMaps(
                                                context,
                                                ride.pickupLat,
                                                ride.pickupLng,
                                                "Pickup"
                                            )
                                        }) {
                                            Text("Pickup Pin")
                                        }
                                    }
                                    if (ride.dropLat != null && ride.dropLng != null) {
                                        TextButton(onClick = {
                                            LocationHelper.openInMaps(
                                                context,
                                                ride.dropLat,
                                                ride.dropLng,
                                                "Drop"
                                            )
                                        }) {
                                            Text("Drop Pin")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
