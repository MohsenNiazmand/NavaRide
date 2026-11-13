# NavaRide Release Notes

## v0.1.0-alpha (Phase 31 — Hotfix: Database Integrity, Scan Pipeline & Docs Truth)

### Features & Fixes Implemented
- Room database schema export enabled (`exportSchema = true`, schema location saved).
- Room database upgraded to version 4 with strict `MIGRATION_3_4` resolving duplicates prior to adding unique index `(sourceId, contentUri)`.
- Removed `fallbackToDestructiveMigration()` in favor of explicit version migrations.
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
