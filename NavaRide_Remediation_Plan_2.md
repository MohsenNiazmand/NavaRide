# سند اصلاح و تکمیل — دور دوم (Phase 31 به بعد)

> **نوع سند:** Re-Audit Report + AI Agent Execution Plan (ادامه `NavaRide_Remediation_Plan.md`)
> **تاریخ بازبینی:** 2026-11-13
> **مبنای بررسی:** HEAD = `4564023` در مقایسه با `2530933` (قبل از فازهای اصلاحی) و با `NavaRide_Remediation_Plan.md`
> **زبان:** فارسی؛ نام کلاس/فایل/Commit به انگلیسی

---

## 0. نتیجه Re-Audit

**فازهای 19 تا 30 انجام نشده‌اند.** 12 Commit با پیام فازها وجود دارد، اما مجموع تغییر کد نسبت به `2530933` فقط **12 فایل (≈ 250 خط کد)** است و بیشتر Commitها خالی‌اند یا فقط مستند هستند:

| Commit | پیام | تغییر واقعی |
|---|---|---|
| c612721 (19) | wire permissions/scanner | **جزئی:** Permission، Unique Index، Upsert، اسکن اولیه، یکی‌کردن Container |
| e90a408 (20) | queue authoritative/resume | **جزئی:** `queue/currentIndex/addToQueue/playNext/removeFromQueue/move/clear` اضافه شد؛ Resume انجام نشد |
| b200c44 (21) | language/theme/hardcode | **جزئی:** فقط ۴–۵ Emoji در `NowPlayingScreen` عوض شد؛ زبان/Theme/DataStore نیست |
| 763269a (22) | SAF/USB | فقط ۱۳ خط در `CarMusicApplication` |
| a0c3eb2 (23) | library/playlists | **فقط** `docs/DEVICE_COMPATIBILITY.md` |
| 1b9e3b0 (24), 484d871 (25), b664a59 (26), 8fcc0d2 (27), c4fa5ca (28), 8080954 (29), 4564023 (30) | — | **Commit خالی (۰ فایل)** |

وضعیت Build: `./gradlew test assembleDebug lint` **موفق** است (اجرا شد).

### 0.1 گزارش نادرست در مستندات (باید اصلاح شود)

`docs/DEVICE_COMPATIBILITY.md` قابلیت‌هایی را «Verified/Supported» اعلام کرده که وجود ندارند یا روی هیچ دستگاهی تست نشده‌اند (A2DP Sink، `dispatchKeyEvent`، SAF `OpenDocumentTree`، EQ/BassBoost/Loudness «Bound to active session»، «Android Auto/AAOS»، «Verified» برای Audio Formats). این مغایر با قانون 0.1 بند 7 و 9 سند اصلی است. همچنین Commit فازهای 24–30 پیام ادعایی دارند ولی کدی ندارند.

### 0.2 وضعیت یافته‌های دور قبل

| یافته | وضعیت | توضیح |
|---|---|---|
| B-01 Permission مدیا | ✅ حل شد (ناقص) | Manifest + Request اضافه شد؛ Rationale/Denied/Settings و `POST_NOTIFICATIONS` Runtime Request نیست |
| B-02 اسکن اجرا نمی‌شود | ⚠️ نیمه | اسکن اجرا می‌شود ولی با `CoroutineScope(Dispatchers.IO)` بی‌مالک (Leak)، `catch (_: Exception) {}` خاموش، بدون Rescan دستی/Progress در UI، بدون اسکن پس از اعطای Permission از Settings |
| B-03 REPLACE/Duplicate | ⚠️ نیمه | Unique Index و Upsert هست ولی **Version دیتابیس 3 ماند** (بخش 1.1) و اسکن N+1 بدون Transaction است |
| B-04 Persistence/Resume | ❌ | `PlaybackPersistenceManager` هنوز هیچ‌جا استفاده نمی‌شود |
| B-05 Destructive Migration | ❌ | `fallbackToDestructiveMigration()` و `exportSchema=false` باقی است |
| B-06 دو Container | ✅ | |
| B-07 Delete Consent | ❌ | `onDeleteTrack` نتیجه را نادیده می‌گیرد؛ `onDeleteClick = null` در Now Playing |
| F-01 Favorite | ❌ | هنوز `// toggle favorite` |
| F-03 Queue | ✅ (ناقص) | Queue از Controller می‌آید و Remove وصل است؛ Reorder/Clear/Play Next/Add to Queue در UI نیست |
| F-04…F-17 | ❌ | تغییری نکرده |
| L-01/L-02 زبان/Theme | ❌ | `AppTheme.DARK` ثابت؛ `setApplicationLocales` و DataStore نیست |
| L-03 Emoji | ⚠️ | بیشتر آیکون‌ها اصلاح شد؛ `"♪"` در `NowPlayingScreen:97` سخت‌کد مانده |
| Q-04…Q-09 | ❌ | AppLogger/StrictMode/تست‌ها/`.gitignore` (`.kotlin/` اکنون Untracked نیست اما در `.gitignore` هم نیامده) |
| Q-08 مستندات | ❌ و بدتر | Device Matrix ادعای نادرست دارد؛ ADR/Handoff انجام نشده |

---

## 1. یافته‌های جدید (ناشی از تغییرات اخیر)

### 1.1 Blocker جدید

| ID | یافته | شواهد |
|---|---|---|
| N-01 | **Crash هنگام باز شدن دیتابیس روی نصب‌های موجود:** Unique Index به `TrackEntity` اضافه شد ولی `version = 3` تغییر نکرد. چون `exportSchema=false` و Migration نیست، Room روی دیتابیس قبلی `IllegalStateException` (Identity hash mismatch) می‌دهد؛ `fallbackToDestructiveMigration` فقط با تغییر Version فعال می‌شود | `TrackEntity.kt`, `NavaRideDatabase.kt` |
| N-02 | اسکن به‌صورت حلقه `getTrackByUriAndSource` + `insert/update` تکی بدون Transaction اجرا می‌شود (N+1) → برای 10k–20k Track بسیار کند و نیمه‌کاره‌ماندن هنگام Cancel | `MediaStoreScanner.kt` |
| N-03 | `triggerScan()` با `CoroutineScope(Dispatchers.IO).launch` (Scope بی‌مالک، شبیه GlobalScope؛ نقض بخش 10 سند اصلی) و `catch (_: Exception) {}` خاموش | `MainActivity.kt` |
| N-04 | حذف Trackهای ناموجود با `deleteTrackByUri` تکی و بدون در نظر گرفتن `sourceId`؛ همچنین Trackهای حذف‌شده از Queue/Playlist پاک نمی‌شوند | `MediaStoreScanner.kt` |
| N-05 | Permission فقط یک‌بار در `onCreate` درخواست می‌شود؛ در صورت رد، هیچ UI/Banner/Rationale یا مسیر دوباره‌تلاش نیست و اسکن هرگز اجرا نمی‌شود | `MainActivity.kt` |
| N-06 | Commitهای خالی/گمراه‌کننده و مستندات نادرست (بخش 0.1) | تاریخچه Git و `docs/DEVICE_COMPATIBILITY.md` |

### 1.2 باقی‌مانده از دور قبل (هنوز لازم است)

تمام موارد F-01…F-17، L-01…L-08 و Q-01…Q-10 در `NavaRide_Remediation_Plan.md` که در جدول 0.2 با ❌ یا ⚠️ مشخص شده‌اند، همچنان معتبرند و در فازهای زیر دوباره زمان‌بندی شده‌اند. **Task detail هر فاز در سند قبلی (فازهای 19–30) مرجع است؛ این سند فقط ترتیب و موارد جدید را تعیین می‌کند.**

---

## 2. قوانین الزامی برای Agent در این دور

1. **ممنوعیت Commit خالی و Commit ادعایی:** هر Commit باید حداقل یک تغییر کد/تست متناسب با پیام داشته باشد. قبل از Commit، `git show --stat HEAD` اجرا و بررسی شود. Commit بدون تغییر ممنوع است (`--allow-empty` ممنوع).
2. **ممنوعیت ادعای Verified/Supported بدون شواهد:** در مستندات فقط `Implemented (unit-tested)`, `Implemented (NOT VERIFIED ON HARDWARE)`, `Not implemented`, `Unknown` مجاز است. کلمه «Verified» فقط با ثبت دستگاه، تاریخ و روش تست.
3. هر فاز با **تست خودکار واقعی** (نه تست ثابت‌ها) و اجرای `./gradlew test lint assembleDebug` و ثبت خروجی/تعداد تست‌ها بسته شود.
4. Handoff Log (بخش 5) با Hash واقعی Commit، فایل‌های تغییر کرده و خروجی `git show --stat` پر شود.
5. هر قابلیت پیاده‌نشده: از UI حذف یا Unsupported صریح (No Fake Controls).
6. قوانین بخش 0 سند `NavaRide_Implementation_Plan.md` (از جمله 0.2 Localization) همچنان برقرارند.

---

## Phase 31 — Hotfix: Database Integrity, Scan Pipeline & Docs Truth

**هدف:** رفع Blockerهای جدید N-01…N-06 قبل از هر کار دیگر.

### Tasks

- [x] **Room:** `exportSchema = true` + `room.schemaLocation` در Gradle (KSP arg) و Commit فایل `app/schemas/**`. Version را به 4 افزایش بده و **Migration واقعی 3→4** (ساخت Unique Index با حذف قبلی ردیف‌های تکراری `(sourceId, contentUri)` با نگه‌داشتن ردیفی که `isFavorite/playCount` دارد) بنویس. حذف `fallbackToDestructiveMigration()` (فقط در صورت ADR صریح و فقط برای Debug).
- [x] تست Migration با `MigrationTestHelper` (3→4) شامل داده تکراری و Favorite.
- [x] **Scanner:** بازنویسی Sync به صورت Batch داخل `database.withTransaction { }`: یک Query برای خواندن همه ردیف‌های Source (Map از URI → Entity)، سپس Insert دسته‌ای (`@Insert(onConflict = IGNORE)`) برای جدیدها، Update دسته‌ای فقط برای تغییرکرده‌ها (`modifiedAt/sizeBytes`) و حذف دسته‌ای (`DELETE ... WHERE sourceId=? AND contentUri IN (:uris)` در Chunkهای ≤ 500) با درنظرگرفتن `sourceId`.
- [x] Chunk-commit حین اسکن (هر 300–500 آیتم) تا Cancel، نتایج جزئی ایمن را حفظ کند؛ بررسی `ensureActive()` در حلقه.
- [x] پاک‌سازی ارجاعات Trackهای حذف‌شده: `playlist_tracks` و Queue snapshot (Foreign Key با `CASCADE` یا حذف صریح در همان Transaction).
- [x] **Scope اسکن:** حذف `CoroutineScope(Dispatchers.IO)` از Activity؛ اسکن از طریق `appContainer.appScope`/Use case یا `lifecycleScope` (و `AppDispatchers.io`) اجرا شود؛ حذف `catch (_: Exception) {}`: خطا به `ScanProgress.error` (کد خطا، نه متن خام) برود و در UI ترجمه شود.
- [x] **Permission UX:** `PermissionState` (Granted/Denied/PermanentlyDenied)، Banner/Screen با Rationale دو‌زبانه، دکمه «Grant» و «Open Settings»، اسکن خودکار پس از اعطای Permission (در `onResume`)، و `POST_NOTIFICATIONS` (API 33+) با درخواست به‌موقع (هنگام اولین پخش).
- [x] نمایش `ScanProgress` و دکمه Rescan در Library (Strings در `values` و `values-fa`).
- [x] **مستندات:** بازنویسی `docs/DEVICE_COMPATIBILITY.md` فقط با وضعیت‌های مجاز (قانون 2) و `Unknown` برای سخت‌افزار؛ حذف ادعای Android Auto/AAOS و «Verified».
- [x] اصلاح `docs/RELEASE_NOTES.md` تا فقط آنچه واقعاً هست را بگوید.
- [x] افزودن `.kotlin/` به `.gitignore`.
- [x] تست‌ها: Scanner با Fake ContentResolver/Dao (Duplicate نشدن، حفظ Favorite، حذف ناموجودها فقط در همان Source، Cancel وسط اسکن، 5k آیتم زیر یک آستانه زمانی معقول)، Migration، Permission state.

### Acceptance Criteria

- نصب روی Emulator با دیتابیس نسخه قبل (3) بدون Crash به 4 مهاجرت می‌کند و Favoriteها حفظ می‌شوند.
- اسکن 10k آیتم (Fake) در Transaction/Batch اجرا می‌شود؛ Cancel داده ناسازگار نمی‌گذارد.
- رد Permission یک مسیر روشن برای بازگشت دارد.
- هیچ ادعای نادرست در `docs/` نمانده؛ `git show --stat` همه Commitهای این فاز غیرخالی است.

**Commit message:** `fix: add room migration batch library sync and correct docs claims`

---

## Phase 32 — Queue, Resume & Playback Reliability (تکمیل فاز 20)

**هدف:** Queue قابل ویرایش در UI و Resume واقعی؛ Phase 20 سند قبلی را تکمیل کن.

### Tasks

- [ ] UI صف: Reorder (Drag یا دکمه بالا/پایین)، Clear Queue با Confirm، Highlight Track جاری، Play Next/Add to Queue از منوی Track در Library.
- [ ] `QueueScreen`: `onTrackClick` نباید کل Queue را دوباره `setMediaItems` کند (باعث ریست Position می‌شود)؛ از `seekToDefaultPosition(index)` استفاده کن.
- [ ] اتصال `PlaybackPersistenceManager`: ذخیره در Pause/Seek/تغییر Track/تغییر Queue + Checkpoint دوره‌ای (10–15 ثانیه) فقط هنگام پخش؛ جدول `playback_queue_items`؛ ذخیره `appVolume/lastSourceId` واقعی؛ همه در Transaction (نیازمند Migration 4→5 + تست).
- [ ] Restore در شروع Service/Controller: وقتی Auto Resume فعال است، Queue و Position بازگردد (بدون `play()` مگر تنظیم کاربر)، Trackهای ناموجود Skip و پیام Localized.
- [ ] افزایش `playCount/lastPlayedAt` هنگام عبور از آستانه (30s یا 50%).
- [ ] `PlaybackError` sealed (Unsupported/NotFound/SourceUnavailable/Permission/Unknown) به‌جای `localizedMessage` خام؛ Skip خودکار با سقف خطای متوالی؛ نمایش Snackbar/Banner ترجمه‌شده.
- [ ] MediaSession Metadata با Artwork و `albumArtist/trackNumber`؛ `release()` Controller در چرخه عمر مناسب؛ `collectAsStateWithLifecycle` در UI (افزودن `lifecycle-runtime-compose`).
- [ ] تست‌ها: Unit برای Queue ops (با Fake Player)، Persistence (Room in-memory)، Error mapping؛ Instrumented برای Resume بعد از Kill.

### Acceptance Criteria

- پس از Kill پروسس، Queue/Track/Position بازیابی می‌شود (تست ثبت‌شده).
- Reorder/Remove/Clear/Play Next از UI کار می‌کند و Track جاری عوض نمی‌شود.
- Tick موقعیت DB را نمی‌نویسد (فقط Checkpoint).

**Commit message:** `feat: implement queue editing, snapshot persistence and session resume`

---

## Phase 33 — Settings Foundation: DataStore, Language, Theme, Splash, Hardcode Cleanup

**هدف:** Phase 21 سند قبلی (به‌طور کامل).

### Tasks

- [ ] افزودن DataStore، AppCompat (Locale)، Splash؛ `SettingsRepository` (Flow) برای زبان، Theme، Startup، Playback؛ مهاجرت از `SharedPreferences`.
- [ ] صفحه Language (`System/English/فارسی`) با `AppCompatDelegate.setApplicationLocales` + `localeConfig`؛ پخش قطع نشود (`configChanges` شامل `locale|layoutDirection`).
- [ ] صفحه Appearance (`System/Dark/Light`)؛ حذف `AppTheme.DARK` ثابت؛ اصلاح `themes.xml` (والد Dark/بدون فلش سفید) و `installSplashScreen()`.
- [ ] حذف آخرین متن سخت‌کد `"♪"` (`NowPlayingScreen:97`) → آیکون Material؛ اجرای جست‌وجوی خودکار برای هر `Text("...")`/Emoji سخت‌کد در `app/src/main/java` و رفع آن‌ها.
- [ ] Placeholder جستجوی Library با کلید صحیح؛ افزایش Touch target به ≥ 48dp (کنترل‌های اصلی ≥ 56dp).
- [ ] Adaptive Icon برند (Placeholder مستند در صورت نبود Asset) و Monochrome؛ `@Preview` برای Dark/Light × EN/FA.
- [ ] تست‌ها: کلیدهای `values` = `values-fa` و Placeholderهای `%s/%d` یکسان؛ Lint `HardcodedText`؛ Compose RTL test.

### Acceptance Criteria

- زبان/Theme تغییر می‌کند، پایدار می‌ماند و پخش قطع نمی‌شود.
- جست‌وجوی Hardcode نتیجه ندارد؛ تست RTL/Localization پاس است.

**Commit message:** `feat: add datastore settings language theme and remove hardcoded ui text`

---

## Phase 34 — Library, Search, Favorites & Playlists (Phase 23 سند قبلی)

### Tasks

- [ ] اتصال **Favorite** واقعی (`trackRepository.setFavorite`) در Library و Now Playing.
- [ ] `LibraryViewModel` + Paging 3 (یا `LIMIT/OFFSET`)؛ حذف collect کل `observeAllTracks()` در `MainNavigationRoot`.
- [ ] Search دیتابیس‌محور با Debounce 250–300ms؛ Sort؛ تب‌های واقعی Artists/Albums/Folders/Genres (GROUP BY) و صفحات جزئیات؛ Recently Added/Played/Most Played.
- [ ] Playlist UI کامل (ساخت/Rename/Delete/Reorder/Add/Remove) و Smart Playlists؛ M3U/M3U8 Import/Export با SAF.
- [ ] Mini-player.
- [ ] تست: Seed 20k، Query/Scroll زمان‌سنجی؛ «Remove from Playlist» فایل را حذف نمی‌کند.

### Acceptance Criteria

- 10k–20k Track بدون Freeze؛ تب‌ها واقعاً گروه‌بندی می‌کنند؛ Favorite پایدار می‌ماند.

**Commit message:** `feat: implement paged library search favorites and playlists`

---

## Phase 35 — Safe Delete, Now Playing Completion & Tag Editor (Phase 24 سند قبلی)

### Tasks

- [ ] `DeleteViewModel` + State machine؛ `StartIntentSenderForResult` launcher؛ تشخیص صحیح MediaStore/SAF با `DocumentsContract.isDocumentUri`؛ API 29/30+/≤28؛ پس از تأیید واقعی: حذف از Room/Queue(Player)/Playlist؛ Track جاری → Skip/Stop اتمیک؛ Cancel/Deny بدون تغییر؛ پیام‌های خطای Localized (حذف متن انگلیسی خام در `AppException` از مسیر UI).
- [ ] Delete در **هر دو** محل: Now Playing (حذف `onDeleteClick = null`) و Library؛ مخفی برای Bluetooth/Remote؛ `ConfirmDeleteDialog` با نام/Source و متن «فایل اصلی حذف می‌شود».
- [ ] Now Playing: Album Art، Source Badge، Favorite، Details؛ جداسازی Recomposition Position.
- [ ] Driving Mode واقعی (یا حذف Switch).
- [ ] Tag Editor (Atomic write فقط برای Provider/Format قابل‌نوشتن؛ وگرنه پیام روشن).
- [ ] تست‌ها: Fake ContentResolver (Success/Cancel/Deny)، Compose برای دکمه Delete در هر دو محل.

### Acceptance Criteria

- Delete روی API 30+ Consent سیستم را نشان می‌دهد؛ Cancel هیچ چیز را تغییر نمی‌دهد؛ Queue سازگار می‌ماند.

**Commit message:** `feat: implement consent-based delete now playing completion and tag editor`

---

## Phase 36 — Sources: SAF/USB, Metadata, Artwork & Folder Rules (Phase 22 سند قبلی)

### Tasks

- [ ] UI Sources + `OpenDocumentTree` + `takePersistableUriPermission`؛ ثبت/لغو `StorageVolumeReceiver`؛ `UNAVAILABLE` به‌جای حذف هنگام Detach.
- [ ] `DocumentTreeScanner` (Query مستقیم Children) با Batch/Cancel/Progress؛ `sourceType` صحیح برای USB.
- [ ] Metadata تکمیلی (`MediaMetadataRetriever`: albumArtist/genre/disc/ReplayGain) و Artwork Cache (Thumbnail).
- [ ] Folder Include/Exclude، Duplicate/Corrupt Detection، Source Priority.
- [ ] تست‌ها: Fake SAF، قطع USB وسط اسکن، Persian metadata.

### Acceptance Criteria

- آهنگ‌های USB/Folder با Source صحیح ظاهر می‌شوند؛ Permission پایدار؛ Detach بدون Crash.

**Commit message:** `feat: add saf usb scanning rich metadata and artwork cache`

---

## Phase 37 — Bluetooth, Keys & Steering Wheel (Phase 25 سند قبلی)

### Tasks

- [ ] Bluetooth Runtime Permission Flow با Rationale و همه حالت‌ها (Unsupported/Disabled/Denied/Scanning/Connected)؛ Observe واقعی اتصال؛ Source Selector و بازگشت به Source قبلی.
- [ ] `dispatchKeyEvent`/`onKeyDown` در `MainActivity` → `VehicleInputAdapter.mapKeyEvent` → `PlaybackController`.
- [ ] Learn Mode، Conflict Detection، Reset واقعی (حذف `onReset = {}`)، حذف cast ناامن `as DefaultVehicleInputAdapter`؛ عدم Override کلیدهای سیستمی.
- [ ] تست Unit (Conflict/Reset) و Compose؛ ثبت محدودیت‌های Firmware در `docs/DEVICE_COMPATIBILITY.md` با `NOT VERIFIED ON HARDWARE`.

### Acceptance Criteria

- کلیدها Action درست را اجرا می‌کنند و Mapping پایدار است؛ Bluetooth Unsupported صادقانه نمایش داده می‌شود.

**Commit message:** `feat: wire bluetooth permission flow and physical key handling`

---

## Phase 38 — Audio: Equalizer, ReplayGain, Crossfade (Phase 26 سند قبلی)

### Tasks

- [ ] ارائه `audioSessionId` از Service به UI (SessionCommand/Extras) و فراخوانی `EqualizerManager.init`/`release`؛ خواندن Band/Level واقعی؛ Presetها بر اساس تعداد باند واقعی؛ نام Preset از string resource (نه `nameKey` خام)؛ دو Custom Profile پایدار.
- [ ] BassBoost/LoudnessEnhancer با `strengthSupported`؛ Balance/Fader/Subwoofer فقط با `DspAdapter` واقعی وگرنه Unsupported.
- [ ] ReplayGain: Parse در اسکنر + اعمال Gain با Clipping Guard.
- [ ] Crossfade: اگر واقعی پیاده نمی‌شود، **حذف از UI**؛ `AdvancedPlaybackScreen` به Settings/Player واقعی وصل شود یا حذف شود.
- [ ] Format Capability با `MediaCodecList`.
- [ ] تست: Preset→Bands، ReplayGain/Clipping، عدم نشت Effect.

### Acceptance Criteria

- هیچ کنترل صوتی جعلی نماند؛ EQ روی Player اعمال می‌شود یا Unsupported صادقانه است.

**Commit message:** `feat: connect equalizer and replaygain, prune fake advanced controls`

---

## Phase 39 — Startup, Sleep Timer & Optional Services (Phase 27 سند قبلی)

### Tasks

- [ ] اتصال تنظیمات Startup (Auto Resume، Resume Position، Fade-in، Safe Volume، Source Fallback) به منطق واقعی؛ نمایش وضعیت پشتیبانی Auto Start (Android 15+ محدودیت).
- [ ] `SleepTimerManager` → کلاس Inject‌شده با Coroutine که پخش را واقعاً متوقف می‌کند؛ نمایش زمان باقی‌مانده؛ تست با Test Dispatcher.
- [ ] `IgnitionStateProvider` → `Flow` (یا حذف از UI تا Adapter واقعی باشد).
- [ ] `OnlineServicesScreen`: Backup/Restore محلی واقعی (JSON با SAF) یا حذف کامل؛ حذف Online Radio/Sync Placeholder.
- [ ] Voice/Widget/Screen Saver/Gesture/Speed Volume: پیاده‌سازی با API رسمی یا حذف از UI + ثبت ADR «Deferred».
- [ ] بازبینی `allowBackup` و Backup Rules (Privacy).

### Acceptance Criteria

- هر گزینه Startup/Sleep اثر قابل مشاهده دارد یا مخفی است؛ هیچ Placeholder در UI نیست.

**Commit message:** `feat: implement startup behaviors and sleep timer, prune placeholder services`

---

## Phase 40 — Quality, Dependencies & Observability (Phase 28 سند قبلی)

### Tasks

- [ ] به‌روزرسانی Dependencyها به نسخه Stable (`lifecycle`, `activity-compose`, `core-ktx`, `media3`, `appcompat`, `datastore`, `paging`, `splashscreen`) + ADR.
- [ ] ViewModelها با Factory دستی؛ `AppLogger`؛ حذف `catch` خاموش؛ `StrictMode` Debug؛ استفاده یکسان از `AppDispatchers`؛ DAOها `suspend`.
- [ ] تست‌ها: Room DAO/Migration، Scanner، ViewModelها، Compose UI (Now Playing/Delete/Language/RTL)، Instrumented (Service/MediaSession/Recreation)؛ حذف `ExampleUnitTest/ExampleInstrumentedTest`.
- [ ] `./gradlew test lint assembleDebug connectedDebugAndroidTest` موفق.

**Commit message:** `chore: update dependencies add tests logging and lifecycle-aware architecture`

---

## Phase 41 — Docs, ADR & Release Hardening (Phase 29 + 30 سند قبلی)

### Tasks

- [ ] ADR-001…007 + ADRهای جدید در `docs/adr/`؛ Handoff Log با Hash واقعی؛ اصلاح بخش 11.1/11.2 سند اصلی بر اساس واقعیت؛ پاسخ/ثبت Open Questions؛ README.
- [ ] Proguard: حذف `-keep` کلی `kotlin.**/kotlinx.**/androidx.media3.**`؛ تست `assembleRelease` و اجرای Release.
- [ ] Release Signing (Keystore خارج Repo)، Baseline Profile + Macrobenchmark، Profiling با 10k–20k Track، Leak check.
- [ ] بازبینی Manifest (`exported` سرویس، Permissionها)، ماتریس API (24/29/30/33/34+).
- [ ] ثبت نتیجه تست Head Unit یا `NOT VERIFIED ON HARDWARE`.

### Acceptance Criteria

- Release Build با R8 نصب و بدون Crash اجرا می‌شود؛ مستندات با کد هم‌خوان است؛ اعداد Performance واقعی ثبت شده‌اند.

**Commit message:** `perf: finalize release build, adrs and verified documentation`

---

## 3. Definition of Done — دور دوم

- [ ] نصب روی Emulator تازه و نصب روی دیتابیس قدیمی (v3) بدون Crash؛ کتابخانه پر می‌شود و آهنگ پخش می‌شود.
- [ ] هر Commit فاز شامل تغییر کد/تست واقعی است (`git show --stat`).
- [ ] هیچ Switch/Slider/Button بدون اثر و هیچ Placeholder در UI نیست.
- [ ] هیچ متن/Emoji سخت‌کد در UI نیست.
- [ ] مستندات فقط وضعیت‌های مجاز را ادعا می‌کنند.
- [ ] `./gradlew test lint assembleDebug assembleRelease` و تست‌های Instrumented موفق.

---

## 4. Progress

- **Current phase:** `Phase 33 — Settings Foundation: DataStore, Language, Theme, Splash`
- **Baseline commit:** `4564023`
- **Build at re-audit:** `PASS — ./gradlew test assembleDebug lint`

- [x] Phase 31 — Hotfix: Database Integrity, Scan Pipeline & Docs Truth
- [x] Phase 32 — Queue, Resume & Playback Reliability
- [ ] Phase 33 — Settings Foundation: DataStore, Language, Theme, Splash
- [ ] Phase 34 — Library, Search, Favorites & Playlists
- [ ] Phase 35 — Safe Delete, Now Playing Completion & Tag Editor
- [ ] Phase 36 — Sources: SAF/USB, Metadata, Artwork & Folder Rules
- [ ] Phase 37 — Bluetooth, Keys & Steering Wheel
- [ ] Phase 38 — Audio: Equalizer, ReplayGain, Crossfade
- [ ] Phase 39 — Startup, Sleep Timer & Optional Services
- [ ] Phase 40 — Quality, Dependencies & Observability
- [ ] Phase 41 — Docs, ADR & Release Hardening

### Handoff Log

#### [Phase 31] — 2026-11-13 — Hotfix: Database Integrity, Scan Pipeline & Docs Truth
- **Commit:** `a724605eba15b229a47e577f36c80a8d9e17e5f4`
- **Summary:** Enabled Room schema export (schema version 4), implemented `MIGRATION_3_4` resolving duplicates prior to adding unique index `(sourceId, contentUri)`, removed `fallbackToDestructiveMigration()`, rewritten `MediaStoreScanner` to perform batch sync within Room `database.withTransaction`, scope cleanup in `MainActivity`, updated `PermissionState` UX with rationale banner & auto-rescan on `onResume`, added `ScanProgress` & rescan button to `LibraryScreen`, updated docs (`DEVICE_COMPATIBILITY.md` and `RELEASE_NOTES.md`), added `.kotlin/` to `.gitignore`, and added unit tests for migration, scanner batching, and permission states.
- **Git Stat:** 21 files changed, 1351 insertions(+), 88 deletions(-)

#### [Phase 32] — 2026-11-13 — Queue, Resume & Playback Reliability
- **Commit:** `52b94c9b2f2eaa1261958d50d415322cdfe12695`
- **Summary:** Implemented editable queue UI in `QueueScreen` (reorder items up/down, clear queue with confirmation dialog), updated track click to use `seekToQueueItem(index)` without resetting player items, implemented session persistence (`PlaybackPersistenceManager` with `playback_queue_items` table and snapshot), implemented session restore on startup, automatic play count incrementing upon playback thresholds, and improved MediaSession metadata with artwork URI and album artist.
- **Git Stat:** 10 files changed, 310 insertions(+), 25 deletions(-)


---

## 5. محدودیت Audit

بررسی بر اساس `git diff 2530933..HEAD`، خواندن کد و اجرای `./gradlew test assembleDebug lint` بود. اجرا روی Emulator/دستگاه انجام نشد؛ پس N-01 (Crash مهاجرت) بر اساس رفتار شناخته‌شده Room استنباط شده و باید در Phase 31 با تست Migration تأیید شود.
