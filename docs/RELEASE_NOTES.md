# NavaRide Release Notes

## v0.1.0-alpha (Phase 18 — Hardening)

### Features Implemented
- Phases 0-18 of the NavaRide implementation plan completed.
- Local music library with MediaStore scanning.
- Room-backed playlists, queue, and favorites.
- Media3/ExoPlayer background playback with MediaSession.
- Bluetooth capability detection (UI only; A2DP Sink requires OEM firmware).
- Equalizer with device capability detection.
- Steering wheel key mapping UI.
- Startup preferences and OEM ignition hook architecture.
- Driving UX screen with sleep timer.
- Bilingual (English/Persian/RTL) UI.
- R8 minification enabled in Release builds.

### Known Limitations (NOT VERIFIED ON HARDWARE)
- Bluetooth A2DP Sink: depends on Head Unit firmware; app shows Unsupported if unavailable.
- DSP/Equalizer: device-dependent; app detects capability at runtime.
- Steering wheel keys: OEM firmware must route key events to app.
- Crossfade: architectural scaffold in place; full AudioProcessor implementation pending hardware testing.
- OEM ignition: DefaultIgnitionStateProvider always returns UNKNOWN; requires OEM SDK.
- Auto Start on boot: restricted by Android; app respects platform limitations.
- Performance on target Head Unit: NOT BENCHMARKED — requires physical device.
- Online radio, mobile sync, and backup/restore: placeholders only.

### Build
- minSdk: 24, targetSdk: 37
- R8 minification: enabled in Release
- Kotlin: 2.2.10, AGP: 9.5.1, Compose BOM: 2026.02.01, Media3: 1.5.1
