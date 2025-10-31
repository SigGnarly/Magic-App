package com.cursor.mtgtracker.data

import com.cursor.mtgtracker.model.GameState
import kotlinx.coroutines.flow.Flow

interface GameStateRepository {
    val gameState: Flow<GameState?>

    suspend fun upsert(state: GameState)

    suspend fun clear()
}
