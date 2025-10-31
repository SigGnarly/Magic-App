package com.cursor.mtgtracker.ui.state

import com.cursor.mtgtracker.model.GameState
fun GameState.toTrackerUiState(
    canUndo: Boolean,
    canRedo: Boolean,
    utilities: UtilitiesUiState
): TrackerUiState {
    val playerUiStates = players.map { player ->
        PlayerUiState(
            id = player.id,
            name = player.name,
            life = player.life,
            poison = player.poison,
            secondaryLabel = player.secondaryCounter.label,
            secondaryValue = player.secondaryCounter.value,
            commanderDamage = if (settings.commanderEnabled) {
                players.filter { it.id != player.id }.map { target ->
                    CommanderDamageUiState(
                        targetId = target.id,
                        targetName = target.name,
                        amount = player.commanderDamage[target.id] ?: 0
                    )
                }
            } else emptyList()
        )
    }

    val historyUi = history.map { entry ->
        HistoryUiItem(
            id = entry.id,
            type = entry.type,
            playerName = entry.playerName,
            targetName = entry.targetName,
            delta = entry.delta,
            counterLabel = entry.counterLabel,
            timestampEpochSeconds = entry.timestampEpochSeconds
        )
    }

    val title = buildString {
        append(settings.format.displayName)
        append(" • ")
        append(players.size)
        append(" players")
    }

    return TrackerUiState(
        title = title,
        players = playerUiStates,
        history = historyUi,
        poisonEnabled = settings.poisonEnabled,
        commanderEnabled = settings.commanderEnabled,
        canUndo = canUndo,
        canRedo = canRedo,
        utilities = utilities
    )
}
