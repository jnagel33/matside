package com.example.matside.event

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.matside.live.FakeLiveServer
import com.example.matside.model.Bout
import com.example.matside.model.BoutStatus
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(
    onBoutSelected: (Bout) -> Unit,
    onRestart: () -> Unit,
    viewModel: EventViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.start() }
    DisposableEffect(Unit) {
        onDispose { viewModel.stop() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.event?.name ?: "Live") },
                actions = {
                    IconButton(onClick = onRestart) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Restart")
                    }
                },
            )
        },
        bottomBar = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                FeedClock()
            }
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                items(state.bouts, key = { it.id }) { bout ->
                    BoutRow(bout = bout, onClick = { onBoutSelected(bout) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun BoutRow(bout: Bout, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mat ${bout.mat}", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Spacer(Modifier.width(6.dp))
                StreamIndicator(isStreamed = bout.isStreamed)
            }
            Text(bout.red, color = Color(0xFFD32F2F))
            Text(bout.blue, color = Color(0xFF1976D2))
        }
        if (bout.streamId != null) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text("Watch", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusBadge(bout.status, bout.period)
            Text(
                "${bout.redScore} – ${bout.blueScore}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun FeedClock() {
    val server = FakeLiveServer.get(LocalContext.current)
    var positionMillis by remember { mutableLongStateOf(server.feedPositionMillis()) }
    LaunchedEffect(server) {
        while (true) {
            positionMillis = server.feedPositionMillis()
            delay(500)
        }
    }
    val loopMillis = (server.script.loopSeconds * 1000).toLong()
    Text(
        "Feed ${formatClock(positionMillis)} / ${formatClock(loopMillis)}",
        style = MaterialTheme.typography.labelMedium,
        color = Color.Gray,
    )
}

private fun formatClock(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun StreamIndicator(isStreamed: Boolean) {
    Icon(
        if (isStreamed) Icons.Filled.Tv else Icons.Filled.TvOff,
        contentDescription = if (isStreamed) "Streamed" else "Not streamed",
        tint = if (isStreamed) MaterialTheme.colorScheme.primary else Color.Gray,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
fun StatusBadge(status: BoutStatus, period: Int) {
    val (label, color) = when (status) {
        BoutStatus.SCHEDULED -> "UP NEXT" to Color.Gray
        BoutStatus.LIVE -> "LIVE · P$period" to Color(0xFF2E7D32)
        BoutStatus.FINAL -> "FINAL" to Color.Black
    }
    Text(
        label,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
