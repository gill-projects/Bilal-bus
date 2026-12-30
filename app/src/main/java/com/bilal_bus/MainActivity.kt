package com.bilal_bus

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bilal_bus.data.AuthRepository
import com.bilal_bus.data.UserProfile
import com.bilal_bus.ui.*
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                BilalBusApp()
            }
        }
    }
}

@Composable
fun BilalBusApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }

    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Loading) }
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val googleSignInClient = remember {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, gso)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun loadCurrentSession() {
        val current = auth.currentUser
        if (current == null) {
            userProfile = null
            screen = AppScreen.Login
            return
        }

        if (AuthRepository.isAdmin(current.email)) {
            screen = AppScreen.AdminDashboard
            return
        }

        scope.launch {
            screen = AppScreen.Loading
            try {
                val profile = AuthRepository.getUserProfile(current.uid)
                userProfile = profile
                screen = resolveStartScreen(current.email, profile?.role, profile?.status)

                if (screen == AppScreen.PassengerHome || screen == AppScreen.RiderHome) {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Profile load nahi ho saka."
                screen = AppScreen.Login
            }
        }
    }

    val signInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                errorMessage = "Google ID Token nahi mila. SHA-1 aur google-services.json check karein."
                isLoading = false
                return@rememberLauncherForActivityResult
            }

            scope.launch {
                try {
                    val credential = GoogleAuthProvider.getCredential(idToken, null)
                    auth.signInWithCredential(credential).await()
                    errorMessage = null
                    loadCurrentSession()
                } catch (e: Exception) {
                    errorMessage = e.localizedMessage ?: "Firebase login fail ho gaya."
                } finally {
                    isLoading = false
                }
            }
        } catch (e: ApiException) {
            errorMessage = "Google Sign-In error (${e.statusCode}). SHA-1 check karein."
            isLoading = false
        }
    }

    fun performSignOut() {
        AuthRepository.signOut()
        googleSignInClient.signOut()
        userProfile = null
        errorMessage = null
        screen = AppScreen.Login
    }

    LaunchedEffect(Unit) { loadCurrentSession() }

    when (screen) {
        AppScreen.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        AppScreen.Login -> LoginScreen(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onGoogleSignInClick = {
                isLoading = true
                errorMessage = null
                signInLauncher.launch(googleSignInClient.signInIntent)
            }
        )

        AppScreen.RoleSelection -> {
            val user = auth.currentUser
            if (user != null) {
                RoleSelectionScreen(
                    uid = user.uid,
                    name = user.displayName ?: "",
                    email = user.email ?: "",
                    onProfileCreated = { profile ->
                        userProfile = profile
                        screen = resolveStartScreen(profile.email, profile.role, profile.status)
                    },
                    onSignOut = { performSignOut() }
                )
            } else {
                screen = AppScreen.Login
            }
        }

        AppScreen.AdminDashboard -> AdminDashboardScreen(
            onSignOut = { performSignOut() }
        )

        AppScreen.PassengerHome -> {
            val profile = userProfile
            if (profile != null) {
                PassengerHomeScreen(
                    user = profile,
                    onSignOut = { performSignOut() }
                )
            } else {
                loadCurrentSession()
            }
        }

        AppScreen.RiderPending -> RiderPendingScreen(
            onRefreshStatus = { loadCurrentSession() },
            onSignOut = { performSignOut() }
        )

        AppScreen.RiderBlocked -> RiderBlockedScreen(
            onSignOut = { performSignOut() }
        )

        AppScreen.RiderHome -> {
            val profile = userProfile
            if (profile != null) {
                RiderHomeScreen(
                    rider = profile,
                    onSignOut = { performSignOut() }
                )
            } else {
                loadCurrentSession()
            }
        }
    }
}
