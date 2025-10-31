package com.cursor.mtgtracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cursor.mtgtracker.data.GameStateRepository
import com.cursor.mtgtracker.domain.GameStateFactory
import com.cursor.mtgtracker.model.GameFormat
import com.cursor.mtgtracker.model.GameSettings
import com.cursor.mtgtracker.model.HistoryEntry
import com.cursor.mtgtracker.model.HistoryEntryType
import com.cursor.mtgtracker.ui.state.CoinResult
import com.cursor.mtgtracker.ui.state.GameUiState
import com.cursor.mtgtracker.ui.state.SetupPlayer
import com.cursor.mtgtracker.ui.state.SetupUiState
import com.cursor.mtgtracker.ui.state.TrackerUiState
import com.cursor.mtgtracker.ui.state.UtilitiesUiState
import com.cursor.mtgtracker.ui.state.toTrackerUiState
import java.time.Instant
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.random.Random
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_PLAYERS = 4
private const val MIN_PLAYERS = 2
private const val HISTORY_LIMIT = 20
private const val UNDO_LIMIT = 25

class GameViewModel(
    private val repository: GameStateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<com.cursor.mtgtracker.model.GameState>()
    private val redoStack = ArrayDeque<com.cursor.mtgtracker.model.GameState>()

    private var currentGameState: com.cursor.mtgtracker.model.GameState? = null
    private var utilitiesState: UtilitiesUiState = UtilitiesUiState()
    private var timerJob: Job? = null

    private val historyId = AtomicLong(0)

    init {
        observeSavedState()
    }

    private fun observeSavedState() {
        viewModelScope.launch {
            repository.gameState.collect { saved ->
                if (saved == null) {
                    currentGameState = null
                    undoStack.clear()
                    redoStack.clear()
                    utilitiesState = UtilitiesUiState()
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isInTracker = false,
                            trackerState = null,
                            setupState = SetupUiState(),
                            snackbarMessage = null
                        )
                    }
                } else {
                    currentGameState = saved
                    historyId.set((saved.history.maxOfOrNull { it.id } ?: 0L) + 1)
                    updateUiFromState(saved)
                }
            }
        }
    }

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
        _uiState.update { state ->
            val existingPlayers = ensureSetupPlayers(state.setupState.players, MAX_PLAYERS)
            state.copy(
                setupState = state.setupState.copy(
                    playerCount = clamped,
                    players = existingPlayers
                )
            )
        }
    }

    fun updatePlayerName(id: Int, name: String) {
        _uiState.update { state ->
            val updatedPlayers = ensureSetupPlayers(state.setupState.players, MAX_PLAYERS)
                .map { player -> if (player.id == id) player.copy(name = name) else player }
            state.copy(
                setupState = state.setupState.copy(players = updatedPlayers)
            )
        }
    }

    fun setFormat(format: GameFormat) {
        _uiState.update { state ->
            val commanderEnabled = when (format) {
                GameFormat.COMMANDER -> true
                else -> state.setupState.commanderEnabled
            }
            state.copy(
                setupState = state.setupState.copy(
                    format = format,
                    commanderEnabled = commanderEnabled
                )
            )
        }
    }

    fun toggleCommander(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                setupState = state.setupState.copy(commanderEnabled = enabled)
            )
        }
    }

    fun togglePoison(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                setupState = state.setupState.copy(poisonEnabled = enabled)
            )
        }
    }

    fun updateSecondaryLabel(label: String) {
        _uiState.update { state ->
            state.copy(
                setupState = state.setupState.copy(secondaryCounterLabel = label.ifBlank { "" })
            )
        }
    }

    fun startGame() {
        val setup = _uiState.value.setupState
        if (!setup.canStart) return

        val playerNames = ensureSetupPlayers(setup.players, MAX_PLAYERS)
            .take(setup.playerCount)
            .mapIndexed { index, player ->
                player.copy(name = player.name.ifBlank { "Player ${index + 1}" })
            }

        val settings = GameSettings(
            format = setup.format,
            commanderEnabled = setup.commanderEnabled,
            poisonEnabled = setup.poisonEnabled,
            secondaryCounterLabel = setup.secondaryCounterLabel.ifBlank { null }
        )

        val newState = GameStateFactory.create(
            settings = settings,
            playerNames = playerNames.map { it.name },
            epochSeconds = Instant.now().epochSecond
        )

        undoStack.clear()
        redoStack.clear()
        utilitiesState = UtilitiesUiState()
        historyId.set(0)
        applyState(newState, pushToUndo = false)
    }

    fun applyLifeDelta(playerId: Int, delta: Int) {
        updateGameState { state ->
            val updatedPlayers = state.players.map { player ->
                if (player.id == playerId) player.copy(life = max(0, player.life + delta)) else player
            }.toPersistentList()

            val historyEntry = createHistoryEntry(
                type = HistoryEntryType.LIFE,
                playerName = state.players.first { it.id == playerId }.name,
                delta = delta
            )

            state.copy(
                players = updatedPlayers,
                history = appendHistory(state.history, historyEntry),
                lastModifiedEpochSeconds = Instant.now().epochSecond
            )
        }
    }

    fun applyPoisonDelta(playerId: Int, delta: Int) {
        val state = currentGameState ?: return
        if (!state.settings.poisonEnabled) return
        updateGameState { current ->
            val updatedPlayers = current.players.map { player ->
                if (player.id == playerId) player.copy(poison = max(0, player.poison + delta)) else player
            }.toPersistentList()

            val historyEntry = createHistoryEntry(
                type = HistoryEntryType.POISON,
                playerName = current.players.first { it.id == playerId }.name,
                delta = delta
            )

            current.copy(
                players = updatedPlayers,
                history = appendHistory(current.history, historyEntry),
                lastModifiedEpochSeconds = Instant.now().epochSecond
            )
        }
    }

    fun applySecondaryDelta(playerId: Int, delta: Int) {
        updateGameState { state ->
            val updatedPlayers = state.players.map { player ->
                if (player.id == playerId) {
                    player.copy(secondaryCounter = player.secondaryCounter.copy(value = max(0, player.secondaryCounter.value + delta)))
                } else player
            }.toPersistentList()

            val historyEntry = createHistoryEntry(
                type = HistoryEntryType.SECONDARY,
                playerName = state.players.first { it.id == playerId }.name,
                delta = delta,
                counterLabel = state.players.first { it.id == playerId }.secondaryCounter.label
            )

            state.copy(
                players = updatedPlayers,
                history = appendHistory(state.history, historyEntry),
                lastModifiedEpochSeconds = Instant.now().epochSecond
            )
        }
    }

    fun recordCommanderDamage(attackerId: Int, targetId: Int, delta: Int) {
        updateGameState { state ->
            if (!state.settings.commanderEnabled) return@updateGameState state
            val updatedPlayers = state.players.map { player ->
                if (player.id == attackerId) {
                    val updatedDamage = player.commanderDamage.toMutableMap()
                    val currentDamage = updatedDamage[targetId] ?: 0
                    updatedDamage[targetId] = max(0, currentDamage + delta)
                    player.copy(commanderDamage = updatedDamage)
                } else player
            }.toPersistentList()

            val attacker = state.players.first { it.id == attackerId }
            val target = state.players.first { it.id == targetId }
            val historyEntry = createHistoryEntry(
                type = HistoryEntryType.COMMANDER,
                playerName = attacker.name,
                delta = delta,
                targetName = target.name
            )

            state.copy(
                players = updatedPlayers,
                history = appendHistory(state.history, historyEntry),
                lastModifiedEpochSeconds = Instant.now().epochSecond
            )
        }
    }

    fun rollD20() {
        val result = Random.nextInt(1, 21)
        updateUtilities { it.copy(diceResult = result) }
        addUtilityHistory(messageDelta = result, type = HistoryEntryType.UTILITY, label = "D20")
    }

    fun flipCoin() {
        val heads = Random.nextBoolean()
        val result = if (heads) CoinResult.HEADS else CoinResult.TAILS
        updateUtilities { it.copy(coinResult = result) }
        addUtilityHistory(messageDelta = if (heads) 1 else 0, type = HistoryEntryType.UTILITY, label = if (heads) "Heads" else "Tails")
    }

    fun toggleTimer() {
        if (utilitiesState.timerRunning) {
            stopTimer()
        } else {
            startTimer()
        }
    }

    fun resetTimer() {
        stopTimer()
        updateUtilities { it.copy(timerSeconds = 0) }
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        currentGameState?.let { redoStack.addLast(it) }
        if (redoStack.size > UNDO_LIMIT) {
            redoStack.removeFirst()
        }
        applyState(previous, pushToUndo = false)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        currentGameState?.let { undoStack.addLast(it) }
        if (undoStack.size > UNDO_LIMIT) {
            undoStack.removeFirst()
        }
        applyState(next, pushToUndo = false)
    }

    fun resetGameToSetup() {
        stopTimer()
        viewModelScope.launch { repository.clear() }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun startTimer() {
        if (timerJob != null) return
        updateUtilities { it.copy(timerRunning = true) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                updateUtilities { util -> util.copy(timerSeconds = util.timerSeconds + 1, timerRunning = true) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        updateUtilities { it.copy(timerRunning = false) }
    }

    private fun addUtilityHistory(messageDelta: Int, type: HistoryEntryType, label: String) {
        updateGameState { state ->
            val entry = createHistoryEntry(
                type = type,
                playerName = label,
                delta = messageDelta,
                counterLabel = label
            )
            state.copy(
                history = appendHistory(state.history, entry),
                lastModifiedEpochSeconds = Instant.now().epochSecond
            )
        }
    }

    private fun updateUtilities(transform: (UtilitiesUiState) -> UtilitiesUiState) {
        utilitiesState = transform(utilitiesState)
        currentGameState?.let { updateUiFromState(it) }
    }

    private fun updateGameState(transform: (com.cursor.mtgtracker.model.GameState) -> com.cursor.mtgtracker.model.GameState) {
        val current = currentGameState ?: return
        val updated = transform(current)
        applyState(updated, pushToUndo = true)
    }

    private fun applyState(newState: com.cursor.mtgtracker.model.GameState, pushToUndo: Boolean) {
        val previous = currentGameState
        if (pushToUndo && previous != null) {
            undoStack.addLast(previous)
            if (undoStack.size > UNDO_LIMIT) {
                undoStack.removeFirst()
            }
            redoStack.clear()
        }

        currentGameState = newState
        updateUiFromState(newState)

        viewModelScope.launch {
            repository.upsert(newState)
        }
    }

    private fun updateUiFromState(state: com.cursor.mtgtracker.model.GameState) {
        val tracker: TrackerUiState = state.toTrackerUiState(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            utilities = utilitiesState
        )

        val setupPlayers = ensureSetupPlayers(
            _uiState.value.setupState.players, MAX_PLAYERS
        ).map { player ->
            val statePlayer = state.players.find { it.id == player.id }
            if (statePlayer != null) player.copy(name = statePlayer.name) else player
        }

        _uiState.update { current ->
            current.copy(
                isLoading = false,
                isInTracker = true,
                trackerState = tracker,
                setupState = current.setupState.copy(
                    players = setupPlayers,
                    playerCount = state.players.size,
                    format = state.settings.format,
                    commanderEnabled = state.settings.commanderEnabled,
                    poisonEnabled = state.settings.poisonEnabled,
                    secondaryCounterLabel = state.settings.secondaryCounterLabel ?: ""
                )
            )
        }
    }

    private fun ensureSetupPlayers(players: List<SetupPlayer>, desiredSize: Int): List<SetupPlayer> {
        if (players.size >= desiredSize) return players
        val mutable = players.toMutableList()
        val startId = mutable.size
        repeat(desiredSize - mutable.size) { offset ->
            mutable.add(SetupPlayer(id = startId + offset, name = "Player ${startId + offset + 1}"))
        }
        return mutable
    }

    private fun appendHistory(
        existing: kotlinx.collections.immutable.PersistentList<HistoryEntry>,
        entry: HistoryEntry
    ): kotlinx.collections.immutable.PersistentList<HistoryEntry> {
        val updated = existing.add(entry)
        return if (updated.size > HISTORY_LIMIT) {
            updated.takeLast(HISTORY_LIMIT).toPersistentList()
        } else updated
    }

    private fun createHistoryEntry(
        type: HistoryEntryType,
        playerName: String,
        delta: Int,
        targetName: String? = null,
        counterLabel: String? = null
    ): HistoryEntry {
        val id = historyId.getAndIncrement()
        return HistoryEntry(
            id = id,
            timestampEpochSeconds = Instant.now().epochSecond,
            type = type,
            playerName = playerName,
            targetName = targetName,
            delta = delta,
            counterLabel = counterLabel
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        fun factory(repository: GameStateRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(repository) as T
                }
            }
    }
}
