package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.PendingInviteClaim
import com.example.data.RoboVanceOpsRepository
import com.example.data.RoboVanceRepository
import com.example.data.RoboVanceSeedHelper
import com.example.ui.RoboVanceWorkspaceShell
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RoboVanceTheme
import com.example.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingClaim by remember { mutableStateOf<PendingInviteClaim?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        RoboVanceTheme(darkTheme = false) {
            AuthScreen(
                onAuthSuccess = { claim ->
                    pendingClaim = claim
                    currentUser = Firebase.auth.currentUser
                },
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                user = user,
                initialPendingClaim = pendingClaim,
                onPendingClaimConsumed = { pendingClaim = null },
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    user: FirebaseUser,
    initialPendingClaim: PendingInviteClaim?,
    onPendingClaimConsumed: () -> Unit,
) {
    val vm: WorkspaceViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val coreRepo = RoboVanceRepository(db)
                WorkspaceViewModel(
                    repository = coreRepo,
                    ops = RoboVanceOpsRepository(coreRepo),
                    seeder = RoboVanceSeedHelper(coreRepo),
                    currentUser = user,
                    initialPendingClaim = initialPendingClaim,
                    onPendingClaimConsumed = onPendingClaimConsumed,
                )
            }
        },
    )
    val darkMode by vm.darkMode.collectAsStateWithLifecycle()
    RoboVanceTheme(darkTheme = darkMode) {
        RoboVanceWorkspaceShell(vm = vm)
    }
}
