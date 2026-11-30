package ro.pub.cs.systems.eim.trailbuddy.ui.auth

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.remote.AuthRepository
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.GradientHeader
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PeriodSelector
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbRadius
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import kotlin.math.PI
import kotlin.math.sin

data class AuthUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val firebaseAvailable: Boolean = true,
)

class AuthViewModel(private val auth: AuthRepository, firebaseAvailable: Boolean) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState(firebaseAvailable = firebaseAvailable))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun signIn(email: String, password: String) = launchAuth {
        if (email.isBlank() || password.isBlank()) error("Completeaza emailul si parola.") else auth.signIn(email.trim(), password)
    }

    fun register(name: String, email: String, password: String) = launchAuth {
        when {
            name.isBlank() -> error("Alege un nume pentru profil.")
            email.isBlank() -> error("Scrie adresa de email.")
            password.length < 6 -> error("Parola trebuie sa aiba cel putin 6 caractere.")
            else -> auth.register(name.trim(), email.trim(), password)
        }
    }

    fun resetPassword(email: String) = launchAuth {
        if (email.isBlank()) error("Scrie emailul contului.")
        auth.sendPasswordReset(email.trim())
        _state.update { it.copy(info = "Ti-am trimis un email pentru resetarea parolei.") }
    }

    fun continueOffline() = launchAuth { auth.continueWithoutAccount() }

    private fun launchAuth(block: suspend () -> Unit) {
        _state.update { it.copy(busy = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                block()
                _state.update { it.copy(busy = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.toMessage()) }
            }
        }
    }

    private fun Exception.toMessage(): String = when (this) {
        is IllegalStateException -> message ?: "Ceva n-a mers. Incearca din nou."
        is FirebaseAuthWeakPasswordException -> "Parola e prea slaba."
        is FirebaseAuthUserCollisionException -> "Exista deja un cont cu acest email."
        is FirebaseAuthInvalidUserException -> "Nu exista cont cu acest email."
        is FirebaseAuthInvalidCredentialsException -> "Email sau parola gresite."
        else -> {
            Log.w(TAG, "autentificare esuata", this)
            "Nu am putut ajunge la server. Verifica conexiunea la internet si incearca din nou."
        }
    }

    companion object {
        private const val TAG = "Auth"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp).container
                AuthViewModel(container.authRepository, container.firebase.available)
            }
        }
    }
}

@Composable
fun AuthScreen(viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }

    var password by remember { mutableStateOf("") }

    val submit: () -> Unit = {
        if (registerMode) viewModel.register(name, email, password) else viewModel.signIn(email, password)
    }

    val reduced = rememberReducedMotion()
    val shake = remember { Animatable(1f) }
    LaunchedEffect(state.error) {
        if (state.error != null && !reduced) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(450, easing = LinearEasing))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        AuthHeader()

        Column(
            Modifier
                .fillMaxWidth()
                .offset(y = -TbSpacing.xl)
                .padding(horizontal = TbSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
        ) {
            if (!state.firebaseAvailable) {
                FormCard(Modifier.staggeredAppear(1)) {
                    InlineBanner(
                        title = "Doar pe acest telefon",
                        text = "Conturile nu sunt disponibile in aceasta versiune a aplicatiei, asa ca o poti " +
                            "folosi fara cont; drumetiile raman pe telefon.",
                        tone = PillTone.Info,
                    )
                    PrimaryActionButton(
                        text = "Continua fara cont",
                        onClick = viewModel::continueOffline,
                        loading = state.busy,
                    )
                }
                return@Column
            }

            FormCard(
                Modifier
                    .staggeredAppear(1)
                    .graphicsLayer {
                        val p = shake.value
                        translationX = sin(p * 6f * PI.toFloat()) * (1f - p) * 12.dp.toPx()
                    },
            ) {
                PeriodSelector(
                    options = listOf("Autentificare", "Cont nou"),
                    selectedIndex = if (registerMode) 1 else 0,
                    onSelect = { registerMode = it == 1 },
                )

                AnimatedContent(
                    targetState = registerMode,
                    transitionSpec = {
                        val direction = if (targetState) 1 else -1
                        (slideInHorizontally { it * direction } + fadeIn()) togetherWith (slideOutHorizontally { -it * direction } + fadeOut())
                    },
                    label = "authMode",
                ) { register ->
                    Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.md)) {
                        if (register) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Nume afisat") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Parola") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { if (!state.busy) submit() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!register) {
                            TextButton(
                                onClick = { viewModel.resetPassword(email) },
                                modifier = Modifier.align(Alignment.End),
                            ) { Text("Am uitat parola") }
                        }
                    }
                }

                AnimatedVisibility(visible = state.error != null) {
                    InlineBanner(text = state.error.orEmpty(), tone = PillTone.Danger)
                }
                AnimatedVisibility(visible = state.info != null) {
                    InlineBanner(text = state.info.orEmpty(), tone = PillTone.Success)
                }

                PrimaryActionButton(
                    text = if (registerMode) "Creeaza contul" else "Intra in cont",
                    onClick = submit,
                    loading = state.busy,
                )
            }

            OrDivider(Modifier.staggeredAppear(2))

            PrimaryActionButton(
                text = "Continua fara cont",
                onClick = viewModel::continueOffline,
                tone = ActionTone.Outline,
                enabled = !state.busy,
                modifier = Modifier.staggeredAppear(3),
            )
            Text(
                "Fara cont, drumetiile raman doar pe telefon. Cand iti faci cont, se muta automat in el.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().staggeredAppear(4),
            )
        }
    }
}

@Composable
private fun AuthHeader() {
    GradientHeader(
        title = "TrailBuddy",
        eyebrow = "Drumetii",
        subtitle = "Inregistreaza traseul, vezi vremea inainte de plecare si pastreaza drumetiile in cont.",
        shape = RoundedCornerShape(bottomStart = TbRadius.xl, bottomEnd = TbRadius.xl),
        trailing = { FloatingMountain() },
        content = {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
            ) {
                HeaderPill("Trasee", TbIcons.Route, Modifier.staggeredAppear(1))
                HeaderPill("Vreme", TbIcons.Cloud, Modifier.staggeredAppear(2))
                HeaderPill("Ceas", TbIcons.Watch, Modifier.staggeredAppear(3))
            }

            Spacer(Modifier.height(TbSpacing.xl))
        },
    )
}

@Composable
private fun FloatingMountain() {
    val bob = if (rememberReducedMotion()) {
        null
    } else {
        rememberInfiniteTransition(label = "heroMountain").animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(TbMotion.AMBIENT / 2, easing = TbMotion.Standard), RepeatMode.Reverse),
            label = "heroMountainBob",
        )
    }
    Icon(
        TbIcons.Mountain,
        contentDescription = null,
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                val b = bob?.value ?: 0f
                translationY = b * 4.dp.toPx()
                rotationZ = b * 2f
            },
    )
}

@Composable
private fun HeaderPill(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun FormCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = TbTheme.status.card,
        shadowElevation = TbElevation.overlay,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(TbSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
            content = content,
        )
    }
}

@Composable
private fun OrDivider(modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            "sau",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = TbSpacing.md),
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
