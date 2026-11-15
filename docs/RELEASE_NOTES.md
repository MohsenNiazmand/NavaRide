# NavaRide Release Notes

## v0.2.0 — Bluetooth Audio Receiver Arbitration, Explicit AVRCP Controls & Diagnostics

### Features & Fixes Implemented
- **Bidirectional Audio Source Arbitration (`PlaybackSourceCoordinator`)**:
  - Starting local playback from Library, Folders, Shuffle All, MiniPlayer, NowPlaying, or steering wheel keys automatically pauses active phone Bluetooth playback (`pauseRemote()`) and switches `activeSource` to `LOCAL`.
  - Starting Bluetooth playback (from the head unit UI or initiated externally on the connected phone) automatically pauses local storage playback (`pauseForSourceSwitch()`) and switches `activeSource` to `BLUETOOTH`.
  - Anti-ping-pong suppression window prevents delayed AVRCP/A2DP state broadcasts from re-triggering source switches.
- **Explicit Bluetooth Play/Pause & Stream Verification (`BluetoothPlayVerifier`)**:
  - Replaced toggle `KEYCODE_MEDIA_PLAY_PAUSE` fallback with explicit `playRemote()` (`KEYCODE_MEDIA_PLAY`) and `pauseRemote()` (`KEYCODE_MEDIA_PAUSE`).
  - Added 3-second stream verification with single retry and honest localized error hints (`NO_STREAM`, `PRIVILEGED_CONNECT_REJECTED`).
  - Added 3x delayed retry on `ACL_CONNECTED` when binding to system Bluetooth `MediaBrowserService`.
- **Audio Focus Auto-Resume Suppression**:
  - Pinned `playWhenReady = false` on `AUDIO_FOCUS_LOSS` and blocked non-user local auto-resume while `activeSource == BLUETOOTH`, preventing ExoPlayer from stealing audio focus back from A2DP Sink.
- **Active-Source Key Routing & UI Indicators**:
  - Steering wheel keys (`PLAY_PAUSE`, `NEXT`, `PREVIOUS`), `MiniPlayer`, and `NowPlayingScreen` automatically control and display Bluetooth metadata when `activeSource == BLUETOOTH`.
- **OEM Head Unit Audio Switcher (`OemAudioSourceSwitcher`)**:
  - Added public Intent-based switcher for proprietary head units (FYT/SYU, Topway, TS10, Autochips, etc.) without hidden API reflection.
- **In-App Logs & Diagnostics (`AppLogsScreen`, `BtLog`)**:
  - Added `App Logs & Diagnostics` in Settings with persistent file logging (`filesDir/navaride_logs.txt`), live status snapshot capture, and one-tap Copy to Clipboard.

---

## v0.1.0-alpha (Phase 31 — Hotfix: Database Integrity, Scan Pipeline & Docs Truth)

### Features & Fixes Implemented
- Room database schema export enabled (`exportSchema = true`, schema location saved).
- Room database schema updated with unique index on `(sourceId, contentUri)`.
- `MediaStoreScanner` refactored to perform batch sync inside `database.withTransaction`:
  - Incremental chunked inserts (`insertTracksIgnore`), updates (`updateTracks`), and deletes (`deleteTracksByUris`).
  - Purging orphaned playlist track references during scan cleanup.
  - Periodic cancellation checks (`ensureActive()`) for safe partial scans.
- Activity coroutine scope cleanup: Scanner uses `lifecycleScope` / `AppContainer` coroutines instead of unmanaged `CoroutineScope(Dispatchers.IO)`.
- Error code mapping in `ScanProgress` (`ScanErrorCode`) with localized bilingual error displays.
- Permission UX updated: `PermissionState` (`GRANTED`, `DENIED`, `PERMANENTLY_DENIED`) with rationale banner and auto-scan on `onResume` if granted in Settings.
- Rescan button and scan progress bar integrated into `LibraryScreen`.
- `.kotlin/` added to `.gitignore`.

### Known Limitations (NOT VERIFIED ON HARDWARE)
- Bluetooth A2DP Sink: depends on Head Unit firmware; app shows Unsupported if unavailable.
- DSP/Equalizer: device-dependent; app detects capability at runtime.
- Steering wheel keys: OEM firmware must route key events to app.
- Performance on target Head Unit: NOT BENCHMARKED — requires physical device.
- Online radio, mobile sync, and backup/restore: placeholders/deferred.

### Build Configuration
- minSdk: 24, targetSdk: 37
- Kotlin: 2.2.10, AGP: 9.5.1, Compose BOM: 2026.02.01, Media3: 1.5.1, Room: 2.7.0
