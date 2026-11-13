# کارهای باقی‌مانده — فقط فیچرهای اصلی (بدون Migration، بدون موارد اضافی)

> مبنا: HEAD `2df90aa`. Build و تست‌ها پاس هستند. فقط فازهای 31 و 32 انجام شده‌اند. بقیه فازها (33–41) در کد اثری ندارند.
> دامنه این سند عمداً کوچک است: فقط چیزهایی که برای یک موزیک‌پلیر کاربردی طبق سند اصلی لازم است.

## Phase A — Favorite و Delete (فیچر اصلی طبق سند 4.4)
- [ ] `onFavoriteToggle` در `MainNavigationRoot` (هنوز `// toggle favorite`) را به `trackRepository.setFavorite` وصل کن؛ Favorite در Now Playing هم.
- [ ] Delete: نتیجه `deleteTrack` الان نادیده گرفته می‌شود. `RequiresUserConsent` را با `StartIntentSenderForResult` اجرا کن؛ فقط با `RESULT_OK` از Room/Queue/Playlist حذف کن؛ Cancel بدون تغییر.
- [ ] دکمه Delete در Now Playing (الان `onDeleteClick = null`) برای Track محلی؛ مخفی برای Bluetooth/Remote.
- [ ] `ConfirmDeleteDialog`: نام فایل + Source + «فایل اصلی حذف می‌شود»؛ جدا از Remove from Queue.
- [ ] اگر Track در حال پخش حذف شد: از Queue پلیر حذف شود و پخش به آهنگ بعد برود.

## Phase B — زبان و Theme (سند 0.2 و Phase 2)
- [ ] انتخاب زبان System/English/فارسی با `AppCompatDelegate.setApplicationLocales` و ذخیره (SharedPreferences/DataStore، هرکدام ساده‌تر است).
- [ ] انتخاب Theme System/Dark/Light (الان `AppTheme.DARK` ثابت در `MainActivity`)؛ پیش‌فرض Dark.
- [ ] هر متن/Emoji سخت‌کد باقی‌مانده در UI (مثلاً `"♪"` در `NowPlayingScreen`) → Icon/stringResource.

## Phase C — اتصال قابلیت‌هایی که فقط UI هستند (سند: «No Fake Controls»)
برای هرکدام: یا وصل کن، یا از UI حذف کن.
- [ ] **Equalizer:** `EqualizerManager.init(audioSessionId)` هیچ‌جا صدا زده نمی‌شود → همیشه Unsupported. Session ID را از Service بگیر و init کن؛ نام Preset از string resource.
- [ ] **کلیدهای فرمان/رسانه:** `dispatchKeyEvent` در Activity نیست و `onReset = {}` خالی است. Mapping را به `PlaybackController` وصل کن و Reset را واقعی کن.
- [ ] **Sleep Timer:** `tick` هیچ‌جا صدا زده نمی‌شود؛ پخش را متوقف کن یا گزینه را حذف کن.
- [ ] **Startup (Auto Resume، Fade-in…) / Crossfade / ReplayGain / Driving Mode / Online Services:** فقط آنچه ساده و واقعی است وصل شود (Auto Resume با `restoreSession` که الان وجود دارد)؛ بقیه از UI حذف شوند.

## Phase D — پاک‌سازی نهایی
- [ ] بخش 11.1/11.2 سند اصلی و `docs/DEVICE_COMPATIBILITY.md` را با وضعیت واقعی هم‌خوان کن (فقط `Implemented` / `Not implemented` / `NOT VERIFIED ON HARDWARE`).
- [ ] هر Commit باید تغییر کد واقعی داشته باشد.

## حذف‌شده عمداً از دامنه
Migration، Baseline Profile/Macrobenchmark، Paging، ViewModel refactor، به‌روزرسانی Dependencyها، ADR، Tag Editor، M3U، Smart Playlist اضافه، Voice/Widget/Screen Saver، Backup/Sync، Release signing.
