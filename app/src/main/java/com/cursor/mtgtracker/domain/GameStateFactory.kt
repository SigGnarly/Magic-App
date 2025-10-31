package com.cursor.mtgtracker.domain

import com.cursor.mtgtracker.model.CounterState
import com.cursor.mtgtracker.model.GameSettings
import com.cursor.mtgtracker.model.GameState
import com.cursor.mtgtracker.model.PlayerState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

object GameStateFactory {

    fun create(settings: GameSettings, playerNames: List<String>, epochSeconds: Long): GameState {
        val players = playerNames.mapIndexed { index, name ->
            PlayerState(
                id = index,
                name = name.ifBlank { "Player ${index + 1}" },
                life = settings.startingLife,
                poison = 0,
                secondaryCounter = CounterState.empty(settings.secondaryCounterLabel),
                commanderDamage = emptyMap()
            )
        }.toPersistentList()

        return GameState(
            players = players,
            history = persistentListOf(),
            settings = settings,
            lastModifiedEpochSeconds = epochSeconds
        )
    }
}
