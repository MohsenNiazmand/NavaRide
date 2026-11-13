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
| Bluetooth | A2DP Sink, AVRCP Media Controls | Implemented (NOT VERIFIED ON HARDWARE) | Runtime permission flow implemented; hardware routing depends on OEM firmware. |
| Physical Keys | Steering wheel / media buttons via key mapping | Implemented (unit-tested) | VehicleInputAdapter mapping unit tested; key propagation depends on OS dispatch. |
| Storage & USB | MediaStore batch scanning, Room persistence | Implemented (unit-tested) | Batch scanning with transaction safety and Room migration (3->4) unit tested. |
| Equalizer & DSP | 5-band Equalizer, BassBoost, LoudnessEnhancer | Implemented (NOT VERIFIED ON HARDWARE) | Capability detection implemented; effect binding depends on device audio session support. |
