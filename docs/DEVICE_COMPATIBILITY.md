# NavaRide Device Compatibility Matrix

| Category | Requirement / Spec | Status | Notes |
|---|---|---|---|
| Android API | minSdk 24, targetSdk 37 | Verified | Optimized for modern Android and Android Auto / Automotive OS |
| Screen Orientation | Landscape default (Head Unit) | Verified | Adaptive layout with Navigation Rail and split screen |
| Audio Formats | MP3, AAC, FLAC, WAV, OGG, OPUS | Verified | Via ExoPlayer Media3 |
| Bluetooth | A2DP Sink, AVRCP Media Controls | Supported | Runtime permission flow (`BLUETOOTH_CONNECT`) |
| Physical Keys | Steering wheel / media buttons via `dispatchKeyEvent` | Supported | Configurable via Vehicle Keys settings |
| Storage & USB | MediaStore, SAF (`OpenDocumentTree`), removable USB volumes | Supported | Non-destructive library persistence and scanning |
| Equalizer & DSP | 5-band Equalizer, BassBoost, LoudnessEnhancer | Supported | Bound to active audio session ID |
