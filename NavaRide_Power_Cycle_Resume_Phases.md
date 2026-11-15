# NavaRide — بهبود رفتار «خاموش/روشن شدن خودرو» (Cold Start و Resume)

> وضعیت: **پیاده‌سازی کامل شد (فازهای A تا E انجام شدند)**. هر مورد سخت‌افزاری تا تست روی مانیتور واقعی `NOT VERIFIED ON HARDWARE` است.

## 1. مسئله

| سناریو | رفتار فعلی | رفتار مطلوب |
|---|---|---|
| **خاموشی طولانی** (سیستم مانیتور کامل خاموش/Kill شده) و باز کردن اپ | صفحه Loading نمایش داده می‌شود، کل حافظه دوباره اسکن می‌شود، موزیک قبلی متوقف است | بدون Loading؛ کتابخانه و آهنگ قبلی بلافاصله آماده؛ اسکن بی‌صدا در پس‌زمینه؛ در صورت نیاز ادامه‌ی پخش |
| **خاموشی کوتاه** (برق مانیتور قطع نشده یا زود برمی‌گردد) | پخش متوقف می‌ماند تا کاربر دستی Play بزند | با برگشت برق/سوییچ، پخش خودکار از همان نقطه ادامه یابد (بدون باز کردن اپ) |

## 2. ریشه‌یابی (از روی کد فعلی)

### 2.1 چرا Loading و اسکن کامل دوباره می‌آید
1. `initialLoadCompleted` در [MainNavigationRoot.kt](file:///mnt/D/projects/mine/NavaRide/app/src/main/java/com/mnz/navaride/ui/navigation/MainNavigationRoot.kt) با `rememberSaveable` نگه‌داری می‌شود؛ با Kill شدن پردازش از بین می‌رود.
2. `shouldShowInitialScanOverlay` در [ScanLoadingOverlay.kt](file:///mnt/D/projects/mine/NavaRide/app/src/main/java/com/mnz/navaride/ui/components/ScanLoadingOverlay.kt) برابر `isScanning || hasTracksInDb` است (وقتی پلیر هنوز ترکی ندارد). در Cold Start، تا اتصال `MediaController` و `tryRestore()` طول می‌کشد، `playerHasTrack=false` است، پس Overlay حتی با کتابخانه‌ی پر دیده می‌شود.
3. `MainActivity.onResume()` و `checkPermissionAndScan()` در **هر** بار ورود، `triggerScan()` را صدا می‌زنند.
4. [MediaStoreScanner.scanMediaStore](file:///mnt/D/projects/mine/NavaRide/app/src/main/java/com/mnz/navaride/media/scanner/MediaStoreScanner.kt) هر بار: sync کامل MediaStore → سپس `MediaFileIndexer.indexNewFiles()` که **کل درخت حافظه را تا عمق ۸ پیمایش می‌کند** (`root.walk()`) و همه‌ی مسیرهای MediaStore را می‌خواند. روی حافظه‌ی کند مانیتور سنگین است. هیچ مکانیزم «تغییری نشده، رد شو» وجود ندارد.

### 2.2 چرا موزیک ادامه پیدا نمی‌کند
1. `Media3PlaybackController.tryRestore()` فقط `prepare()` می‌کند و عمداً `play()` نمی‌زند (در Phase 3 هم همین حفظ شد).
2. در Snapshot ([PlaybackSnapshotEntity.kt](file:///mnt/D/projects/mine/NavaRide/app/src/main/java/com/mnz/navaride/playback/persistence/PlaybackSnapshotEntity.kt)) **فیلد «آیا هنگام خاموشی در حال پخش بودیم / کاربر عمداً Pause کرده بود»** وجود ندارد؛ پس حتی اگر بخواهیم Resume کنیم، نمی‌دانیم درست است یا نه.
3. در [AndroidManifest.xml](file:///mnt/D/projects/mine/NavaRide/app/src/main/AndroidManifest.xml) هیچ `BroadcastReceiver` برای `BOOT_COMPLETED` / `QUICKBOOT_POWERON` / برگشت برق/ACC وجود ندارد.
4. `IgnitionStateProvider` فقط `UNKNOWN` برمی‌گرداند (نیازمند SDK سازنده).
5. هنگام برگشت برق کوتاه، سیستم‌عامل مانیتور معمولاً Audio Focus را می‌گیرد/پخش را Pause می‌کند و `PlaybackService` ادامه‌ی پخش را به‌خودی‌خود انجام نمی‌دهد (و در Phase 3 عمداً Auto-Resume ناشی از Focus را مهار کردیم تا با بلوتوث تداخل نکند).

## 3. محدودیت‌ها و صداقت فنی (مهم)

- **امکان‌پذیر است، ولی تضمین‌شده نیست**: اینکه رام مانیتور `BOOT_COMPLETED` را به اپ‌های ثالث بدهد، یا Broadcast ACC/Wake ارسال کند، وابسته به سازنده است (FYT/SYU/TS10/Topway و…). بعضی رام‌ها اپ‌ها را با «Auto-start whitelist» مدیریت می‌کنند و کاربر باید اپ را در آن لیست بگذارد.
- **Android 15+ (و targetSdk 37)**: شروع Foreground Service از نوع `mediaPlayback` مستقیماً از `BOOT_COMPLETED` مجاز نیست. مانیتورها معمولاً Android 8–12 هستند و محدودیت ندارند، ولی باید روی دستگاه واقعی بررسی شود. راه امن‌تر: در Receiver فقط `Activity` یا `MediaController` را از طریق مسیر مجاز راه‌اندازی کنیم (مثلاً با اجازه‌ی `SYSTEM_ALERT_WINDOW`/Auto-start سازنده، یا Activity شفاف بدون UI). این‌ها نیاز به تست روی مانیتور دارند.
- هرگز بدون «نیت واقعی کاربر» پخش خودکار نکنیم (قانون Phase 3/4): Auto-Resume فقط وقتی مجاز است که
  1. آخرین وضعیت **قبل از خاموشی** «در حال پخش» بوده،
  2. کاربر عمداً Pause نکرده،
  3. `PlaybackSourceCoordinator.canAutoResumeLocal()` اجازه بدهد (یعنی بلوتوث فعال نیست)،
  4. از زمان خاموشی بیش از «پنجره‌ی مجاز» (پیش‌فرض ۳۰ دقیقه، قابل تنظیم) نگذشته باشد.

## 4. فازهای توسعه

### Phase A — حذف Loading غیرضروری در Cold Start (بدون ریسک سخت‌افزاری)
**فایل‌ها:** `ScanLoadingOverlay.kt`, `MainNavigationRoot.kt`, `ScanLoadingOverlayTest.kt`

1. `shouldShowInitialScanOverlay` را عوض کنیم: Overlay **فقط** وقتی نمایش داده شود که دیتابیس **خالی** است و اسکن در جریان است (`isScanning && !hasTracksInDb`)؛ اگر Room ترک دارد، UI فوراً کتابخانه را نشان بدهد و اسکن در پس‌زمینه با نوار پیشرفت کوچک (که الان هم در LibraryScreen هست) انجام شود.
2. وقتی پلیر هنوز Restore نشده ولی `allTracks` پر است، به‌جای Overlay تمام‌صفحه، فقط وضعیت «در حال آماده‌سازی» روی MiniPlayer/Home نمایش دهیم (یک رشته‌ی جدید دوزبانه).
3. تست‌های `ScanLoadingOverlayTest` به‌روزرسانی شوند: (DB پر + اسکن → false)، (DB خالی + اسکن → true)، (DB خالی + بدون اسکن → false).

**معیار پذیرش:** پس از خاموشی طولانی و باز کردن اپ، با کتابخانه‌ی قبلاً اسکن‌شده، هیچ Overlay تمام‌صفحه‌ای دیده نشود.

### Phase B — اسکن هوشمند (Incremental / Throttled)
**فایل‌ها:** `MediaStoreScanner.kt`, `MediaFileIndexer.kt`, `MainActivity.kt`, `AppSettings.kt`, تست جدید `ScanThrottleTest.kt`

1. در `AppSettings` ذخیره کنیم: `lastFullScanAt`، و روی API 30+ مقدار `MediaStore.getGeneration(context, volumeName)` و `MediaStore.getVersion(context)` از آخرین اسکن موفق.
2. تابع خالص و قابل‌تست `shouldRunScan(now, lastScanAt, lastGeneration, currentGeneration, force)`:
   - `force` (دکمه‌ی Rescan یا اولین نصب) → اسکن کامل.
   - اگر Generation تغییر نکرده **و** کمتر از ۶ ساعت از آخرین اسکن گذشته → اسکن رد شود.
   - API < 30 (Generation ندارد) → فقط بر اساس زمان (۶ ساعت) و `ContentObserver` روی `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI`.
3. `MediaFileIndexer.indexNewFiles()` (پیمایش سنگین درخت) فقط در این حالت‌ها اجرا شود: اسکن دستی، اولین اسکن، یا گذشت بیش از ۲۴ ساعت. نه در هر `onResume`.
4. `onResume` فقط یک «چک سبک» اجرا کند (مقایسه Generation)، نه `scanMediaStore()` کامل.
5. اسکن پس‌زمینه با اولویت پایین و با تأخیر چند ثانیه‌ای بعد از نمایش UI شروع شود تا Cold Start کند نشود.

**معیار پذیرش:** باز و بسته کردن‌های پشت‌سرهم اپ بدون تغییر فایل، اسکن/پیمایش حافظه‌ی جدیدی راه نیندازد (در لاگ «Scan skipped: generation unchanged» ثبت شود).

### Phase C — ذخیره‌ی «نیت پخش» برای Resume امن
**فایل‌ها:** `PlaybackSnapshotEntity.kt` + Migration Room (نسخه‌ی دیتابیس +۱ و خروجی Schema), `PlaybackPersistenceManager.kt`, `Media3PlaybackController.kt`, تست `ResumePolicyTest.kt`

1. فیلدهای جدید: `wasPlayingIntent: Boolean`, `intentUpdatedAt: Long`.
2. قانون به‌روزرسانی:
   - کاربر Play زد (UI، کلید فرمان، MiniPlayer…) → `wasPlayingIntent = true`.
   - **فقط** Pause عمدی کاربر → `wasPlayingIntent = false`.
   - Pause ناشی از Audio Focus Loss، `AUDIO_BECOMING_NOISY`، `pauseForSourceSwitch()` به‌خاطر بلوتوث، یا خاموشی → intent تغییر **نکند** (اگر بلوتوث جایگزین شد، intent محلی false شود چون منبع عوض شده).
3. تابع خالص `ResumePolicy.shouldAutoResume(intent, intentAgeMs, maxAgeMs, activeSource, autoResumeSetting)` و تست واحد برای: کاربر Pause کرده، پنجره‌ی زمانی گذشته، بلوتوث فعال، تنظیم خاموش، حالت مجاز.
4. تنظیم جدید در `StartupPreferences`: «ادامه‌ی پخش پس از روشن شدن مجدد» (پیش‌فرض روشن) و «حداکثر مدت خاموشی» (۱۵ / ۳۰ / ۶۰ دقیقه / بدون محدودیت)، با رشته‌های `values` و `values-fa`.

### Phase D — Resume خودکار بعد از برگشت برق (خاموشی کوتاه، بدون باز کردن اپ)
**فایل‌ها:** `AndroidManifest.xml`, `PowerResumeReceiver.kt` (جدید), `CarMusicApplication.kt`, `PlaybackSourceCoordinator` (استفاده), `PlaybackService.kt`

1. Receiver در Manifest برای: `BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `android.intent.action.USER_PRESENT`، و Receiver پویا (ثبت در `CarMusicApplication`) برای `ACTION_POWER_CONNECTED`, `ACTION_SCREEN_ON`. اکشن‌های ACC اختصاصی سازنده‌ها **قابل‌پیکربندی** باشند (لیستی در `AppSettings` که کاربر/ما بعد از لاگ‌گیری از مانیتور اضافه می‌کنیم)؛ بدون حدس زدن Broadcast ناشناخته.
2. با هر رویداد: `PowerResumeReceiver` → `ResumePolicy` (فاز C) → اگر مجاز: بعد از تأخیر کوتاه (مثلاً ۲–۳ ثانیه برای آماده شدن سیستم صوتی/USB) `playbackController.restoreSession()` سپس `play()` از طریق Coordinator (`onUserRequestsLocalPlayback` با پرچم `systemResume` که R4 را رعایت کند).
3. اگر بلوتوث فعال است (`activeSource == BLUETOOTH` یا `isRemotePlaying`) → هیچ پخشی شروع نشود.
4. تمام تصمیم‌ها (رویداد دریافتی، چرا Resume شد/نشد) در `BtLog` (صفحه‌ی لاگ تنظیمات) ثبت شود تا با لاگ واقعی مانیتور اصلاح شوند.
5. روی API ≥ 31 اگر شروع سرویس پیش‌زمینه از پس‌زمینه ممنوع بود، خطا را بگیریم، در لاگ ثبت کنیم و پخش را موکول به باز شدن Activity کنیم (بدون Crash).
6. مستند کنیم که روی بعضی رام‌ها باید اپ در «Auto-start / لیست سفید» سیستم اضافه شود.

### Phase E — تست، لاگ تشخیصی و مستندات
1. افزودن به `BtLog` یک تگ `POWER` با رخدادهای: `boot`, `power_connected`, `screen_on`, `resume_decision`.
2. به‌روزرسانی [DEVICE_COMPATIBILITY.md](file:///mnt/D/projects/mine/NavaRide/docs/DEVICE_COMPATIBILITY.md) و [RELEASE_NOTES.md](file:///mnt/D/projects/mine/NavaRide/docs/RELEASE_NOTES.md) (Auto-start بعد از خاموشی: `Implemented (NOT VERIFIED ON HARDWARE)`).
3. `./gradlew testDebugUnitTest assembleDebug` پاس شود؛ هر فاز یک Commit جدا:
   - A: `fix: skip fullscreen loading overlay when library already exists`
   - B: `perf: throttle media scans using MediaStore generation and last scan time`
   - C: `feat: persist playback intent for safe resume`
   - D: `feat: resume playback after power restore`
   - E: `docs: power cycle resume behavior and compatibility`

## 5. سناریوهای پذیرش روی مانیتور واقعی (`NOT VERIFIED ON HARDWARE`)

| # | سناریو | نتیجه‌ی مورد انتظار |
|---|---|---|
| 1 | پخش در حال اجرا → خاموشی چند ساعته → باز کردن اپ | بدون Loading تمام‌صفحه؛ آهنگ قبلی آماده؛ (با Resume فعال) ادامه‌ی پخش |
| 2 | پخش در حال اجرا → قطع برق ۱۰ ثانیه‌ای و برگشت | پخش خودکار از همان نقطه، بدون باز کردن اپ |
| 3 | کاربر عمداً Pause زد → خاموش/روشن | پخش خودکار **شروع نشود** |
| 4 | گوشی با بلوتوث وصل و در حال پخش → خاموش/روشن | پخش محلی شروع نشود؛ بلوتوث دست‌نخورده |
| 5 | باز کردن اپ بدون تغییر فایل‌های حافظه | اسکن/پیمایش کامل اجرا نشود |
| 6 | افزودن آهنگ جدید و باز کردن اپ | آهنگ بعد از اسکن پس‌زمینه ظاهر شود؛ UI مسدود نشود |
| 7 | خاموشی بیش از «حداکثر مدت» تنظیم‌شده | آهنگ آماده ولی خودکار پخش نشود |

## 6. نکته‌ی عملی برای شروع
قبل از Phase D، یک بار روی مانیتور خاموش/روشن کنید و **لاگ صفحه‌ی تنظیمات** را کپی کنید؛ برای تعیین اینکه کدام Broadcast (BOOT/ACC/Screen) واقعاً به اپ می‌رسد، به لاگ رخدادهای `POWER` نیاز داریم (می‌توان در همان Phase A یک Receiver صرفاً-لاگ اضافه کرد).
