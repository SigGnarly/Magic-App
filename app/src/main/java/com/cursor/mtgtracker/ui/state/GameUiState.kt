package com.cursor.mtgtracker.ui.state

import com.cursor.mtgtracker.model.GameFormat
import com.cursor.mtgtracker.model.HistoryEntryType

data class GameUiState(
    val isLoading: Boolean = true,
    val isInTracker: Boolean = false,
    val setupState: SetupUiState = SetupUiState(),
    val trackerState: TrackerUiState? = null,
    val snackbarMessage: String? = null
)

data class SetupUiState(
    val playerCount: Int = 2,
    val players: List<SetupPlayer> = listOf(SetupPlayer(0, "Player 1"), SetupPlayer(1, "Player 2")),
    val format: GameFormat = GameFormat.CLASSIC,
    val commanderEnabled: Boolean = false,
    val poisonEnabled: Boolean = true,
    val secondaryCounterLabel: String = "Energy"
) {
    val canStart: Boolean = players.take(playerCount).all { it.name.isNotBlank() }
}

data class SetupPlayer(
    val id: Int,
    val name: String
)

data class TrackerUiState(
    val title: String,
    val players: List<PlayerUiState>,
    val history: List<HistoryUiItem>,
    val poisonEnabled: Boolean,
    val commanderEnabled: Boolean,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val utilities: UtilitiesUiState
)

data class PlayerUiState(
    val id: Int,
    val name: String,
    val life: Int,
    val poison: Int,
    val secondaryLabel: String,
    val secondaryValue: Int,
    val commanderDamage: List<CommanderDamageUiState>
)

data class CommanderDamageUiState(
    val targetId: Int,
    val targetName: String,
    val amount: Int
)

data class HistoryUiItem(
    val id: Long,
    val type: HistoryEntryType,
    val playerName: String,
    val targetName: String?,
    val delta: Int,
    val counterLabel: String?,
    val timestampEpochSeconds: Long
)

data class UtilitiesUiState(
    val coinResult: CoinResult? = null,
    val diceResult: Int? = null,
    val timerRunning: Boolean = false,
    val timerSeconds: Int = 0
)

enum class CoinResult { HEADS, TAILS }
