package ro.pub.cs.systems.eim.trailbuddy.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.DrawnCheckmark
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.components.topoLines
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestDark
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestDeep
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestTeal
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbRadius
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import ro.pub.cs.systems.eim.trailbuddy.util.Intents
import kotlin.math.abs

private enum class OnboardingStep { Intro, Permissions }

private class IntroPage(val eyebrow: String, val title: String, val body: String)

private val IntroPages = listOf(
    IntroPage(
        eyebrow = "Traseu",
        title = "Inregistreaza-ti traseul",
        body = "Apesi Start si pornesti. TrailBuddy deseneaza drumul pe harta si tine socoteala distantei, " +
            "a timpului si a urcarii, chiar si cu ecranul stins.",
    ),
    IntroPage(
        eyebrow = "Ceas",
        title = "Ceasul tau, conectat",
        body = "Vezi distanta si timpul pe incheietura si pui pauza sau opresti traseul direct de pe ceas.",
    ),
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit = {},
    viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory),
) {
    val reduced = rememberReducedMotion()
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Intro) }

    val pagerState = rememberPagerState(pageCount = { IntroPages.size })
    BackHandler(enabled = step == OnboardingStep.Permissions) { step = OnboardingStep.Intro }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(TbMotion.MEDIUM)) togetherWith fadeOut(tween(TbMotion.SHORT))
            } else {
                val forward = targetState.ordinal > initialState.ordinal
                val enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) { width ->
                    if (forward) width / 3 else -width / 3
                } + fadeIn(tween(TbMotion.LONG))
                val exit = slideOutHorizontally(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) { width ->
                    if (forward) -width / 3 else width / 3
                } + fadeOut(tween(TbMotion.MEDIUM))
                enter togetherWith exit
            }
        },
        label = "onboardingStep",
    ) { current ->
        when (current) {
            OnboardingStep.Intro -> IntroPager(
                pagerState = pagerState,
                onContinue = { step = OnboardingStep.Permissions },
            )
            OnboardingStep.Permissions -> PermissionsStep(
                viewModel = viewModel,
                onBack = { step = OnboardingStep.Intro },
                onFinish = {
                    viewModel.finish()
                    onFinished()
                },
            )
        }
    }
}

@Composable
private fun LightSystemBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (controller != null && previousStatus != null && previousNavigation != null) {
                controller.isAppearanceLightStatusBars = previousStatus
                controller.isAppearanceLightNavigationBars = previousNavigation
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun PagerState.offsetFor(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

@Composable
private fun IntroPager(pagerState: PagerState, onContinue: () -> Unit) {
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val isLast by remember(pagerState) { derivedStateOf { pagerState.currentPage == IntroPages.lastIndex } }
    LightSystemBarIcons()

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ForestDeep, ForestTeal)))
            .topoLines(Color.White.copy(alpha = 0.06f), centerX = 0.15f, centerY = 0.35f),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TbSize.minTouch)
                    .padding(start = TbSpacing.xl, end = TbSpacing.sm, top = TbSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(TbIcons.Mountain, contentDescription = null, tint = Color.White, modifier = Modifier.size(TbSize.icon))
                Spacer(Modifier.width(TbSpacing.sm))
                Text(
                    "TrailBuddy",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )

                AnimatedVisibility(visible = !isLast, enter = fadeIn(tween(TbMotion.MEDIUM)), exit = fadeOut(tween(TbMotion.SHORT))) {
                    TextButton(
                        onClick = onContinue,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    ) {
                        Text("Sari peste", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                IntroPageContent(page = page, pagerState = pagerState)
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TbSpacing.xl, vertical = TbSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TbSpacing.xl),
            ) {
                PageIndicator(pagerState)
                PrimaryActionButton(
                    text = if (isLast) "Incepe" else "Continua",
                    onClick = {
                        if (isLast) {
                            onContinue()
                        } else {
                            scope.launch {
                                val next = (pagerState.currentPage + 1).coerceAtMost(IntroPages.lastIndex)
                                if (reduced) {
                                    pagerState.scrollToPage(next)
                                } else {
                                    pagerState.animateScrollToPage(
                                        next,
                                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
                                    )
                                }
                            }
                        }
                    },
                    tone = ActionTone.Inverse,
                    large = true,
                )
            }
        }
    }
}

@Composable
private fun IntroPageContent(page: Int, pagerState: PagerState) {
    val content = IntroPages[page]

    val active = pagerState.settledPage == page
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = TbSpacing.xl),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = TbSpacing.lg)
                .graphicsLayer {
                    val offset = pagerState.offsetFor(page)
                    val visible = 1f - abs(offset).coerceIn(0f, 1f)
                    translationX = offset * size.width * 0.35f
                    alpha = 0.3f + 0.7f * visible
                    val scale = 0.9f + 0.1f * visible
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            val illustration = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(TbRadius.xl))
                .background(Color.White.copy(alpha = 0.06f))
            when (page) {
                0 -> RouteIllustration(active = active, modifier = illustration)
                else -> WatchIllustration(active = active, modifier = illustration)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = TbSpacing.sm)
                .graphicsLayer {
                    val offset = pagerState.offsetFor(page)
                    translationX = offset * size.width * 0.12f
                    alpha = 1f - abs(offset).coerceIn(0f, 1f)
                },
            verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        ) {
            Text(
                content.eyebrow.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = ForestDark,
            )
            Text(
                content.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                content.body,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun PageIndicator(pagerState: PagerState, modifier: Modifier = Modifier) {
    val current = pagerState.currentPage
    val count = pagerState.pageCount
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Ecranul ${current + 1} din $count" },
        horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "indicatorWidth",
            )
            val alpha by animateFloatAsState(
                targetValue = if (selected) 1f else 0.35f,
                animationSpec = tween(TbMotion.MEDIUM),
                label = "indicatorAlpha",
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .drawBehind { drawRect(Color.White.copy(alpha = alpha)) },
            )
        }
    }
}

private enum class PermissionKind { Location, Notifications, Nearby }

private enum class CardState { Ask, Granted, Denied }

private class PermissionRequest(
    val kind: PermissionKind,
    val title: String,
    val badge: String,
    val reason: String,
    val required: Boolean,
    val icon: ImageVector,
    val permissions: Array<String>,

    val anyIsEnough: Boolean = false,
) {
    fun isGranted(context: Context): Boolean {
        val granted = { permission: String ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
        return if (anyIsEnough) permissions.any(granted) else permissions.all(granted)
    }
}

private fun permissionRequests(context: Context): List<PermissionRequest> = buildList {
    add(
        PermissionRequest(
            kind = PermissionKind.Location,
            title = "Locatie",
            badge = "Necesara pentru traseu",
            reason = "Ca sa desenam traseul pe harta si sa-ti aratam vremea din zona.",
            required = true,
            icon = Icons.Filled.LocationOn,
            permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            anyIsEnough = true,
        ),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(
            PermissionRequest(
                kind = PermissionKind.Notifications,
                title = "Notificari",
                badge = "Recomandata",
                reason = "Ca sa vezi traseul in desfasurare, chiar si cu aplicatia inchisa.",
                required = false,
                icon = Icons.Filled.Notifications,
                permissions = arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            ),
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(
            PermissionRequest(
                kind = PermissionKind.Nearby,
                title = "Dispozitive din apropiere",
                badge = "Optional · pentru ceas",
                reason = "Ca telefonul sa vorbeasca prin Bluetooth cu ceasul imperecheat.",
                required = false,
                icon = TbIcons.Watch,
                permissions = arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            ),
        )
    }
}

private fun openAppSettings(context: Context) {
    Intents.launch(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}

@Composable
private fun PermissionsStep(viewModel: OnboardingViewModel, onBack: () -> Unit, onFinish: () -> Unit) {
    val context = LocalContext.current
    val requests = remember { permissionRequests(context) }

    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val granted = remember(refresh) { requests.associate { it.kind to it.isGranted(context) } }

    var denied by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val request = requests.firstOrNull { it.kind.name == pending }
        pending = null
        if (request != null && !request.isGranted(context) && request.kind.name !in denied) {
            denied = denied + request.kind.name
        }
        refresh++
    }

    val stateOf: (PermissionRequest) -> CardState = { request ->
        when {
            granted[request.kind] == true -> CardState.Granted
            request.kind.name in denied -> CardState.Denied
            else -> CardState.Ask
        }
    }

    val nextKind = requests.firstOrNull { stateOf(it) == CardState.Ask }?.kind
    val locationGranted = granted[PermissionKind.Location] == true

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = TbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inapoi la prezentare")
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TbSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
        ) {
            Text(
                "Cateva permisiuni",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Ti le cerem pe rand, fiecare cu explicatia ei. Poti sari peste oricare si le poti schimba oricand din Setari.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(TbSpacing.xs))
            requests.forEachIndexed { index, request ->
                PermissionCard(
                    request = request,
                    state = stateOf(request),
                    highlighted = request.kind == nextKind,
                    onAllow = {
                        pending = request.kind.name
                        launcher.launch(request.permissions)
                    },
                    onOpenSettings = { openAppSettings(context) },
                    modifier = Modifier.staggeredAppear(index),
                )
            }
            Spacer(Modifier.height(TbSpacing.sm))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = TbSpacing.screen, vertical = TbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        ) {
            AnimatedVisibility(visible = !locationGranted) {
                Text(
                    "Fara locatie nu putem inregistra traseul. O poti permite si mai tarziu, cand apesi Start.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PrimaryActionButton(
                text = "Incepe sa folosesti TrailBuddy",
                onClick = onFinish,
                large = true,
            )
        }
    }
}

@Composable
private fun CardIcon(icon: ImageVector, done: Boolean) {
    val cs = MaterialTheme.colorScheme
    val status = TbTheme.status
    val container by animateColorAsState(
        if (done) status.successContainer else cs.primaryContainer,
        tween(TbMotion.MEDIUM),
        label = "cardIconContainer",
    )
    val tint by animateColorAsState(
        if (done) status.onSuccessContainer else cs.onPrimaryContainer,
        tween(TbMotion.MEDIUM),
        label = "cardIconTint",
    )
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(container) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(TbSize.icon))
    }
}

@Composable
private fun DoneMark(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(TbMotion.SHORT)) +
            scaleIn(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.6f),
        exit = fadeOut(tween(TbMotion.SHORT)),
    ) {
        DrawnCheckmark(
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = "Gata" },
            color = TbTheme.status.success,
            strokeWidth = 3.dp,
        )
    }
}

@Composable
private fun PermissionCard(
    request: PermissionRequest,
    state: CardState,
    highlighted: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val status = TbTheme.status
    val border by animateColorAsState(
        when {
            state == CardState.Granted -> status.success.copy(alpha = 0.5f)
            highlighted -> cs.primary.copy(alpha = 0.6f)
            else -> status.cardBorder
        },
        tween(TbMotion.MEDIUM),
        label = "permissionBorder",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TbRadius.md),
        color = status.card,
        border = BorderStroke(1.dp, border),
    ) {
        Column(
            Modifier
                .padding(TbSpacing.lg)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardIcon(request.icon, done = state == CardState.Granted)
                Spacer(Modifier.width(TbSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(request.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        request.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (request.required) cs.primary else cs.onSurfaceVariant,
                    )
                }
                DoneMark(visible = state == CardState.Granted)
            }
            Text(request.reason, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            when (state) {
                CardState.Ask -> PrimaryActionButton(
                    text = "Permite",
                    onClick = onAllow,
                    tone = if (highlighted) ActionTone.Primary else ActionTone.Tonal,
                )
                CardState.Denied -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Poti schimba oricand din Setari.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenSettings) { Text("Deschide setarile") }
                }
                CardState.Granted -> Unit
            }
        }
    }
}
