package ro.pub.cs.systems.eim.trailbuddy.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.settings.SettingsRepository

data class UserSession(
    val uid: String,
    val email: String?,
    val displayName: String,

    val isLocal: Boolean,
)

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val user: UserSession) : SessionState
}

class AuthRepository(
    private val firebase: FirebaseServices,
    private val settings: SettingsRepository,
    private val profiles: ProfileRepository,
    private val hikes: HikeRepository,
    private val appScope: CoroutineScope,
    private val onSignedIn: () -> Unit,
) {
    private val profileVersion = MutableStateFlow(0)

    val state: StateFlow<SessionState> = sessionFlow().stateIn(appScope, SharingStarted.Eagerly, SessionState.Loading)

    val currentSession: UserSession? get() = (state.value as? SessionState.SignedIn)?.user

    private fun sessionFlow(): Flow<SessionState> {
        if (!firebase.available) {
            return settings.localMode.map { local -> if (local) SessionState.SignedIn(LOCAL_SESSION) else SessionState.SignedOut }
        }
        return combine(firebaseUser(), settings.localMode, profileVersion) { user, local, _ ->
            when {
                user != null -> SessionState.SignedIn((firebase.auth.currentUser?.takeIf { it.uid == user.uid } ?: user).toSession())
                local -> SessionState.SignedIn(LOCAL_SESSION)
                else -> SessionState.SignedOut
            }
        }
    }

    private fun firebaseUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        firebase.auth.addAuthStateListener(listener)
        awaitClose { firebase.auth.removeAuthStateListener(listener) }
    }

    fun start() {
        appScope.launch {
            state.map { (it as? SessionState.SignedIn)?.user?.takeIf { user -> !user.isLocal } }
                .distinctUntilChanged()
                .collect { user -> if (user != null) runCatching { profiles.ensureProfile(user) } }
        }
        appScope.launch {
            state.map { (it as? SessionState.SignedIn)?.user }
                .distinctUntilChanged { a, b -> a?.uid == b?.uid }
                .collect { user ->
                    if (user != null && !user.isLocal) {
                        runCatching { hikes.claimLocalHikes(user.uid) }
                        onSignedIn()
                    }
                }
        }
    }

    suspend fun signIn(email: String, password: String) {
        firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
        settings.setLocalMode(false)
    }

    suspend fun register(displayName: String, email: String, password: String) {
        val result = firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return
        val request = UserProfileChangeRequest.Builder().setDisplayName(displayName.trim()).build()
        user.updateProfile(request).await()
        settings.setLocalMode(false)

        profileVersion.update { it + 1 }
    }

    suspend fun sendPasswordReset(email: String) {
        firebase.auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun continueWithoutAccount() = settings.setLocalMode(true)

    suspend fun signOut() {
        val user = currentSession
        if (user != null && !user.isLocal) firebase.auth.signOut()
        settings.setLocalMode(false)
    }

    private fun FirebaseUser.toSession() = UserSession(
        uid = uid,
        email = email,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@') ?: "Drumet",
        isLocal = false,
    )

    companion object {
        val LOCAL_SESSION = UserSession(HikeRepository.LOCAL_OWNER, null, "Drumet (local)", isLocal = true)
    }
}
