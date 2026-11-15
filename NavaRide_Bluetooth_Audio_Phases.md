# برنامه اصلاح پخش صدای بلوتوث (Host / A2DP Sink) و مدیریت تداخل منابع صوتی — NavaRide

> **مبنای کد:** `master` @ `e521e81` + تغییرات Commit‌نشده فعلی  
> **هدف:** مانیتور خودرو به‌عنوان گیرنده (A2DP Sink) صدای موبایل را روی بلندگوهای خودرو پخش کند و بین «موزیک موبایل (Bluetooth)» و «موزیک حافظه (Local)» همیشه فقط یکی فعال باشد.  
> **قوانین اجرایی:** مانند `NavaRide_Development_Phases.md` — هر فاز یک Commit مستقل، `./gradlew test assembleDebug` پاس شود، هیچ متن UI در Kotlin هاردکد نشود (EN + FA)، هر چیز تست‌نشده روی سخت‌افزار با برچسب `NOT VERIFIED ON HARDWARE` ثبت شود.

---

## 1. وضعیت فعلی (آنچه کد واقعاً انجام می‌دهد)

| بخش | وضعیت | فایل |
|---|---|---|
| جستجو / Pair / اتصال | کار می‌کند | `BluetoothAudioSourceAdapter.kt` |
| دکمه‌های Next/Previous از طریق AVRCP | کار می‌کند (یعنی `btMediaController` به یک MediaBrowserService بلوتوث وصل شده) | `skipNextRemote()` |
| Play/Pause روی NavaRide | `btMediaController.play()` را صدا می‌زند؛ اگر کنترلر نبود Media Key می‌فرستد | `playPauseRemote()`, `activateBluetoothAudio()` |
| توقف موزیک حافظه هنگام زدن دکمه‌های صفحه بلوتوث | **فقط** در UI (`onPauseLocalPlayback`) و فقط وقتی کاربر دکمه‌ی همین صفحه را بزند | `BluetoothScreen.kt` ← `MainNavigationRoot.kt:426` |
| توقف موزیک بلوتوث هنگام پخش از حافظه | **وجود ندارد** | — |
| واکنش به Play شدن از سمت موبایل (فشردن Play روی گوشی) | **وجود ندارد**؛ فقط `isPlaying` متادیتا به‌روز می‌شود | `ACTION_A2DP_SINK_PLAYING_STATE_CHANGED` |
| Audio Focus | `ExoPlayer` با `handleAudioFocus = true` در `PlaybackService.kt`؛ هیچ هماهنگی با بلوتوث نیست | `PlaybackService.kt:47` |

### 1.1 علت‌های محتمل مشکل (به ترتیب احتمال)

> [!IMPORTANT]
> بدون لاگ دستگاه واقعی نمی‌توان علت قطعی را اعلام کرد. این فهرست از روی کد و از روی نحوه‌ی کار پشته‌ی بلوتوث اندروید استخراج شده است؛ **فاز ۰ دقیقاً برای تأیید یا رد این فرضیه‌هاست.**

**علت A — لینک A2DP Sink واقعاً برقرار / مسیردهی نشده (محتمل‌ترین).**
- `A2DP_SINK (11)`، `AVRCP_CONTROLLER (12)` و `HEADSET_CLIENT (16)` پروفایل‌های **Hidden/System** هستند. متدهای `connect()` و `setConnectionPolicy()` آن‌ها نیاز به `BLUETOOTH_PRIVILEGED` (Signature) دارند و برای اپ عادی `SecurityException` می‌دهند. کد فعلی (`connectBondedDeviceProfiles`) همه‌ی این خطاها را با `catch (_: Throwable) {}` قورت می‌دهد، پس شکست دیده نمی‌شود.
- `enableSinkAudioRouting()` متد `setAudioTrackGain` را با Reflection صدا می‌زند که در AOSP وجود ندارد؛ بی‌اثر است.
- نتیجه: Skip/Next از طریق AVRCP کار می‌کند (کانال کنترل برقرار است) ولی **کانال صدا (AVDTP stream) راه نمی‌افتد یا به بلندگو مسیردهی نمی‌شود** → گوشی Play می‌کند، استریم شروع نمی‌شود، گوشی چند ثانیه بعد خودش Pause می‌شود.
- اگر مانیتور از نوع OEM (Syu / FYT / Hzbhd / Allwinner …) باشد، بلوتوث توسط MCU یا اپ OEM مدیریت می‌شود و صدا از **مسیر سخت‌افزاری جدا** عبور می‌کند؛ اپ ما فقط با AVRCP می‌تواند فرمان بدهد و تغییر «Source» صوتی باید توسط خود OEM انجام شود (فاز ۵).

**علت B — رقابت روی Audio Focus.**
- در پشته‌ی AOSP (`A2dpSinkStateMachine` / `A2dpSinkStreamHandler`) هنگام شروع استریم، `requestAudioFocus()` فراخوانی می‌شود؛ اگر Focus از دست برود، پشته **فرمان AVRCP Pause به گوشی می‌فرستد**.
- اگر پلیر محلی NavaRide در همان لحظه Play باشد (یا `autoResume` / `startInitialSession` / `restoreSession` آن را شروع کرده باشد)، Focus در اختیار ExoPlayer است و Sink آن را از دست می‌دهد → گوشی Pause می‌شود. نمونه‌ی همین سناریو در کد: `Media3PlaybackController.startInitialSession()`.
- برعکس: وقتی Sink Focus را می‌گیرد، ExoPlayer روی «از دست دادن موقت Focus» خودش Pause می‌شود و **پس از پایان آن، خودکار Resume می‌کند** → ممکن است موزیک محلی بدون دستور کاربر دوباره شروع شود.

**علت C — منطق تعارضی در `playPauseRemote()`.**
- وقتی `btMediaController.isPlaying` کهنه یا اشتباه باشد (Session پروکسی‌شده‌ی Legacy)، دکمه‌ی Play در عمل `pause()` می‌فرستد. همچنین هیچ تأییدی (Verify) بعد از ارسال فرمان وجود ندارد؛ شکست ساکت است.
- `isPhoneOrAudioDevice()` همیشه `true` برمی‌گرداند (شاخه‌ی `else -> true`) و تفکیک واقعی دستگاه‌ها را از بین می‌برد (کم‌اهمیت، ولی در فاز ۲ اصلاح می‌شود).

**علت D — نبود هماهنگ‌کننده‌ی مرکزی منبع صدا.** دو زیرسیستم (`Media3PlaybackController` و `SystemBluetoothAudioAdapter`) از هم بی‌خبرند؛ منطق «فقط یک منبع فعال» به‌صورت پراکنده در Composable ها نوشته شده است.

---

## 2. معماری هدف

```mermaid
flowchart LR
    UI[Library / NowPlaying / Bluetooth UI] -->|user intent| C
    KEYS[Steering keys / Media keys] -->|user intent| C
    BT[SystemBluetoothAudioAdapter] -->|remote playing events| C
    LP[Media3PlaybackController] -->|local playing events| C
    C[PlaybackSourceCoordinator] -->|pause / play| LP
    C -->|AVRCP pause / play| BT
    C --> S[(activeSource: NONE / LOCAL / BLUETOOTH)]
```

### 2.1 قوانین هماهنگ‌کننده (Source of Truth)

| # | رویداد | عمل |
|---|---|---|
| R1 | کاربر پخش محلی را شروع کند (کلیک آهنگ در Library، Play All، Shuffle All، Play در NowPlaying/MiniPlayer، کلید Play فرمان وقتی منبع LOCAL است) | اگر `activeSource == BLUETOOTH` یا BT در حال پخش است: `bt.pauseRemote()` → `activeSource = LOCAL` → سپس پخش محلی |
| R2 | کاربر در تب بلوتوث Play بزند | `local.pause()` (و رها شدن Focus) → `activeSource = BLUETOOTH` → فرمان AVRCP Play → منتظر تأیید (حداکثر ۳ ثانیه) |
| R3 | گوشی بدون دستور ما شروع به پخش کند (کاربر روی گوشی Play زده) و پخش محلی فعال است | `local.pause()` → `activeSource = BLUETOOTH` |
| R4 | پخش محلی بدون اقدام کاربر شروع شود (restore/autoResume) در حالی که BT در حال پخش است | **ممنوع**؛ فقط صف آماده شود، پخش نشود |
| R5 | دستگاه بلوتوث قطع شود و `activeSource == BLUETOOTH` | `activeSource = NONE`؛ پخش محلی خودکار شروع **نمی‌شود** |
| R6 | کلیدهای فرمان/Media Key | به `activeSource` مسیریابی شوند (BT ← AVRCP، LOCAL ← ExoPlayer) |
| R7 | Pause شدن پلیر محلی به‌خاطر Focus | هرگز Resume خودکار بدون دستور کاربر |
| R8 | جلوگیری از Ping-Pong | هر تغییر که خود هماهنگ‌کننده ایجاد کرده با `commandToken` و پنجره‌ی ۱٫۵ ثانیه‌ای نادیده گرفته شود |

---

## Phase 0 — تشخیص و لاگ‌گذاری (قبل از هر اصلاح)

**هدف:** تعیین قطعی اینکه مشکل از کدام علت (A/B/C/D) است و مانیتور کاربر در کدام کلاس سخت‌افزاری قرار دارد (AOSP Sink / OEM / بدون Sink).

### ۰.۱ لاگ ساختاریافته
- فایل جدید: `core/log/BtLog.kt` — wrapper روی `android.util.Log` با تگ ثابت `NavaBT` (فقط در Debug فعال).
- در `SystemBluetoothAudioAdapter` به‌جای `catch (_: Throwable) {}` در این نقاط **حتماً** لاگ بنویس (نام متد + `e.javaClass.simpleName` + پیام):
  - `connectBondedDeviceProfiles` (`setConnectionPolicy`, `connect`)
  - `enableSinkAudioRouting`
  - `bindAllProfiles` (کدام Profile ID پروکسی گرفت و کدام نه)
  - `tryConnectCandidate` (کدام `ComponentName` وصل شد)
- لاگ رویدادها: `ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED`، `ACTION_A2DP_SINK_PLAYING_STATE_CHANGED` (مقدار state)، `onIsPlayingChanged`/`onPlaybackStateChanged` کنترلر BT، و هر فرمان ارسالی (`play`, `pause`, `next`) به‌همراه نتیجه.
- در `Media3PlaybackController`: لاگ `onPlayWhenReadyChanged(reason)` تا `PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS` دیده شود.

### ۰.۲ وضعیت تشخیصی داخل برنامه
- به `BluetoothStatus` فیلدهای جدید اضافه شود: `a2dpSinkConnectionState: Int?`, `a2dpSinkStreaming: Boolean`, `avrcpConnected: Boolean`, `hfpClientConnected: Boolean`, `lastCommandResult: String?`.
- یک بخش «Diagnostics» (فقط Debug build یا بعد از ۵ بار لمس عنوان صفحه) در `BluetoothScreen` این مقادیر را نشان دهد. (متن‌ها در `strings.xml` هر دو زبان.)

### ۰.۳ دستورات ADB برای کاربر (روی مانیتور، هنگام اتصال گوشی و Play)
```bash
adb logcat -c
adb logcat -v time | grep -iE "NavaBT|a2dp|avrcp|AudioFocus|A2dpSink|BluetoothMedia"
adb shell dumpsys bluetooth_manager | grep -iE "a2dp|sink|avrcp|profile"
adb shell dumpsys audio | grep -iE "focus|a2dp|bluetooth"
adb shell dumpsys media_session | head -80
adb shell pm list packages | grep -iE "bluetooth|\.bt|btphone|syu|fyt|hzbhd|goodocom"
adb shell getprop | grep -iE "bluetooth|a2dp|sink|ro.product|ro.build.fingerprint"
```

### معیار پذیرش
- فایل لاگ/خروجی بالا نشان دهد: (۱) پروفایل ۱۱ پروکسی دارد یا نه، (۲) `connect()` با چه Exception ای رد شده، (۳) هنگام Pause شدن گوشی، چه کسی Focus را گرفته/از دست داده، (۴) کدام پکیج OEM بلوتوث وجود دارد.
- نتیجه در بخش `Architecture Decision Log` سند اصلی ثبت و مسیر فازهای ۱ تا ۵ مشخص شود.

---

## Phase 1 — `PlaybackSourceCoordinator` (قلب اصلاحات)

### ۱.۱ مدل
فایل جدید `domain/playback/PlaybackSourceCoordinator.kt`:
```kotlin
enum class ActiveAudioSource { NONE, LOCAL, BLUETOOTH }

interface PlaybackSourceCoordinator {
    val activeSource: StateFlow<ActiveAudioSource>
    fun onUserRequestsLocalPlayback()      // قبل از هر Play محلی
    fun onUserRequestsBluetoothPlayback()  // دکمه Play در تب بلوتوث
    fun onLocalPlayingChanged(isPlaying: Boolean, userInitiated: Boolean)
    fun onBluetoothPlayingChanged(isPlaying: Boolean)
    fun onBluetoothDisconnected()
}
```
پیاده‌سازی `DefaultPlaybackSourceCoordinator` در `playback/coordinator/` — وابستگی به دو **اینترفیس** کوچک (برای تست‌پذیری):
```kotlin
interface LocalPlaybackGate { val isPlaying: Boolean; fun pauseForSourceSwitch() }
interface BluetoothRemoteGate { val isRemotePlaying: Boolean; fun pauseRemote(); fun playRemote(): Boolean }
```

### ۱.۲ سیم‌کشی
- `AppContainer`: `val playbackSourceCoordinator by lazy { DefaultPlaybackSourceCoordinator(playbackController, bluetoothAudioAdapter, appScope) }`.
- `Media3PlaybackController` (فایل موجود): قبل از `play()` در `playPause()`, `play()`, `playTracks()`, `playFolder()` (هر نقطه‌ی شروع پخش کاربر) فراخوانی `coordinator.onUserRequestsLocalPlayback()` — **یک نقطه‌ی عبور واحد** `private fun startPlaybackAsUser()` ساخته شود تا جا نیفتد. برای جلوگیری از وابستگی دایره‌ای، Coordinator از طریق Setter/Lazy به کنترلر تزریق شود (یا Callback `onBeforeUserPlay: () -> Unit` در سازنده).
- `BluetoothScreen`: `onPauseLocalPlayback` حذف و جایگزین با `coordinator.onUserRequestsBluetoothPlayback()` فقط برای Play/Pause و Activate؛ دکمه‌های Next/Previous فقط فرمان می‌فرستند (بدون Pause محلی، چون در حالت BLUETOOTH پخش محلی از قبل متوقف است).

### ۱.۳ تست‌های واحد (`SourceCoordinatorTest.kt`) با Fake Gate ها
1. LOCAL playing + `onUserRequestsBluetoothPlayback` → local paused، active=BLUETOOTH.
2. BLUETOOTH playing + `onUserRequestsLocalPlayback` → `pauseRemote` فراخوانی، active=LOCAL.
3. BT شروع بیرونی (گوشی) هنگام LOCAL → local paused (R3).
4. شروع محلی غیرکاربر هنگام BT (R4) → رد می‌شود.
5. قطع BT هنگام BLUETOOTH → NONE و بدون Resume محلی.
6. ضد Ping-Pong: رویداد ناشی از فرمان خود Coordinator نباید تغییر دوباره بدهد.

### معیار پذیرش
- هیچ مسیر UI یا کلیدی مستقیماً `playbackController.play*` یا `adapter.playPauseRemote()` را بدون عبور از Coordinator صدا نمی‌زند (با `git grep` بررسی شود).

---

## Phase 2 — اصلاح مسیر پخش بلوتوث (`SystemBluetoothAudioAdapter`)

### ۲.۱ وضعیت دقیق به‌جای حدس
- افزودن `fun a2dpSinkState(device): Int` با `proxy.getConnectionState(device)` برای پروفایل 11، و ذخیره در `BluetoothStatus` (فاز ۰).
- متد `isRemotePlaying` ترکیبی: `btMediaController.isPlaying` **یا** آخرین `ACTION_A2DP_SINK_PLAYING_STATE_CHANGED`.

### ۲.۲ ارسال فرمان قابل اتکا
- `playRemote(): Boolean` (جایگزین `playPauseRemote` برای حالت Play):
  1. اگر `btMediaController != null` → `play()`؛ در غیر این صورت `dispatchMediaKey(KEYCODE_MEDIA_PLAY)` (Play صریح، نه Toggle).
  2. **Verify:** تا ۳ ثانیه منتظر `onIsPlayingChanged(true)` یا Playing-State برود. اگر نیامد، یک‌بار دیگر تلاش و سپس وضعیت `BluetoothPlayError.NO_STREAM` (کلید string) به UI داده شود.
- `pauseRemote()` جدا، با Pause صریح (نه Toggle).
- `togglePlayPause()` UI بر اساس `isRemotePlaying` ترکیبی تصمیم بگیرد و به `playRemote()/pauseRemote()` نگاشت شود.

### ۲.۳ حذف خطاهای ساکت و اتکای کاذب
- `enableSinkAudioRouting()` (Reflection ی `setAudioTrackGain`) حذف شود (بی‌اثر است)؛ جای آن لاگ+اخطار در Diagnostics.
- `connectBondedDeviceProfiles`: اگر `SecurityException` از `connect()` پروفایل 11/12/16 آمد، یک‌بار ثبت شود و **UI صادقانه** پیام «اتصال صدا باید توسط خود گوشی/سیستم مانیتور انجام شود؛ از گوشی روی نام مانیتور بزنید» نشان دهد (جلوگیری از وانمود به قابلیت — مطابق قوانین سند اصلی).
- `isPhoneOrAudioDevice` را واقعاً بر اساس `majorDeviceClass` اصلاح کن (حذف `else -> true`).

### ۲.۴ ابتدای اتصال گوشی (`ACL_CONNECTED`)
- پس از اتصال، `ensureBluetoothMediaControllerConnected()` همراه با Retry (۳ بار، فاصله‌ی ۲ ثانیه) چون سرویس MediaBrowser بلوتوث گاهی تاخیردار بالا می‌آید.

### معیار پذیرش
- در Diagnostics دیده شود پروفایل 11 وضعیت `CONNECTED` دارد و `PLAYING` شدن استریم هنگام Play گوشی ثبت می‌شود. اگر نه، پیام خطای مشخص (نه سکوت) نمایش داده شود.
- `NOT VERIFIED ON HARDWARE` تا تست روی مانیتور.

---

## Phase 3 — Audio Focus و رفتار ExoPlayer (رفع علت B)

### ۳.۱ جلوگیری از شروع خودکار محلی
- `Media3PlaybackController.startInitialSession()` / `tryRestore()` **فقط `prepare()`** می‌کنند و `play()` نمی‌زنند (طبق کد فعلی چنین است؛ با تست/بررسی تأیید شود). اگر `autoResume` بعداً `play()` می‌زند، حتماً قبلش `coordinator.activeSource != BLUETOOTH` چک شود (R4).

### ۳.۲ جلوگیری از Resume ناخواسته پس از Focus
- در `playerListener.onPlayWhenReadyChanged(playWhenReady, reason)`: اگر `reason == AUDIO_FOCUS_LOSS` و `activeSource == BLUETOOTH` (یا Coordinator در حال سوئیچ باشد)، `playWhenReady=false` صریح تثبیت شود تا ExoPlayer پس از بازگشت Focus دوباره Play نکند (R7).
- هنگام `pauseForSourceSwitch()`: `player.pause()` (که Focus را رها می‌کند) و `playWhenReady=false` — **نه** `stop()`، تا صف و موقعیت حفظ شود.

### ۳.۳ Audio Attributes
- نگه‌داشتن `USAGE_MEDIA` و `CONTENT_TYPE_MUSIC` (همان Sink از `STREAM_MUSIC` استفاده می‌کند)؛ تأیید در لاگ فاز ۰ که Focus Request بلوتوث با ExoPlayer تداخل نمی‌کند.

### ۳.۴ MediaSession محلی
- هنگام `activeSource == BLUETOOTH`، وضعیت Session محلی `Paused` باقی بماند تا Media Key های سیستم به Session محلی نرود (در Coordinator کلیدها مسیریابی می‌شوند — فاز ۴).

### معیار پذیرش
- سناریو: موزیک محلی در حال پخش → گوشی Play می‌زند → محلی Pause و **باقی می‌ماند**؛ بعد از Pause گوشی، محلی خودبه‌خود Play نمی‌شود.

---

## Phase 4 — مسیریابی کلیدها و جهت معکوس (محلی → توقف بلوتوث)

### ۴.۱ جهت معکوس (خواسته‌ی اصلی)
- هر Play محلی از Library/Folders/Shuffle All/MiniPlayer/NowPlaying/کلید فرمان ← `onUserRequestsLocalPlayback()` ← اگر BT در حال پخش: `pauseRemote()` (AVRCP Pause صریح) و `activeSource=LOCAL`.
- نکته: پس از ارسال Pause به گوشی، ۳۰۰ms مکث کوتاه (یا انتظار برای `isRemotePlaying=false` با Timeout ۱٫۵ ثانیه) و سپس `player.play()` تا Focus Sink و ExoPlayer همزمان رقابت نکنند.

### ۴.۲ جهت اصلی
- تب بلوتوث Play → `local.pause()` سپس `playRemote()` (R2) — صراحتاً به ترتیب.

### ۴.۳ کلیدهای فرمان و Media Key
- `vehicle/keys/VehicleInputAdapter` (و `MainActivity.dispatchKeyEvent`): Next/Prev/PlayPause بر اساس `activeSource` به Coordinator → مقصد درست (BT: `skipNextRemote/skipPreviousRemote/playRemote/pauseRemote`؛ LOCAL: کنترلر محلی). در حالت NONE → رفتار فعلی (محلی).

### ۴.۴ نمایش وضعیت در UI
- `MiniPlayer` و NowPlaying وقتی `activeSource == BLUETOOTH`: یک نشان کوچک «پخش از بلوتوث: <نام گوشی>» (رشته‌ی جدید) و دکمه‌های Play/Next/Prev به BT وصل شوند؛ متادیتای BT (`mediaMetadata`) نمایش داده شود.

### تست‌ها
- `KeyRoutingTest.kt` (Fake): در هر `activeSource` فرمان به مقصد صحیح می‌رود.
- تست Integration سبک: Coordinator + Fake Gate ها برای سناریوی کامل رفت‌وبرگشت (Local → BT → Local) با شمارش دقیق فرمان‌ها.

---

## Phase 5 — پشتیبانی مانیتورهای OEM (در صورت تشخیص کلاس B در فاز ۰)

> فقط اگر لاگ فاز ۰ نشان دهد بلوتوث مانیتور توسط اپ/سرویس OEM مدیریت می‌شود. بدون Hidden API و بدون Reflection روی APIهای مخفی.

- اینترفیس جدید `media/bluetooth/OemAudioSourceSwitcher`:
  ```kotlin
  interface OemAudioSourceSwitcher {
      fun isAvailable(): Boolean
      fun switchToBluetoothSource(): Boolean   // Intent/Broadcast مستند شده سازنده
      fun switchToLocalSource(): Boolean
  }
  ```
- پیاده‌سازی اولیه: `IntentBasedOemSwitcher` که فقط Intentهای **عمومی/مستند** (مثلاً باز کردن اپ بلوتوث OEM از `OEM_BT_PACKAGES` که الان `openOemBluetoothApp()` دارد) را اجرا می‌کند و در Settings به کاربر اجازه می‌دهد Package/Action را وارد کند.
- Coordinator پیش از R2 `switchToBluetoothSource()` و پیش از R1 `switchToLocalSource()` را (اگر موجود بود) صدا می‌زند.
- اگر هیچ‌کدام در دسترس نبود: وضعیت `Unsupported` صادقانه در UI (مطابق سند اصلی) — بدون وانمود.

### معیار پذیرش
- روی مانیتور OEM: با `Intent` مستند، Source عوض می‌شود **یا** پیام واضح «این مانیتور نیاز به اپ بلوتوث سازنده دارد» + دکمه‌ی «باز کردن اپ بلوتوث سیستم».

---

## Phase 6 — Localization، تست نهایی و مستندات

- همه‌ی رشته‌های جدید (`bluetooth_playing_from`, `bluetooth_error_no_stream`, `bluetooth_connect_from_phone_hint`, `bluetooth_diag_*`, `source_switch_*` …) در `values/strings.xml` و `values-fa/strings.xml` با کلید یکسان.
- `./gradlew test assembleDebug` پاس شود. کلاس‌های تست جدید: `SourceCoordinatorTest`, `KeyRoutingTest`, `BluetoothPlayVerifyTest` (Verify/Timeout با زمان مجازی `kotlinx-coroutines-test`).
- به‌روزرسانی `docs/RELEASE_NOTES.md` و `docs/DEVICE_COMPATIBILITY.md` (کلاس‌های مانیتور: AOSP Sink / OEM / Unsupported).
- Commit Message پیشنهادی هر فاز:
  - P0: `chore: add bluetooth diagnostics logging and status fields`
  - P1: `feat: add playback source coordinator to arbitrate local and bluetooth audio`
  - P2: `fix: make bluetooth play/pause explicit with verification and honest errors`
  - P3: `fix: stop local player auto-resuming after audio focus changes`
  - P4: `feat: route keys by active source and pause bluetooth when local playback starts`
  - P5: `feat: optional OEM audio source switcher`
  - P6: `docs: bluetooth audio compatibility and release notes`

---

## 3. سناریوهای پذیرش نهایی (روی مانیتور واقعی — `NOT VERIFIED ON HARDWARE` تا اجرا)

| # | سناریو | نتیجه‌ی مورد انتظار |
|---|---|---|
| 1 | گوشی وصل است، روی گوشی Play می‌زنم | صدا از بلندگوی خودرو؛ گوشی Pause نمی‌شود |
| 2 | موزیک محلی در حال پخش؛ روی گوشی Play می‌زنم | محلی Pause می‌شود، بلوتوث پخش می‌شود |
| 3 | بلوتوث در حال پخش؛ در Library آهنگ حافظه را انتخاب می‌کنم | بلوتوث Pause (روی گوشی هم Pause دیده شود)، محلی Play |
| 4 | در تب بلوتوث Play می‌زنم هنگامی‌که محلی پخش است | محلی Pause، بلوتوث Play |
| 5 | Pause گوشی پس از سناریو ۲ | محلی خودبه‌خود Play نمی‌شود |
| 6 | قطع بلوتوث هنگام پخش BT | سکوت؛ پخش محلی بدون دستور شروع نمی‌شود |
| 7 | کلید Next فرمان در حالت BT | آهنگ بعدی گوشی؛ در حالت LOCAL آهنگ بعدی محلی |
| 8 | شروع برنامه با `autoResume` در حالی که BT پخش می‌کند | پخش BT قطع نمی‌شود |

---

## 4. وضعیت اجرای فازها (Implementation Status)

| فاز | وضعیت | تست‌های واحد مرتبط | وضعیت تست سخت‌افزار |
|---|---|---|---|
| Phase 0 — ابزار تشخیص، لاگ و صفحه لاگ در تنظیمات | Implemented | `BtLogBufferTest` | `NOT VERIFIED ON HARDWARE` |
| Phase 1 — `PlaybackSourceCoordinator` | Implemented | `SourceCoordinatorTest` | `NOT VERIFIED ON HARDWARE` |
| Phase 2 — اصلاح مسیر پخش بلوتوث و Verify | Implemented | `BluetoothPlayVerifyTest` | `NOT VERIFIED ON HARDWARE` |
| Phase 3 — Audio Focus و مهار Auto-Resume محلی | Implemented | `SourceCoordinatorTest` (R4/R7) | `NOT VERIFIED ON HARDWARE` |
| Phase 4 — مسیریابی کلیدها و جهت معکوس (محلی ↔ بلوتوث) | Implemented | `KeyRoutingTest` | `NOT VERIFIED ON HARDWARE` |
| Phase 5 — `OemAudioSourceSwitcher` | Implemented | Build & unit suite | `NOT VERIFIED ON HARDWARE` |
| Phase 6 — Localization، تست نهایی و مستندات | Implemented | `./gradlew testDebugUnitTest assembleDebug` | `NOT VERIFIED ON HARDWARE` |


---

## 4. ریسک‌ها و محدودیت‌های شناخته‌شده

- **API مخفی:** اپ عادی نمی‌تواند اتصال A2DP Sink را خودش برقرار یا مسیردهی کند؛ این وظیفه‌ی سیستم/گوشی است. راه‌حل این برنامه: تشخیص صادقانه + هماهنگی صحیح منابع، نه دور زدن مجوزها.
- **رفتار وابسته به فریم‌ور:** تأیید نهایی تنها روی مانیتور واقعی ممکن است.
- **Toggle ناخواسته:** استفاده از Media Key عمومی `PLAY_PAUSE` ممنوع شود؛ فقط `PLAY`/`PAUSE` صریح.

