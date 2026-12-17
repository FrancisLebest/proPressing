package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PressingNotificationManager
import com.example.ui.components.GestionProAfricaEmblem
import com.example.ui.components.GestionProOfficialLogoCard
import com.example.ui.theme.AfricaGold
import com.example.ui.theme.AfricaGoldBright
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.VividRoyalBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

object OnboardingPrefs {
    private const val PREF_NAME = "gpa_pressing_pro_prefs"
    private const val KEY_ONBOARDING_DONE = "onboarding_completed_v1"
    private const val KEY_THEME_MODE = "app_theme_mode"

    fun isOnboardingCompleted(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONBOARDING_DONE, false)

    fun markOnboardingCompleted(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
    }

    fun getSavedThemeMode(context: Context): String? =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, null)

    fun saveThemeMode(context: Context, modeName: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, modeName)
            .apply()
    }
}

/**
 * Écran de lancement épuré :
 * Logo officiel GESTION PRO AFRICA animé (ressort + halo lumineux) et indicateur "Chargement...".
 */
@Composable
fun BrandSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.56f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoSlideY = remember { Animatable(36f) }
    val progressAnim = remember { Animatable(0f) }
    var dotCount by remember { mutableIntStateOf(1) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    val logoFloatDp by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_float_y"
    )
    val logoBreath by infiniteTransition.animateFloat(
        initialValue = 0.965f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_breath"
    )
    val arcRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arc_rotation"
    )

    LaunchedEffect(Unit) {
        delay(80L)
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            logoSlideY.animateTo(0f, animationSpec = tween(540, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            progressAnim.animateTo(1f, animationSpec = tween(2400, easing = FastOutSlowInEasing))
        }
        launch {
            while (true) {
                delay(320L)
                dotCount = (dotCount % 3) + 1
            }
        }
        delay(2550L)
        onFinished()
    }

    val bgBrush = Brush.verticalGradient(
        listOf(MidnightNavy, DeepNavySurface, Color(0xFF091B42))
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinished() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("brand_splash_screen")
    ) {
        val compactHeight = maxHeight < 520.dp
        val logoMaxHeight = if (compactHeight) 118.dp else 164.dp

        // Halo doré atmosphérique + anneau orbital animé centrés derrière le logo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(logoAlpha.value * 0.85f)
        ) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val glowRadius = (size.minDimension * 0.46f) * haloPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AfricaGold.copy(alpha = 0.30f),
                        RoyalBlue.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )
            val orbitRadius = size.minDimension * 0.34f
            drawCircle(
                color = AfricaGold.copy(alpha = 0.18f),
                radius = orbitRadius,
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, AfricaGoldBright, AfricaGold, Color.Transparent),
                    center = center
                ),
                startAngle = arcRotation,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                size = androidx.compose.ui.geometry.Size(orbitRadius * 2f, orbitRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = if (compactHeight) 16.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(8.dp))

            // Logo officiel animé en continu (ressort + lévitation + respiration + reflet doré)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .graphicsLayer {
                        val combinedScale = logoScale.value * logoBreath
                        scaleX = combinedScale
                        scaleY = combinedScale
                        alpha = logoAlpha.value
                        translationY = logoSlideY.value + logoFloatDp.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 12.dp else 18.dp)
            ) {
                GestionProOfficialLogoCard(
                    maxHeight = logoMaxHeight,
                    showGoldBorder = true,
                    animated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("splash_official_logo")
                )
                Text(
                    text = "La gestion professionnelle, simplement.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFDCE7FF),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            // Bloc de chargement minimal & fluide en bas
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 260.dp)
                    .alpha(logoAlpha.value)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        drawArc(
                            color = AfricaGold.copy(alpha = 0.25f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(AfricaGold, AfricaGoldBright, AfricaGold)),
                            startAngle = arcRotation,
                            sweepAngle = 120f,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "Chargement" + ".".repeat(dotCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = AfricaGoldBright,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("splash_loading_label")
                    )
                }

                // Barre de progression dorée fluide
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressAnim.value.coerceIn(0.08f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(listOf(AfricaGold, AfricaGoldBright))
                            )
                    )
                }
            }
        }
    }
}

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val imageRes: Int,
    val imageDescription: String
)

/**
 * Écran Onboarding animé, fluide et épuré :
 * Pager horizontal glissable, transitions animées et texte concis orienté action.
 */
@Composable
fun OnboardingCarouselScreen(
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notifGranted by remember {
        mutableStateOf(PressingNotificationManager.hasNotificationPermission(context))
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val slides = remember {
        listOf(
            OnboardingSlide(
                title = "Pilotez votre pressing",
                subtitle = "Commandes, clients et caisse réunis dans une interface claire.",
                imageRes = R.drawable.img_onboarding_employee,
                imageDescription = "Responsable Pressing Pro en agence"
            ),
            OnboardingSlide(
                title = "Suivi atelier & QR Code",
                subtitle = "Photos des pièces et avancement en temps réel jusqu'au retrait.",
                imageRes = R.drawable.img_onboarding_atelier,
                imageDescription = "Atelier Pressing Pro organisé"
            ),
            OnboardingSlide(
                title = "Caisse & Livraisons",
                subtitle = "Mobile Money, reçus thermiques et créneaux de livraison simplifiés.",
                imageRes = R.drawable.img_splash_laundry,
                imageDescription = "Équipements Pressing Pro"
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val currentSlide = pagerState.currentPage
    val slide = slides[currentSlide]
    val isLast = currentSlide == slides.lastIndex

    // Léger zoom respirant sur le visuel actif
    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_hero")
    val heroBreath by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_breath"
    )

    val archShape = remember {
        GenericShape { size, _ ->
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.87f)
            quadraticTo(
                size.width * 0.5f,
                size.height * 1.03f,
                0f,
                size.height * 0.87f
            )
            close()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .testTag("onboarding_carousel_screen")
    ) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            // Disposition tablette / paysage : visuel à gauche, contenu animé à droite
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MidnightNavy)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val scale = (1f - abs(pageOffset) * 0.08f).coerceAtLeast(0.9f)
                        Image(
                            painter = painterResource(id = slides[page].imageRes),
                            contentDescription = slides[page].imageDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale * heroBreath
                                    scaleY = scale * heroBreath
                                }
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightNavy.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, AfricaGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GestionProAfricaEmblem(size = 20.dp, animated = true)
                            Text(
                                text = "Pressing Pro",
                                style = MaterialTheme.typography.labelMedium,
                                color = AfricaGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .widthIn(max = 460.dp)
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                OnboardingPrefs.markOnboardingCompleted(context)
                                onComplete()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_skip_button")
                        ) {
                            Text(
                                text = "Passer",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OnboardingAnimatedCopy(
                        slide = slide,
                        isLast = isLast,
                        notifGranted = notifGranted,
                        onRequestNotif = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )

                    OnboardingControls(
                        slideCount = slides.size,
                        currentSlide = currentSlide,
                        isLast = isLast,
                        onNext = {
                            if (isLast) {
                                OnboardingPrefs.markOnboardingCompleted(context)
                                onComplete()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(currentSlide + 1) }
                            }
                        },
                        onSelectSlide = { idx ->
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        }
                    )
                }
            }
        } else {
            // Disposition mobile portrait fluide
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f)
                        .background(MidnightNavy)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val scale = (1f - abs(pageOffset) * 0.08f).coerceAtLeast(0.9f)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = slides[page].imageRes),
                                contentDescription = slides[page].imageDescription,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(archShape)
                                    .graphicsLayer {
                                        scaleX = scale * heroBreath
                                        scaleY = scale * heroBreath
                                    }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(MidnightNavy.copy(alpha = 0.68f), Color.Transparent)
                                        )
                                    )
                            )
                        }
                    }

                    // Action "Passer" discrète en haut à droite (cible tactile >= 48.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                OnboardingPrefs.markOnboardingCompleted(context)
                                onComplete()
                            },
                            shape = RoundedCornerShape(50),
                            color = MidnightNavy.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_skip_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Passer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Médaillon de marque flottant sur la courbe
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(2.dp, AfricaGold),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 18.dp)
                            .size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GestionProAfricaEmblem(size = 30.dp, animated = true)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f)
                        .widthIn(max = 520.dp)
                        .align(Alignment.CenterHorizontally)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OnboardingAnimatedCopy(
                        slide = slide,
                        isLast = isLast,
                        notifGranted = notifGranted,
                        onRequestNotif = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )

                    Spacer(Modifier.weight(1f))

                    OnboardingControls(
                        slideCount = slides.size,
                        currentSlide = currentSlide,
                        isLast = isLast,
                        onNext = {
                            if (isLast) {
                                OnboardingPrefs.markOnboardingCompleted(context)
                                onComplete()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(currentSlide + 1) }
                            }
                        },
                        onSelectSlide = { idx ->
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingAnimatedCopy(
    slide: OnboardingSlide,
    isLast: Boolean,
    notifGranted: Boolean,
    onRequestNotif: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedContent(
            targetState = slide,
            transitionSpec = {
                (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 5 } +
                    fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 5 } + fadeOut(tween(180)))
            },
            label = "onboarding_text"
        ) { current ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = current.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (isLast && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(2.dp))
            OutlinedButton(
                onClick = onRequestNotif,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Activer les notifications", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun OnboardingControls(
    slideCount: Int,
    currentSlide: Int,
    isLast: Boolean,
    onNext: () -> Unit,
    onSelectSlide: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Indicateurs animés
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slideCount) { idx ->
                val active = idx == currentSlide
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 28.dp else 8.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dot_width_$idx"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (active) AfricaGold else MaterialTheme.colorScheme.outlineVariant,
                    animationSpec = tween(220),
                    label = "dot_color_$idx"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectSlide(idx) }
                )
            }
        }

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VividRoyalBlue),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("onboarding_next_button")
        ) {
            Text(
                text = if (isLast) "Commencer" else "Suivant",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
