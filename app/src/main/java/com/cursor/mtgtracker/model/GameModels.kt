package com.cursor.mtgtracker.model

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

enum class GameFormat(val displayName: String, val defaultLife: Int) {
    CLASSIC("Classic", 20),
    COMMANDER("Commander", 40),
    TWO_HEADED_GIANT("Two-Headed Giant", 30);

    companion object {
        fun fromPlayers(players: Int): GameFormat = when (players) {
            2 -> CLASSIC
            4 -> COMMANDER
            else -> CLASSIC
        }
    }
}

data class GameSettings(
    val format: GameFormat,
    val commanderEnabled: Boolean,
    val poisonEnabled: Boolean,
    val secondaryCounterLabel: String?
) {
    val startingLife: Int get() = format.defaultLife
}

data class CounterState(
    val label: String,
    val value: Int
) {
    companion object {
        fun empty(label: String?) = CounterState(label ?: "Energy", 0)
    }
}

data class PlayerState(
    val id: Int,
    val name: String,
    val life: Int,
    val poison: Int,
    val secondaryCounter: CounterState,
    val commanderDamage: Map<Int, Int>
)

enum class HistoryEntryType { LIFE, POISON, SECONDARY, COMMANDER, UTILITY }

data class HistoryEntry(
    val id: Long,
    val timestampEpochSeconds: Long,
    val type: HistoryEntryType,
    val playerName: String,
    val targetName: String? = null,
    val delta: Int = 0,
    val counterLabel: String? = null
)

data class GameState(
    val players: PersistentList<PlayerState> = persistentListOf(),
    val history: PersistentList<HistoryEntry> = persistentListOf(),
    val settings: GameSettings,
    val lastModifiedEpochSeconds: Long
)
