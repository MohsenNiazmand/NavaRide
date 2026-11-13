# سند اصلاح و تکمیل — NavaRide Remediation Plan (Phase 19 به بعد)

> **نوع سند:** Audit Report + AI Agent Execution Plan (مکمل `NavaRide_Implementation_Plan.md`)
> **وضعیت:** Draft اجرایی
> **تاریخ بازبینی:** 2026-11-13
> **مبنای بررسی:** کد واقعی Repository (Commit `2530933`, branch `master`) در مقایسه با `NavaRide_Implementation_Plan.md`
> **زبان مستند:** فارسی؛ نام APIها، کلاس‌ها، فایل‌ها و Commit Message به انگلیسی

---

## 0. خلاصه اجرایی

سند اصلی همه فازهای 0 تا 18 را «Completed» اعلام کرده است. بررسی کد نشان می‌دهد **این ادعا با واقعیت Repository مطابقت ندارد.** برای بسیاری از فازها فایل‌ها و کلاس‌ها ساخته شده‌اند، اما **به هم وصل نشده‌اند** (Wiring ناقص) یا فقط Scaffold/UI بدون منطق واقعی‌اند. در عمل، اپ فعلی به‌احتمال زیاد:

- پس از نصب **هیچ آهنگی نشان نمی‌دهد** (اسکنر هرگز فراخوانی نمی‌شود و Permission خواندن مدیا اصلاً در Manifest نیست).
- دکمه Favorite، Delete و Remove from Queue در عمل کار نمی‌کنند.
- Equalizer همیشه «Unsupported» است (`init()` هرگز صدا زده نمی‌شود).
- انتخاب زبان، Theme، Startup، Sleep Timer، Crossfade، Key Mapping و Resume فقط UI یا State محلی هستند و اثری ندارند.

این سند فازهای اصلاحی **Phase 19 تا Phase 30** را تعریف می‌کند. فازها به ترتیب اولویت (Blocker → Functional → Quality → Release) مرتب شده‌اند.

### 0.1 نتیجه Audit به تفکیک فاز اصلی

| فاز اصلی | ادعای سند | وضعیت واقعی | فاز اصلاحی |
|---|---|---|---|
| 0 Audit/Baseline | Completed | `docs/DEVICE_COMPATIBILITY.md` وجود ندارد؛ ADRها (بخش 12) همه Unchecked؛ Open Questions بدون پاسخ | 29 |
| 1 Foundation | Completed | تقریباً OK؛ `SleepTimerManager` به‌صورت `object` سراسری؛ Logging استاندارد ندارد | 28 |
| 2 Localization/RTL/Design | Completed | **ناقص:** انتخاب زبان/Theme وجود ندارد؛ Theme ثابت `DARK`؛ Splash/Brand Icon نیست؛ Preview نیست | 21 |
| 3 Playback Core | Completed | **ناقص:** Artwork در Metadata، مدیریت Error، Unsupported Format، `release()` و ... | 20 |
| 4 Storage/SAF | Completed | **ناقص:** SAF Folder Picker و Persistable URI Permission در UI وصل نیست؛ `StorageVolumeReceiver` ثبت/استفاده نمی‌شود | 22 |
| 5 Room/Indexer | Completed | **Blocker:** اسکنر هرگز اجرا نمی‌شود؛ `REPLACE` بدون Unique Index؛ بدون Folder Rules/Artwork/Duplicate | 19, 22 |
| 6 Library UI | Completed | **ناقص:** Search در DB نیست؛ Placeholder جستجو string اشتباه؛ Artists/Albums همان لیست Songs؛ Folders/Genre/Sort/Recent/Most Played نیست؛ Favorite خالی | 23 |
| 7 Queue/Playlist | Completed | **ناقص:** `QueueScreen` کل کتابخانه را نشان می‌دهد نه Queue واقعی؛ UI Playlist نیست؛ Reorder/Play Next/Add to Queue نیست؛ M3U و Smart Playlist نیست | 20, 23 |
| 8 Now Playing | Completed | **ناقص:** Emoji/نماد Hardcoded؛ Delete=`null`؛ Favorite، Source، Artwork، Driving Mode، Mini-player نیست | 21, 24 |
| 9 Persistence | Completed | **ناقص:** `PlaybackPersistenceManager` هیچ‌جا فراخوانی نمی‌شود؛ Queue ذخیره نمی‌شود؛ Resume اجرا نمی‌شود | 20 |
| 10 Delete/Tag | Completed | **ناقص:** نتیجه `RequiresUserConsent` هرگز اجرا نمی‌شود؛ تشخیص SAF/MediaStore اشتباه؛ همگام‌سازی Queue نیست؛ Tag Editor وجود ندارد | 24 |
| 11 Bluetooth | Completed | بخشی؛ Runtime Permission، Flow اتصال و حالت‌های UI نیاز به بازبینی | 25 |
| 12 Keys/Steering | Completed | **ناقص:** `dispatchKeyEvent` در Activity نیست؛ Mapping هیچ‌جا اعمال نمی‌شود؛ `onReset = {}`؛ Learn Mode و Conflict Detection نیست | 25 |
| 13 EQ/DSP | Completed | **ناقص:** `EqualizerManager.init()` فراخوانی نمی‌شود؛ نام Preset خام (`nameKey`) نمایش داده می‌شود؛ Custom Profile/Bass/Loudness/Balance نیست | 26 |
| 14 Advanced Playback | Completed | **Scaffold:** Crossfade و ReplayGain به Player وصل نیستند؛ UI فقط State محلی دارد | 26 |
| 15 Startup | Completed | **ناقص:** `StartupPreferences` فقط ذخیره می‌شود؛ هیچ منطق Resume/Fade-in/Safe Volume/Source Fallback نیست؛ SharedPreferences به‌جای DataStore | 27 |
| 16 Driving UX | Completed | **ناقص:** Driving Mode/Sleep Timer اثر واقعی ندارند (`tick` هیچ‌جا صدا زده نمی‌شود)؛ Voice/Widget/Screen Saver/Gesture نیست | 27 |
| 17 Online/Backup | Completed | Placeholder (طبق خود Release Notes) | 27 |
| 18 Hardening | Completed | R8 فعال است؛ Baseline Profile/Macrobenchmark/StrictMode/Instrumented tests/Migration test نیست؛ Keep ruleها بسیار باز | 28, 30 |

> **نتیجه:** تیک‌های بخش 11.2 سند اصلی باید پس از اجرای این فازها بازبینی و اصلاح شوند. تا آن زمان، وضعیت واقعی پروژه «**Prototype با UI Shell**» است، نه «Alpha قابل نصب».

---

## 1. دستورالعمل برای AI Agent

همه قوانین بخش 0 سند `NavaRide_Implementation_Plan.md` (به‌ویژه 0.1، 0.2 Localization و 0.3 چرخه پایان فاز) در این سند نیز **الزامی** است. موارد تکمیلی:

1. **به تیک‌های سند اصلی اعتماد نکن.** هر فاز اصلاحی ابتدا باید رفتار فعلی را در کد تأیید کند (بخش 11.4 سند اصلی).
2. **اصل «Wiring first»:** قبل از نوشتن کلاس جدید، بررسی کن آیا کلاس مشابهی وجود دارد که فقط وصل نشده است.
3. هر فاز باید یک **تست خودکار** برای رفتار تعمیرشده داشته باشد؛ «Build موفق» به‌تنهایی معیار قبولی نیست.
4. هر قابلیتی که واقعاً پیاده‌سازی نمی‌شود باید **از UI حذف یا به‌وضوح Unsupported** نمایش داده شود (قانون No Fake Controls). Switch/Sliderای که فقط `remember` دارد ممنوع است.
5. هیچ متن UI، Emoji یا نماد متنی (مثل `▶`, `🔀`) به‌جای Icon/stringResource نباید در Kotlin باقی بماند.
6. نتیجه هر فاز در بخش «Progress» همین سند ثبت شود و Commit با پیام تعریف‌شده انجام شود.

---

## 2. فهرست یافته‌ها (Findings)

### 2.1 Blocker — اپ بدون این‌ها عملاً کار نمی‌کند

| ID | یافته | شواهد در کد |
|---|---|---|
| B-01 | هیچ Permission خواندن مدیا در Manifest نیست (`READ_MEDIA_AUDIO` برای API 33+ و `READ_EXTERNAL_STORAGE` با `maxSdkVersion=32`) و Runtime Request هم وجود ندارد | `AndroidManifest.xml`، جست‌وجوی `READ_MEDIA` بدون نتیجه |
| B-02 | `MediaStoreScanner.scanMediaStore()` هیچ‌جا فراخوانی نمی‌شود؛ کتابخانه همیشه خالی است | `grep scanMediaStore` فقط تعریف |
| B-03 | `insertTracks` با `OnConflictStrategy.REPLACE` و PK خودکار؛ چون `contentUri` Unique نیست، هر اسکن ردیف تکراری می‌سازد؛ و در صورت Unique شدن، REPLACE مقادیر `isFavorite/playCount/lastPlayedAt` را پاک می‌کند | `TrackEntity.kt`, `TrackDao.kt` |
| B-04 | `PlaybackPersistenceManager` هیچ‌جا استفاده نمی‌شود؛ Resume/Snapshot وجود ندارد. Queue اصلاً ذخیره نمی‌شود (فقط `currentTrackUri` و Index) | `grep saveSnapshot/loadSnapshot` |
| B-05 | `fallbackToDestructiveMigration()` با `exportSchema=false` و `version=3`: ارتقای نسخه تمام داده کاربر (Favorites، Playlists) را پاک می‌کند؛ Migration Test ناممکن است | `AppContainer.kt`, `NavaRideDatabase.kt` |
| B-06 | دو نمونه `AppContainer`: یکی در `CarMusicApplication` و دیگری `by lazy` در `MainActivity` → دو Database/Controller/MediaController. بر خلاف قانون «یک مالک» | `MainActivity.kt`, `CarMusicApplication.kt` |
| B-07 | نتیجه `DeleteTrackResult.RequiresUserConsent` هرگز با `ActivityResultLauncher` اجرا نمی‌شود و `onSystemConsentGranted` فراخوانی نمی‌شود → حذف در Android 11+ عملاً هیچ اتفاقی نمی‌افتد. همچنین شرط تشخیص SAF با MediaStore اشتباه است (هر `content://` غیر MediaStore، و نیز `com.android.providers.media.documents`، SAF فرض می‌شود) | `TrackDeletionManager.kt` |

### 2.2 Functional Gap — قابلیت اعلام‌شده اما کار نمی‌کند

| ID | یافته |
|---|---|
| F-01 | `onFavoriteToggle` در `MainNavigationRoot` خالی است (`// toggle favorite`). |
| F-02 | `onDeleteClick = null` در Now Playing → دکمه حذف Now Playing وجود ندارد (نقض Acceptance Phase 10). |
| F-03 | `QueueScreen` ورودی `allTracks` (کل کتابخانه) و `currentTrackIndex = 0` می‌گیرد؛ Queue واقعی از Player خوانده نمی‌شود. `onRemoveFromQueue` خالی است. |
| F-04 | Playlist فقط Repository دارد؛ هیچ UI برای ساخت/Rename/Delete/افزودن Track نیست. Smart Playlists، M3U Import/Export، Add to Queue، Play Next و Reorder وجود ندارد. |
| F-05 | Library: تب‌های Artists/Albums همان لیست Songs هستند؛ Folders/Genre/Recently Added/Most Played/Sorting نیست. Search روی `List` در حافظه فیلتر می‌کند، Debounce ندارد و Placeholder آن `label_playlist_name_hint` است (string نامربوط). همه Trackها یک‌جا به Compose داده می‌شوند (نقض بخش 3.4/7.1). |
| F-06 | `EqualizerManager.init(sessionId)` هرگز صدا زده نمی‌شود (`audioSessionId` در Service است و UI به آن دسترسی ندارد) → همیشه «Unsupported». نام Presetها با `preset.nameKey` خام نمایش داده می‌شود (نه Localized). Slider باندها همیشه از 0 شروع می‌شود. Preset gains برای ۵ باند Hardcode شده. |
| F-07 | `CrossfadeConfig` و `ReplayGainManager` به Player وصل نیستند؛ `AdvancedPlaybackScreen` فقط State محلی دارد (Fake Control). `replayGain*` در `TrackEntity` هرگز پر نمی‌شود. |
| F-08 | `StartupSettingsScreen` فقط مقدار می‌نویسد. هیچ‌کدام از رفتارهای Auto Resume / Resume Last Track / Fade-in / Safe Volume / Last Source / Source Priority اجرا نمی‌شوند. `lastSourceId` هیچ‌جا Set نمی‌شود. |
| F-09 | `DrivingUxScreen`: Driving Mode و Sleep Timer فقط State محلی؛ `SleepTimerManager.tick` هیچ‌جا صدا زده نمی‌شود و پخش را متوقف نمی‌کند. |
| F-10 | `VehicleKeysScreen`: `onReset = {}`؛ `dispatchKeyEvent/onKeyDown` در Activity نیست؛ `mapKeyEvent` هیچ‌جا استفاده نمی‌شود؛ Learn Mode و Conflict Detection ندارد. Cast ناامن `vehicleInputAdapter as DefaultVehicleInputAdapter`. |
| F-11 | `StorageMediaSourceManager`/`StorageVolumeReceiver` تعریف شده‌اند اما SAF Picker (`ACTION_OPEN_DOCUMENT_TREE`)، `takePersistableUriPermission`، اسکن Document Tree و Hot-plug USB در UI/Container وصل نیستند. `MediaStoreScanner` همه Trackها را `sourceType=INTERNAL` ثبت می‌کند حتی USB. |
| F-12 | Tag Editor (Phase 10) اصلاً پیاده‌سازی نشده. |
| F-13 | Voice Search، Widget، Screen Saver/Anti Burn-in، Gesture، Day/Night Auto، Speed Volume پیاده‌سازی نشده‌اند (فقط متن «Unsupported» در UI). |
| F-14 | Online Services / Backup / Sync Placeholder هستند (Release Notes نیز تأیید می‌کند)؛ باید پیاده‌سازی شوند یا از UI و Checklist حذف/«Out of scope» ثبت شوند. |
| F-15 | Metadata فقط از MediaStore؛ `albumArtist`, `genre`, `discNumber`, ReplayGain, Artwork استخراج نمی‌شود. Artwork/Thumbnail Cache وجود ندارد (Placeholder حرف اول عنوان). Duplicate/Corrupt Detection و Folder Include/Exclude (Entity هست، منطق نیست) پیاده‌سازی نشده. |
| F-16 | MediaSession Metadata فاقد Artwork؛ `onPlayerError` پیام خام استثنا را به UI می‌دهد (غیر Localized)؛ رفتار «خطای Track → آهنگ بعدی» تعریف نشده؛ `Media3PlaybackController.release()` هیچ‌جا فراخوانی نمی‌شود. |
| F-17 | `MediaLibraryService` برای Browse خارجی بررسی نشده؛ رفتار `onTaskRemoved` با تست تأیید نشده. |

### 2.3 Localization / UI / Design

| ID | یافته |
|---|---|
| L-01 | انتخاب زبان (System/English/فارسی) و ذخیره آن وجود ندارد (`setApplicationLocales` استفاده نشده). |
| L-02 | Theme ثابت: `NavaRideTheme(appTheme = AppTheme.DARK)`؛ انتخاب System/Dark/Light نیست. `themes.xml` والد `android:Theme.Material.Light.NoActionBar` است → فلش سفید هنگام Launch در Dark Theme. |
| L-03 | `NowPlayingScreen` شامل متن/Emoji سخت‌کد: `"✕"`, `"🔀"`, `"⏮"`, `"▶"`, `"⏸"`, `"⏭"`, `"🔂"`, `"🔁"`, `"↩"`, `"☰"`, `"♪"`. نقض بند 0.2 (آیکون‌ها باید Material Icons + `contentDescription` ترجمه‌شده باشند). |
| L-04 | Splash Screen API، App Icon برند (`N`/موج/جاده) و Preview Composable (Dark/Light × EN/FA) وجود ندارد. |
| L-05 | `values` و `values-fa` از نظر کلیدها هم‌خوان‌اند (✔) اما تست خودکار آن وجود ندارد؛ `plurals` و فرمت زمان/عدد فارسی بررسی نشده. |
| L-06 | هیچ UI Test (Compose/RTL) وجود ندارد؛ `androidTest` فقط `ExampleInstrumentedTest` است. |
| L-07 | Touch target دکمه‌های `TrackListItem` برابر 44dp است؛ حداقل بخش 3.1/3.6 مقدار 48dp (و کنترل‌های اصلی 56dp+) است. Mini-player وجود ندارد. |
| L-08 | رفتار Insets/Dialogها روی Head Unit تست نشده. |

### 2.4 Architecture / Quality / Release

| ID | یافته |
|---|---|
| Q-01 | `PlaybackPersistenceManager` به `Dispatchers.IO` ثابت وابسته است نه `AppDispatchers`. متدهای DAO غیر-suspend‌اند؛ باید تضمین شود روی Main صدا زده نمی‌شوند (در `MainNavigationRoot` Flow مستقیم collect می‌شود). |
| Q-02 | `SleepTimerManager` به‌صورت `object` سراسری؛ بدون Lifecycle و تست Coroutine. |
| Q-03 | `StartupPreferences` و `DefaultVehicleInputAdapter` از `SharedPreferences` استفاده می‌کنند، در حالی که ADR-003 اصلی DataStore را مشخص کرده؛ `DataStore` در Dependencyها نیست. |
| Q-04 | Logging استاندارد و `StrictMode` (Debug) وجود ندارد؛ استثناها بی‌صدا بلعیده می‌شوند (`catch (e: Exception) { capability = Unsupported }`). |
| Q-05 | Proguard: `-keep class kotlin.** { *; }`, `-keep class kotlinx.** { *; }` و `-keep class androidx.media3.** { *; }` اندازه APK را بی‌دلیل بزرگ و R8 را عملاً بی‌اثر می‌کند. |
| Q-06 | Dependencyها قدیمی/ناهماهنگ‌اند: `lifecycle-runtime-ktx 2.6.1`، `activity-compose 1.8.0`، `core-ktx 1.10.1`، `media3 1.5.1` با `targetSdk 37`. `lifecycle-runtime-compose` اضافه نشده و UI از `collectAsState()` استفاده می‌کند. DataStore، Paging، AppCompat (Locale)، Splash، Window-size-class، Image loader و Test libraries (Compose UI test در حد کافی، Room testing) اضافه نشده‌اند. |
| Q-07 | فقط 39 تست Unit روی مدل‌ها/Helperها؛ بدون تست Room DAO، Migration، Scanner، Deletion، Controller، Compose UI و `androidTest` واقعی. |
| Q-08 | `docs/DEVICE_COMPATIBILITY.md` نیست؛ ADR-001…007 در سند اصلی Unchecked است؛ Handoff Log فازهای 11–18 ثبت نشده؛ تعداد تست‌ها (39 در برابر 11 در Handoffهای قبلی) ناهم‌خوان است. |
| Q-09 | `.kotlin/` در `git status` Untracked است؛ باید به `.gitignore` اضافه شود. |
| Q-10 | `allowBackup="true"` همراه با دیتابیس شامل نام/مسیر فایل‌ها: `backup_rules`/`data_extraction_rules` باید Review شوند (بخش 7.3 Privacy). `PlaybackService` با `exported="true"` است؛ ورودی‌ها اعتبارسنجی/محدود شوند. |

---

## 3. اولویت‌بندی فازهای اصلاحی

```text
P0 (Blocker)       : Phase 19, 20
P1 (Core feature)  : Phase 21, 22, 23, 24
P2 (Hardware/Opt.) : Phase 25, 26, 27
P3 (Release)       : Phase 28, 29, 30
```

**قانون:** فازها به ترتیب اجرا شوند؛ هر فاز Buildable، دارای تست و دارای Commit جداگانه باشد.

---

## Phase 19 — Critical Wiring, Permissions & Library Bootstrap

**هدف:** اپ پس از نصب بتواند واقعاً آهنگ‌های دستگاه را پیدا و نمایش دهد و داده کاربر با اسکن دوباره از بین نرود.

### Tasks

- [ ] ادغام `AppContainer` به یک نمونه: Activity باید از `(application as CarMusicApplication).container` استفاده کند (حذف `by lazy { AppContainer(...) }` در `MainActivity`).
- [ ] اضافه کردن Permissionهای Manifest:
  - `READ_MEDIA_AUDIO` (API 33+)
  - `READ_EXTERNAL_STORAGE` با `android:maxSdkVersion="32"`
  - `POST_NOTIFICATIONS` (API 33+) برای Notification پخش
  - بازبینی Permissionهای Bluetooth (فقط در صورت استفاده واقعی؛ `neverForLocation` برای `BLUETOOTH_SCAN`).
- [ ] ساخت `PermissionState` و Banner/Screen درخواست مجوز (Rationale دوزبانه؛ حالت Denied/Permanently Denied با Action به Settings سیستم).
- [ ] راه‌اندازی اسکن اولیه پس از دریافت Permission؛ دکمه «Rescan» در Library؛ نمایش `ScanProgress` (فایل‌های بررسی‌شده، یافت‌شده، خطا).
- [ ] اصلاح مدل Room:
  - Unique Index روی `(sourceId, contentUri)` برای `TrackEntity`.
  - جایگزینی `REPLACE` با Upsert واقعی (Insert-ignore + Update فقط ستون‌های Metadata) تا `isFavorite/playCount/lastPlayedAt` حفظ شود.
  - اسکن تفاضلی: مقایسه `modifiedAt/size` و حذف فقط فایل‌های ناموجود، همه در یک Transaction (`withTransaction`).
  - `exportSchema = true` و تنظیم `room.schemaLocation` در Gradle.
  - حذف `fallbackToDestructiveMigration()` و نوشتن Migration واقعی (یا اگر نسخه‌ای منتشر نشده، Baseline کردن Version فعلی و ثبت ADR).
- [ ] اصلاح `MediaStoreScanner`: Cursor Batching (Chunk 200–500 تایی) با Insert میانی، بررسی `isActive` برای Cancellation، `sourceType` صحیح برای Removable، و عدم استفاده از پیام‌های خطای خام (به‌جای آن `ScanError` کدی که در UI ترجمه شود).
- [ ] تست: Scan دوباره Duplicate نمی‌سازد، Favorite حفظ می‌شود، فایل حذف‌شده پاک می‌شود، Cancellation وسط Scan.

### Acceptance Criteria

- روی دستگاه/Emulator با فایل موسیقی، پس از اعطای Permission، لیست Songs پر می‌شود.
- اسکن دوم تعداد ردیف را تغییر نمی‌دهد و Favoriteها باقی می‌مانند.
- فقط یک `AppContainer` و یک `MediaController` در طول عمر پروسس ساخته می‌شود.
- هیچ Migration مخرب بی‌صدا اجرا نمی‌شود و فایل `schemas/*.json` Commit شده است.

**Commit message:** `fix: wire media permissions scanner and non-destructive library persistence`

---

## Phase 20 — Playback Hardening, Queue Truth & Real Resume

**هدف:** Playback Service تنها منبع حقیقت باشد؛ Queue واقعی نمایش و ذخیره شود؛ Resume واقعاً کار کند.

### Tasks

- [ ] `PlaybackController` را گسترش بده: `queue: StateFlow<List<QueueItem>>`، `currentIndex`، `addToQueue`, `playNext`, `removeFromQueue(index)`, `moveQueueItem(from,to)`, `clearQueue`, `setVolume`.
- [ ] `QueueScreen` از `playbackController.queue` تغذیه شود (نه `allTracks`) و Track جاری را هایلایت کند؛ Reorder با حفظ Track جاری (`moveMediaItem`)؛ Clear Queue با Confirm Dialog.
- [ ] اتصال `PlaybackPersistenceManager`:
  - ذخیره Snapshot هنگام Pause، Seek، تغییر Track، تغییر Queue و Checkpoint دوره‌ای (10–15 ثانیه) فقط هنگام پخش.
  - جدول `playback_queue_items(position, trackId/uri)` در کنار Snapshot (بخش 6.3)؛ ذخیره در یک Transaction.
  - ذخیره `appVolume` و `lastSourceId` واقعی (به‌جای مقدار ثابت `"internal_storage"`).
- [ ] Restore در شروع: اگر `autoResume` فعال است Queue و Position بازیابی شود؛ `prepare()` بدون `play()` مگر تنظیم کاربر؛ Trackهای ناموجود/Source غایب Skip شوند و پیام Localized نمایش داده شود؛ بدون شروع ناخواسته صدا قبل از آماده بودن Audio route.
- [ ] `playCount/lastPlayedAt`: افزایش هنگام عبور از آستانه (مثلاً 30 ثانیه یا 50%) نه در شروع.
- [ ] Error Handling: `PlaybackError` sealed type (Unsupported format / File not found / Source unavailable / Permission / Unknown) به‌جای `localizedMessage`؛ Skip خودکار به Track بعد با سقف خطای متوالی؛ Snackbar/Banner دوزبانه.
- [ ] MediaSession/Notification: Artwork، `albumArtist/trackNumber` در `MediaMetadata`.
- [ ] `Media3PlaybackController.release()` در چرخه عمر مناسب فراخوانی شود؛ `collectAsStateWithLifecycle` به‌جای `collectAsState`.
- [ ] تأیید رفتار `onTaskRemoved` با تست.
- [ ] تست‌های Room برای ذخیره/بازیابی Snapshot و Queue.

### Acceptance Criteria

- پس از Kill پروسس و اجرای دوباره، Queue، Track جاری و Position (با تلورانس چند ثانیه) بازیابی می‌شود.
- Queue UI دقیقاً محتوای Player را نشان می‌دهد؛ Reorder، Remove و Play Next کار می‌کنند و Track جاری عوض نمی‌شود.
- فایل خراب/حذف‌شده باعث Crash یا حلقه بی‌پایان نمی‌شود.
- هر Tick Position باعث نوشتن DB نمی‌شود.

**Commit message:** `feat: make playback queue authoritative and implement real session resume`

---

## Phase 21 — Settings, Language, Theme, Branding & Localization Compliance

**هدف:** رفع نقض‌های Phase 2 و قانون 0.2 (بدون Hardcode) و تکمیل هویت برند.

### Tasks

- [ ] اضافه کردن `androidx.datastore:datastore-preferences` و ساخت `SettingsRepository` (Flow-based) برای زبان، Theme، Startup، Playback، Driving. مهاجرت یک‌باره از `SharedPreferences` فعلی (`StartupPreferences`, `vehicle_key_mappings`).
- [ ] Settings → Language: `System default / English / فارسی` با `AppCompatDelegate.setApplicationLocales` (افزودن `androidx.appcompat`) و `localeConfig` برای API 33+؛ ذخیره/بازیابی پس از Restart؛ تغییر زبان پخش را قطع نکند.
- [ ] Settings → Appearance: `System / Dark / Light`؛ حذف مقدار ثابت `AppTheme.DARK` در `MainActivity`؛ پیش‌فرض Dark.
- [ ] اصلاح `themes.xml` (والد Dark، `windowBackground` برابر `NavaMidnight`) و نصب `androidx.core:core-splashscreen` با `installSplashScreen()`.
- [ ] جایگزینی تمام Emoji/متن‌های سخت‌کد در `NowPlayingScreen` با `Icons` و `contentDescription = stringResource(...)`؛ اسکریپت/Lint برای تشخیص `Text("...")` ثابت.
- [ ] اصلاح `LibraryScreen`: Placeholder جستجو با کلید مناسب (`search_hint`)؛ بازبینی همه `contentDescription = null`.
- [ ] افزایش Touch target ها به ≥ 48dp (کنترل‌های اصلی ≥ 56dp).
- [ ] طراحی Adaptive Icon برند NavaRide (نشان N + موج + جاده، بدون متن) و نسخه Monochrome؛ در صورت نبود Asset نهایی، Placeholder مستند.
- [ ] `@Preview` برای صفحه‌های اصلی در 4 ترکیب (Dark/Light × EN/FA) و Landscape.
- [ ] تست Localization: کلیدهای `values` و `values-fa` برابر؛ Placeholderهای `%s/%d` هم‌خوان؛ `plurals` برای شمارنده آهنگ؛ Lint `HardcodedText`.
- [ ] تست Compose RTL (جهت، ترتیب کنترل‌ها، آیکون‌های جهت‌دار)؛ بررسی BiDi و ارقام.

### Acceptance Criteria

- زبان و Theme از تنظیمات تغییر می‌کند، پس از Restart حفظ می‌شود و پخش قطع نمی‌شود.
- `grep` برای متن/Emoji در Composableها نتیجه‌ای ندارد.
- Launch بدون فلش سفید.
- تست RTL و Localization پاس می‌شود.

**Commit message:** `feat: add language theme settings and remove hardcoded UI text`

---

## Phase 22 — Storage Sources, SAF/USB Scanning & Library Metadata

**هدف:** پشتیبانی واقعی از USB/Folder و غنی‌سازی Metadata.

### Tasks

- [ ] UI «Sources»: لیست Sourceها (Internal، USB، SAF Folders) با وضعیت (Available/Disconnected/Permission Required)، Add Folder با `OpenDocumentTree` + `takePersistableUriPermission`، حذف Source، Rescan.
- [ ] ثبت/لغو `StorageVolumeReceiver` (یا `StorageManager` callbacks) با Lifecycle درست؛ اسکن خودکار هنگام اتصال؛ علامت‌گذاری Trackها `UNAVAILABLE` هنگام جدا شدن (نه حذف) و بازگشت به `AVAILABLE` هنگام اتصال مجدد.
- [ ] `DocumentTreeScanner` با `DocumentsContract.buildChildDocumentsUriUsingTree` (Query مستقیم)، Batch، Cancellation و Progress؛ مدیریت قطع USB وسط اسکن بدون از دست دادن نتایج قبلی.
- [ ] Metadata تکمیلی با `MediaMetadataRetriever` (IO محدود): albumArtist، genre، disc، ReplayGain tags، Unicode/Persian.
- [ ] Artwork: استخراج Lazy + Cache دیسکی (Thumbnail ~256px) و `albumArtCacheKey`؛ Image loader سبک (ADR) یا Cache دستی.
- [ ] Folder Rules: UI و منطق Include-only/Exclude (`FolderRuleEntity`) در اسکن و Query.
- [ ] Duplicate detection سبک (size + duration + title/artist) و علامت‌گذاری فایل خراب بدون توقف اسکن.
- [ ] Source Priority/Fallback در مدل Settings.
- [ ] تست‌ها: Fake SAF provider، قطع USB وسط اسکن، Persian metadata، Exclusion.

### Acceptance Criteria

- کاربر Folder/USB را انتخاب می‌کند و آهنگ‌ها با Source صحیح ظاهر می‌شوند.
- Permission پس از Restart باقی می‌ماند؛ در صورت Revoke وضعیت `PERMISSION_REQUIRED` نمایش داده می‌شود.
- جدا شدن USB وسط پخش/اسکن بدون Crash و با پیام Localized مدیریت می‌شود.

**Commit message:** `feat: add SAF and removable source scanning with richer metadata and artwork`

---

## Phase 23 — Library, Search, Playlists & Smart Collections (Real Implementation)

**هدف:** تکمیل Phase 6 و 7 مطابق Acceptance (مقیاس 10k+).

### Tasks

- [ ] `LibraryViewModel` با `StateFlow<LibraryUiState>`؛ حذف بارگذاری کل `allTracks` در UI.
- [ ] Queryهای Room: Paging 3 یا `LIMIT/OFFSET` برای Songs؛ Queryهای `GROUP BY` برای Artists/Albums/Genres؛ Folders، Recently Added، Recently Played، Most Played.
- [ ] Search دیتابیس‌محور (LIKE یا FTS4) با Debounce (250–300ms) و `flatMapLatest` روی Title/Artist/Album/FileName.
- [ ] Sorting (Title/Artist/Album/Date/Duration، صعودی/نزولی) و ذخیره انتخاب.
- [ ] `contentType` و Stable Key در `LazyColumn`؛ Favorite واقعی (`TrackRepository.setFavorite`).
- [ ] صفحه جزئیات Artist/Album/Folder/Genre با Play/Shuffle All.
- [ ] Action Menu هر Track: Play، Add to Queue، Play Next، Add to Playlist، Favorite، Delete File (Phase 24)، Info.
- [ ] Playlist UI: ساخت/Rename/Delete/Reorder، افزودن/حذف Track (Remove from Playlist ≠ Delete File).
- [ ] Smart Playlists (Recently Played/Most Played/Recently Added) بر اساس Query و `smartRuleJson`.
- [ ] Import/Export M3U/M3U8 با SAF؛ گزارش آیتم‌های Unresolved.
- [ ] Mini-player ثابت در پایین صفحه‌ها.
- [ ] تست حجم: Seed 20k Track، اندازه‌گیری Query و Scroll؛ تست RTL.

### Acceptance Criteria

- 10k–20k Track بدون Freeze و با Query تدریجی نمایش داده می‌شود.
- Search سنگین روی Main Thread اجرا نمی‌شود و تب‌های Artists/Albums/Folders واقعاً گروه‌بندی می‌کنند.
- حذف از Playlist هرگز فایل را پاک نمی‌کند (تست).

**Commit message:** `feat: implement database-backed library browsing playlists and smart collections`

---

## Phase 24 — Now Playing Completion, Safe Delete Flow & Tag Editor

**هدف:** تکمیل Phase 8 و 10 و رفع B-07.

### Tasks

- [ ] Now Playing: Album Art واقعی، Album، Source Badge، Favorite، Delete (Track محلی)، Queue، Details (Format/Bitrate/Sample rate)، elapsed/remaining.
- [ ] جداسازی Recomposition: خواندن Position فقط در Composable کوچک Seekbar (Flow جداگانه) تا کل صفحه Recompose نشود.
- [ ] Driving Mode واقعی (دکمه‌های بزرگ‌تر، UI ساده‌تر، مخفی‌کردن عملیات پرخطر).
- [ ] Mini-player و Now Playing متصل به یک `PlaybackViewModel` مشترک.
- [ ] Delete Flow کامل:
  - `DeleteViewModel` با State: `Idle → Confirming → AwaitingConsent → Deleting → Success/Failure`.
  - `rememberLauncherForActivityResult(StartIntentSenderForResult)` در UI و ارسال نتیجه به Manager.
  - تشخیص صحیح MediaStore در برابر SAF (`DocumentsContract.isDocumentUri` + Authority)؛ API 30+ `createDeleteRequest`؛ API 29 `RecoverableSecurityException`؛ API 24–28 حذف مستقیم با Permission.
  - فقط پس از تأیید واقعی: حذف از Room، Queue (Player)، Playlistها، Cache؛ اگر Track جاری بود: رفتن اتمیک به Track بعد یا Stop.
  - Cancel/Denial هیچ تغییری ندهد.
  - `ConfirmDeleteDialog` نام فایل، Source و جمله «فایل اصلی حذف خواهد شد» را نشان دهد؛ مجزا از «Remove from Queue».
  - مخفی/غیرفعال‌کردن Delete برای Bluetooth/Remote.
  - پیام‌های خطای Localized (نه `AppException` با متن انگلیسی خام).
- [ ] Tag Editor: خواندن Metadata، ویرایش فیلدهای مجاز، نوشتن اتمیک (کپی موقت → نوشتن → جایگزینی) فقط برای فرمت/Providerهای قابل نوشتن؛ عدم پشتیبانی → پیام روشن؛ غیرفعال در حالت حرکت خودرو فقط در صورت سیگنال معتبر.
- [ ] تست‌ها: Fake ContentResolver برای Cancel/Deny/Success؛ «Remove from Playlist» فایل را حذف نمی‌کند؛ تست Compose دکمه Delete در هر دو محل.

### Acceptance Criteria

- Delete روی API 30+ پنجره Consent سیستم را نشان می‌دهد و فقط پس از تأیید حذف می‌کند.
- Cancel/Denial فایل و Library را دست‌نخورده می‌گذارد.
- حذف Track در حال پخش، Queue را سازگار نگه می‌دارد.

**Commit message:** `feat: complete now playing and implement consent-based safe delete with tag editing`

---

## Phase 25 — Bluetooth, Media Keys & Steering Wheel (Actually Wired)

**هدف:** رفع شکاف‌های Phase 11 و 12.

### Tasks

- [ ] Bluetooth: Runtime Permission Flow (`BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`) با Rationale؛ حالت‌ها: Unsupported / Disabled (Action سیستمی) / Permission Denied / Scanning / Connected؛ Observe واقعی وضعیت اتصال بدون ادعای زودهنگام؛ تفکیک شفاف Input در برابر Output.
- [ ] منبع Bluetooth در Source Selector و بازگشت به Source قبلی هنگام قطع.
- [ ] Steering/Keys:
  - Override `dispatchKeyEvent`/`onKeyDown` در Activity و ارسال به `VehicleInputAdapter.mapKeyEvent`؛ اجرای Action روی `PlaybackController` (Play/Pause/Next/Prev)؛ Volume فقط روی Volume Player اپ مگر سیاست دیگری مستند شود.
  - Learn Mode: انتخاب Action → انتظار KeyEvent واقعی → ذخیره → تست؛ Conflict Detection؛ Reset واقعی (حذف `onReset = {}`).
  - جلوگیری از Override کلیدهای حیاتی سیستم (Home/Back/Power).
  - بررسی Media Buttons در Background از طریق MediaSession.
  - جایگزینی cast ناامن با متد در Interface (`getEffectiveMappings()`).
  - مستندسازی کلیدهایی که Firmware نمی‌رساند در `docs/DEVICE_COMPATIBILITY.md`.
- [ ] تست‌ها: Unit برای Conflict و Reset؛ تست Compose Learn Flow؛ `NOT VERIFIED ON HARDWARE` برای Head Unit.

### Acceptance Criteria

- فشردن کلید رسانه/فرمان اکشن درست را اجرا می‌کند و Mapping پس از Restart می‌ماند.
- Bluetooth در دستگاه بدون سخت‌افزار/بدون A2DP Sink صادقانه Unsupported است و Crash نمی‌کند.

**Commit message:** `feat: wire runtime bluetooth flow and physical key mapping`

---

## Phase 26 — Audio DSP, Equalizer, Crossfade & ReplayGain (Real Audio Path)

**هدف:** تبدیل Scaffoldهای Phase 13 و 14 به قابلیت واقعی یا حذف صادقانه.

### Tasks

- [ ] Equalizer: ارائه `audioSessionId` از Service به UI (Custom `SessionCommand`/extras)، فراخوانی `EqualizerManager.init` پس از ساخت Player و `release` هنگام تغییر Session/Destroy؛ خواندن Band count/range واقعی؛ مقدار اولیه Slider از `getBandLevel`.
- [ ] Presetها بر اساس تعداد واقعی باند (Interpolation) نه آرایه ثابت ۵تایی؛ نام Preset از string resource؛ دو Custom Profile قابل ذخیره و انتخاب Profile فعال؛ Reset.
- [ ] BassBoost و LoudnessEnhancer با `strengthSupported` و محدودیت امن؛ Balance/Fader/Subwoofer فقط با `DspAdapter` واقعی وگرنه Unsupported.
- [ ] ReplayGain: Parse تگ‌ها در Scanner؛ اعمال Gain با Clipping Guard؛ تفکیک ReplayGain از Normalization و Loudness (قانون 4.8).
- [ ] Gapless: تأیید رفتار ExoPlayer Track-to-Track.
- [ ] Crossfade: اگر پیاده‌سازی واقعی ممکن نیست (نیاز به AudioProcessor/دو Player)، گزینه را **از UI حذف یا Unsupported** نمایش بده؛ اگر پیاده‌سازی می‌شود، با تست CPU روی سخت‌افزار ضعیف. `AdvancedPlaybackScreen` باید به Settings واقعی و Player وصل باشد.
- [ ] Format Capability با `MediaCodecList` برای MP3/AAC/FLAC/WAV/OGG/OPUS؛ Hi-Res/ALAC فقط پس از تست.
- [ ] تست‌ها: Unit برای mapping Preset→Bands، ReplayGain/Clipping؛ Instrumented برای عدم نشت Effect.

### Acceptance Criteria

- تغییر EQ روی Player واقعاً اعمال می‌شود و Unsupported بودن صادقانه نشان داده می‌شود.
- هیچ Control جعلی (Switch/Slider بدون اثر) باقی نمی‌ماند.
- Effectها پس از Release آزاد می‌شوند و Volume jump ایجاد نمی‌شود.

**Commit message:** `feat: connect equalizer replaygain and honest advanced playback controls`

---

## Phase 27 — Startup Automation, Sleep Timer, Driving Extras & Optional Services

**هدف:** تکمیل یا صادقانه‌سازی Phase 15–17.

### Tasks

- [ ] Startup: Auto Resume، Resume Last Track/Position، Remember Source/Queue/Shuffle/Repeat، App Volume، Safe Startup Volume، Startup Fade-In، Source Priority/Fallback؛ نمایش وضعیت پشتیبانی Auto Start (Android 15+ Boot→mediaPlayback ممنوع) بدون وعده غیرواقعی.
- [ ] `IgnitionStateProvider`: تبدیل به `Flow<IgnitionState>`؛ اتصال به Resume/Pause فقط با Adapter واقعی؛ مستندسازی «Unknown».
- [ ] Sleep Timer: تبدیل `object SleepTimerManager` به کلاس Inject‌شده با Coroutine؛ توقف واقعی پخش (Fade-out اختیاری)؛ نمایش زمان باقی‌مانده در Now Playing؛ تست با Test Dispatcher.
- [ ] Day/Night Auto فقط با سیگنال معتبر (وگرنه دستی)؛ Gesture اختیاری و مکمل دکمه‌ها.
- [ ] Voice Search / Widget / Screen Saver + Anti Burn-in / Speed Volume: یا پیاده‌سازی با API رسمی یا حذف از UI و ثبت «Deferred» در ADR.
- [ ] Online Services/Backup/Sync: تصمیم محصولی: (الف) Backup/Restore محلی (Export/Import JSON از Playlist/Favorites/Settings با SAF، بدون ارسال به سرور) و حذف Online Radio/Sync از UI؛ یا (ب) حذف کامل `OnlineServicesScreen`. هیچ Placeholder قابل‌دیدنی نماند.
- [ ] بازبینی `backup_rules`/`data_extraction_rules` و `allowBackup`.

### Acceptance Criteria

- هر گزینه Startup رفتار قابل مشاهده دارد یا کاملاً مخفی/Unsupported است.
- Sleep Timer پخش را در زمان تعیین‌شده متوقف می‌کند (تست خودکار).
- هیچ بخش UI «Placeholder» یا Fake باقی نمی‌ماند.

**Commit message:** `feat: implement startup resume sleep timer and prune unsupported extras`

---

## Phase 28 — Test Coverage, Observability & Architecture Cleanup

**هدف:** رفع Q-01…Q-07 و ایجاد شبکه ایمنی کیفی.

### Tasks

- [ ] به‌روزرسانی Dependencyها (با ADR و تست Build) به نسخه‌های Stable: `lifecycle` (+ `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`)، `activity-compose`، `core-ktx`، `media3`، `appcompat`، `datastore`، `paging`، `core-splashscreen`.
- [ ] جایگزینی `collectAsState()` با `collectAsStateWithLifecycle()`.
- [ ] ViewModelها (`LibraryViewModel`, `PlaybackViewModel`, `SettingsViewModel`, `DeleteViewModel`) با Factory دستی از `AppContainer` (بدون DI Framework).
- [ ] `AppLogger` (Tag/Level، بدون نام فایل شخصی)، جایگزینی catchهای خاموش؛ `StrictMode` در Debug.
- [ ] استفاده یکسان از `AppDispatchers`؛ DAOها `suspend`/Flow و تضمین عدم اجرا روی Main.
- [ ] تست‌ها:
  - Room: DAO، Migration (`MigrationTestHelper`)، Transaction حذف Track/Queue.
  - Unit: ViewModelها، Scanner با Fake، PlaybackError mapping، Settings.
  - Compose UI: Now Playing، Delete vs Remove، Language switch، RTL، Empty/Error/Permission.
  - Instrumented: MediaSession + Service، Activity recreation در حین پخش.
- [ ] حذف `ExampleUnitTest`/`ExampleInstrumentedTest` یا جایگزینی با تست واقعی؛ اجرای `./gradlew lint` و رفع Errorها.
- [ ] افزودن `.kotlin/` به `.gitignore`.

### Acceptance Criteria

- `./gradlew test lint assembleDebug` و `connectedDebugAndroidTest` (Emulator) موفق است.
- هیچ `catch` خاموش بدون Log باقی نمانده.
- برای Scanner/Persistence/Delete/Queue تست وجود دارد.

**Commit message:** `chore: raise test coverage logging and lifecycle-aware architecture`

---

## Phase 29 — Documentation, ADR & Handoff Reconciliation

**هدف:** مستندات با واقعیت کد هم‌خوان شوند (رفع Q-08).

### Tasks

- [ ] ساخت `docs/DEVICE_COMPATIBILITY.md` (ماتریس: Android API، SoC، RAM، A2DP Sink، DSP، Keys، USB، Auto Start) با مقدار `Unknown` برای موارد نامعلوم.
- [ ] ثبت ADR-001 تا ADR-007 (و ADR جدید برای DataStore، Paging، AppCompat Locale، تصمیم درباره Crossfade/Online) و Check کردن آن‌ها.
- [ ] تکمیل Handoff Log فازهای 11–18 و اصلاح ناهم‌خوانی تعداد تست‌ها.
- [ ] اصلاح بخش 11.1/11.2 سند اصلی بر اساس وضعیت واقعی (یا ارجاع به این سند).
- [ ] پاسخ به Open Questions (بخش 13) یا ثبت Unknown با مسئول پیگیری.
- [ ] به‌روزرسانی `docs/RELEASE_NOTES.md` (بدون ادعای قابلیت‌های Placeholder) و Known Limitations.
- [ ] README کوتاه (Build، Run، تست، ساختار پکیج).

### Acceptance Criteria

- هیچ ادعای «Completed» بدون شواهد کد/تست در اسناد نمانده است.
- ADRها و Device Matrix موجود و به‌روزند.

**Commit message:** `docs: reconcile plan status adrs and device compatibility matrix`

---

## Phase 30 — Performance, Release Build & Hardware Verification

**هدف:** رفع Q-05 و تکمیل بخش‌های واقعی Phase 18.

### Tasks

- [ ] Proguard/R8: حذف `-keep` کلی برای `kotlin.**`, `kotlinx.**`, `androidx.media3.**`؛ تکیه بر Consumer Rules؛ تست `assembleRelease` و تأیید Room/Media3/Compose در Release.
- [ ] Release Signing Config (Keystore خارج از Repository) و Build Variant `benchmark`.
- [ ] Baseline Profile + Macrobenchmark (Cold Start، Library Scroll، Now Playing).
- [ ] Profiling RAM/CPU/Frame timing؛ تست 10k–20k Track؛ Scan USB حجیم؛ Playback طولانی (8 ساعت) و Leak (LeakCanary در Debug).
- [ ] بازبینی Manifest: Permissionهای غیرضروری، `exported` سرویس، `allowBackup`، `usesCleartextTraffic=false`.
- [ ] تست ماتریس API (24، 29، 30، 33، 34+): Storage، Delete، Notification، Foreground Service.
- [ ] تست دستی Head Unit (جدول بخش 9.5 سند اصلی) با ثبت `VERIFIED / NOT VERIFIED ON HARDWARE`.
- [ ] Release Notes نهایی و Known Limitations.

### Acceptance Criteria

- Release Build با R8 نصب‌شدنی و بدون Crash در مسیرهای اصلی است.
- اعداد Performance از دستگاه واقعی ثبت شده‌اند (نه مقادیر ساختگی).
- موارد Verify‌نشده به‌صراحت در Release Notes آمده‌اند.

**Commit message:** `perf: finalize release hardening baseline profile and device verification`

---

## 4. Definition of Done — اصلاحیه

علاوه بر بخش 15 سند اصلی، پروژه تنها زمانی «تکمیل‌شده» است که:

- [ ] روی دستگاه/Emulator تازه، با اعطای Permission، کتابخانه پر شود و آهنگ پخش شود (Smoke Test ثبت‌شده).
- [ ] Favorites، Delete، Remove from Queue، Playlist، Search، EQ، Language، Theme واقعاً اثر داشته باشند.
- [ ] هیچ کنترل UI جعلی (Switch/Slider/Button بدون اثر) یا Placeholder باقی نمانده باشد.
- [ ] هیچ متن/Emoji سخت‌کد در Kotlin UI وجود نداشته باشد.
- [ ] Resume بعد از Process Kill تست خودکار یا دستی ثبت‌شده داشته باشد.
- [ ] هیچ Migration مخرب بدون اطلاع کاربر وجود نداشته باشد.
- [ ] `./gradlew test lint assembleDebug assembleRelease` و تست‌های Instrumented موفق باشند.
- [ ] اسناد (`NavaRide_Implementation_Plan.md`، Release Notes، ADR، Device Matrix) با وضعیت واقعی هم‌خوان باشند.

---

## 5. Progress & Handoff (برای به‌روزرسانی توسط Agent)

### 5.1 Current Status

- **Current phase:** `Phase 19 — Not started`
- **Last verified baseline commit:** `2530933`
- **Build status at audit time:** `Not re-run by auditor (static code review only)`
- **Known blockers:** B-01 … B-07 (بخش 2.1)

### 5.2 Phase Checklist

- [ ] Phase 19 — Critical Wiring, Permissions & Library Bootstrap
- [ ] Phase 20 — Playback Hardening, Queue Truth & Real Resume
- [ ] Phase 21 — Settings, Language, Theme, Branding & Localization Compliance
- [ ] Phase 22 — Storage Sources, SAF/USB Scanning & Library Metadata
- [ ] Phase 23 — Library, Search, Playlists & Smart Collections
- [ ] Phase 24 — Now Playing Completion, Safe Delete Flow & Tag Editor
- [ ] Phase 25 — Bluetooth, Media Keys & Steering Wheel
- [ ] Phase 26 — Audio DSP, Equalizer, Crossfade & ReplayGain
- [ ] Phase 27 — Startup Automation, Sleep Timer, Driving Extras & Optional Services
- [ ] Phase 28 — Test Coverage, Observability & Architecture Cleanup
- [ ] Phase 29 — Documentation, ADR & Handoff Reconciliation
- [ ] Phase 30 — Performance, Release Build & Hardware Verification

### 5.3 Handoff Log

> مدخل‌های جدید را به ابتدای این بخش اضافه کنید (با قالب بخش 11.3 سند اصلی).

---

## 6. محدودیت این Audit

- این بررسی **ایستا** (Static Code Review) بود؛ Build، Test و اجرا روی دستگاه در این مرحله انجام نشده است. ادعای «Blocker» برای B-01/B-02 بر اساس نبود Permission در Manifest و نبود هرگونه فراخوانی اسکنر در کد است و باید در Phase 19 با اجرای واقعی تأیید شود.
- هیچ قابلیت وابسته به سخت‌افزار (A2DP Sink، DSP، Steering، Ignition) قابل بررسی نبود و همگی `NOT VERIFIED ON HARDWARE` باقی می‌مانند.
