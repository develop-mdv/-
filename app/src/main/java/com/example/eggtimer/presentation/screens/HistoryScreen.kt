package com.example.eggtimer.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.eggtimer.R
import com.example.eggtimer.domain.models.HistoryItem
import com.example.eggtimer.domain.repositories.SettingsRepository
import java.text.SimpleDateFormat
import java.util.*
import com.example.eggtimer.presentation.screens.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit
) {
    val history by settingsRepository.history.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("История пуста", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history) { item ->
                    HistoryItemCard(item)
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(item: HistoryItem) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(item.presetNameRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatDateTime(item.id),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            val sizeStr = stringResource(
                when (item.size) {
                    com.example.eggtimer.domain.models.EggSize.CB -> R.string.size_cb
                    com.example.eggtimer.domain.models.EggSize.C0 -> R.string.size_c0
                    com.example.eggtimer.domain.models.EggSize.C1 -> R.string.size_c1
                    com.example.eggtimer.domain.models.EggSize.C2 -> R.string.size_c2
                    com.example.eggtimer.domain.models.EggSize.C3 -> R.string.size_c3
                }
            )
            val tempStr = stringResource(
                when (item.temperature) {
                    com.example.eggtimer.domain.models.EggTemperature.ROOM -> R.string.temp_room
                    com.example.eggtimer.domain.models.EggTemperature.FRIDGE -> R.string.temp_fridge
                }
            )
            val formatTimeSeconds = formatTime(item.finalTimeSeconds)

            Text("Размер: $sizeStr", style = MaterialTheme.typography.bodyMedium)
            Text("Температура: $tempStr", style = MaterialTheme.typography.bodyMedium)
            Text("Время варки: $formatTimeSeconds", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
