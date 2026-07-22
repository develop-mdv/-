package ru.eggtimer.app.presentation.screens

import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.eggtimer.app.R
import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.EggSize
import ru.eggtimer.app.domain.models.EggTemperature
import ru.eggtimer.app.domain.models.TimerState
import ru.eggtimer.app.presentation.MainViewModel
import ru.eggtimer.app.services.TimerService
import ru.eggtimer.app.ui.theme.*

internal val boilPresetSelectionItems = listOf(
    BoilPreset.SOFT,
    BoilPreset.MEDIUM_SOFT,
    BoilPreset.MEDIUM,
    BoilPreset.HARD
)

// ──────────────────────────────────────────────
// Main Screen
// ──────────────────────────────────────────────

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToHistory: () -> Unit
) {
    val timerState by viewModel.timerState.collectAsState()
    val currentPreset by viewModel.currentPreset.collectAsState()
    val selectedPreset by viewModel.selectedPreset.collectAsState()

    val eggSize by viewModel.selectedSize.collectAsState()
    val temp by viewModel.selectedTemperature.collectAsState()
    val soundEnabled by viewModel.isSoundEnabled.collectAsState()

    val context = LocalContext.current
    val isIdle = timerState is TimerState.Idle

    val totalTime = if (isIdle) viewModel.calculateTime(selectedPreset, eggSize, temp) else {
        when (val s = timerState) {
            is TimerState.Running -> s.totalTimeSeconds
            is TimerState.Paused -> s.totalTimeSeconds
            TimerState.Finished -> viewModel.calculateTime(currentPreset ?: selectedPreset, eggSize, temp)
            else -> 0
        }
    }
    val remTime = when (val s = timerState) {
        is TimerState.Running -> s.timeRemainingSeconds
        is TimerState.Paused -> s.timeRemainingSeconds
        TimerState.Finished -> 0
        TimerState.Idle -> totalTime
    }
    val elapsedTime = totalTime - remTime
    val currentProgress = if (totalTime > 0) elapsedTime.toFloat() / totalTime else 0f
    val targetPreset = if (isIdle) selectedPreset else (currentPreset ?: selectedPreset)
    val displayImagePreset = if (isIdle || timerState is TimerState.Finished) {
        targetPreset
    } else {
        getCurrentStateForProgress(currentProgress, targetPreset)
    }

    val isFinished = timerState is TimerState.Finished

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── 1. HEADER ──
        HeaderBar(
            soundEnabled = soundEnabled,
            onSoundToggle = { viewModel.toggleSound(!soundEnabled) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // ── 2. HERO TIMER BLOCK ──
        HeroTimerBlock(
            remTime = remTime,
            totalTime = totalTime,
            currentProgress = currentProgress,
            targetPreset = targetPreset,
            displayImagePreset = displayImagePreset,
            timerState = timerState,
            viewModel = viewModel,
            selectedPreset = selectedPreset,
            context = context
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ── 3. INFO HINT ──
        InfoHint()

        Spacer(modifier = Modifier.height(24.dp))

        // ── 4. PARAMETER CONTROLS ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            // Степень варки
            SectionHeader("Степень варки")
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedGridControl(
                items = boilPresetSelectionItems,
                selectedItem = selectedPreset,
                onItemSelection = {
                    viewModel.setPreset(it)
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = { stringResource(it.titleResId) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Категория яйца
            SectionHeader("Категория яйца")
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedControl(
                items = EggSize.entries,
                selectedItem = eggSize,
                onItemSelection = {
                    viewModel.setSize(it)
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = {
                    when (it) {
                        EggSize.CB -> "СВ"
                        EggSize.C0 -> "С0"
                        EggSize.C1 -> "С1"
                        EggSize.C2 -> "С2"
                        EggSize.C3 -> "С3"
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Температура
            SectionHeader("Температура")
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedControl(
                items = EggTemperature.entries,
                selectedItem = temp,
                onItemSelection = {
                    viewModel.setTemperature(it)
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = {
                    when (it) {
                        EggTemperature.ROOM -> "Комнатная"
                        EggTemperature.FRIDGE -> "Из холодильника ~8°C"
                    }
                }
            )
        }
    }

    // ── CONFETTI OVERLAY ──
    if (isFinished) {
        ConfettiOverlay()
    }
    } // end Box
}

// ──────────────────────────────────────────────
// Header Bar
// ──────────────────────────────────────────────

@Composable
private fun HeaderBar(
    soundEnabled: Boolean,
    onSoundToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Small egg icon
            Image(
                painter = painterResource(id = R.drawable.logo_emp),
                contentDescription = "Logo",
                modifier = Modifier.size(40.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "ЯйцеТаймер",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoFontFamily,
                color = TextDarkGray,
                letterSpacing = (-0.5).sp
            )
        }

        // Sound toggle button
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(elevation = 4.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, radius = 20.dp),
                    onClick = onSoundToggle
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = if (soundEnabled) painterResource(R.drawable.ic_volume_up) else painterResource(R.drawable.ic_volume_off),
                contentDescription = if (soundEnabled) "Sound On" else "Sound Off",
                tint = if (soundEnabled) OrangePrimary else TextLightGray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ──────────────────────────────────────────────
// Hero Timer Block
// ──────────────────────────────────────────────

@Composable
private fun HeroTimerBlock(
    remTime: Int,
    totalTime: Int,
    currentProgress: Float,
    targetPreset: BoilPreset,
    displayImagePreset: BoilPreset,
    timerState: TimerState,
    viewModel: MainViewModel,
    selectedPreset: BoilPreset,
    context: android.content.Context
) {
    val progress = if (totalTime > 0) remTime.toFloat() / totalTime else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(800, easing = LinearOutSlowInEasing),
        label = "progress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        // ── Soft circular background ──
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    spotColor = OrangePrimary.copy(alpha = 0.15f),
                    ambientColor = Color(0x0D000000)
                )
                .clip(CircleShape)
                .background(HeroCircleBackground)
        )

        // ── Bottom arc progress ──
        val arcStartAngle = 30f
        val arcSweepAngle = 120f

        Canvas(modifier = Modifier.fillMaxSize(0.92f)) {
            val strokeWidth = 10.dp.toPx()
            val arcPadding = strokeWidth / 2 + 4.dp.toPx()

            // Track
            drawArc(
                color = ProgressTrack,
                startAngle = arcStartAngle,
                sweepAngle = arcSweepAngle,
                useCenter = false,
                topLeft = Offset(arcPadding, arcPadding),
                size = androidx.compose.ui.geometry.Size(
                    size.width - arcPadding * 2,
                    size.height - arcPadding * 2
                ),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active
            drawArc(
                color = ProgressActive,
                startAngle = arcStartAngle,
                sweepAngle = arcSweepAngle * animatedProgress,
                useCenter = false,
                topLeft = Offset(arcPadding, arcPadding),
                size = androidx.compose.ui.geometry.Size(
                    size.width - arcPadding * 2,
                    size.height - arcPadding * 2
                ),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Dot indicator on arc
            val dotAngle = arcStartAngle + arcSweepAngle * animatedProgress
            val dotAngleRad = Math.toRadians(dotAngle.toDouble())
            val arcRadius = (size.width - arcPadding * 2) / 2f
            val cx = size.width / 2f + arcRadius * kotlin.math.cos(dotAngleRad).toFloat()
            val cy = size.height / 2f + arcRadius * kotlin.math.sin(dotAngleRad).toFloat()

            drawCircle(
                color = Color.White,
                radius = 14.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = OrangePrimary,
                radius = 9.dp.toPx(),
                center = Offset(cx, cy)
            )
        }

        // ── Time display ──
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .zIndex(2f)
        ) {
            Text(
                text = formatTime(remTime),
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NunitoFontFamily,
                color = TextDarkGray,
                letterSpacing = 1.sp
            )
            Text(
                text = stringResource(targetPreset.titleResId),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = NunitoFontFamily,
                color = TextMediumGray
            )
        }

        // ── Large egg image ──
        val imageRes = getImageResForPreset(displayImagePreset)
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = "Egg state",
            modifier = Modifier
                .fillMaxWidth(1f)
                .align(Alignment.Center)
                .offset(y = 16.dp)
                .aspectRatio(1f),
            contentScale = ContentScale.Fit
        )

        // ── Play / Pause / Reset button — centered on egg ──
        val isPlaying = timerState is TimerState.Running
        val isFinished = timerState is TimerState.Finished
        val isPaused = timerState is TimerState.Paused

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 16.dp)
                .zIndex(5f)
        ) {
            val buttonSize = 144.dp

            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(CircleShape)
                    .background(Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            handlePlayPauseClick(viewModel, timerState, selectedPreset, context)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isFinished -> {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset",
                            tint = OrangePrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    isPlaying -> {
                        // Fully transparent — no visible pause icon
                    }
                    isPaused -> {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    else -> {
                        // Idle — semi-transparent play triangle
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = OrangePrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
// Info Hint
// ──────────────────────────────────────────────

@Composable
private fun InfoHint() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = "Info",
            tint = TextLightGray,
            modifier = Modifier
                .size(16.dp)
                .offset(y = 2.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.hint_boil_time),
            fontSize = 13.sp,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Normal,
            color = TextMediumGray,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}

// ──────────────────────────────────────────────
// Section Header
// ──────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = NunitoFontFamily,
        color = TextDarkGray
    )
}

// ──────────────────────────────────────────────
// Segmented Control (fixed width)
// ──────────────────────────────────────────────

@Composable
fun <T> SegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelection: (T) -> Unit,
    itemToString: @Composable (T) -> String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SegmentBackground)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selectedItem
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                                .background(OrangePrimary)
                        } else {
                            Modifier.background(Color.Transparent)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { onItemSelection(item) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemToString(item),
                    color = if (isSelected) Color.White else TextMediumGray,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = NunitoFontFamily,
                    fontSize = 14.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun <T> SegmentedGridControl(
    items: List<T>,
    selectedItem: T,
    onItemSelection: (T) -> Unit,
    itemToString: @Composable (T) -> String,
    columns: Int = 2
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SegmentBackground)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowItems.forEach { item ->
                    val isSelected = item == selectedItem
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                                        .background(OrangePrimary)
                                } else {
                                    Modifier.background(Color.Transparent)
                                }
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = { onItemSelection(item) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = itemToString(item),
                            color = if (isSelected) Color.White else TextMediumGray,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = NunitoFontFamily,
                            fontSize = 13.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                repeat(columns - rowItems.size) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
// Scrollable Segmented Control
// ──────────────────────────────────────────────

@Composable
fun <T> ScrollableSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelection: (T) -> Unit,
    itemToString: @Composable (T) -> String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(48.dp)
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SegmentBackground)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selectedItem
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                                .background(OrangePrimary)
                        } else {
                            Modifier.background(Color.Transparent)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { onItemSelection(item) }
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemToString(item),
                    color = if (isSelected) Color.White else TextMediumGray,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = NunitoFontFamily,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ──────────────────────────────────────────────
// Utility Functions
// ──────────────────────────────────────────────

fun handlePlayPauseClick(
    viewModel: MainViewModel,
    timerState: TimerState,
    selectedPreset: BoilPreset,
    context: android.content.Context
) {
    when (timerState) {
        is TimerState.Idle -> {
            val intent = Intent(context, TimerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            viewModel.startTimer(selectedPreset)
        }
        is TimerState.Running -> viewModel.pauseTimer()
        is TimerState.Paused -> viewModel.resumeTimer()
        is TimerState.Finished -> {
            viewModel.resetTimer()
            val intent = Intent(context, TimerService::class.java)
            context.stopService(intent)
        }
    }
}

fun formatTime(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format("%02d:%02d", m, s)
}

fun getImageResForPreset(preset: BoilPreset): Int {
    return when (preset) {
        BoilPreset.RAW -> R.drawable.egg_step_0
        BoilPreset.VERY_SOFT -> R.drawable.egg_step_1
        BoilPreset.SOFT -> R.drawable.egg_step_2
        BoilPreset.MEDIUM_SOFT -> R.drawable.egg_step_3
        BoilPreset.MEDIUM -> R.drawable.egg_step_4
        BoilPreset.MEDIUM_HARD -> R.drawable.egg_step_5
        BoilPreset.HARD_SOFT -> R.drawable.egg_step_6
        BoilPreset.HARD -> R.drawable.egg_step_7
        BoilPreset.OVERCOOKED -> R.drawable.egg_step_8
    }
}

fun getCurrentStateForProgress(progress: Float, targetPreset: BoilPreset): BoilPreset {
    val presetsInOrder = listOf(
        BoilPreset.RAW,
        BoilPreset.VERY_SOFT,
        BoilPreset.SOFT,
        BoilPreset.MEDIUM_SOFT,
        BoilPreset.MEDIUM,
        BoilPreset.MEDIUM_HARD,
        BoilPreset.HARD_SOFT,
        BoilPreset.HARD,
        BoilPreset.OVERCOOKED
    )

    val targetIndex = presetsInOrder.indexOf(targetPreset)
    if (targetIndex <= 0) return BoilPreset.RAW

    val safeProgress = progress.coerceIn(0f, 1f)
    if (safeProgress >= 1f) return targetPreset

    val segmentCount = targetIndex.toFloat()
    val currentIndex = kotlin.math.floor(safeProgress * segmentCount).toInt()

    return presetsInOrder.getOrElse(currentIndex) { targetPreset }
}

// ──────────────────────────────────────────────
// Confetti Celebration Animation
// ──────────────────────────────────────────────

private data class ConfettiParticle(
    var x: Float,
    var y: Float,
    val velocityX: Float,
    var velocityY: Float,
    val rotation: Float,
    val rotationSpeed: Float,
    val size: Float,
    val color: Color,
    val shape: Int, // 0 = rect, 1 = circle, 2 = thin rect
    var alpha: Float = 1f,
    var currentRotation: Float = 0f
)

@Composable
private fun ConfettiOverlay() {
    val confettiColors = remember {
        listOf(
            Color(0xFFFF8A00), // orange
            Color(0xFFFFB74D), // light orange
            Color(0xFFFFD54F), // gold
            Color(0xFFFF7043), // coral
            Color(0xFFFFAB91), // peach
            Color(0xFFFFCC80), // apricot
            Color(0xFFFFF176), // yellow
            Color(0xFFFF5722), // deep orange
        )
    }

    val particles = remember {
        val random = java.util.Random()
        List(80) {
            ConfettiParticle(
                x = random.nextFloat(),
                y = -random.nextFloat() * 0.3f - 0.05f,
                velocityX = (random.nextFloat() - 0.5f) * 0.008f,
                velocityY = random.nextFloat() * 0.004f + 0.003f,
                rotation = random.nextFloat() * 360f,
                rotationSpeed = (random.nextFloat() - 0.5f) * 8f,
                size = random.nextFloat() * 10f + 4f,
                color = confettiColors[random.nextInt(confettiColors.size)],
                shape = random.nextInt(3)
            )
        }
    }

    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3500, easing = LinearEasing)
        )
    }

    val progress by animationProgress.asState()

    // Update particles each frame
    LaunchedEffect(progress) {
        particles.forEach { p ->
            p.y += p.velocityY
            p.x += p.velocityX
            p.velocityY += 0.0002f // gravity
            p.currentRotation += p.rotationSpeed
            p.alpha = (1f - (progress * 0.8f)).coerceIn(0f, 1f)
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
    ) {
        particles.forEach { p ->
            if (p.alpha > 0.01f) {
                val px = p.x * size.width
                val py = p.y * size.height

                val rotationRad = Math.toRadians(p.currentRotation.toDouble())

                drawContext.canvas.save()
                drawContext.canvas.translate(px, py)

                val particleColor = p.color.copy(alpha = p.alpha)

                when (p.shape) {
                    0 -> { // Rectangle
                        drawRect(
                            color = particleColor,
                            topLeft = Offset(-p.size / 2, -p.size / 4),
                            size = androidx.compose.ui.geometry.Size(p.size, p.size / 2)
                        )
                    }
                    1 -> { // Circle
                        drawCircle(
                            color = particleColor,
                            radius = p.size / 2
                        )
                    }
                    2 -> { // Thin strip
                        drawRect(
                            color = particleColor,
                            topLeft = Offset(-p.size / 6, -p.size / 2),
                            size = androidx.compose.ui.geometry.Size(p.size / 3, p.size)
                        )
                    }
                }

                drawContext.canvas.restore()
            }
        }
    }
}
