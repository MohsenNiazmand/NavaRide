# NavaRide Device Compatibility Matrix

> **Status Glossary:**
> - `Implemented (unit-tested)`: Code implemented and validated via automated unit tests.
> - `Implemented (NOT VERIFIED ON HARDWARE)`: Code implemented but not physically verified on targeted car hardware / Head Unit.
> - `Not implemented`: Feature or integration is not currently built.
> - `Unknown`: Behavior depends on target hardware/firmware and is unverified.

| Category | Requirement / Spec | Status | Notes |
|---|---|---|---|
| Android API | minSdk 24, targetSdk 37 | Implemented (unit-tested) | Tested via automated unit/Robolectric test suite. |
| Screen Orientation | Landscape default (Head Unit) | Implemented (NOT VERIFIED ON HARDWARE) | Layout uses NavigationRail and adaptive Compose containers. |
| Audio Formats | MP3, AAC, FLAC, WAV, OGG, OPUS | Implemented (NOT VERIFIED ON HARDWARE) | Relies on ExoPlayer Media3 format support. |
| Bluetooth | A2DP Sink (11), AVRCP Controller (12), HFP Client (16) | Implemented (NOT VERIFIED ON HARDWARE) | Supports AOSP A2DP Sink (`BluetoothMediaBrowserService` / `A2dpMediaBrowserService`) and optional OEM Bluetooth app handoff (`OemAudioSourceSwitcher`). |
| Audio Source Arbitration | Bidirectional Local ↔ Bluetooth arbitration (`PlaybackSourceCoordinator`) | Implemented (unit-tested) | Local play pauses Bluetooth (`pauseRemote()`); Bluetooth play pauses local (`pauseForSourceSwitch()`); prevents ExoPlayer auto-resume after focus loss. |
| Physical Keys | Steering wheel / media buttons via key mapping & active source routing | Implemented (unit-tested) | Routes `PLAY_PAUSE`, `NEXT`, `PREVIOUS` to Bluetooth remote when `activeSource == BLUETOOTH`, otherwise to local player (`KeyRoutingTest`). |
| Diagnostics & Logs | In-app App Logs & Diagnostics screen (`AppLogsScreen`, `BtLog`) | Implemented (unit-tested) | Ring buffer (500 entries) persisted to `filesDir/navaride_logs.txt` with one-tap Copy to Clipboard and Bluetooth/Audio snapshot capture. |
| Storage & USB | MediaStore batch scanning, Room persistence | Implemented (unit-tested) | Batch scanning with transaction safety, unit tested. USB/SAF tree scanning: Not implemented. |
| Equalizer | 10-band software EQ (31 Hz - 16 kHz, ±12 dB) inside the player pipeline | Implemented (NOT VERIFIED ON HARDWARE) | Filter math unit tested; audible result not yet checked on a device. Processes 16-bit PCM only. A preamp cut prevents clipping when bands are boosted. |
| BassBoost / LoudnessEnhancer / Crossfade / ReplayGain / Balance / Fader | — | Not implemented | Removed from UI. |
| Startup & Power Cycle | Auto Resume on vehicle power / cold start without full-screen loading (`ResumePolicy`, `PowerResumeReceiver`) | Implemented (unit-tested, NOT VERIFIED ON HARDWARE) | Fast cold start (no overlay when DB populated), throttled scans (MediaStore generation), safe auto-resume window (15/30/60m/unlimited) persisting user play intent, boot/power broadcast receiver. Auto-start on boot depends on OEM firmware auto-start whitelist. |
| Sleep Timer | 15/30/60 min | Implemented (NOT VERIFIED ON HARDWARE) | |
| Language / Theme | System/English/Persian, System/Dark/Light | Implemented (NOT VERIFIED ON HARDWARE) | |
| Tag Editor, M3U, Online services, Backup | — | Not implemented | |
| Artwork | Embedded / MediaStore thumbnails in lists and Now Playing | Implemented (NOT VERIFIED ON HARDWARE) | Falls back to a letter when no artwork exists. |
| Library tabs | Songs / Artists / Albums / Favorites with drill-down | Implemented (unit-tested) | Grouping logic unit tested. |
| Play order | Normal / Shuffle / Repeat one (single button) | Implemented (unit-tested) | |
| Queue screen | — | Removed | Queue is kept internally for Next/Previous and Resume. |
| Bluetooth state | Permission + enable prompts, live connection state | Implemented (NOT VERIFIED ON HARDWARE) | Reports connected A2DP device only; A2DP Sink support depends on firmware. |
| Visualizer | Spectrum bars behind Home, from the player audio pipeline (no microphone) | Implemented (NOT VERIFIED ON HARDWARE) | FFT unit tested; shown only for 16-bit PCM output. |
| UI redesign | Home, Library, Equalizer, Settings, Bluetooth, mini player | Implemented (NOT VERIFIED ON HARDWARE) | Layouts tuned for landscape head units; not yet checked on a physical display. |
