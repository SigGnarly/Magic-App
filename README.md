# MTG Tracker

An Android application for tracking in-person Magic: The Gathering matches. The app focuses on fast life adjustments, support for Commander tables, and lightweight utilities tailored to kitchen-table play.

## Feature Highlights
- **Multi-player life tracking** for 2–4 players with quick ±1/±5 actions and undo/redo history.
- **Commander mode** with per-opponent commander damage tracking.
- **Auxiliary counters** for poison and a configurable secondary resource (Energy, Experience, etc.).
- **Action log** retaining the latest 20 adjustments with timestamps.
- **Utilities tray** with a coin flip, D20 roll, and turn timer (with pause/reset) plus persistent dice/coin results.
- **State persistence** through `DataStore` proto snapshots so the current game resumes after process death.

## Architecture Overview
- **UI**: Jetpack Compose + Material 3, single-activity navigation using `NavHost`.
- **State**: `GameViewModel` orchestrates game state, undo/redo stacks, and utility timers.
- **Persistence**: `DataStore` (Proto) via `GameStateProto` stored in `game_state.pb`.
- **Domain**: Immutable models in `model/` and reducer-style helpers in `domain/` to keep transformations pure.
- **Navigation**: Two top-level destinations – setup and tracker – managed by `MtgTrackerNavHost`.

## Project Layout
```
app/
  src/main/
    java/com/cursor/mtgtracker/
      MtgTrackerApp.kt          // Application + DataStore
      MainActivity.kt           // Activity + intent wiring
      ui/
        GameViewModel.kt        // State management + reducers
        navigation/             // Compose NavHost
        setup/                  // Setup screen UI
        tracker/                // Tracker screen UI components
        state/                  // UI-facing state models + mappers
        theme/                  // Compose theme definitions
      data/                     // DataStore repository abstractions
      datastore/                // Proto serializer + mappers
      domain/                   // Game state factory helpers
    proto/game_state.proto      // Proto definition for persistence
    res/                        // Strings, themes, icons
```

## Getting Started
1. **Install prerequisites**
   - Android Studio (Hedgehog or newer) or Android command line tools.
   - Android SDK 34 (compile/target) with build tools 34.0.0.
   - JDK 17+ (the project uses Kotlin JVM target 17).
2. **Configure the Android SDK path**
   - Create `local.properties` in the project root with `sdk.dir=/absolute/path/to/android-sdk`.
   - Alternatively export `ANDROID_HOME` / `ANDROID_SDK_ROOT` before building.
3. **Sync & build**
   ```bash
   ./gradlew clean build
   ```
4. **Run on device/emulator**
   ```bash
   ./gradlew :app:installDebug
   adb shell am start -n com.cursor.mtgtracker/.MainActivity
   ```

## Testing
- Unit tests are scaffolded via JUnit (see `GameViewModel` reducers for logical boundaries). Add tests under `app/src/test`.
- Instrumented Compose UI tests can live under `app/src/androidTest` leveraging `ComposeUiTest`. (Not yet implemented.)

## Notes & Future Enhancements
- Extend the history log to persist multiple game sessions and expose a share/export option.
- Add quick preset buttons for ±2 and custom amount entry modal.
- Introduce visual commander pairing layout for clearer interaction on four-player tables.
- Localize strings beyond English and improve accessibility semantics for screen readers.
