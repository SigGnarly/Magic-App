package com.cursor.mtgtracker

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import com.cursor.mtgtracker.data.DataStoreGameStateRepository
import com.cursor.mtgtracker.data.GameStateRepository
import com.cursor.mtgtracker.datastore.GameStateProto
import com.cursor.mtgtracker.datastore.GameStateSerializer
import kotlinx.coroutines.Dispatchers

class MtgTrackerApp : Application() {

    val gameStateRepository: GameStateRepository by lazy {
        DataStoreGameStateRepository(
            store = applicationContext.gameStateStore,
            dispatcher = Dispatchers.IO
        )
    }
}

val Context.gameStateStore: DataStore<GameStateProto> by dataStore(
    fileName = "game_state.pb",
    serializer = GameStateSerializer
)
