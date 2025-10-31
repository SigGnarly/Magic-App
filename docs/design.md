## Magic: The Gathering Tracker – Design Notes

### Objectives
1. Provide fast, tactile tracking for in-person Magic: The Gathering games.
2. Support common formats (Standard/Modern, Commander) without overwhelming casual players.
3. Keep the UI legible on the table and resilient to device rotations or accidental taps.

### Core Use Cases
- Adjust life totals for up to four players with undo/redo.
- Track auxiliary counters (poison, energy, experience, storm) per player.
- Commander support: per-opponent commander damage when enabled.
- Log recent actions so players can verify state changes.
- Quick utilities: coin flip, d20 roll, turn timer.

### Feature Scope (v1)
- Game lobby with configurable player count (2–4) and format presets (20, 30, 40 life).
- Main tracker screen with per-player panels:
  - Large life total display and +/- buttons (1, 5, custom via keypad modal).
  - Poison counter toggle/adjustment.
  - Secondary counter slot (configurable label).
- Floating utilities tray (dice, coin, reset, history).
- History panel storing the last ~20 events with timestamps.
- Game reset + optional snapshot save.

### Out of Scope (v1)
- Online sync or remote play.
- Account system or deck management.
- Judge-oriented penalty tracking.

### Architecture Overview
- **UI Toolkit**: Jetpack Compose, Material 3.
- **State Management**: `GameViewModel` exposes `StateFlow<GameUiState>` consumed by composables. Internal reducer applies `GameAction` events.
- **Persistence**: Store the latest `GameState` in `DataStore` (Proto) for process death recovery. History limited to current match.
- **Navigation**: `NavHost` with two destinations – `SetupScreen`, `TrackerScreen`.
- **Dependency Injection**: Simple `ViewModelProvider` + manual constructor wiring (no DI framework v1).

### Data Model Sketch
```kotlin
data class PlayerState(
    val id: Int,
    val name: String,
    val life: Int,
    val poison: Int,
    val secondaryCounter: CounterState?,
    val commanderDamage: List<CommanderDamageEntry>
)

data class GameState(
    val format: GameFormat,
    val players: List<PlayerState>,
    val history: List<GameLogEntry>,
    val utilities: UtilitiesState
)
```

### UI Composition
- `TrackerScreen(GameUiState, onAction)` organizes:
  - `PlayerGrid` → `PlayerCard` per player.
  - `UtilitiesBar` for quick tools.
  - `HistoryDrawer` accessible via swipe/toolbar action.
- `SetupScreen` collects player count, names, format, secondary counter type.

### Theming & Accessibility
- Dark theme by default with high-contrast color palette.
- Typography scaled for tabletop readability (min 24sp for life totals).
- Haptics on critical adjustments (life decrement/increment, reset confirmations).

### Testing Strategy
- Unit tests for reducers (`GameReducerTest`).
- Snapshot tests for `PlayerCard` layout (Compose testing).
- Instrumented tests for life adjustment flows (future work if time permits).

### Milestones
1. Scaffold project + Compose navigation shell.
2. Implement state models + reducer.
3. Build tracker UI components.
4. Wire history + utilities.
5. Add persistence + theming touches.
6. Polish + README.
