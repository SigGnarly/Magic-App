package com.cursor.mtgtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cursor.mtgtracker.ui.GameViewModel
import com.cursor.mtgtracker.ui.navigation.MtgTrackerNavHost
import com.cursor.mtgtracker.ui.theme.MtgTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val app = application as MtgTrackerApp
            val viewModel: GameViewModel = viewModel(factory = GameViewModel.factory(app.gameStateRepository))
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MtgTrackerTheme {
                MtgTrackerNavHost(
                    uiState = uiState,
                    onIntent = { intent ->
                        when (intent) {
                            is MtgTrackerNavIntent.SetupIntent.SetPlayerCount -> viewModel.setPlayerCount(intent.count)
                            is MtgTrackerNavIntent.SetupIntent.UpdatePlayerName -> viewModel.updatePlayerName(intent.id, intent.name)
                            is MtgTrackerNavIntent.SetupIntent.SetFormat -> viewModel.setFormat(intent.format)
                            is MtgTrackerNavIntent.SetupIntent.ToggleCommander -> viewModel.toggleCommander(intent.enabled)
                            is MtgTrackerNavIntent.SetupIntent.TogglePoison -> viewModel.togglePoison(intent.enabled)
                            is MtgTrackerNavIntent.SetupIntent.UpdateSecondaryLabel -> viewModel.updateSecondaryLabel(intent.label)
                            MtgTrackerNavIntent.SetupIntent.StartGame -> viewModel.startGame()
                            MtgTrackerNavIntent.SetupIntent.ResetToSetup -> viewModel.resetGameToSetup()
                            is MtgTrackerNavIntent.TrackerIntent.AdjustLife -> viewModel.applyLifeDelta(intent.playerId, intent.delta)
                            is MtgTrackerNavIntent.TrackerIntent.AdjustPoison -> viewModel.applyPoisonDelta(intent.playerId, intent.delta)
                            is MtgTrackerNavIntent.TrackerIntent.AdjustSecondary -> viewModel.applySecondaryDelta(intent.playerId, intent.delta)
                            is MtgTrackerNavIntent.TrackerIntent.RecordCommanderDamage -> viewModel.recordCommanderDamage(intent.attackerId, intent.targetId, intent.delta)
                            MtgTrackerNavIntent.TrackerIntent.RollD20 -> viewModel.rollD20()
                            MtgTrackerNavIntent.TrackerIntent.FlipCoin -> viewModel.flipCoin()
                            MtgTrackerNavIntent.TrackerIntent.ToggleTimer -> viewModel.toggleTimer()
                            MtgTrackerNavIntent.TrackerIntent.ResetTimer -> viewModel.resetTimer()
                            MtgTrackerNavIntent.TrackerIntent.Undo -> viewModel.undo()
                            MtgTrackerNavIntent.TrackerIntent.Redo -> viewModel.redo()
                            MtgTrackerNavIntent.TrackerIntent.ResetGame -> viewModel.resetGameToSetup()
                        }
                    }
                )
            }
        }
    }
}

sealed interface MtgTrackerNavIntent {
    sealed interface SetupIntent : MtgTrackerNavIntent {
        data class SetPlayerCount(val count: Int) : SetupIntent
        data class UpdatePlayerName(val id: Int, val name: String) : SetupIntent
        data class SetFormat(val format: com.cursor.mtgtracker.model.GameFormat) : SetupIntent
        data class ToggleCommander(val enabled: Boolean) : SetupIntent
        data class TogglePoison(val enabled: Boolean) : SetupIntent
        data class UpdateSecondaryLabel(val label: String) : SetupIntent
        data object StartGame : SetupIntent
        data object ResetToSetup : SetupIntent
    }

    sealed interface TrackerIntent : MtgTrackerNavIntent {
        data class AdjustLife(val playerId: Int, val delta: Int) : TrackerIntent
        data class AdjustPoison(val playerId: Int, val delta: Int) : TrackerIntent
        data class AdjustSecondary(val playerId: Int, val delta: Int) : TrackerIntent
        data class RecordCommanderDamage(val attackerId: Int, val targetId: Int, val delta: Int) : TrackerIntent
        data object RollD20 : TrackerIntent
        data object FlipCoin : TrackerIntent
        data object ToggleTimer : TrackerIntent
        data object ResetTimer : TrackerIntent
        data object Undo : TrackerIntent
        data object Redo : TrackerIntent
        data object ResetGame : TrackerIntent
    }
}
