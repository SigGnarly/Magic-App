package com.cursor.mtgtracker.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.Icons
import androidx.compose.material3.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.cursor.mtgtracker.MtgTrackerNavIntent
import com.cursor.mtgtracker.R
import com.cursor.mtgtracker.model.GameFormat
import com.cursor.mtgtracker.ui.state.SetupUiState

@Composable
fun SetupScreen(
    state: SetupUiState,
    onIntent: (MtgTrackerNavIntent.SetupIntent) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.setup_title)) },
                actions = {
                    IconButton(onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.ResetToSetup) }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(id = R.string.reset_game))
                    }
                }
            )
        }
    ) { paddingValues ->
        SetupContent(
            state = state,
            paddingValues = paddingValues,
            onIntent = onIntent
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupContent(
    state: SetupUiState,
    paddingValues: PaddingValues,
    onIntent: (MtgTrackerNavIntent.SetupIntent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.setup_title),
            style = MaterialTheme.typography.titleLarge
        )

        Text(text = "Players", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            (2..4).forEach { count ->
                FilterChip(
                    selected = state.playerCount == count,
                    onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.SetPlayerCount(count)) },
                    label = { Text(text = count.toString()) }
                )
            }
        }

        state.players.take(state.playerCount).forEach { player ->
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = player.name,
                onValueChange = { onIntent(MtgTrackerNavIntent.SetupIntent.UpdatePlayerName(player.id, it)) },
                label = { Text(text = stringResource(id = R.string.player, player.id + 1)) },
                placeholder = { Text(text = stringResource(id = R.string.player_name_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
        }

        Text(text = "Format", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormatChip(
                text = stringResource(id = R.string.format_classic),
                selected = state.format == GameFormat.CLASSIC,
                onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.SetFormat(GameFormat.CLASSIC)) }
            )
            FormatChip(
                text = stringResource(id = R.string.format_commander),
                selected = state.format == GameFormat.COMMANDER,
                onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.SetFormat(GameFormat.COMMANDER)) }
            )
            FormatChip(
                text = stringResource(id = R.string.format_two_headed),
                selected = state.format == GameFormat.TWO_HEADED_GIANT,
                onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.SetFormat(GameFormat.TWO_HEADED_GIANT)) }
            )
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.commander_mode_label),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = state.commanderEnabled, onCheckedChange = {
                        onIntent(MtgTrackerNavIntent.SetupIntent.ToggleCommander(it))
                    })
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.include_poison_label),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = state.poisonEnabled, onCheckedChange = {
                        onIntent(MtgTrackerNavIntent.SetupIntent.TogglePoison(it))
                    })
                }

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.secondaryCounterLabel,
                    onValueChange = { onIntent(MtgTrackerNavIntent.SetupIntent.UpdateSecondaryLabel(it)) },
                    label = { Text(text = stringResource(id = R.string.secondary_counter_label_hint)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onIntent(MtgTrackerNavIntent.SetupIntent.StartGame) },
            enabled = state.canStart
        ) {
            Text(text = stringResource(id = R.string.start_game))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormatChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = text) }
    )
}
