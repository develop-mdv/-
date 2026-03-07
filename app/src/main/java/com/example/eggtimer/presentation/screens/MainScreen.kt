package com.example.eggtimer.presentation.screens

import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.eggtimer.R
import com.example.eggtimer.domain.models.BoilPreset
import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import com.example.eggtimer.domain.models.TimerState
import com.example.eggtimer.presentation.MainViewModel
import com.example.eggtimer.services.TimerService
import com.example.eggtimer.ui.theme.*
import com.example.eggtimer.ui.theme.NunitoFontFamily

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToHistory: () -> Unit
) {
    val timerState by viewModel.timerState.collectAsState()
    val currentPreset by viewModel.currentPreset.collectAsState()
    var selectedPreset by remember { mutableStateOf(BoilPreset.MEDIUM_SOFT) }
    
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
    
    Log.d("EggTimer", "elapsed=$elapsedTime total=$totalTime rem=$remTime state=${timerState::class.simpleName} displayImage=$displayImagePreset target=$targetPreset")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .verticalScroll(rememberScrollState())
            .padding(top = 36.dp, bottom = 16.dp)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Bar Area (Logo + Title + Settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_emp),
                    contentDescription = "Logo",
                    modifier = Modifier.height(120.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = OrangePrimary)) {
                            append("Яйце")
                        }
                        withStyle(style = SpanStyle(color = TextDarkGray)) {
                            append("Таймер")
                        }
                    },
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NunitoFontFamily,
                    letterSpacing = (-1).sp
                )
            }
            
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(elevation = 4.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { viewModel.toggleSound(!soundEnabled) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = if (soundEnabled) painterResource(R.drawable.ic_volume_up) else painterResource(R.drawable.ic_volume_off),
                    contentDescription = if (soundEnabled) "Sound On" else "Sound Off",
                    tint = if (soundEnabled) OrangePrimary else TextLightGray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Timer Circle Area
        val progress = if (totalTime > 0) remTime.toFloat() / totalTime else 1f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // Background shadow/glow for the circle
            Box(modifier = Modifier
                .fillMaxSize(0.95f)
                .shadow(elevation = 24.dp, shape = CircleShape, spotColor = OrangePrimary.copy(alpha = 0.5f))
                .clip(CircleShape)
                .background(Color.White)
            )

            // Circular Progress
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(1000, easing = LinearOutSlowInEasing),
                label = "progress"
            )

            Canvas(modifier = Modifier.fillMaxSize(0.9f)) {
                // Bottom half-arc (from 0° to 180° = bottom semicircle)
                drawArc(
                    color = ProgressTrack,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ProgressActive,
                    startAngle = 0f,
                    sweepAngle = 180f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                )
                // Indicator dot at the end of the active stroke
                val angleInDegrees = 0f + (180f * animatedProgress)
                val angleInRadians = Math.toRadians(angleInDegrees.toDouble())
                val radius = size.width / 2
                val dotX = size.width / 2f + (radius * kotlin.math.cos(angleInRadians)).toFloat()
                val dotY = size.height / 2f + (radius * kotlin.math.sin(angleInRadians)).toFloat()
                
                drawCircle(
                    color = Color.White,
                    radius = 20.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
                drawCircle(
                    color = OrangePrimary,
                    radius = 14.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }

            // Time + State Text at top center (z-index above egg image)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .zIndex(2f)
            ) {
                Text(
                    text = formatTime(remTime),
                    fontSize = 64.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NunitoFontFamily,
                    color = TextDarkGray
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(targetPreset.titleResId),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = NunitoFontFamily,
                    color = TextLightGray
                )
            }

            // Big Egg Image centered
            val imageRes = getImageResForPreset(displayImagePreset)
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = "Egg state",
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .align(Alignment.Center)
                    .offset(y = 24.dp)
                    .aspectRatio(1.0f),
                contentScale = ContentScale.Fit
            )

            // Play / Pause Button - centered on egg
            val isPlaying = timerState is TimerState.Running
            val buttonBgAlpha = if (isPlaying) 0f else 0.5f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 24.dp)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(OrangePrimary.copy(alpha = buttonBgAlpha))
                    .clickable {
                        handlePlayPauseClick(viewModel, timerState, selectedPreset, context)
                    }
                    .zIndex(3f),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    // Nothing here - making Pause fully transparent and invisible
                } else if (timerState is TimerState.Finished) {
                     Icon(painterResource(android.R.drawable.ic_popup_sync), contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(40.dp))
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(56.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Controls
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.hint_boil_time),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = TextDarkGray,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp, start = 8.dp, end = 8.dp)
            )

            Text("Степень варки", color = TextDarkGray, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
            CustomScrollableSegmentedControl(
                items = BoilPreset.entries.filter { it != BoilPreset.RAW },
                selectedItem = selectedPreset,
                onItemSelection = { 
                    selectedPreset = it
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = { stringResource(it.titleResId) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Категория яйца", color = TextDarkGray, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
            CustomSegmentedControl(
                items = EggSize.entries,
                selectedItem = eggSize,
                onItemSelection = { 
                    viewModel.setSize(it)
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = {
                    when(it) {
                        EggSize.CB -> "СВ"
                        EggSize.C0 -> "С0"
                        EggSize.C1 -> "С1"
                        EggSize.C2 -> "С2"
                        EggSize.C3 -> "С3"
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Температура", color = TextDarkGray, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
            CustomSegmentedControl(
                items = EggTemperature.entries,
                selectedItem = temp,
                onItemSelection = { 
                    viewModel.setTemperature(it)
                    if (!isIdle) viewModel.resetTimer()
                },
                itemToString = {
                    when(it) {
                        EggTemperature.FRIDGE -> "Из холодильника 8°C"
                        EggTemperature.ROOM -> "Комнатная"
                    }
                }
            )
        }
    }
}

fun handlePlayPauseClick(viewModel: MainViewModel, timerState: TimerState, selectedPreset: BoilPreset, context: android.content.Context) {
    when(timerState) {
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

@Composable
fun <T> CustomSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelection: (T) -> Unit,
    itemToString: @Composable (T) -> String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        items.forEach { item ->
            val isSelected = item == selectedItem
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) OrangePrimary else Color.Transparent)
                    .clickable { onItemSelection(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemToString(item),
                    color = if (isSelected) Color.White else TextDarkGray,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 13.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun <T> CustomScrollableSegmentedControl(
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
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selectedItem
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) OrangePrimary else Color.Transparent)
                    .clickable { onItemSelection(item) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemToString(item),
                    color = if (isSelected) Color.White else TextDarkGray,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 14.sp
                )
            }
        }
    }
}

fun formatTime(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format("%02d:%02d", m, s)
}

fun getImageResForPreset(preset: BoilPreset): Int {
    return when(preset) {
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
