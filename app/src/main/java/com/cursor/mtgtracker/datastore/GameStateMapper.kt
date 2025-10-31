package com.cursor.mtgtracker.datastore

import com.cursor.mtgtracker.model.CounterState
import com.cursor.mtgtracker.model.GameFormat
import com.cursor.mtgtracker.model.GameSettings
import com.cursor.mtgtracker.model.GameState
import com.cursor.mtgtracker.model.HistoryEntry
import com.cursor.mtgtracker.model.HistoryEntryType
import com.cursor.mtgtracker.model.PlayerState
import kotlinx.collections.immutable.toPersistentList

private const val DEFAULT_LAST_MODIFIED = 0L

fun GameStateProto.toDomainOrNull(): GameState? {
    if (playersCount == 0) return null

    val settings = GameSettings(
        format = format.toDomainFormat(),
        commanderEnabled = commanderDamageEnabled,
        poisonEnabled = poisonEnabled,
        secondaryCounterLabel = secondaryCounterLabel.ifBlank { null }
    )

    val players = playersList.map { player ->
        PlayerState(
            id = player.id,
            name = player.name.ifBlank { "Player ${player.id + 1}" },
            life = player.life,
            poison = player.poison,
            secondaryCounter = if (player.hasSecondaryCounter()) {
                val counter = player.secondaryCounter
                CounterState(
                    label = counter.label.ifBlank { settings.secondaryCounterLabel ?: "Energy" },
                    value = counter.value
                )
            } else CounterState.empty(settings.secondaryCounterLabel),
            commanderDamage = player.commanderDamageList.associate { entry ->
                entry.playerId to entry.amount
            }
        )
    }.toPersistentList()

    val historyEntries = historyList.map { entry ->
        HistoryEntry(
            id = entry.id,
            timestampEpochSeconds = entry.timestampEpochSeconds,
            type = entry.type.toDomainHistoryType(),
            playerName = entry.playerName,
            targetName = entry.targetName.ifBlank { null },
            delta = entry.delta,
            counterLabel = entry.counterLabel.ifBlank { null }
        )
    }.toPersistentList()

    return GameState(
        players = players,
        history = historyEntries,
        settings = settings,
        lastModifiedEpochSeconds = if (lastModifiedEpochSeconds == 0L) DEFAULT_LAST_MODIFIED else lastModifiedEpochSeconds
    )
}

fun GameState.toProto(): GameStateProto = GameStateProto.newBuilder()
    .setFormat(settings.format.toProto())
    .addAllPlayers(players.map { it.toProto(settings.secondaryCounterLabel) })
    .setCommanderDamageEnabled(settings.commanderEnabled)
    .setPoisonEnabled(settings.poisonEnabled)
    .setSecondaryCounterLabel(settings.secondaryCounterLabel.orEmpty())
    .addAllHistory(history.map { it.toProto() })
    .setLastModifiedEpochSeconds(lastModifiedEpochSeconds)
    .build()

private fun PlayerState.toProto(defaultSecondaryLabel: String?): PlayerStateProto =
    PlayerStateProto.newBuilder()
        .setId(id)
        .setName(name)
        .setLife(life)
        .setPoison(poison)
        .setSecondaryCounter(
            CounterStateProto.newBuilder()
                .setLabel(secondaryCounter.label.ifBlank { defaultSecondaryLabel.orEmpty() })
                .setValue(secondaryCounter.value)
                .build()
        )
        .addAllCommanderDamage(
            commanderDamage.map { (playerId, amount) ->
                CommanderDamageEntryProto.newBuilder()
                    .setPlayerId(playerId)
                    .setAmount(amount)
                    .build()
            }
        )
        .build()

private fun HistoryEntry.toProto(): HistoryEntryProto =
    HistoryEntryProto.newBuilder()
        .setId(id)
        .setTimestampEpochSeconds(timestampEpochSeconds)
        .setType(type.toProto())
        .setPlayerName(playerName)
        .setTargetName(targetName.orEmpty())
        .setDelta(delta)
        .setCounterLabel(counterLabel.orEmpty())
        .build()

private fun GameFormatProto.toDomainFormat(): GameFormat = when (this) {
    GameFormatProto.GAME_FORMAT_COMMANDER -> GameFormat.COMMANDER
    GameFormatProto.GAME_FORMAT_TWO_HEADED_GIANT -> GameFormat.TWO_HEADED_GIANT
    else -> GameFormat.CLASSIC
}

private fun GameFormat.toProto(): GameFormatProto = when (this) {
    GameFormat.CLASSIC -> GameFormatProto.GAME_FORMAT_CLASSIC
    GameFormat.COMMANDER -> GameFormatProto.GAME_FORMAT_COMMANDER
    GameFormat.TWO_HEADED_GIANT -> GameFormatProto.GAME_FORMAT_TWO_HEADED_GIANT
}

private fun HistoryTypeProto.toDomainHistoryType(): HistoryEntryType = when (this) {
    HistoryTypeProto.HISTORY_TYPE_POISON -> HistoryEntryType.POISON
    HistoryTypeProto.HISTORY_TYPE_SECONDARY -> HistoryEntryType.SECONDARY
    HistoryTypeProto.HISTORY_TYPE_COMMANDER -> HistoryEntryType.COMMANDER
    HistoryTypeProto.HISTORY_TYPE_UTILITY -> HistoryEntryType.UTILITY
    else -> HistoryEntryType.LIFE
}

private fun HistoryEntryType.toProto(): HistoryTypeProto = when (this) {
    HistoryEntryType.LIFE -> HistoryTypeProto.HISTORY_TYPE_LIFE
    HistoryEntryType.POISON -> HistoryTypeProto.HISTORY_TYPE_POISON
    HistoryEntryType.SECONDARY -> HistoryTypeProto.HISTORY_TYPE_SECONDARY
    HistoryEntryType.COMMANDER -> HistoryTypeProto.HISTORY_TYPE_COMMANDER
    HistoryEntryType.UTILITY -> HistoryTypeProto.HISTORY_TYPE_UTILITY
}
