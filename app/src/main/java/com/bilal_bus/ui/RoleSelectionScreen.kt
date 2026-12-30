package com.bilal_bus.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal_bus.data.AuthRepository
import com.bilal_bus.data.UserProfile
import kotlinx.coroutines.launch

@Composable
fun RoleSelectionScreen(
    uid: String,
    name: String,
    email: String,
    onProfileCreated: (UserProfile) -> Unit,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedRole by remember { mutableStateOf("passenger") } // "passenger" | "rider"
    var phone by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("Bike") }       // "Bike" | "Rickshaw" | "Car"
    var vehicleNumber by remember { mutableStateOf("") }
    var cnicNumber by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val vehicleOptions = listOf("Bike", "Rickshaw", "Car")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Khush Aamdeed, ${name.ifBlank { "User" }}",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Aap is app ko kis tor par istemal karna chahte hain?",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilterChip(
                selected = selectedRole == "passenger",
                onClick = { selectedRole = "passenger" },
                label = { Text("Passenger (Sawari)") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selectedRole == "rider",
                onClick = { selectedRole = "rider" },
                label = { Text("Rider (Driver)") },
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number (e.g. 03001234567)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (selectedRole == "rider") {
            Text(
                text = "Gaari ki Qisam:",
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vehicleOptions.forEach { option ->
                    FilterChip(
                        selected = vehicleType == option,
                        onClick = { vehicleType = option },
                        label = { Text(option) }
                    )
                }
            }

            OutlinedTextField(
                value = vehicleNumber,
                onValueChange = { vehicleNumber = it },
                label = { Text("Gaari Number (e.g. LHR-1234)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cnicNumber,
                onValueChange = { cnicNumber = it },
                label = { Text("CNIC Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage ?: "",
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = {
                val cleanPhone = phone.trim()
                if (cleanPhone.length < 10) {
                    errorMessage = "Barah-e-karam sahi phone number likhein."
                    return@Button
                }
                if (selectedRole == "rider" && (vehicleNumber.isBlank() || cnicNumber.length < 13)) {
                    errorMessage = "Rider ke liye gaari number aur sahi CNIC zaroori hai."
                    return@Button
                }

                isSaving = true
                errorMessage = null
                scope.launch {
                    try {
                        val profile = if (selectedRole == "passenger") {
                            AuthRepository.createPassenger(uid, name, email, cleanPhone)
                        } else {
                            AuthRepository.registerRider(
                                uid = uid,
                                name = name,
                                email = email,
                                phone = cleanPhone,
                                vehicleType = vehicleType,
                                vehicleNumber = vehicleNumber,
                                cnicNumber = cnicNumber
                            )
                        }
                        onProfileCreated(profile)
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "Profile save nahi ho saka."
                    } finally {
                        isSaving = false
                    }
                }
            },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(if (isSaving) "Save ho raha hai..." else "Aage Barhein")
        }

        TextButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Logout")
        }
    }
}
