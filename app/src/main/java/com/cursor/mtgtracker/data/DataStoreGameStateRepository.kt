package com.cursor.mtgtracker.data

import androidx.datastore.core.DataStore
import com.cursor.mtgtracker.datastore.GameStateProto
import com.cursor.mtgtracker.datastore.GameStateSerializer
import com.cursor.mtgtracker.datastore.toDomainOrNull
import com.cursor.mtgtracker.datastore.toProto
import com.cursor.mtgtracker.model.GameState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.datastore.core.updateData

class DataStoreGameStateRepository(
    private val store: DataStore<GameStateProto>,
    private val dispatcher: CoroutineDispatcher
) : GameStateRepository {

    override val gameState: Flow<GameState?> = store.data.map { proto ->
        proto.toDomainOrNull()
    }

    override suspend fun upsert(state: GameState) {
        withContext(dispatcher) {
            store.updateData { state.toProto() }
        }
    }

    override suspend fun clear() {
        withContext(dispatcher) {
            store.updateData { GameStateSerializer.defaultValue }
        }
    }
}
