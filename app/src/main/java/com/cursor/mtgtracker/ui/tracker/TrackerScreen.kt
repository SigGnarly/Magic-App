package com.cursor.mtgtracker.ui.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.Icons
import androidx.compose.material3.icons.filled.AccessTime
import androidx.compose.material3.icons.filled.Autorenew
import androidx.compose.material3.icons.filled.Casino
import androidx.compose.material3.icons.filled.History
import androidx.compose.material3.icons.filled.Refresh
import androidx.compose.material3.icons.filled.Redo
import androidx.compose.material3.icons.filled.Remove
import androidx.compose.material3.icons.filled.Undo
import androidx.compose.material3.icons.outlined.Add
import androidx.compose.material3.icons.outlined.Casino
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cursor.mtgtracker.MtgTrackerNavIntent
import com.cursor.mtgtracker.R
import com.cursor.mtgtracker.model.HistoryEntryType
import com.cursor.mtgtracker.ui.state.CommanderDamageUiState
import com.cursor.mtgtracker.ui.state.HistoryUiItem
import com.cursor.mtgtracker.ui.state.PlayerUiState
import com.cursor.mtgtracker.ui.state.TrackerUiState
import kotlin.math.abs
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TrackerScreen(
    state: TrackerUiState,
    onIntent: (MtgTrackerNavIntent.TrackerIntent) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = state.title) },
                actions = {
                    IconButton(onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.Undo) }, enabled = state.canUndo) {
                        Icon(imageVector = Icons.Default.Undo, contentDescription = stringResource(id = R.string.undo))
                    }
                    IconButton(onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.Redo) }, enabled = state.canRedo) {
                        Icon(imageVector = Icons.Default.Redo, contentDescription = stringResource(id = R.string.redo))
                    }
                    IconButton(onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.ResetGame) }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(id = R.string.reset_game))
                    }
                }
            )
        }
    ) { paddingValues ->
        TrackerContent(state = state, paddingValues = paddingValues, onIntent = onIntent)
    }
}

@Composable
private fun TrackerContent(
    state: TrackerUiState,
    paddingValues: PaddingValues,
    onIntent: (MtgTrackerNavIntent.TrackerIntent) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val playerPairs = state.players.chunked(2)
        items(playerPairs) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                row.forEach { player ->
                    PlayerCard(
                        modifier = Modifier.weight(1f),
                        player = player,
                        poisonEnabled = state.poisonEnabled,
                        commanderEnabled = state.commanderEnabled,
                        onIntent = onIntent
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            UtilitiesRow(state = state, onIntent = onIntent)
        }

        item {
            HistorySection(history = state.history)
        }
    }
}

@Composable
private fun PlayerCard(
    modifier: Modifier = Modifier,
    player: PlayerUiState,
    poisonEnabled: Boolean,
    commanderEnabled: Boolean,
    onIntent: (MtgTrackerNavIntent.TrackerIntent) -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = player.life.toString(),
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CounterButton(text = "-5") { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustLife(player.id, -5)) }
                CounterButton(text = "-1") { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustLife(player.id, -1)) }
                CounterButton(text = "+1") { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustLife(player.id, 1)) }
                CounterButton(text = "+5") { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustLife(player.id, 5)) }
            }

            if (poisonEnabled) {
                CounterRow(
                    label = stringResource(id = R.string.poison_counter),
                    value = player.poison,
                    onIncrement = { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustPoison(player.id, 1)) },
                    onDecrement = { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustPoison(player.id, -1)) }
                )
            }

            CounterRow(
                label = player.secondaryLabel.ifBlank { stringResource(id = R.string.secondary_counter) },
                value = player.secondaryValue,
                onIncrement = { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustSecondary(player.id, 1)) },
                onDecrement = { onIntent(MtgTrackerNavIntent.TrackerIntent.AdjustSecondary(player.id, -1)) }
            )

            if (commanderEnabled && player.commanderDamage.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(id = R.string.commanders), style = MaterialTheme.typography.bodyLarge)
                    player.commanderDamage.forEach { damage ->
                        CommanderRow(
                            damage = damage,
                            onIncrease = { onIntent(MtgTrackerNavIntent.TrackerIntent.RecordCommanderDamage(player.id, damage.targetId, 1)) },
                            onDecrease = { onIntent(MtgTrackerNavIntent.TrackerIntent.RecordCommanderDamage(player.id, damage.targetId, -1)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterRow(
    label: String,
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = null)
            }
            IconButton(onClick = onIncrement) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
            }
        }
    }
}

@Composable
private fun CommanderRow(
    damage: CommanderDamageUiState,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(id = R.string.commander_damage_against, damage.targetName))
            Text(text = damage.amount.toString(), style = MaterialTheme.typography.titleLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onDecrease) { Icon(imageVector = Icons.Default.Remove, contentDescription = null) }
            IconButton(onClick = onIncrease) { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) }
        }
    }
}

@Composable
private fun UtilitiesRow(
    state: TrackerUiState,
    onIntent: (MtgTrackerNavIntent.TrackerIntent) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(id = R.string.turn_timer), style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.RollD20) }
                ) {
                    Icon(imageVector = Icons.Outlined.Casino, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.roll_d20))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.FlipCoin) }
                ) {
                    Icon(imageVector = Icons.Default.Casino, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.coin_flip))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.ToggleTimer) }
                ) {
                    Icon(imageVector = Icons.Default.AccessTime, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = if (state.utilities.timerRunning) stringResource(id = R.string.timer_stop) else stringResource(id = R.string.timer_start))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onIntent(MtgTrackerNavIntent.TrackerIntent.ResetTimer) }
                ) {
                    Icon(imageVector = Icons.Default.Autorenew, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.reset_timer))
                }
                Text(
                    text = formatTimer(state.utilities.timerSeconds),
                    style = MaterialTheme.typography.displayMedium,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.utilities.diceResult?.let {
                    Surface(color = MaterialTheme.colorScheme.primary, tonalElevation = 6.dp) {
                        Text(
                            text = stringResource(id = R.string.roll_result, it),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                state.utilities.coinResult?.let {
                    Surface(color = MaterialTheme.colorScheme.secondary, tonalElevation = 6.dp) {
                        Text(
                            text = when (it) {
                                com.cursor.mtgtracker.ui.state.CoinResult.HEADS -> stringResource(id = R.string.coin_heads)
                                com.cursor.mtgtracker.ui.state.CoinResult.TAILS -> stringResource(id = R.string.coin_tails)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySection(history: List<HistoryUiItem>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.history), style = MaterialTheme.typography.titleLarge)
            }
            if (history.isEmpty()) {
                Text(text = stringResource(id = R.string.empty_history), style = MaterialTheme.typography.bodyMedium)
            } else {
                history.forEachIndexed { index, item ->
                    HistoryRow(item)
                    if (index != history.lastIndex) {
                        Divider(color = Color.Black.copy(alpha = 0.12f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryUiItem) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = composeHistoryMessage(item), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = formatTimestamp(item.timestampEpochSeconds),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun composeHistoryMessage(item: HistoryUiItem): String {
    return when (item.type) {
        HistoryEntryType.LIFE -> {
            val word = if (item.delta >= 0) R.string.gained else R.string.lost
            val amount = abs(item.delta)
            val direction = stringResource(id = word)
            stringResource(id = R.string.life_change_history, item.playerName, direction, amount)
        }
        HistoryEntryType.POISON -> {
            val word = if (item.delta >= 0) R.string.gained else R.string.lost
            val amount = abs(item.delta)
            val direction = stringResource(id = word)
            stringResource(id = R.string.poison_change_history, item.playerName, direction, amount)
        }
        HistoryEntryType.SECONDARY -> {
            val word = if (item.delta >= 0) R.string.gained else R.string.lost
            val amount = abs(item.delta)
            val direction = stringResource(id = word)
            stringResource(
                id = R.string.secondary_change_history,
                item.playerName,
                direction,
                item.counterLabel ?: "",
                amount
            )
        }
        HistoryEntryType.COMMANDER -> {
            stringResource(
                id = R.string.commander_change_history,
                item.playerName,
                abs(item.delta),
                item.targetName ?: ""
            )
        }
        HistoryEntryType.UTILITY -> {
            when (item.counterLabel) {
                "D20" -> stringResource(id = R.string.utility_dice) + ": ${item.delta}"
                "Heads", "Tails" -> stringResource(id = R.string.utility_coin) + ": ${item.counterLabel}"
                else -> item.counterLabel ?: "Utility"
            }
        }
    }
}

@Composable
private fun CounterButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.weight(1f)) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun formatTimer(seconds: Int): String {
    val minutes = seconds / 60
    val remainder = seconds % 60
    return "%02d:%02d".format(minutes, remainder)
}

private val timestampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

private fun formatTimestamp(epochSeconds: Long): String {
    val instant = Instant.ofEpochSecond(epochSeconds)
    val local = instant.atZone(ZoneId.systemDefault()).toLocalTime()
    return local.format(timestampFormatter)
}

