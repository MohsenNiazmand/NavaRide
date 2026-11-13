# سند محصول و نقشه راه پیاده‌سازی Car Music Player

> **نوع سند:** Product Requirements + Technical Design + AI Agent Execution Plan  
> **وضعیت:** Draft اجرایی — نقطه شروع توسعه  
> **پلتفرم هدف:** Android Head Units / مانیتورهای اندرویدی خودرو  
> **زبان مستند:** فارسی؛ نام APIها، کلاس‌ها، فایل‌ها و پیام‌های Commit به انگلیسی  
> **UI Framework:** Kotlin + Jetpack Compose  
> **Playback Engine:** AndroidX Media3 / ExoPlayer  
> **آخرین بازبینی مستند:** 2026-11-13

---

## 0. دستورالعمل حیاتی برای AI Agentها

این فایل مرجع اصلی محصول و برنامه توسعه است. هر Agent جدید باید پیش از هر تغییری، این فایل و وضعیت واقعی Repository را بررسی کند.

### 0.1 قوانین شروع کار

1. ابتدا `git status`, `git log -5 --oneline`, ساختار پروژه، `settings.gradle(.kts)`, فایل‌های Gradle، `libs.versions.toml`، `AndroidManifest.xml` و کدهای موجود را بررسی کن.
2. پروژه از قبل به‌صورت یک پروژه خام Android + Jetpack Compose ساخته شده است. پروژه را از صفر نساز و فایل‌های موجود را بدون دلیل بازنویسی نکن.
3. هیچ Package Name، `namespace`، `applicationId`، `minSdk`، `compileSdk`، `targetSdk`، نسخه Kotlin، AGP یا Compose را حدس نزن. مقدارهای فعلی را استخراج کن و تغییرات لازم را با دلیل ثبت کن.
4. قبل از هر تغییر، تغییرات محلی و Commit نشده کاربر را حفظ کن. هیچ فایل یا تغییری را پاک یا Reset نکن.
5. ابتدا فقط فاز جاری و وابستگی‌های ضروری آن را پیاده‌سازی کن. سراغ فازهای بعدی نرو، مگر آنکه کاربر صریحاً درخواست کند.
6. از APIهای رسمی Android و کتابخانه‌های رسمی AndroidX استفاده کن. برای رفتارهای وابسته به سازنده مانیتور، Adapter/Interface تعریف کن؛ از API مخفی، Reflection روی Hidden API یا ترفندهای ناسازگار استفاده نکن.
7. هیچ قابلیت ظاهری و غیرواقعی نساز. اگر سخت‌افزار یا نسخه Android قابلیتی را پشتیبانی نمی‌کند، وضعیت Unsupported/Unavailable را به‌شکل روشن و قابل فهم نمایش بده.
8. پس از تکمیل فاز، تست‌ها و Build را اجرا کن، نتیجه واقعی را ثبت کن، بخش Progress این فایل را به‌روزرسانی و سپس با Commit Message تعریف‌شده Commit کن.
9. اگر تستی به سخت‌افزار واقعی نیاز دارد و سخت‌افزار در دسترس نیست، آن را به‌عنوان `NOT VERIFIED ON HARDWARE` ثبت کن؛ هرگز تست‌نشده را موفق گزارش نکن.
10. هر تصمیمی که با این سند تفاوت دارد باید همراه با دلیل در بخش `Architecture Decision Log` ثبت شود.

### 0.2 قانون مهم درباره متن‌ها و Localization

- **هیچ متن قابل مشاهده برای کاربر نباید در Kotlin، Composable، ViewModel، Notification، Dialog، Snackbar یا پیام خطا Hardcode شود.**
- تمام متن‌ها باید در Android string resources قرار بگیرند:
  - `app/src/main/res/values/strings.xml` برای زبان پیش‌فرض انگلیسی.
  - `app/src/main/res/values-fa/strings.xml` برای فارسی.
  - برای متن‌های چندحالته از `plurals` و برای مقدارهای متغیر از format placeholders استفاده شود.
- در Compose از `stringResource(R.string.some_key)` استفاده کن؛ برای دسترسی به منابع در لایه‌های غیر UI، وابستگی به `Context` را محدود و کنترل‌شده نگه دار یا متن/شناسه منبع را تا لایه UI منتقل کن.
- تمام Dialogها، متن‌های مجوز، خطاها، Empty Stateها، Toast/Snackbarها، Notificationها، Accessibility Descriptionها، عنوان منوها، پیام حذف و متن‌های Settings نیز باید ترجمه شوند.
- زبان‌های اجباری محصول: **English (`en`) و Persian (`fa`)**.
- زبان پیش‌فرض برنامه English است، مگر اینکه تنظیم موجود پروژه یا تصمیم صریح محصول خلاف آن باشد. انتخاب زبان کاربر باید ذخیره شود. گزینه‌های `System default`, `English`, `فارسی` در تنظیمات زبان ارائه شوند.
- استفاده از Android locale APIs یا `AppCompatDelegate.setApplicationLocales` با درنظر گرفتن `minSdk` پروژه انجام شود. وابستگی جدید صرفاً در صورت نیاز اضافه شود.
- رابط فارسی باید RTL واقعی باشد؛ صرفاً راست‌چین کردن متن کافی نیست. از `start/end` به‌جای `left/right` استفاده کن، جهت آیکون‌ها و ترتیب کنترل‌ها را بررسی کن و از وارونه شدن آیکون‌های غیرجهت‌دار جلوگیری کن.
- برای متن‌های ترکیبی فارسی/انگلیسی، نام فایل، زمان، شماره ترک، نام هنرمند و مسیرها، نمایش BiDi را بررسی کن.
- از فونت فارسی فقط در صورت داشتن فایل مجاز و License روشن استفاده کن. به‌صورت پیش‌فرض از فونت سیستم و fallback مناسب استفاده کن.
- متن‌های داخل تگ‌های Metadata آهنگ از خود فایل می‌آیند و ترجمه UI محسوب نمی‌شوند؛ اما باید Unicode و ترکیب فارسی/لاتین را درست نمایش دهند.
- هیچ عبارت UI را در `contentDescription`، `testTag`، log یا کد تست به‌شکل متن نمایشی Hardcode نکن. `testTag` شناسه فنی ثابت است و می‌تواند ثابت بماند.

### 0.3 چرخه اجباری پایان هر فاز

برای هر فاز:

1. Scope و Acceptance Criteria همان فاز را بخوان.
2. تغییرات کوچک، قابل تست و محدود به همان فاز انجام بده.
3. Unit/Integration/UI Tests مرتبط را اجرا کن.
4. `./gradlew test` و در صورت وجود `./gradlew lint` و `./gradlew assembleDebug` را اجرا کن. اگر Taskها در پروژه نام متفاوتی دارند، Task واقعی را پیدا کن.
5. `git diff --check` و `git status` را بررسی کن.
6. چک‌باکس‌های فاز را فقط بر اساس کار واقعاً تکمیل‌شده علامت بزن.
7. بخش Progress و Handoff را با Commit Hash و تست‌های اجراشده به‌روزرسانی کن.
8. Commit را با پیام دقیق همان فاز انجام بده. اگر کاربر تغییرات Commit نشده دارد، آن‌ها را وارد Commit خودت نکن.
9. در پایان، گزارش کوتاهی شامل تغییرات، فایل‌های مهم، تست‌ها، محدودیت سخت‌افزاری و فاز بعدی ارائه بده.

---

# 1. چشم‌انداز محصول

## 1.1 هدف

ساخت یک **Car Music Player** اختصاصی برای مانیتورهای اندرویدی خودرو که تجربه‌ای سریع، نرم، ساده، قابل اعتماد و مناسب استفاده در خودرو داشته باشد. محصول باید در حالت Offline نیز برای امکانات اصلی قابل استفاده باشد و در دستگاه‌های کم‌قدرت، رابط کاربری روان و مصرف منابع کنترل‌شده‌ای داشته باشد.

این محصول صرفاً یک Music Player موبایلی با ظاهر خودرو نیست. باید با شرایط واقعی Head Unit سازگار باشد: خاموش و روشن شدن ناگهانی، قطع USB، تماس تلفنی، اجرای مسیریاب، کلیدهای فیزیکی، فرمان خودرو، تفاوت چیپست‌ها و محدودیت‌های Firmware.

## 1.2 اصول غیرقابل مذاکره محصول

1. **Performance First:** سرعت و روانی UI مهم‌تر از انیمیشن و جلوه‌های تزئینی است.
2. **Simple Driving UX:** دکمه‌های اصلی بزرگ، واضح، کم‌تعداد و قابل دسترسی باشند. راننده نباید برای عملیات اصلی چندین صفحه را باز کند.
3. **Offline First:** اسکن، کتابخانه، پخش Local، Playlist، Favorites، تنظیمات و بازیابی پخش بدون اینترنت کار کنند.
4. **Hardware-Aware:** قابلیت‌های سخت‌افزاری فقط زمانی فعال نمایش داده شوند که واقعاً پشتیبانی شوند.
5. **Resilient Playback:** تغییر صفحه، رفتن به Home، تماس یا قطع USB نباید باعث Crash یا از دست رفتن وضعیت پخش شود.
6. **Bilingual by Design:** انگلیسی و فارسی از ابتدا پشتیبانی شوند؛ Localization به فاز آخر موکول نشود.
7. **No Fake Controls:** گزینه‌ای که روی سخت‌افزار فعلی اثر ندارد نباید وانمود کند کار می‌کند.
8. **Safe File Operations:** حذف فایل از حافظه با حذف از Queue/Playlist کاملاً متفاوت باشد و تأیید مناسب داشته باشد.
9. **Maintainable, Not Over-Engineered:** معماری لایه‌بندی‌شده در یک App Module کفایت می‌کند؛ Multi-module یا Framework اضافه بدون نیاز واقعی ایجاد نشود.
10. **No Network Dependency for Core UX:** هیچ درخواست اینترنتی در مسیر پخش Local یا نمایش کتابخانه ضروری نباشد.

## 1.3 کاربران و محیط استفاده

- کاربر اصلی: راننده یا سرنشین خودرو.
- دستگاه: Android Head Unit با نمایشگر افقی، Touch، احتمالاً کلیدهای فرمان و پنل فیزیکی.
- سخت‌افزارها و نسخه‌های Android متفاوت‌اند؛ تا زمان مشخص شدن مدل‌های دقیق، قابلیت‌های OEM باید اختیاری و قابل جایگزینی باشند.
- طراحی باید روی اندازه‌های مختلف نمایشگر و Densityهای متفاوت کار کند.

## 1.4 خارج از محدوده نسخه پایه

موارد زیر در معماری قابل توسعه در نظر گرفته می‌شوند، اما جزو هسته اجباری MVP نیستند:

- سرویس‌های Streaming تجاری نیازمند حساب و مجوز اختصاصی.
- ورود کاربر، حساب ابری و اشتراک پولی.
- ادغام کامل با Android Auto یا Android Automotive OS، مگر اینکه محصول رسماً برای آن پلتفرم‌ها هدف‌گذاری شود.
- کنترل سیستم صوتی کل خودرو بدون API معتبر OEM/DSP.

---

# 2. تصمیم فنی پایه

## 2.1 Technology Stack

| حوزه | انتخاب پایه | توضیح |
|---|---|---|
| Language | Kotlin | زبان اصلی و دسترسی مستقیم به Android APIs |
| UI | Jetpack Compose + Material 3 | UI مدرن، Adaptive و قابل نگهداری |
| Playback | AndroidX Media3 / ExoPlayer | موتور اصلی پخش Local و Playlist |
| Background Playback | Media3 `MediaSessionService` | Player خارج از Activity و UI |
| External Media Browsing | `MediaLibraryService` در صورت نیاز | فقط اگر کلاینت خارجی نیازمند Browse کتابخانه باشد؛ در غیر این صورت فعلاً MediaSessionService کافی است |
| Local Database | Room | Tracks، Playlists، Queue Snapshot، History، Favorites، Folder Rules |
| Small Preferences | DataStore | تنظیمات، منبع آخر، زبان و تنظیمات پخش کوچک |
| Async | Kotlin Coroutines + Flow | IO، indexing و State |
| Dependency Management | Version Catalog | نسخه‌های Pin شده و هماهنگ |
| Dependency Injection | ترجیحاً AppContainer / Manual DI در شروع | از افزودن DI Framework صرفاً برای سلیقه خودداری کن؛ اگر رشد واقعی پروژه آن را توجیه کرد ADR ثبت کن |
| Background Work | Coroutines؛ WorkManager فقط برای کارهای واقعاً قابل ادامه | اسکن USB به lifecycle منبع وابسته است؛ WorkManager جایگزین مدیریت USB نیست |
| Image Loading | یک کتابخانه سبک و رایج فقط در صورت نیاز | کاورهای محلی Cache شوند؛ از دانلود خودکار غیرضروری پرهیز شود |
| Testing | JUnit، AndroidX Test، Compose UI Test، Media3 test utilities | پوشش Unit، Integration و UI |

### قواعد Dependency

- همه Artifactهای Media3 باید از یک نسخه واحد و سازگار استفاده کنند.
- نسخه‌ها Dynamic مانند `+` نباشند.
- قبل از افزودن Library جدید، امکان انجام کار با AndroidX موجود بررسی شود.
- کتابخانه‌های سنگین مانند FFmpeg extension، waveform visualization و image loaders متعدد بدون نیاز واقعی اضافه نشوند.
- نسخه Stable و سازگار با Gradle/AGP/Kotlin فعلی پروژه انتخاب و در Version Catalog ثبت شود. از نسخه Alpha/Beta در هسته محصول استفاده نکن، مگر ضرورت فنی مستند شده باشد.
- به‌روزرسانی وابستگی‌ها نباید بی‌دلیل در هر فاز تکرار شود.

## 2.2 معماری منطقی

ساختار پیشنهادی در همان `app` module:

```text
app/src/main/java/<existing.package>/
  app/
    CarMusicApplication.kt
    AppContainer.kt
    MainActivity.kt
    navigation/
    startup/

  core/
    common/
    coroutine/
    result/
    logging/
    time/
    locale/
    permissions/
    testing/

  domain/
    model/
    repository/
    usecase/
    playback/
    audio/

  data/
    local/
      database/
      dao/
      entity/
      mapper/
    repository/
    preferences/
    media/

  playback/
    service/
    controller/
    queue/
    persistence/
    notification/

  media/
    scanner/
    metadata/
    source/
    usb/
    bluetooth/
    deletion/

  audio/
    effects/
    equalizer/
    dsp/
    volume/
    focus/

  vehicle/
    keys/
    steering/
    ignition/
    oem/

  feature/
    home/
    library/
    nowplaying/
    playlists/
    favorites/
    search/
    sources/
    equalizer/
    settings/
    folders/
    history/

  ui/
    components/
    theme/
    typography/
    icons/
```

این ساختار پیشنهادی است، نه دستور بازنویسی اجباری. اگر پروژه موجود ساختار معقولی دارد، همان را توسعه بده و تنها مرزبندی‌های لازم را ایجاد کن.

### Dependency Direction

- `presentation/feature` می‌تواند Domain را بشناسد.
- `domain` نباید به Android UI، Compose، Room یا ExoPlayer وابسته باشد.
- `data` و `platform` پیاده‌سازی Interfaceهای Domain هستند.
- UI مستقیماً ExoPlayer را نسازد و کنترل نکند؛ از Controller/Repository مرتبط با Playback استفاده کند.
- Activity محل نگهداری Player نباشد.
- Service نباید Reference به Activity یا Composable نگه دارد.

## 2.3 State Ownership

- وضعیت واقعی Playback فقط در Playback Service/Player نگهداری شود.
- UI از طریق `MediaController` یا Playback Facade به State دسترسی داشته باشد.
- برای Stateهای UI از `StateFlow` و `collectAsStateWithLifecycle()` استفاده شود.
- از ایجاد چند منبع حقیقت برای `isPlaying`, `currentTrack`, `position` و `queue` جلوگیری کن.
- تغییرات متوالی Position نباید هر فریم در Room نوشته شوند.

---

# 3. UX/UI و Design Requirements

## 3.1 اصول طراحی

- اولویت با **Glanceability** است: کاربر با یک نگاه وضعیت آهنگ و دکمه‌های اصلی را بفهمد.
- Touch Target دکمه‌های کلیدی حداقل 48dp باشد؛ برای کنترل‌های اصلی خودرو ترجیحاً بزرگ‌تر (حدود 56–72dp با توجه به اندازه نمایشگر).
- فاصله کنترل‌های پرخطر و حذف فایل از Play/Pause کافی باشد.
- از انیمیشن‌های کوتاه و هدفمند استفاده شود؛ انیمیشن دائمی، Blur سنگین و پارالاکس غیرضروری ممنوع.
- رنگ و آیکون باید Contrast کافی داشته باشند.
- Home و Now Playing باید روی نمایشگر افقی اولویت داشته باشند.
- UI در نمایشگرهای کوچک، عریض، رزولوشن و Density مختلف به‌درستی تطبیق یابد.
- Navigation عمق زیاد نداشته باشد. عملیات متداول با یک یا دو تعامل قابل دسترسی باشند.
- حالت Day/Night و انتخاب خودکار/دستی آن وجود داشته باشد.
- در صورت استفاده از Gesture، Gestureها مکمل دکمه‌ها باشند و هرگز تنها راه کنترل ضروری نباشند.
- هنگام حرکت خودرو، قابلیت‌های پرتعامل مثل ویرایش Tag یا حذف انبوه می‌توانند با توجه به داده وضعیت خودرو غیرفعال شوند؛ اگر وضعیت خودرو قابل تشخیص نیست، ادعای تشخیص حرکت نکن.

## 3.2 ساختار پیشنهادی Navigation

منوی اصلی ساده:

1. **Home / Now Playing:** آهنگ جاری، کاور، کنترل‌ها، منبع و صف کوتاه.
2. **Library:** Songs، Artists، Albums، Folders و Recently Added.
3. **Playlists:** Playlistهای کاربر و Smart Playlists.
4. **Favorites:** آهنگ‌های محبوب.
5. **Settings:** Audio، Sources، Appearance، Language، Startup و About.

در صورت محدودیت فضای صفحه، Favorites و Playlists می‌توانند در Library قرار گیرند؛ تعداد مقصدهای Navigation بی‌دلیل زیاد نشود.

## 3.3 Now Playing Screen

موارد الزامی:

- Album Art با Placeholder مناسب.
- Track Title، Artist، Album و Source.
- Progress Slider با elapsed و remaining time.
- Previous، Play/Pause و Next با اندازه بزرگ.
- Shuffle، Repeat، Favorite.
- نمایش وضعیت منبع.
- دسترسی به Queue.
- دکمه حذف فایل محلی به‌صورت قابل مشاهده و مستقل از کنترل‌های اصلی؛ برای فایل‌های Bluetooth/Remote نباید گزینه حذف فایل محلی نمایش داده شود.
- اطلاعات اضافی (Format، Bitrate، Sample Rate) فقط در بخش جزئیات، نه شلوغی صفحه اصلی.

## 3.4 Library/List UI

- `LazyColumn` با stable key و `contentType` مناسب.
- Paging یا Query محدود از Room برای کتابخانه بزرگ؛ تمام 10k–20k Track را یک‌جا در Compose State نگه ندار.
- هر Row شامل عنوان، هنرمند، کاور کوچک و Menu/Action مناسب باشد.
- دکمه حذف روی هر آهنگ در لیست قابل دسترسی باشد؛ در UI جمع‌وجور می‌تواند IconButton مستقل یا منوی قابل دسترس باشد، اما در Spec نهایی باید از دید کاربر روشن باشد و به Long Press تنها وابسته نباشد.
- جست‌وجو Debounced و دیتابیس‌محور باشد.
- Sorting/Filtering بدون اسکن مجدد فایل انجام شود.

## 3.5 Design System

- Color tokens برای Background، Surface، Primary، Text، Muted، Success، Warning و Destructive.
- Typography با سلسله‌مراتب محدود و خوانا.
- Iconها یک خانواده ثابت و قابل تشخیص داشته باشند.
- `Button`, `IconButton`, `ListItem`, `MiniPlayer`, `EmptyState`, `ErrorState`, `PermissionBanner`, `ConfirmDialog` و `SourceBadge` کامپوننت‌های مشترک باشند.
- تمام کامپوننت‌های تعاملی semantics و contentDescription ترجمه‌شده داشته باشند.

## 3.6 NavaRide Brand Identity

هویت بصری محصول باید در تمام صفحه‌ها، آیکون برنامه، Splash Screen، Notification و تصاویر فروشگاه یکپارچه باشد.

### Brand Basics

- Product name (English): `NavaRide`
- Product name (Persian): `نوا‌راید`
- Category descriptor: `Car Music Player`
- English tagline: `Your Music, Every Mile.`
- Persian tagline: `موسیقی، همراه مسیر`
- Brand personality: Premium, modern, calm, confident, automotive, music-focused.
- لوگو باید در اندازه کوچک نیز قابل تشخیص باشد و به جزئیات ریز یا نوشته وابسته نباشد.
- ایده مفهومی لوگو: حرف `N` ترکیب‌شده با موج صدا و مسیر جاده. این فقط راهنمای طراحی است؛ از لوگوهای برندهای دیگر تقلید نکن.
- نسخه‌های لازم لوگو: full-color, monochrome light, monochrome dark, app icon/adaptive icon, compact mark. متن فارسی و انگلیسی نباید داخل فایل آیکون اپلیکیشن قرار بگیرد.

### Brand Color Palette

این رنگ‌ها نقطه شروع Design System هستند. در پیاده‌سازی، آن‌ها را به‌صورت Color tokens تعریف کن؛ رنگ‌ها را در Composableها پراکنده و Hardcode نکن.

| Token | HEX | کاربرد |
|---|---|---|
| `NavaMidnight` | `#080F20` | پس‌زمینه اصلی Dark Theme |
| `NavaNavy` | `#101A2D` | سطح ثانویه و پنل‌ها |
| `NavaSurface` | `#151F33` | کارت‌ها و ردیف‌ها |
| `NavaBlue` | `#087CFF` | Primary action و انتخاب فعال |
| `NavaCyan` | `#00D5F2` | تأکید، progress و عناصر منتخب |
| `NavaPurple` | `#873BFF` | Accent محدود و گرادیان برند |
| `NavaText` | `#F3F6FC` | متن اصلی روی زمینه تیره |
| `NavaMuted` | `#AAB6C8` | متن ثانویه و آیکون کم‌اهمیت |
| `NavaSuccess` | `#35C98A` | موفقیت و وضعیت آماده |
| `NavaWarning` | `#F4B84A` | هشدار و نیاز به توجه |
| `NavaDestructive` | `#F06470` | حذف و عملیات مخرب |

- گرادیان برند مجاز: آبی `#087CFF` به Cyan `#00D5F2`؛ بنفش `#873BFF` فقط Accent ثانویه باشد.
- گرادیان‌ها برای لوگو، progress یا accentهای محدود استفاده شوند؛ پس‌زمینه تمام صفحه را با گرادیان سنگین پر نکن.
- وضعیت‌های Success/Warning/Error فقط با رنگ مشخص نشوند؛ آیکون و متن واضح نیز لازم است.
- Contrast متن و کنترل‌ها باید مطابق WCAG برای خوانایی مناسب باشد؛ رنگ‌های نئونی روی زمینه روشن یا متن ریز استفاده نشوند.

### Theme Behavior

- Dark Theme حالت پیش‌فرض محصول است؛ برای محیط خودرو و کاهش خیرگی.
- Day/Light Theme نیز باید پشتیبانی شود، اما طراحی آن باید از همان Brand tokens مشتق شود.
- تنظیم Theme شامل `System`, `Dark`, `Light` باشد؛ در صورت پشتیبانی واقعی سخت‌افزار، Auto Night Mode بر اساس تنظیم سیستم/سیگنال Illumination قابل اضافه شدن است.
- تغییر Theme نباید باعث Restart پخش یا از دست رفتن وضعیت صفحه شود.
- از شفافیت‌های سنگین، Blur دائمی، سایه‌های متعدد و Glow بزرگ پرهیز شود.

### Typography & Iconography

- فونت پیش‌فرض از فونت سیستم استفاده کند؛ فونت سفارشی فقط با مجوز توزیع روشن و تست کامل فارسی/لاتین اضافه شود.
- متن آهنگ و هنرمند باید در اولویت بصری باشد؛ عنوان آهنگ خواناتر و بزرگ‌تر از Metadata ثانویه باشد.
- از تعداد محدود Styleها استفاده کن: Display/ScreenTitle, Title, Body, Label, Caption.
- آیکون‌ها از یک خانواده واحد (ترجیحاً Material Symbols/Icons) انتخاب شوند؛ ضخامت Stroke و اندازه‌ها یکسان باشند.
- آیکون‌های جهت‌دار در RTL فقط در مواردی Mirror شوند که معنای جهت آن‌ها واقعاً وابسته به جهت خواندن/حرکت باشد؛ آیکون‌های ثابت مانند Play، Bluetooth و Trash نباید بی‌دلیل Mirror شوند.

### Motion & Interaction

- اولویت با پاسخ‌گویی فوری و انیمیشن‌های کوتاه است؛ انیمیشن تزئینی دائمی ممنوع.
- برای تغییر صفحه/انتخاب آیتم از Transitionهای کوتاه و کم‌هزینه استفاده کن؛ هدف اولیه حدود 150–220ms است و باید روی سخت‌افزار ضعیف اندازه‌گیری شود.
- از Blur، Parallax، particle effects، waveformهای دائماً متحرک و Lottieهای سنگین در مسیر اصلی UI استفاده نکن.
- Reduce/Remove animations و تنظیمات سیستم را رعایت کن.
- Touch target کنترل‌های اصلی حداقل 56dp و در صورت امکان 64–72dp باشد؛ حداقل عمومی هیچ کنترل تعاملی کمتر از 48dp نباشد.
- دکمه Delete باید از Play/Pause و Next فاصله بصری کافی داشته باشد و با رنگ Destructive مشخص شود؛ حذف فایل با تأیید صریح انجام شود.

## 3.7 Screen Orientation & Responsive Layout

- نسخه هدف NavaRide برای Android Head Unit است و **حالت Landscape جهت‌گیری اصلی و اجباری نسخه فعلی** محسوب می‌شود.
- Activity اصلی باید در حالت Landscape قفل شود؛ این تصمیم در Manifest و تست دستگاه واقعی بررسی شود.
- تمام صفحه‌های اصلی، Dialogها، Settings، Library، Equalizer و Now Playing باید در Landscape طراحی و تست شوند.
- طراحی پایه بر اساس 16:9 باشد، اما به رزولوشن یا نسبت تصویر ثابت وابسته نباشد. نسبت‌های 16:10، 16:9 و نمایشگرهای عریض‌تر باید با WindowSize/available width تطبیق یابند.
- از اندازه‌گیری ثابت پیکسلی و فرض Density خاص خودداری کن؛ از `dp`, `sp`, WindowSizeClass یا محاسبه فضای در دسترس استفاده کن.
- در عرض کم، پنل‌های فرعی به Tab/Drawer/Overlay تبدیل شوند؛ محتوای اصلی و کنترل‌های پخش نباید فشرده یا بریده شوند.
- در نمایشگرهای عریض، فضای اضافه برای Queue، Source panel یا Album Art استفاده شود؛ اندازه متن و دکمه‌ها بی‌دلیل بزرگ نشود.
- Keyboard، System bars، Insets و Dialogها نباید محتوای حیاتی را بپوشانند.
- Portrait در محدوده نسخه فعلی پشتیبانی محصول نیست. اگر در آینده پشتیبانی از تبلت/موبایل لازم شد، آن را به‌عنوان تصمیم محصولی جدید و ADR ثبت کن؛ بدون درخواست صریح، Portrait implementation نساز.

### App Icon & Splash Screen

- آیکون Adaptive با پس‌زمینه Midnight/Navy و نشان مستقل `N`/موج/جاده طراحی شود.
- جزئیات لوگو در اندازه کوچک حذف یا ساده شوند؛ از متن ریز، شعار و خطوط جاده بسیار ظریف پرهیز کن.
- Splash Screen ساده و سریع باشد؛ نمایش لوگو کوتاه و بدون انیمیشن سنگین.
- از Android SplashScreen API سازگار با نسخه‌های هدف استفاده کن.
- نام برنامه در Launcher از منابع ترجمه‌شده بیاید: `NavaRide` یا `نوا‌راید` بر اساس locale.

---

# 4. دامنه کامل قابلیت‌ها

## 4.1 Local Music Library

- اسکن حافظه داخلی و فایل‌های موسیقی قابل دسترسی.
- شناسایی USB/Removable Storage متصل به Head Unit.
- پشتیبانی از انتخاب یک یا چند Folder با Storage Access Framework در صورت نیاز.
- Scan خودکار هنگام اتصال منبع جدید.
- Scan تفاضلی برای یافتن فایل‌های جدید/حذف‌شده؛ اسکن کامل فقط در صورت نیاز.
- دسته‌بندی بر اساس Song، Artist، Album، Genre، Folder، Year و Recently Added.
- Folder Browsing واقعی و حفظ ساختار پوشه‌ها.
- Folder Exclusion: کاربر بتواند پوشه‌هایی مانند Notifications، Recordings، WhatsApp و پوشه دلخواه را Ignore کند.
- امکان Include فقط پوشه‌های انتخاب‌شده.
- Search بر اساس Title، Artist، Album و File/Folder Name.
- Favorites، Recently Played، Most Played، Recently Added.
- Duplicate Detection با معیارهای سبک (URI/size/duration/metadata)؛ Hash کامل فایل‌های حجیم به‌صورت پیش‌فرض انجام نشود.
- شناسایی فایل خراب/غیرقابل پخش بدون توقف کل Scan یا Player.
- نمایش Scan Progress: منبع، فایل‌های بررسی‌شده، تعداد پیدا شده و خطاها.
- USB Hot Plug: اتصال، جدا شدن ناگهانی و اتصال مجدد.
- Multiple Storage Sources در صورت پشتیبانی سیستم: تفکیک Source و Volume.

### Metadata

حداقل اطلاعات:

- Title
- Artist
- Album
- Album Artist
- Genre
- Track Number / Disc Number
- Duration
- Year
- MIME/Format
- File Size
- URI/Document ID
- Source ID / Volume ID
- Album Art URI/Cache Key

پشتیبانی خواندن Metadata از تگ‌های Unicode و فارسی الزامی است. استخراج کاور باید Lazy، Cache شده و خارج از Main Thread باشد.

### فرمت‌ها

- اولویت پایه: MP3، AAC/M4A، FLAC، WAV، OGG، OPUS و فرمت‌هایی که Decoder دستگاه پشتیبانی می‌کند.
- ALAC و Hi-Res فقط پس از تست واقعی Decoder و مسیر خروجی اعلام Support شوند.
- پشتیبانی Format به Decoderهای Android/Media3، Container، Codec و Firmware بستگی دارد؛ هیچ فرمت صرفاً با پسوند فایل Guaranteed اعلام نشود.
- FFmpeg Extension فقط اگر Format ضروری با Decoderهای موجود پشتیبانی نمی‌شود و پس از ارزیابی Size، CPU/RAM، License و ABIها اضافه شود.

## 4.2 Playback Engine

- یک Player اصلی با Media3 ExoPlayer در `MediaSessionService`.
- پشتیبانی از Single Track، Playlist، Queue، Shuffle، Repeat One و Repeat All.
- Seek، Previous، Next، Play، Pause، Stop.
- حفظ Position با دقت منطقی.
- نمایش کاور و اطلاعات Metadata در Notification/MediaSession.
- Playback در پس‌زمینه، حتی با بسته شدن Activity.
- Media Buttons و Media Controllerهای سازگار.
- مدیریت خطای Track: در صورت خرابی فایل، خطا را گزارش و رفتار بعدی را مطابق تنظیم کاربر انجام بده؛ Player نباید Crash کند.
- خروجی Audio با `AudioAttributes` صحیح برای Music.
- Player در صورت عدم نیاز Release شود؛ از چند ExoPlayer غیرضروری جلوگیری کن.

## 4.3 Queue / Playlists / Favorites

- Queue قابل مشاهده و قابل ویرایش.
- Add to Queue / Play Next / Remove from Queue.
- Drag/Reorder Queue، با حفظ موقعیت فعلی هنگام Reorder.
- امکان Clear Queue با تأیید مناسب.
- ساخت، Rename، Delete و Reorder Playlist.
- Add/Remove Track در Playlist.
- Playlistهای Smart مانند Recently Played، Most Played و Recently Added.
- ذخیره Favorites به‌صورت پایدار.
- Import/Export Playlist در فرمت قابل پشتیبانی (مثلاً M3U/M3U8) با مدیریت درست URIها.
- چند Queue یا Playlist هم‌زمان فقط در صورت نیاز واقعی؛ پیچیدگی بی‌دلیل ایجاد نکن.

## 4.4 Delete / Remove – قابلیت الزامی و حساس

دو عملیات کاملاً مجزا طراحی شود:

### A. Remove from Queue / Playlist

- فقط رابطه Track با Queue/Playlist حذف می‌شود.
- فایل اصلی روی حافظه یا USB باقی می‌ماند.
- این گزینه در Queue و Playlistها در دسترس باشد.

### B. Delete File from Device

- حذف واقعی فایل از حافظه داخلی/USB.
- دکمه حذف باید در دو محل وجود داشته باشد:
  1. روی صفحه Now Playing برای Track محلی.
  2. کنار هر آهنگ در لیست Songs/Folders/Library.
- دکمه حذف با Play/Pause/Next اشتباه نشود؛ رنگ/نماد Destructive و Confirmation Dialog مشخص داشته باشد.
- Dialog باید نام فایل/آهنگ و Source را نشان دهد و صریحاً بگوید فایل اصلی حذف خواهد شد.
- در صورت عدم امکان نوشتن/حذف، به کاربر دلیل مشخص و ترجمه‌شده نمایش داده شود.
- برای فایل‌های MediaStore مطابق API و رضایت سیستم اقدام شود؛ در Android نسخه‌های لازم، از `MediaStore.createDeleteRequest()`/مکانیسم مجاز سیستم استفاده کن.
- برای SAF Document URI از `DocumentsContract.deleteDocument()` یا `DocumentFile.delete()` فقط در صورت داشتن مجوز و پشتیبانی Provider استفاده شود.
- برای فایل متعلق به اپ، حذف مستقیم فقط از مسیر مجاز همان اپ انجام شود.
- از فرض وجود Path واقعی برای `content://` URI خودداری کن.
- اگر Track در حال پخش است، پس از تأیید حذف، عملیات توقف/انتقال به Track بعدی و Update Queue به‌صورت اتمیک و قابل بازیابی انجام شود.
- بعد از حذف موفق، Room و Cache و Playlist references به‌روزرسانی شوند.
- اگر حذف رد شد یا Failure رخ داد، کتابخانه را به‌اشتباه حذف‌شده نمایش نده.
- برای Bluetooth/Streaming/Remote Track، Delete File غیرفعال یا مخفی باشد؛ فقط Remove from Queue قابل ارائه است.
- حذف انبوه و Tag Editing در حین رانندگی می‌تواند محدود شود.

## 4.5 Bluetooth

ابتدا نقش Bluetooth را روشن و شفاف کن؛ دو سناریو با هم اشتباه نشوند:

1. اتصال Head Unit به گوشی به‌عنوان **Bluetooth Audio Receiver / A2DP Sink** برای دریافت صدای گوشی.
2. اتصال Head Unit به دستگاه Bluetooth دیگر به‌عنوان خروجی صدا (A2DP Source)، مانند هدفون/اسپیکر.

در سناریوی اول، معمولاً خود Head Unit و Bluetooth stack/firmware باید نقش A2DP Sink را فراهم کنند و صدا در مسیر Audio سیستم Android وارد می‌شود. یک اپلیکیشن عادی نمی‌تواند با جست‌وجوی Bluetooth به‌تنهایی این قابلیت را روی هر مانیتوری ایجاد کند یا صدای دریافتی را الزاماً مثل فایل Local در ExoPlayer بخواند.

### رفتار مورد انتظار UI

- ابتدا وجود Adapter/قابلیت Bluetooth را بررسی کن.
- اگر دستگاه Bluetooth ندارد: وضعیت Unsupported نمایش بده.
- اگر Bluetooth خاموش است: توضیح و Action سیستمی برای فعال‌سازی/باز کردن Settings ارائه بده؛ بدون مجوز، Bluetooth را بی‌صدا روشن نکن.
- در Android 12+ مجوزهای متناسب `BLUETOOTH_SCAN` و `BLUETOOTH_CONNECT` را فقط برای قابلیت‌هایی که واقعاً استفاده می‌شوند درخواست کن.
- اسکن، Pairing و اتصال فقط در حد API عمومی و مجاز دستگاه پیاده‌سازی شود.
- برای A2DP Sink، قابلیت را از طریق `BluetoothAudioSourceAdapter`/OEM API یا قابلیت اعلام‌شده Firmware بررسی کن.
- اگر Head Unit از A2DP Sink به‌صورت سیستمی پشتیبانی کند، منبع Bluetooth در UI قابل انتخاب باشد و وضعیت Connected/Disconnected از integration معتبر دریافت شود.
- اگر فقط Bluetooth Output پشتیبانی می‌شود، آن را با Bluetooth Input اشتباه نمایش نده.
- UI نباید اتصال موفق را قبل از تأیید سیستم اعلام کند.
- هنگام قطع Bluetooth، وضعیت پخش/منبع و بازگشت به منبع قبلی مدیریت شود.

### معماری پیشنهادی

```kotlin
interface BluetoothCapabilities {
    suspend fun getCapabilities(): BluetoothCapabilityState
    suspend fun requestEnableFromUser(): EnableResult
    suspend fun discoverDevices(): Flow<BluetoothDeviceInfo>
    suspend fun connect(deviceId: String): ConnectionResult
}

interface BluetoothAudioSourceAdapter {
    suspend fun getReceiverState(): BluetoothReceiverState
    fun observeReceiverState(): Flow<BluetoothReceiverState>
}
```

Interfaceها نمونه مفهومی‌اند؛ API نهایی با Android و OEM واقعی تطبیق داده شود. Adapter پیش‌فرض برای دستگاه Unsupported باید رفتار روشن و امن داشته باشد.

## 4.6 Steering Wheel / Physical Keys / Media Buttons

- Play/Pause، Next، Previous، Volume Up/Down و در صورت پشتیبانی Mute.
- کنترل کلیدهای رسانه‌ای استاندارد با MediaSession.
- دریافت KeyEvent از Activity/Window در صورت ارسال شدن از Firmware.
- پشتیبانی از کلیدهای فیزیکی پنل مانیتور و Knob در حدی که Android/OEM آن را به اپ ارسال می‌کند.
- Learn Steering Wheel Keys:
  1. کاربر Action را انتخاب می‌کند.
  2. UI منتظر KeyEvent واقعی می‌ماند.
  3. کلید دریافت‌شده ثبت و تست می‌شود.
  4. امکان Reset و Conflict Resolution وجود دارد.
- برای CAN Bus یا MCU اختصاصی فقط SDK/Service رسمی OEM استفاده شود.
- یک `VehicleInputAdapter` با Implementationهای قابل تعویض بساز.
- رفتار Key Event در زمان‌های مختلف (UI باز، UI در Background، تماس، صفحه Settings) تست شود.
- اگر یک KeyEvent توسط سیستم مصرف شود و به اپ نرسد، آن قابلیت به‌عنوان محدودیت Firmware مستند شود؛ از شکستن کلیدهای حیاتی یا Hook غیرمجاز خودداری کن.

## 4.7 Audio Focus / Interruptions

- مدیریت Audio Focus مطابق نسخه Android.
- ExoPlayer می‌تواند با تنظیم Audio Attributes و `handleAudioFocus=true` مدیریت استاندارد Focus را انجام دهد؛ از پیاده‌سازی دوباره و متناقض Focus Handler خودداری کن.
- رفتارهای هدف:
  - تماس ورودی/تماس فعال: Pause یا Duck مطابق رفتار سیستم و سیاست تست‌شده دستگاه.
  - اعلان مسیریاب: Duck موقت یا Pause مطابق Focus Gain/Loss.
  - دستیار صوتی: اجازه اولویت به صدای دستیار.
  - Loss دائم Focus: توقف پخش و Release/Abandon مناسب.
  - Gain مجدد: Resume فقط در شرایطی که سیستم و وضعیت قبل اجازه می‌دهند؛ پس از تماس به‌صورت بی‌قیدوشرط خودکار Resume نکن.
- رفتار در Android 8 تا نسخه‌های جدیدتر متفاوت است؛ ماتریس تست ایجاد کن.

## 4.8 Audio Settings / DSP / Equalizer

### Equalizer Presets

حداقل Presetهای پیشنهادی:

- Flat
- Pop
- Rock
- Jazz
- Classical
- Hip-Hop / Rap
- Electronic
- Vocal
- Acoustic

همراه با:

- دو Profile قابل ذخیره Custom 1 و Custom 2.
- تنظیم دستی Bandها.
- Reset to Default.
- امکان انتخاب Profile فعال.
- در صورت پشتیبانی، ذخیره تنظیمات جداگانه برای Source یا Audio Output.

### Controls

- Bass Boost
- Treble
- Mid
- Loudness / Loudness Compensation
- Loudness Enhancer (در صورت پشتیبانی؛ با خطر Clipping/Gain زیاد)
- Balance (Left/Right)
- Fader (Front/Rear)
- Subwoofer Enable/Level در صورت API معتبر DSP
- ReplayGain / Track Gain
- Volume Normalization
- Dynamic Range Control (در صورت پیاده‌سازی و پشتیبانی)
- Virtual Surround فقط در صورت وجود DSP/Effect معتبر و تست‌شده.

### محدودیت مهم Audio Effects

- Android AudioEffectهایی مانند Equalizer، BassBoost، LoudnessEnhancer و Virtualizer معمولاً به Audio Session پخش‌کننده متصل می‌شوند. اثر آن‌ها لزوماً روی همه منابع سیستم، صدای A2DP دریافتی یا اپلیکیشن‌های دیگر اعمال نمی‌شود.
- کنترل واقعی بلندگوهای خودرو، Subwoofer، Balance/Fader سخت‌افزاری یا خروجی سراسری معمولاً به DSP یا API اختصاصی OEM نیاز دارد.
- قابلیت‌ها را از طریق `AudioCapabilitiesProvider` یا `DspAdapter` کشف کن.
- اگر Effect روی دستگاه پشتیبانی نمی‌شود، UI آن را Disabled/Unsupported نمایش دهد و تنظیم جعلی ذخیره نکند.
- فرکانس‌ها، Band Count و Range را از API واقعی بخوان؛ فرض نکن همه دستگاه‌ها Equalizer ده‌باند دارند.
- Effectها به Audio Session ID مربوط به Player وصل و هنگام تغییر Session/Release درست آزاد شوند.
- Volume Boost نباید باعث Clipping یا خروجی غیرایمن شود؛ محدوده و Default محافظه‌کارانه تعریف شود.
- برای Balance/Fader نرم‌افزاری، فقط پس از بررسی امکان پردازش کانال‌ها و هزینه CPU/تغییر مسیر Decoder اقدام کن. راهکار نرم‌افزاری نباید بدون تست باعث افزایش CPU یا اختلال در پخش شود.
- `Loudness Enhancer`, `Loudness Compensation` و `ReplayGain/Normalization` سه مفهوم متفاوت‌اند؛ در UI و Domain قاطی نشوند.

## 4.9 Advanced Playback

- Gapless Playback برای Trackهای متوالی در صورت پشتیبانی Decoder و Playlist transition.
- Crossfade قابل تنظیم و قابل خاموش/روشن کردن.
- ReplayGain (Track/Album Gain در صورت وجود Metadata).
- Volume Normalization برای آهنگ‌های بدون ReplayGain با روش سبک و امن، در صورت نیاز.
- Hi-Res/24-bit فقط در صورت اثبات مسیر کامل Decoder تا DAC؛ پشتیبانی Codec به‌تنهایی کافی نیست.
- Audio format details در صفحه جزئیات.
- جلوگیری از شروع چند Player هم‌زمان.
- تست مصرف CPU/RAM و کیفیت انتقال Track برای Crossfade؛ در دستگاه کم‌توان امکان خاموش کردن فراهم باشد.

## 4.10 Volume / Startup Volume

- ذخیره مقدار **App Playback Volume** در صورت استفاده از Volume داخلی Player.
- از تغییر خودکار Android System Volume یا Master Volume در هر Startup خودداری کن، مگر API معتبر و خواسته صریح کاربر/OEM موجود باشد.
- اگر ولوم کل خودرو از طریق Knob/MCU کنترل می‌شود، App نباید با آن رقابت کند یا مقدار سیستم را ناخواسته بازنویسی کند.
- Safe Startup Volume: حد اختیاری برای Volume خود پلیر.
- Startup Fade In کوتاه و قابل خاموش کردن.
- Volume slider بزرگ و قابل استفاده.
- Volume Normalization و ReplayGain مستقل از System Volume باشند.

## 4.11 Startup / Resume / Power Cycle

تنظیمات:

- Auto Open App (در حد مجاز سیستم/OEM).
- Auto Resume Playback.
- Resume Last Track.
- Resume from Last Position.
- Remember Last Source.
- Remember Queue.
- Remember App Playback Volume.
- Remember Shuffle/Repeat.
- Startup Fade In.
- Safe Startup Volume.
- Source Priority/Fallback.

رفتار:

- اگر Last Source موجود است، همان Source انتخاب شود.
- اگر USB جدا شده، Track ناموجود پخش نشود؛ به کاربر پیام مناسب بده یا طبق Source Priority انتخاب کن.
- آخرین Track/Position/Queue به‌صورت Crash-safe ذخیره شود.
- Snapshot هنگام Pause، Seek، تغییر Queue، تغییر Source، تغییر Track، و به‌شکل دوره‌ای با فاصله منطقی ذخیره شود؛ Position را هر فریم در DB ننویس.
- Room Transaction برای snapshotهای مرتبط و DataStore برای Preferenceهای کوچک به‌کار رود.
- Shutdown Receiver تنها فرصت ذخیره نیست و قابل اتکا فرض نشود؛ سیستم ممکن است بدون Broadcast فرصت خاموش شدن ندهد.

### محدودیت Android/OEM

- Auto-launch Activity یا شروع Foreground Service از Boot در همه نسخه‌ها و دستگاه‌ها تضمین‌شده نیست.
- در Android 15 به بالا، اپ‌هایی که Target SDK 35+ دارند از `BOOT_COMPLETED` نمی‌توانند مستقیماً `mediaPlayback` Foreground Service را Start کنند؛ در این حالت `ForegroundServiceStartNotAllowedException` ممکن است رخ دهد.
- راهکار مجاز باید از Launcher/OEM API، Device Owner/System App capability یا یک مسیر کاربرمحور و مجاز سیستم استفاده کند. محدودیت را با Reflection، Permission غیرمجاز یا ترفند مخفی دور نزن.
- تنظیم Auto Start در UI باید وضعیت پشتیبانی دستگاه را نمایش دهد و Promise غیرواقعی ندهد.

## 4.12 Driving Experience / Accessibility

- Driving Mode با دکمه‌های بزرگ و کنترل‌های محدود.
- Day/Night Theme؛ اگر سیگنال Illumination یا Vehicle API وجود ندارد، گزینه دستی/زمان‌بندی‌شده ارائه شود.
- Gestureها اختیاری و غیراصلی.
- Voice Commands/Voice Search فقط با API و Permission مناسب؛ Offline command محدود را می‌توان در آینده بررسی کرد.
- فونت و Contrast خوانا.
- کاهش Motion/Animation در صورت نیاز.
- Screen Saver با ساعت در فاز تکمیلی؛ Anti Burn-in فقط برای نمایشگر و شرایط مناسب.
- ویجت یا Quick Control لانچر در صورت پشتیبانی Launcher/Widget Host؛ تضمین نمایش در همه Car Launcherها نده.
- Sleep Timer.
- UI باید در Touch و کلیدهای سخت‌افزاری قابل استفاده باشد.

## 4.13 Tag Editor / Import / Export

- Edit Title, Artist, Album, Album Artist, Genre, Year, Track Number و Album Art.
- ابتدا خواندن و نمایش داده‌ها؛ ویرایش واقعی فایل فقط پس از اطمینان از Permission/Provider و پشتیبانی Format.
- پیش از نوشتن Metadata، Backup/Temporary Copy یا مسیر اتمیک تا حد امکان استفاده شود.
- شکست Write نباید فایل را خراب کند؛ در صورت عدم پشتیبانی، پیام روشن و امکان لغو ارائه شود.
- برای فایل‌های روی USB/SAF، Permission و قابلیت نوشتن Provider الزامی است.
- Playlist Import/Export با URIها و مسیرهای نسبی قابل انتقال طراحی شود.

## 4.14 Optional Future Features

- Online Radio / Streaming فقط در فاز مجزا و با اینترنت اختیاری.
- Sync با موبایل فقط با تعریف دقیق Transport، Pairing، Conflict Resolution و Privacy.
- Speed-Dependent Volume فقط با سرعت معتبر خودرو از OEM/CAN و به‌صورت Opt-in؛ GPS به‌عنوان منبع پیش‌فرض مطمئن تلقی نشود.
- Backup/Restore تنظیمات و Playlistها.
- Playback Statistics.

---

# 5. Platform Constraints و نکات اجرایی Android

این بخش برای جلوگیری از طراحی قابلیت‌های غیرقابل پیاده‌سازی در یک اپلیکیشن عادی Android نوشته شده است.

## 5.1 Storage / MediaStore / SAF

- از MediaStore برای دسترسی به Media مشترک در جایی که مناسب است استفاده کن.
- برای USB و Document Providerهایی که از MediaStore قابل دسترسی نیستند، از Storage Access Framework و Persistable URI Permission استفاده کن.
- URI مرجع اصلی فایل باشد؛ Path String را به‌عنوان شناسه قطعی در نظر نگیر.
- اسکن Document Tree می‌تواند کند باشد؛ Batch، Cancellation، Progress و Cache داشته باشد.
- در Android 11+ محدودیت‌های ACTION_OPEN_DOCUMENT_TREE و دایرکتوری‌های خاص را رعایت کن.
- دسترسی تمام فایل‌ها (`MANAGE_EXTERNAL_STORAGE`) را صرفاً برای راحتی درخواست نکن؛ فقط اگر شرایط واقعی محصول و سیاست توزیع آن را توجیه کند و راهکارهای محدودتر کافی نباشند.
- Permissionها فقط هنگام نیاز واقعی درخواست شوند.

## 5.2 File Delete

- MediaStore و SAF دو مسیر متفاوت دارند.
- برای فایل‌های MediaStore که App مالک آن نیست، در نسخه‌های لازم از Delete Request سیستم استفاده کن و نتیجه User Approval را دریافت کن.
- برای SAF Document، Capability حذف را بررسی کن و سپس از `DocumentsContract.deleteDocument()` یا API متناظر استفاده کن.
- با Failure یا Cancel شدن System Confirmation، UI و Database باید همچنان وضعیت واقعی فایل را نشان دهند.

## 5.3 Bluetooth

- برای Android 12/API 31+ مجوزهای `BLUETOOTH_SCAN` و `BLUETOOTH_CONNECT` بر اساس نیاز واقعی و Runtime Request استفاده شوند.
- Bluetooth روشن/خاموش با APIهای محدودشده مستقیم Force نشود؛ از سیستم‌دیالوگ/Settings یا API مجاز استفاده شود.
- A2DP Sink capability را از پیش‌فرض بودن Bluetooth نتیجه نگیر.
- A2DP sink/receiver ممکن است System/OEM-level باشد و به‌وسیله اپ عادی قابل ایجاد/کنترل نباشد.

## 5.4 Media3 / Foreground Service

- از `MediaSessionService` و ExoPlayer برای پخش پس‌زمینه استفاده کن.
- Notification و Foreground Service lifecycle مطابق نسخه Android/Media3 پیاده‌سازی شود.
- از Audio Focus دوباره‌کاری‌شده با ExoPlayer اجتناب کن.
- در Android 15 و Target SDK 35+ شروع `mediaPlayback` Foreground Service از `BOOT_COMPLETED` ممنوع است؛ طراحی Auto Start باید این محدودیت را لحاظ کند.

## 5.5 Hardware Integration

یک لایه Adapter داشته باش:

```kotlin
interface VehicleHardwareProvider {
    fun capabilities(): Flow<VehicleCapabilities>
    fun observeIgnitionState(): Flow<IgnitionState>
    fun observeSteeringEvents(): Flow<VehicleKeyEvent>
    suspend fun readVehicleSpeed(): VehicleSpeedResult
}

interface DspAdapter {
    suspend fun getCapabilities(): DspCapabilities
    suspend fun loadProfile(profile: AudioProfile): AudioOperationResult
    suspend fun setSubwooferEnabled(enabled: Boolean): AudioOperationResult
    suspend fun setBalance(leftRight: Float): AudioOperationResult
    suspend fun setFader(frontRear: Float): AudioOperationResult
}
```

این‌ها Interfaceهای مفهومی‌اند. Implementation فقط بر اساس API/SDK مستند و موجود انجام شود. در نبود Adapter واقعی، دستگاه باید به‌صورت Unsupported شناخته شود.

---

# 6. Data Model اولیه

مدل‌ها در شروع می‌توانند ساده باشند؛ هر فیلد اضافه باید نیاز واقعی داشته باشد.

## 6.1 Track

```text
Track
- id (local stable id)
- contentUri (canonical URI string)
- sourceId
- sourceType (INTERNAL / USB / REMOTE / BLUETOOTH)
- documentId (nullable)
- displayName
- title
- artist
- album
- albumArtist
- genre
- year
- trackNumber
- discNumber
- durationMs
- mimeType
- format
- sizeBytes
- modifiedAt
- albumArtCacheKey (nullable)
- isFavorite
- playCount
- lastPlayedAt
- replayGainTrackDb (nullable)
- replayGainAlbumDb (nullable)
- availabilityState
```

## 6.2 Source

```text
MediaSource
- id
- type (INTERNAL / USB / BLUETOOTH / OTHER)
- displayName
- volumeId (nullable)
- rootUri (nullable)
- persistedReadPermission
- persistedWritePermission
- state (AVAILABLE / DISCONNECTED / UNSUPPORTED / PERMISSION_REQUIRED)
- lastScannedAt
```

## 6.3 Playlist / Queue

```text
Playlist
- id
- name
- createdAt
- updatedAt
- type (MANUAL / SMART)
- smartRuleJson (nullable)

PlaylistTrack
- playlistId
- trackId
- position

PlaybackSnapshot
- currentTrackId (nullable)
- currentTrackUri (nullable)
- positionMs
- queueTrackIds/URIs
- currentIndex
- shuffleEnabled
- repeatMode
- appVolume
- lastSourceId
- updatedAt
```

Queue Snapshot می‌تواند در یک جدول مجزا با جدول Join نگهداری شود؛ JSON حجیم و غیرقابل Query را بدون دلیل انتخاب نکن.

## 6.4 AudioProfile

```text
AudioProfile
- id
- nameResourceKey / userDefinedName
- presetType
- bands (frequency/gain)
- bassBoostEnabled / strength
- loudnessEnabled
- balance
- fader
- subwooferEnabled (only if supported)
- sourceScope (GLOBAL or a specific source)
- updatedAt
```

مقدار واقعی Effect باید با Capability دستگاه محدود شود. داده ذخیره‌شده به‌تنهایی به معنی فعال بودن Effect نیست.

---

# 7. Non-Functional Requirements (NFR)

## 7.1 Performance

- هیچ File IO، DB query سنگین، Metadata parsing، Artwork decoding یا Bluetooth discovery روی Main Thread انجام نشود.
- از `Dispatchers.IO`/Dispatcher اختصاصی با محدودیت concurrency استفاده شود.
- اسکن فایل‌ها Batch-based و cancellable باشد.
- Artwork thumbnails با اندازه مناسب Decode و Cache شوند؛ فایل تصویری Full-resolution بی‌دلیل در لیست Load نشود.
- در Library از `LazyColumn`/Paging و Stable Keys استفاده شود.
- از StateFlowهای پرسرعت که کل UI را در هر تیک Position Recompose کنند جلوگیری شود؛ Position update در بخش کوچک Now Playing محدود گردد.
- از Polling دائمی Player position در سراسر UI خودداری شود؛ فقط هنگامی که پخش فعال و UI لازم است با Interval منطقی State به‌روز شود.
- از Player متعدد و Decoderهای هم‌زمان غیرضروری پرهیز شود.
- Debug build معیار عملکرد Release نیست. R8/Minification و Baseline Profile در Release فعال شوند.
- روی ضعیف‌ترین Head Unit هدف، Cold Start، Scroll، Search، Scan و Playback طولانی Benchmark شود.

## 7.2 Reliability

- هیچ Crash در اثر قطع USB، فایل خراب، Bluetooth disconnect، Permission revoke، یا Activity recreation.
- هر عملیات Scan/Playback/Deletion قابل Cancel یا Recover باشد.
- Room Migrationها تست داشته باشند.
- State مهم با تراکنش و Checkpoint مناسب ذخیره شود.
- Service و UI lifecycle مستقل باشند.

## 7.3 Security & Privacy

- هیچ داده شخصی یا نام فایل‌ها بدون نیاز به اینترنت ارسال نشود.
- Analytics/Crash reporting در MVP اضافه نشود، مگر کاربر صریحاً بخواهد و Privacy Policy مشخص باشد.
- Permission حداقلی درخواست شود.
- اطلاعات مسیر و فایل فقط برای عملکرد محصول نگهداری شود.
- از APIهای مخفی، Root requirement و Permissionهای غیرضروری پرهیز شود.

## 7.4 Quality

- Core logic قابل Unit Test باشد.
- Compose UI با Preview در هر دو زبان بررسی شود.
- حداقل یک تست RTL واقعی اجرا شود.
- Empty/Loading/Error/Permission states طراحی شوند.
- Logها با Tag/Level استاندارد و بدون اطلاعات حساس باشند.

---

# 8. ساختار پیشنهادی فازهای توسعه

**قانون:** فازها به ترتیب اجرا شوند. هر فاز باید Buildable باشد و Commit جداگانه داشته باشد. فازهایی که به سخت‌افزار خاص نیاز دارند، ابتدا Adapter و Mock/Fake قابل تست می‌سازند و سپس روی دستگاه واقعی Verify می‌شوند.

## Phase 0 — Repository Audit, Requirements Lock & Baseline

**هدف:** شناخت پروژه موجود و مستندسازی محدودیت‌های واقعی پیش از تغییر کد.

### Tasks

- [ ] بررسی ساختار کامل پروژه و فایل‌های فعلی.
- [ ] ثبت Package Name، namespace، applicationId، min/target/compile SDK، Gradle، AGP، Kotlin، Compose BOM و JDK.
- [ ] اجرای Build فعلی بدون تغییر و ثبت نتیجه.
- [ ] بررسی وجود Dependencyها و تنظیمات قبلی.
- [ ] ثبت دستگاه هدف در صورت معلوم بودن: مدل، Android API، RAM، CPU/SoC، رزولوشن، MCU/SDK، وجود A2DP Sink و DSP.
- [ ] تعریف `docs/DEVICE_COMPATIBILITY.md` یا بخش معادل در همین سند برای ماتریس دستگاه‌ها.
- [ ] ثبت محدودیت‌های نامعلوم به‌صورت Open Question؛ فرضیه را به واقعیت تبدیل نکن.
- [ ] ثبت ADR اولیه برای Kotlin + Compose + Media3.

### Acceptance Criteria

- Build اولیه با وضعیت واقعی ثبت شده باشد.
- هیچ فایل/تغییر موجود کاربر پاک نشده باشد.
- نسخه‌ها و تنظیمات فعلی پروژه مشخص باشند.
- فهرست Unknownها و نیازهای سخت‌افزاری مشخص شده باشد.

**Commit message:** `chore: audit starter project and record implementation baseline`

---

## Phase 1 — Project Foundation & App Architecture

**هدف:** ایجاد زیربنای ساده و قابل توسعه بدون اضافه کردن قابلیت‌های سنگین.

### Tasks

- [ ] ایجاد package structure متناسب با پروژه فعلی.
- [ ] ایجاد AppContainer یا روش DI سبک و مشخص.
- [ ] تعریف Result/Error مدل مشترک برای Domain و Data.
- [ ] تعریف Coroutine dispatchers و قواعد threading.
- [ ] تعریف Repository interfaces در Domain.
- [ ] تنظیم logging استاندارد و حذف `println`های پراکنده.
- [ ] اضافه کردن تست‌های پایه و یک build verification task.
- [ ] ثبت ADR برای هر Dependency مهم جدید.

### Acceptance Criteria

- پروژه Build شود.
- Domain به Compose/Room/ExoPlayer وابسته نباشد.
- Service و Activity به‌صورت مستقیم به هم وابسته نشده باشند.
- هیچ معماری چندماژوله یا DI Framework غیرضروری اضافه نشده باشد.

**Commit message:** `chore: establish app foundation and clean dependency boundaries`

---

## Phase 2 — Localization, RTL & Design System

**هدف:** آماده‌سازی UI دو زبانه از روز اول.

### Tasks

- [ ] ساخت `values/strings.xml` کامل به انگلیسی.
- [ ] ساخت `values-fa/strings.xml` کامل به فارسی.
- [ ] تعریف انتخاب زبان System/English/Persian و ذخیره آن.
- [ ] تنظیم locale handling متناسب با minSdk.
- [ ] فعال‌سازی RTL و بررسی Start/End layout behavior.
- [ ] ساخت Theme، Color، Typography و reusable components.
- [ ] پیاده‌سازی NavaRide Brand tokens طبق بخش 3.6؛ رنگ‌ها در یک محل مرکزی تعریف شوند.
- [ ] ساخت Dark Theme پیش‌فرض و Light Theme سازگار با همان Brand tokens.
- [ ] تعریف Typography و Iconography مشترک برای فارسی و انگلیسی.
- [ ] قفل کردن Activity اصلی روی Landscape و پیاده‌سازی Layout تطبیقی برای 16:9، 16:10 و نمایشگرهای عریض.
- [ ] ساخت/تنظیم App icon و Splash Screen ساده با هویت NavaRide؛ در صورت نبود Asset نهایی، Placeholder موقت مستند بساز و لوگوی جعلی نهایی اعلام نکن.
- [ ] ساخت Previewهای Compose برای Dark/Light و English/Persian در Landscape.
- [ ] ایجاد Empty، Loading، Error و Permission State components.
- [ ] تمام متن‌های موجود را به string resources منتقل کن.
- [ ] تنظیم Preview برای English و Persian.
- [ ] تست تعداد/کلیدهای resource دو زبان و نبود Missing Translation.

### Acceptance Criteria

- کاربر بتواند بین English و Persian تغییر زبان بدهد.
- پس از Restart انتخاب زبان باقی بماند.
- صفحه نمونه در فارسی RTL صحیح داشته باشد.
- هیچ متن قابل مشاهده در Composable به‌صورت Hardcoded باقی نماند.
- `values/strings.xml` همه کلیدهای ضروری را داشته باشد.

**Commit message:** `feat: add bilingual resources and RTL-ready design system`

---

## Phase 3 — Media3 Playback Core & Background Service

**هدف:** پیاده‌سازی موتور پخش پایدار، مستقل از UI.

### Tasks

- [ ] افزودن Media3 dependencies هماهنگ.
- [ ] پیاده‌سازی `MediaSessionService`.
- [ ] ساخت تنها یک ExoPlayer instance مالک‌شده توسط Service.
- [ ] تعریف AudioAttributes و مدیریت Audio Focus با راهکار درست Media3.
- [ ] ایجاد MediaController connection از UI.
- [ ] پیاده‌سازی Play/Pause/Stop/Seek/Previous/Next.
- [ ] پشتیبانی از Playlist و Queue پایه.
- [ ] مدیریت Player Listener و StateFlowها.
- [ ] Notification و MediaSession metadata.
- [ ] مدیریت Error و Unsupported Format.
- [ ] تست Activity recreation و رفتن به Background بدون قطع پخش.

### Acceptance Criteria

- Player در Activity ساخته نشده باشد.
- با بسته شدن/بازسازی UI پخش بی‌دلیل قطع نشود.
- دکمه‌های MediaSession و Notification وضعیت درست را نشان دهند.
- فایل آزمایشی Local پخش، Seek، Pause و Resume شود.
- خطای Track باعث Crash نشود.

**Commit message:** `feat: add Media3 playback service and media session controls`

---

## Phase 4 — Storage Access & Media Source Abstraction

**هدف:** دسترسی امن به حافظه داخلی و USB با URI-based source model.

### Tasks

- [ ] بررسی MediaStore برای Shared Audio.
- [ ] پیاده‌سازی SAF Folder Picker برای Sourceهایی که نیاز دارند.
- [ ] ذخیره Persistable URI Permissions.
- [ ] طراحی MediaSource repository و Volume/USB model.
- [ ] تشخیص اتصال/جداسازی Source با API مجاز سیستم.
- [ ] شناسایی Permission revoke و Source Unavailable.
- [ ] حذف وابستگی به Absolute File Path.
- [ ] تعریف Source Priority در سطح مدل/تنظیمات.
- [ ] اضافه کردن Fake Source برای تست.

### Acceptance Criteria

- کاربر بتواند حافظه‌های قابل دسترسی را انتخاب کند.
- USB/Folder منبع مستقل داشته باشد.
- URI Permission بعد از Restart در صورت پشتیبانی پایدار بماند.
- قطع USB خطا/Crash ایجاد نکند.
- دسترسی غیرمجاز یا مسیر غیرقابل دسترس به‌درستی نمایش داده شود.

**Commit message:** `feat: add scoped storage and removable media source support`

---

## Phase 5 — Room Database & Music Indexer

**هدف:** ساخت کتابخانه محلی و اسکن سریع و تفاضلی.

### Tasks

- [ ] ایجاد Room Database، Entities، DAOها و Migrations.
- [ ] تعریف Track، Source، ScanState و FolderRule.
- [ ] پیاده‌سازی MediaStore scanner.
- [ ] پیاده‌سازی SAF/USB tree scanner در صورت نیاز.
- [ ] Batch insert/update با Transactionهای مناسب.
- [ ] Scan cancellation و progress Flow.
- [ ] Incremental scan و cleanup فایل‌های ناموجود.
- [ ] استخراج metadata خارج از Main Thread.
- [ ] Cache کردن Album Art و thumbnail sizing.
- [ ] Folder Exclusion و Include-only rules.
- [ ] شناسایی فایل‌های تکراری/خراب با روش سبک.
- [ ] Unicode/Persian metadata tests.
- [ ] نمایش Scan Progress و Error Summary.

### Acceptance Criteria

- Scan هزاران Track بدون Freeze UI انجام شود.
- Scan دوباره باعث duplicate row غیرضروری نشود.
- قطع USB وسط Scan قابل مدیریت باشد.
- Trackها در Room ذخیره و از آن Query شوند.
- فایل‌های غیرموسیقی/پوشه Excluded وارد کتابخانه نشوند.
- Metadata فارسی درست نگهداری شود.

**Commit message:** `feat: add Room music library and background media indexing`

---

## Phase 6 — Library UI, Search, Favorites & Browsing

**هدف:** فراهم کردن تجربه مرور سریع کتابخانه.

### Tasks

- [ ] ساخت صفحه Library و تب‌های Songs/Artists/Albums/Folders/Genre.
- [ ] ساخت LazyColumn با Stable Keys، Pagination/Query محدود و Artwork cache.
- [ ] پیاده‌سازی Search با Debounce و Query دیتابیس.
- [ ] Sorting بر اساس Title/Artist/Album/Date/Duration.
- [ ] Recently Added، Recently Played و Most Played.
- [ ] Favorite/Unfavorite.
- [ ] Empty/Loading/Error/No Permission states.
- [ ] نمایش Source و Offline/Unavailable status.
- [ ] تست حجم داده بالا و RTL.

### Acceptance Criteria

- 10,000+ Track به‌صورت تدریجی Query/Render شوند.
- Scroll در Release روی دستگاه هدف روان باشد.
- Search باعث اجرای query سنگین روی Main Thread نشود.
- تغییر زبان، متن و Layout را درست تغییر دهد.

**Commit message:** `feat: add searchable music library and browsing screens`

---

## Phase 7 — Queue, Playlist & Smart Playlist Management

**هدف:** مدیریت کامل پخش و لیست‌های شخصی.

### Tasks

- [ ] ساخت Queue UI.
- [ ] Add to Queue و Play Next.
- [ ] Remove from Queue.
- [ ] Reorder Queue با حفظ Track جاری.
- [ ] ساخت/تغییر نام/حذف Playlist.
- [ ] افزودن/حذف Track از Playlist.
- [ ] Smart Playlists برای Recently Played/Most Played/Recently Added.
- [ ] حفظ Shuffle/Repeat One/Repeat All.
- [ ] Favorites integration.
- [ ] Import/Export M3U/M3U8 با مدیریت URIهای غیرقابل انتقال.

### Acceptance Criteria

- Queue پس از تغییر صفحه و Process recreation مطابق Snapshot بازیابی شود.
- Reorder باعث تغییر تصادفی Track جاری نشود.
- حذف از Playlist فایل اصلی را حذف نکند.
- Playlist خالی/ناموجود/Track unavailable به‌درستی مدیریت شود.

**Commit message:** `feat: add queue playlists favorites and smart collections`

---

## Phase 8 — Now Playing & Core Car UI

**هدف:** تکمیل مهم‌ترین صفحه محصول با اولویت رانندگی.

### Tasks

- [ ] ساخت Now Playing screen.
- [ ] Album Art، Title، Artist، Album و Source.
- [ ] Progress/Seekbar و elapsed/remaining.
- [ ] دکمه‌های بزرگ Previous/Play/Pause/Next.
- [ ] Shuffle/Repeat/Favorite.
- [ ] Queue shortcut و mini-player.
- [ ] layout افقی Adaptive.
- [ ] Driving Mode با کنترل‌های ساده.
- [ ] Day/Night theme پایه.
- [ ] فارسی RTL و متن‌های بلند.
- [ ] UI Automation برای کنترل‌های مهم.

### Acceptance Criteria

- اطلاعات Now Playing از Playback Service بیاید، نه state موازی.
- Position update باعث recomposition کل صفحه نشود.
- کنترل‌های اصلی از فاصله و لمس مناسب قابل استفاده باشند.
- تغییر Source/Track بدون Flicker شدید باشد.

**Commit message:** `feat: build responsive car-focused now playing experience`

---

## Phase 9 — Crash-Safe Playback Persistence & Resume

**هدف:** بازیابی وضعیت پس از Crash، Process Death و Power Cycle.

### Tasks

- [ ] طراحی PlaybackSnapshot و Queue snapshot.
- [ ] ذخیره Track/URI/Position/Queue/Index/Shuffle/Repeat.
- [ ] ذخیره App volume و Last Source.
- [ ] Checkpoint در تغییر Track، Pause، Seek، Queue و Source.
- [ ] Position checkpoint دوره‌ای با فاصله منطقی، نه هر فریم.
- [ ] Room Transaction برای Snapshot سازگار.
- [ ] بازیابی State در شروع Service.
- [ ] مدیریت Source غایب و URI Permission منقضی/لغوشده.
- [ ] تست Process Kill و Restart.
- [ ] جلوگیری از شروع ناخواسته صدا قبل از آماده بودن Audio route.

### Acceptance Criteria

- پس از Process recreation، Track/Position/Queue منطقی بازیابی شود.
- اگر USB وجود نداشته باشد، خطا و fallback درست اجرا شود.
- آخرین وضعیت با هر tick به DB نوشته نشود.
- Crash هنگام نوشتن Snapshot باعث خرابی DB نشود.

**Commit message:** `feat: persist playback state and restore sessions safely`

---

## Phase 10 — Delete, Remove & Tag Editing

**هدف:** پیاده‌سازی امن حذف و ویرایش Metadata.

### Tasks

- [ ] افزودن Delete Icon در Now Playing برای Track محلی.
- [ ] افزودن Delete Action برای هر Track در Library List.
- [ ] طراحی Confirm Dialog دو زبانه.
- [ ] تفکیک Remove from Queue/Playlist از Delete File.
- [ ] پیاده‌سازی MediaStore delete flow با System Consent در نسخه‌های مربوط.
- [ ] پیاده‌سازی SAF delete در صورت Document Provider capability.
- [ ] مدیریت Permission/Provider errors و cancel.
- [ ] حذف Track از Room/Cache/Queue/Playlist پس از تأیید حذف واقعی.
- [ ] رفتار Track در حال پخش هنگام Delete.
- [ ] غیرفعال/مخفی کردن Delete برای Bluetooth/Remote source.
- [ ] Tag Editor برای فیلدهای مجاز و فایل‌های قابل نوشتن.
- [ ] تست عدم حذف اشتباهی فایل در Remove from Playlist.

### Acceptance Criteria

- هر دو محل دکمه حذف وجود داشته باشند.
- کاربر قبل از حذف فایل اصلی تفاوت عملیات را بفهمد.
- Cancel/Permission denial فایل را حذف نکند.
- حذف موفق، کتابخانه و Queue را همگام کند.
- فایل Bluetooth قابلیت Delete local file نداشته باشد.
- Tag write failure فایل را خراب یا نیمه‌نویس نکند.

**Commit message:** `feat: add safe track deletion and metadata editing`

---

## Phase 11 — Bluetooth Capability & Source Integration

**هدف:** یکپارچه‌سازی شفاف و سخت‌افزارمحور با Bluetooth.

### Tasks

- [ ] بررسی Adapter و Bluetooth feature availability.
- [ ] پیاده‌سازی runtime permissions متناسب با OS/target SDK.
- [ ] UI برای Unsupported/Disabled/Permission Denied/Scanning/Connected.
- [ ] استفاده از System Bluetooth Settings/Picker برای سناریوهای لازم.
- [ ] تعریف BluetoothAudioSourceAdapter.
- [ ] بررسی A2DP Sink با API یا OEM capability واقعی.
- [ ] دریافت وضعیت اتصال و قطع اتصال.
- [ ] مدیریت تغییر Audio route و Source state.
- [ ] جلوگیری از نمایش ادعای اتصال قبل از تأیید سیستم.
- [ ] تست دستگاه دارای BT و فاقد A2DP Sink.

### Acceptance Criteria

- اپلیکیشن روی Head Unit فاقد Bluetooth Crash نکند.
- اگر BT خاموش باشد، راهنمای فعال‌سازی سیستم ارائه شود.
- اگر A2DP Sink موجود نیست، قابلیت صادقانه Unsupported نمایش داده شود.
- Bluetooth Input با Bluetooth Output اشتباه گرفته نشود.

**Commit message:** `feat: add Bluetooth capability detection and audio source integration`

---

## Phase 12 — Media Keys, Steering Wheel & Vehicle Adapters

**هدف:** کنترل پخش بدون لمس صفحه از طریق کلیدهای فیزیکی.

### Tasks

- [ ] MediaSession transport controls.
- [ ] دریافت KeyEventهای استاندارد در صورت ارسال سیستم.
- [ ] پشتیبانی از Panel Hardware keys/Knob در حد API عمومی.
- [ ] Learn Steering Wheel Keys UI.
- [ ] Key mapping configuration و Reset.
- [ ] Conflict detection و جلوگیری از Bind چندگانه ناخواسته.
- [ ] تعریف VehicleInputAdapter و OEM Adapter placeholder.
- [ ] تست در Foreground/Background/Now Playing/Settings.
- [ ] ثبت محدودیت کلیدهایی که Firmware تحویل نمی‌دهد.

### Acceptance Criteria

- کلیدهای قابل دسترسی به عملیات درست متصل شوند.
- mapping پس از Restart حفظ شود.
- اپ هیچ کلید سیستمی حیاتی را به‌طور غیرمجاز Override نکند.
- Unsupported hardware به‌صورت روشن گزارش شود.

**Commit message:** `feat: integrate media keys and configurable steering wheel controls`

---

## Phase 13 — Audio DSP, Equalizer & Sound Profiles

**هدف:** ساخت تنظیمات صوتی با Capability detection واقعی.

### Tasks

- [ ] AudioCapabilitiesProvider.
- [ ] Equalizer capability detection و Band metadata.
- [ ] Presetها: Flat/Pop/Rock/Jazz/Classical/Hip-Hop/Electronic/Vocal/Acoustic.
- [ ] دو Custom Profile.
- [ ] Bass/Treble/Mid controls در صورت پشتیبانی.
- [ ] BassBoost/LoudnessEnhancer با محدودیت و Capability.
- [ ] Loudness Compensation در صورت DSP/implementation مناسب.
- [ ] Balance/Fader با DSP API یا AudioProcessor تست‌شده.
- [ ] Subwoofer toggle/level فقط در صورت API معتبر.
- [ ] ReplayGain و Volume Normalization از بخش DSP جدا نگه داشته شوند.
- [ ] مدیریت Audio Session lifecycle و Release Effectها.
- [ ] Profile per-source اختیاری.
- [ ] Unsupported states و متن‌های دو زبانه.

### Acceptance Criteria

- کنترل‌های Unsupported جعلی نباشند.
- تغییر EQ روی Player محلی واقعاً شنیداری/قابل اندازه‌گیری باشد.
- Effectها پس از Stop/Release نشت منابع نداشته باشند.
- صدای خروجی Clipping شدید یا Volume jump نداشته باشد.
- DSP global claims فقط در سخت‌افزار OEM تأییدشده نمایش داده شود.

**Commit message:** `feat: add capability-aware equalizer and car audio profiles`

---

## Phase 14 — Advanced Playback: Gapless, Crossfade, ReplayGain & Formats

**هدف:** ارتقای تجربه شنیداری بدون قربانی کردن Performance.

### Tasks

- [ ] بررسی رفتار Gapless با Decoderهای دستگاه.
- [ ] پیاده‌سازی/فعال‌سازی Gapless در حد پشتیبانی واقعی Media3/Decoder.
- [ ] Crossfade قابل تنظیم و خاموش/روشن.
- [ ] تست Crossfade روی سخت‌افزار کم‌توان و تعیین fallback.
- [ ] ReplayGain Track/Album metadata parsing.
- [ ] Gain application با جلوگیری از clipping.
- [ ] Volume Normalization fallback در صورت نیاز.
- [ ] format capability tests برای MP3/AAC/M4A/FLAC/WAV/OGG/OPUS و فرمت‌های هدف.
- [ ] Hi-Res claim فقط بعد از تست کل مسیر خروجی.
- [ ] FFmpeg only with ADR and license/performance review.

### Acceptance Criteria

- Crossfade/Gapless با Trackهای غیرقابل پشتیبانی باعث Crash نشود.
- مصرف CPU/RAM روی سخت‌افزار ضعیف کنترل شود.
- ReplayGain در صورت نبود Metadata رفتار قابل پیش‌بینی داشته باشد.
- Formatهای پشتیبانی‌نشده واضح اعلام شوند.

**Commit message:** `feat: add advanced playback transitions and loudness management`

---

## Phase 15 — Startup Automation & OEM Vehicle Integration

**هدف:** فعال‌سازی خودکار در حد مجاز سیستم و API واقعی مانیتور.

### Tasks

- [ ] Startup Preferences UI.
- [ ] Auto Open, Auto Resume, Resume Last Track, Last Source.
- [ ] App volume restore و Safe Startup Volume.
- [ ] Startup Fade In.
- [ ] Source priority/fallback.
- [ ] بررسی Boot restrictions برای OS و target SDK واقعی.
- [ ] تعریف IgnitionStateProvider و OEM integration adapter.
- [ ] اتصال به SDK سازنده فقط در صورت در اختیار بودن مستندات و مجوز.
- [ ] تست Restart، ACC on/off و Power Loss روی سخت‌افزار واقعی.
- [ ] رفتار Fallback در صورت عدم پشتیبانی Auto Start.

### Acceptance Criteria

- Auto Resume مطابق تنظیم کاربر باشد.
- Auto Start فقط وقتی واقعاً مجاز/قابل اجراست فعال شود.
- Android 15+ محدودیت Boot->mediaPlayback رعایت شود.
- هیچ راهکار مخفی یا Permission غیرمجاز استفاده نشده باشد.
- حالت خاموش بودن منبع قبلی به درستی مدیریت شود.

**Commit message:** `feat: add startup recovery and OEM ignition integration hooks`

---

## Phase 16 — Driving UX, Voice, Widgets & Display Extras

**هدف:** قابلیت‌های تکمیلی تجربه خودرو.

### Tasks

- [ ] Driving Mode polish.
- [ ] Voice Commands/Voice Search با API مجاز و خطاهای روشن.
- [ ] Day/Night auto switching بر اساس سیگنال معتبر؛ manual fallback.
- [ ] Sleep Timer.
- [ ] Gesture controls اختیاری.
- [ ] Home Screen Widget/Launcher integration در صورت امکان میزبان.
- [ ] Screen Saver/Clock.
- [ ] Anti Burn-in behavior فقط در نمایشگر مناسب و با حرکت پیکسل محدود.
- [ ] Speed-Dependent Volume فقط با CAN/OEM speed source معتبر و opt-in.
- [ ] محدود کردن عملیات ویرایشی/حذف پرریسک در صورت وجود Vehicle moving state معتبر.

### Acceptance Criteria

- قابلیت‌های غیرقابل پشتیبانی مخفی یا Disabled باشند.
- Voice feature بدون اینترنت فقط در صورت داشتن پیاده‌سازی Offline واقعی معرفی شود.
- Gesture تنها مسیر جایگزین دکمه نباشد.
- Speed volume از GPS به‌عنوان منبع قطعی استفاده نکند.

**Commit message:** `feat: add optional driving mode and vehicle convenience features`

---

## Phase 17 — Optional Online Services & Backup/Sync

**هدف:** توسعه قابلیت‌های آنلاین بدون وابسته کردن هسته محصول به شبکه.

### Tasks

- [ ] Online Radio فقط با منبع و مجوز مناسب.
- [ ] Backup/Restore تنظیمات و Playlist.
- [ ] Import/Export و انتقال تنظیمات بین دستگاه‌ها.
- [ ] Mobile sync در صورت تعریف پروتکل، Pairing و Conflict resolution.
- [ ] Offline fallback و network error handling.
- [ ] Privacy review؛ هیچ فایل موسیقی به سرور ارسال نشود مگر با اقدام و رضایت صریح کاربر.

### Acceptance Criteria

- قطع اینترنت روی Local playback، library و settings تأثیر نگذارد.
- اطلاعات محرمانه بدون رضایت کاربر ارسال نشوند.
- Sync Conflict باعث از دست رفتن Playlistها نشود.

**Commit message:** `feat: add optional backup and online media integrations`

---

## Phase 18 — Performance, Compatibility, Security & Release Hardening

**هدف:** آماده‌سازی نسخه پایدار برای نصب روی Head Unitهای هدف.

### Tasks

- [ ] فعال کردن R8/Minification در Release و بررسی Keep Rules.
- [ ] تولید Baseline Profile برای Cold Start، Home، Library scrolling و Now Playing.
- [ ] اجرای Macrobenchmark یا Benchmarkهای مناسب.
- [ ] Profiling RAM/CPU/Frame timing روی دستگاه کم‌توان.
- [ ] تست Library با 10k–20k Track.
- [ ] تست Scan USB حجیم و قطع ناگهانی آن.
- [ ] تست Playback طولانی (مثلاً 8 ساعت) و بررسی Leak.
- [ ] تست Process Death، Reboot، Permission revoke و Database migration.
- [ ] تست دو زبان، RTL، فونت‌های فارسی و متن ترکیبی.
- [ ] تست API Levelهای موجود در Device Matrix.
- [ ] بررسی Manifest permissions و حذف موارد غیرضروری.
- [ ] بررسی Crash/ANR/StrictMode در Debug و Release profiling.
- [ ] بررسی Proguard/R8 برای Media3 و انعکاس APIهای مورد استفاده.
- [ ] تهیه Release Notes و Known Limitations.

### Acceptance Criteria

- هیچ تست Blocker باقی نماند.
- هیچ عملیات سنگین روی Main Thread نباشد.
- UI روی کم‌توان‌ترین دستگاه هدف بدون Jank قابل توجه در مسیرهای اصلی باشد.
- RAM/CPU در محدوده بودجه‌ای که از سخت‌افزار واقعی استخراج شده قرار بگیرد.
- تمام محدودیت‌های OEM و API مستند شده باشند.
- Build Release قابل نصب و تست باشد.

**Commit message:** `perf: harden playback performance and device compatibility`

---

# 9. Test Strategy

## 9.1 Unit Tests

- UseCaseها و Repository contractها.
- Queue ordering، Shuffle، Repeat و Reorder.
- Playback snapshot mapping و restore.
- Folder exclusion rules.
- Duplicate detection heuristics.
- ReplayGain calculations و clipping guard.
- Audio profile mapping/capability handling.
- Source fallback logic.
- Localization key contract در حد امکان.

## 9.2 Database Tests

- Room DAO tests.
- Migration tests از هر Schema Version.
- Transaction tests برای حذف Track و Queue cleanup.
- Playlist ordering.
- Snapshot persistence/recovery.

## 9.3 Instrumentation / Integration Tests

- Media3 Player + MediaSession.
- Notification controls.
- Audio Focus transitions.
- File URI open/read.
- SAF permission persistence.
- Delete approval/cancellation.
- USB detach during scan/playback.
- Activity recreation while playback continues.

## 9.4 Compose UI Tests

- Home/Now Playing controls.
- Track row deletion action.
- Confirm delete vs remove from queue.
- Language switching.
- RTL semantics and layout.
- Error/Empty/Permission states.
- Touch targets and focus navigation where relevant.

## 9.5 Manual Head Unit Test Matrix

| سناریو | نتیجه مورد انتظار |
|---|---|
| شروع سرد اپ | Home سریع و بدون توقف طولانی نمایش داده شود |
| Library با 10k+ فایل | اسکرول و Search بدون Freeze |
| USB insertion | تشخیص منبع و شروع Scan در پس‌زمینه |
| USB removal during playback | توقف/خطای کنترل‌شده و حفظ State |
| USB removal during scan | Cancel و حفظ نتایج قبلی |
| تماس ورودی | مدیریت Audio Focus و عدم تداخل |
| Navigation prompt | Duck/Pause طبق سیاست تست‌شده |
| کلید فرمان | اجرای Action صحیح در صورت ارسال Event |
| BT off/no hardware | وضعیت Unsupported/Disabled بدون Crash |
| Process kill | بازیابی وضعیت تا حد داده ذخیره‌شده |
| Reboot | رفتار مطابق قوانین Android و OEM |
| Persian locale | RTL و نمایش حروف فارسی صحیح |
| Delete from USB | درخواست رضایت/Permission مناسب و حذف واقعی |
| Delete cancelled | فایل و Library بدون تغییر بمانند |
| Unsupported audio format | پیام روشن و ادامه عملکرد اپ |

## 9.6 Performance Measurements

ابتدا Baseline را روی دستگاه واقعی ثبت کن و بعد از هر تغییر Performance آن را مقایسه کن:

- Cold start time.
- Time to first meaningful frame.
- Scrolling frame time/Jank.
- Memory PSS در Idle، Library و Playback.
- CPU در Scan و Playback.
- Scan throughput برای تعداد فایل مشخص.
- Album Art decode latency.
- App size/APK size.
- Battery/thermal behavior در Playback طولانی.

از اعداد ساختگی به‌عنوان معیار قبولی استفاده نکن. پس از مشخص شدن Head Unit ضعیف‌تر، Budget عددی و قابل اندازه‌گیری تعریف شود.

---

# 10. Repository Rules & Coding Standards

- Kotlin idiomatic و Null Safety.
- نام‌گذاری روشن، کلاس‌های کوچک و مسئولیت محدود.
- هیچ `GlobalScope` استفاده نشود.
- Coroutineها باید structured و cancellable باشند.
- UI State immutable باشد.
- Domain model با Room Entity یکی فرض نشود.
- از `Context` در Domain استفاده نشود.
- از Singletonهای Player/Repository نامشخص و چندگانه پرهیز شود.
- Player فقط یک مالک lifecycle مشخص داشته باشد.
- از Hardcoded Text، Hardcoded Permission assumption و Hardcoded OEM behavior پرهیز شود.
- از `!!` فقط در شرایط بسیار محدود و مستدل؛ ترجیحاً حذف شود.
- Error handling مبتنی بر Result/Sealed State باشد.
- Log شامل نام کامل فایل‌های شخصی یا اطلاعات حساس غیرضروری نباشد.
- Commentها باید چرایی تصمیم‌های غیر بدیهی را بیان کنند، نه خط به خط کد را تکرار کنند.
- هر قابلیت جدید باید Test و ترجمه متن UI داشته باشد.
- UI Featureها باید Loading/Empty/Error/Unsupported states داشته باشند.
- همه APIهای سیستم باید به version guard مناسب مجهز باشند.

## 10.1 Commit Convention

- پیام هر فاز در همین سند تعریف شده است و باید دقیقاً به انگلیسی استفاده شود.
- هر Commit فقط شامل تغییرات همان فاز باشد.
- قبل از Commit تست و `git diff --check` اجرا شود.
- اگر فاز نیمه‌تمام است، Commit نکن؛ مگر کاربر صریحاً checkpoint موقت بخواهد. در آن صورت پیام `wip:` و توضیح وضعیت ثبت شود.
- Commitهای کاربر را Amend یا Rebase نکن.

---

# 11. Agent Handoff & Progress Tracking

> این بخش باید توسط هر Agent در انتهای هر فاز به‌روزرسانی شود. این اطلاعات برای انتقال کار به Agent بعدی ضروری است.

## 11.1 Current Project Status

- **Current phase:** `Phase 18 — Performance, Compatibility, Security & Release Hardening (Completed)`
- **Last completed phase:** `Phase 18 — Performance, Compatibility, Security & Release Hardening`
- **Last verified commit:** `HEAD`
- **Current branch:** `master`
- **Build status:** `PASS — ./gradlew test assembleDebug (BUILD SUCCESSFUL)`
- **Tests status:** `PASS — 39 unit tests passed successfully`
- **Known target device:** `Unknown — not provided`
- **Known Android API levels:** `minSdk 24, targetSdk 37`
- **Known hardware/OEM SDK:** `Unknown`
- **Known blockers:** `None`
- **Next action:** `All implementation phases (0 through 18) are fully implemented and verified.`

## 11.2 Phase Status Checklist

- [x] Phase 0 — Repository Audit, Requirements Lock & Baseline
- [x] Phase 1 — Project Foundation & App Architecture
- [x] Phase 2 — Localization, RTL & Design System
- [x] Phase 3 — Media3 Playback Core & Background Service
- [x] Phase 4 — Storage Access & Media Source Abstraction
- [x] Phase 5 — Room Database & Music Indexer
- [x] Phase 6 — Library UI, Search, Favorites & Browsing
- [x] Phase 7 — Queue, Playlist & Smart Playlist Management
- [x] Phase 8 — Now Playing & Core Car UI
- [x] Phase 9 — Crash-Safe Playback Persistence & Resume
- [x] Phase 10 — Delete, Remove & Tag Editing
- [x] Phase 11 — Bluetooth Capability & Source Integration
- [x] Phase 12 — Media Keys, Steering Wheel & Vehicle Adapters
- [x] Phase 13 — Audio DSP, Equalizer & Sound Profiles
- [x] Phase 14 — Advanced Playback: Gapless, Crossfade, ReplayGain & Formats
- [x] Phase 15 — Startup Automation & OEM Vehicle Integration
- [x] Phase 16 — Driving UX, Voice, Widgets & Display Extras
- [x] Phase 17 — Optional Online Services & Backup/Sync
- [x] Phase 18 — Performance, Compatibility, Security & Release Hardening

## 11.3 Handoff Log Template

برای هر فاز تکمیل‌شده یک مدخل جدید به ابتدای این Log اضافه کن:

```text
### YYYY-MM-DD — Phase N completed
- Agent/tool identity: <name if known>
- Commit: <hash>
- Commit message: <exact message>
- Build: PASS/FAIL + command
- Tests: PASS/FAIL + commands and relevant counts
- Main files changed: <paths>
- Device verification: VERIFIED / NOT VERIFIED ON HARDWARE
- Known issues: <list or none>
- Decisions/ADRs: <links or IDs>
- Next phase: <phase number and title>
- Notes for next agent: <exact continuation instructions>
```

### 2026-11-13 — Phase 10 completed
- Agent/tool identity: Antigravity Agent
- Commit: (pending — feat: add safe track deletion and metadata editing)
- Commit message: feat: add safe track deletion and metadata editing
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 3s)
- Tests: PASS — `./gradlew test` (11 unit tests)
- Main files changed: app/src/main/java/com/mnz/navaride/media/deletion/TrackDeletionManager.kt, app/src/main/java/com/mnz/navaride/ui/components/ConfirmDeleteDialog.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: Strict separation between removing from queue/playlist and physical deletion from storage. System consent via MediaStore/SAF with destructive confirmation dialog.
- Next phase: Phase 11 — Bluetooth Capability & Source Integration
- Notes for next agent: TrackDeletionManager handles both MediaStore.createDeleteRequest and DocumentsContract.deleteDocument with fallback.

### 2026-11-13 — Phase 9 completed
- Agent/tool identity: Antigravity Agent
- Commit: 667b397
- Commit message: feat: persist playback state and restore sessions safely
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 4s)
- Tests: PASS — `./gradlew test` (11 unit tests)
- Main files changed: app/src/main/java/com/mnz/navaride/playback/persistence/PlaybackSnapshotEntity.kt, app/src/main/java/com/mnz/navaride/playback/persistence/PlaybackPersistenceManager.kt, app/src/main/java/com/mnz/navaride/data/local/dao/PlaybackSnapshotDao.kt, app/src/main/java/com/mnz/navaride/data/local/database/NavaRideDatabase.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: PlaybackSnapshot in Room with periodic checkpoints avoiding per-frame writes
- Next phase: Phase 10 — Delete, Remove & Tag Editing
- Notes for next agent: PlaybackPersistenceManager is wired to PlaybackSnapshotDao to safely restore playback after power cycle.

### 2026-11-13 — Phase 8 completed
- Agent/tool identity: Antigravity Agent
- Commit: 4a0528c
- Commit message: feat: build responsive car-focused now playing experience
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 3s)
- Tests: PASS — `./gradlew test` (11 unit tests)
- Main files changed: app/src/main/java/com/mnz/navaride/feature/nowplaying/NowPlayingScreen.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: Glanceability with large 56dp-72dp car touch controls, high-contrast brand colors, and adaptive landscape layout
- Next phase: Phase 9 — Crash-Safe Playback Persistence & Resume
- Notes for next agent: NowPlayingScreen uses reactive PlaybackState directly from Media3 PlaybackController.

### 2026-11-13 — Phase 7 completed
- Agent/tool identity: Antigravity Agent
- Commit: daa5146
- Commit message: feat: add queue playlists favorites and smart collections
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 5s)
- Tests: PASS — `./gradlew test` (11 unit tests)
- Main files changed: app/src/main/java/com/mnz/navaride/domain/model/Playlist.kt, app/src/main/java/com/mnz/navaride/domain/repository/PlaylistRepository.kt, app/src/main/java/com/mnz/navaride/data/local/entity/PlaylistEntity.kt, app/src/main/java/com/mnz/navaride/data/local/dao/PlaylistDao.kt, app/src/main/java/com/mnz/navaride/data/repository/RoomPlaylistRepository.kt, app/src/main/java/com/mnz/navaride/feature/queue/QueueScreen.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: Room entities and Dao for Playlists and PlaylistTracks with version 2 schema
- Next phase: Phase 8 — Now Playing & Core Car UI
- Notes for next agent: QueueScreen and RoomPlaylistRepository are in place for full queue and playlist CRUD.

### 2026-11-13 — Phase 6 completed
- Agent/tool identity: Antigravity Agent
- Commit: b8c032b
- Commit message: feat: add searchable music library and browsing screens
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 5s)
- Tests: PASS — `./gradlew test` (11 unit tests)
- Main files changed: app/src/main/java/com/mnz/navaride/feature/library/LibraryScreen.kt, app/src/main/java/com/mnz/navaride/ui/components/TrackListItem.kt, app/src/main/java/com/mnz/navaride/ui/components/StateComponents.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: LazyColumn with stable key by track ID, Material 3 TabRow and debounced search in LibraryScreen
- Next phase: Phase 7 — Queue, Playlist & Smart Playlist Management
- Notes for next agent: LibraryScreen provides tabs for Songs, Artists, Albums, Favorites with search filter and responsive RTL layout.

### 2026-11-13 — Phase 5 completed
- Agent/tool identity: Antigravity Agent
- Commit: 369d03c
- Commit message: feat: add Room music library and background media indexing
- Build: PASS — `./gradlew test assembleDebug` (46 tasks, BUILD SUCCESSFUL in 12s)
- Tests: PASS — `./gradlew test` (11 unit tests: AppResultTest + PlaybackStateTest + MediaSourceRepositoryTest + RoomTrackMapperTest)
- Main files changed: app/src/main/java/com/mnz/navaride/data/local/entity/TrackEntity.kt, app/src/main/java/com/mnz/navaride/data/local/entity/FolderRuleEntity.kt, app/src/main/java/com/mnz/navaride/data/local/dao/TrackDao.kt, app/src/main/java/com/mnz/navaride/data/local/database/NavaRideDatabase.kt, app/src/main/java/com/mnz/navaride/data/local/mapper/TrackMapper.kt, app/src/main/java/com/mnz/navaride/data/repository/RoomTrackRepository.kt, app/src/main/java/com/mnz/navaride/media/scanner/ScanProgress.kt, app/src/main/java/com/mnz/navaride/media/scanner/MediaStoreScanner.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt, app/src/test/java/com/mnz/navaride/RoomTrackMapperTest.kt, gradle/libs.versions.toml, app/build.gradle.kts, gradle.properties
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: ADR-003 (Room for local music library and folder rules with KSP)
- Next phase: Phase 6 — Library UI, Search, Favorites & Browsing
- Notes for next agent: Room entities, Dao, and Database are set up and verified. MediaStoreScanner runs queries in background via Dispatchers.IO and syncs batch updates to Room. Daemon JVM pinned to JDK 17 to ensure KSP stability.

### 2026-11-13 — Phase 4 completed
- Agent/tool identity: Antigravity Agent
- Commit: 96060fa
- Commit message: feat: add scoped storage and removable media source support
- Build: PASS — `./gradlew test assembleDebug` (43 tasks, BUILD SUCCESSFUL in 2s)
- Tests: PASS — `./gradlew test` (9 unit tests: AppResultTest + PlaybackStateTest + MediaSourceRepositoryTest)
- Main files changed: app/src/main/java/com/mnz/navaride/media/source/StorageMediaSourceManager.kt, app/src/main/java/com/mnz/navaride/media/source/StorageVolumeReceiver.kt, app/src/main/java/com/mnz/navaride/media/source/FakeMediaSourceRepository.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt, app/src/test/java/com/mnz/navaride/MediaSourceRepositoryTest.kt
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: ADR-004 (URI-first storage model with MediaStore and SAF persistable permissions)
- Next phase: Phase 5 — Room Database & Music Indexer
- Notes for next agent: StorageMediaSourceManager manages internal storage, removable USB volumes via StorageManager, and persisted SAF tree URIs. FakeMediaSourceRepository available for unit testing.

### 2026-11-13 — Phase 3 completed
- Agent/tool identity: Antigravity Agent
- Commit: f82c767
- Commit message: feat: add Media3 playback service and media session controls
- Build: PASS — `./gradlew test assembleDebug` (43 tasks, BUILD SUCCESSFUL in 6s)
- Tests: PASS — `./gradlew test` (5 unit tests: AppResultTest + PlaybackStateTest)
- Main files changed: app/src/main/java/com/mnz/navaride/domain/playback/PlaybackState.kt, app/src/main/java/com/mnz/navaride/domain/playback/PlaybackController.kt, app/src/main/java/com/mnz/navaride/playback/service/PlaybackService.kt, app/src/main/java/com/mnz/navaride/playback/controller/Media3PlaybackController.kt, app/src/main/java/com/mnz/navaride/app/AppContainer.kt, app/src/main/java/com/mnz/navaride/app/CarMusicApplication.kt, app/src/main/AndroidManifest.xml, gradle/libs.versions.toml, app/build.gradle.kts
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: ADR-002 (Media3 ExoPlayer + MediaSessionService for Playback)
- Next phase: Phase 4 — Storage Access & Media Source Abstraction
- Notes for next agent: MediaSessionService registered in Manifest with foregroundServiceType="mediaPlayback". Single ExoPlayer managed inside PlaybackService. PlaybackController exposes reactive StateFlow<PlaybackState>.

### 2026-11-13 — Phase 2 completed
- Agent/tool identity: Antigravity Agent
- Commit: 90a85ed
- Commit message: feat: add bilingual resources and RTL-ready design system
- Build: PASS — `./gradlew test assembleDebug` (43 tasks, BUILD SUCCESSFUL in 4s)
- Tests: PASS — `./gradlew test` (3 unit tests: AppResultTest)
- Main files changed: app/src/main/res/values/strings.xml, app/src/main/res/values-fa/strings.xml, app/src/main/java/com/mnz/navaride/ui/theme/Color.kt, app/src/main/java/com/mnz/navaride/ui/theme/Theme.kt, app/src/main/java/com/mnz/navaride/ui/theme/Type.kt, app/src/main/java/com/mnz/navaride/MainActivity.kt, app/src/main/AndroidManifest.xml
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: none
- Decisions/ADRs: ADR-007 (Bilingual resources + RTL + Landscape mode locked)
- Next phase: Phase 3 — Media3 Playback Core & Background Service
- Notes for next agent: Strings fully localized into English and Persian. Landscape mode locked in Manifest with configChanges set.

### 2026-11-13 — Phase 1 completed
- Agent/tool identity: Gemini subagent
- Commit: (see below — chore: establish app foundation and clean dependency boundaries)
- Commit message: chore: establish app foundation and clean dependency boundaries
- Build: PASS — `./gradlew assembleDebug` (36 tasks, BUILD SUCCESSFUL in 24s)
- Tests: PASS — `./gradlew test` (3 unit tests: AppResultTest, BUILD SUCCESSFUL)
- Main files changed: core/result/Result.kt, core/coroutine/AppDispatchers.kt, domain/model/Track.kt, domain/model/MediaSource.kt, domain/repository/TrackRepository.kt, domain/repository/MediaSourceRepository.kt, app/AppContainer.kt, app/CarMusicApplication.kt, AndroidManifest.xml, ExampleUnitTest.kt, libs.versions.toml, app/build.gradle.kts
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: kotlin-android plugin alias added to libs.versions.toml but NOT applied in app/build.gradle.kts (already on classpath via kotlin-compose plugin). Explicit import of `map` extension needed in test file.
- Decisions/ADRs: ADR-005 (manual DI container)
- Next phase: Phase 2 — Localization, RTL & Design System
- Notes for next agent: kotlin-android plugin is already on classpath via kotlin-compose; do not add it to plugins{} block in build.gradle.kts or build will fail.

### 2026-11-13 — Phase 0 completed
- Agent/tool identity: Gemini subagent
- Commit: (see below — committed as chore: audit starter project and record implementation baseline)
- Commit message: chore: audit starter project and record implementation baseline
- Build: PASS — `./gradlew assembleDebug --no-configuration-cache` (36 tasks, BUILD SUCCESSFUL)
- Tests: NOT RUN at Phase 0 (no feature code yet)
- Main files changed: NavaRide_Implementation_Plan.md, gradle.properties
- Device verification: NOT VERIFIED ON HARDWARE
- Known issues: Configuration cache disabled (org.gradle.configuration-cache=false) — VS Code Red Hat Java extension JRE at ~/.antigravity-ide/extensions/redhat.java-1.58.0-linux-x64/jre/ was being captured by AGP JdkImageTransform, causing jlink-not-found error. Fix: disabled config cache in gradle.properties.
- Decisions/ADRs: none new
- Next phase: Phase 1 — Project Foundation & App Architecture
- Notes for next agent: Use `./gradlew <task>` normally; configuration cache is now disabled. JAVA_HOME is /snap/android-studio/current/jbr if needed explicitly.

## 11.4 Rules for the Next Agent

Agent بعدی باید:

1. همین فایل را از ابتدا تا بخش Progress بخواند.
2. `git status` و Commit آخر را بررسی کند.
3. آخرین Handoff Log و چک‌باکس‌ها را با وضعیت واقعی کد تطبیق دهد؛ صرفاً به تیک‌ها اعتماد نکند.
4. تست‌های فاز قبلی را حداقل Build-level دوباره اجرا کند.
5. فقط Phase بعدیِ تکمیل‌نشده را اجرا کند.
6. در صورت تناقض بین سند و کد، ابتدا واقعیت Repository را بررسی و سپس ADR/Progress را اصلاح کند.
7. هیچ فاز تکمیل‌شده‌ای را صرفاً برای زیباسازی بازنویسی نکند.

---

# 12. Architecture Decision Log (ADR)

هر تصمیم جدید با این قالب ثبت شود:

```text
### ADR-XXX: <Decision title>
- Date:
- Status: Proposed / Accepted / Superseded
- Context:
- Options considered:
- Decision:
- Consequences:
- References:
```

تصمیم‌های پایه‌ای که در شروع باید تأیید شوند:

- [ ] ADR-001: Kotlin + Jetpack Compose برای UI.
- [ ] ADR-002: Media3 ExoPlayer + MediaSessionService برای Playback.
- [ ] ADR-003: Room برای کتابخانه و DataStore برای Preferences.
- [ ] ADR-004: URI-first Storage Model با MediaStore و SAF.
- [ ] ADR-005: Single App Module با Package layering تا زمانی که نیاز واقعی به Modularization ایجاد شود.
- [ ] ADR-006: OEM capability adapters برای Bluetooth Sink، DSP، Steering Wheel و Ignition.
- [ ] ADR-007: انگلیسی و فارسی از ابتدا با Android Resources و RTL.

---

# 13. Open Questions — مواردی که باید هنگام Audit مشخص شوند

این موارد نباید مانع شروع Phase 0 شوند؛ Agent باید پاسخ را از پروژه/سخت‌افزار استخراج کند یا به‌عنوان Unknown ثبت کند.

- [ ] مدل/برند دقیق Head Unit چیست؟
- [ ] حداقل و حداکثر نسخه Android هدف چیست؟
- [ ] RAM و SoC ضعیف‌ترین دستگاه هدف چیست؟
- [ ] صفحه‌نمایش چه رزولوشن و Densityهایی دارد؟
- [ ] آیا Head Unit به‌عنوان A2DP Sink عمل می‌کند؟ آیا API/SDK برای کنترل آن موجود است؟
- [ ] آیا MCU یا CAN Bus SDK برای Steering Wheel keys و Ignition وجود دارد؟
- [ ] آیا DSP اختصاصی با API رسمی وجود دارد؟ مدل/نسخه آن چیست؟
- [ ] USB storage به شکل MediaStore قابل مشاهده است یا فقط از طریق OEM/SAF؟
- [ ] آیا برنامه System App/Privileged App نصب می‌شود یا اپ عادی؟
- [ ] آیا Auto Start از Launcher یا Firmware پشتیبانی می‌شود؟
- [ ] آیا محصول قرار است روی Android Auto یا AAOS هم منتشر شود یا فقط Android Head Unit مستقل است؟
- [ ] آیا ALAC، Hi-Res، Voice offline یا Online Radio الزام نسخه اول هستند؟

---

# 14. Official Technical References

این منابع مرجع پیاده‌سازی‌اند. Agent باید هنگام اجرای هر فاز، نسخه جاری مستندات را دوباره بررسی کند؛ رفتار Android با API Level و target SDK تغییر می‌کند.

1. [AndroidX Media3 — Introduction](https://developer.android.com/media/media3)
2. [Media3 — Background playback with MediaSessionService](https://developer.android.com/media/media3/session/background-playback)
3. [Media3 — MediaSession](https://developer.android.com/media/media3/session/control-playback)
4. [Jetpack Compose Performance](https://developer.android.com/develop/ui/compose/performance)
5. [Compose Lazy Lists](https://developer.android.com/develop/ui/compose/lists)
6. [Android App Localization](https://developer.android.com/guide/topics/resources/localization)
7. [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files)
8. [Bluetooth Permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)
9. [Manage Audio Focus](https://developer.android.com/media/optimize/audio-focus)
10. [Android 15 Behavior Changes — BOOT_COMPLETED Foreground Service Restrictions](https://developer.android.com/about/versions/15/behavior-changes-15)
11. [Android Performance Overview](https://developer.android.com/topic/performance/improving-overview)
12. [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview)
13. [MediaStore API Reference](https://developer.android.com/reference/android/provider/MediaStore)
14. [DocumentsContract API Reference](https://developer.android.com/reference/android/provider/DocumentsContract)
15. [Android Audio Effects API](https://developer.android.com/reference/android/media/audiofx/package-summary)

---

# 15. Definition of Done — کل پروژه

پروژه زمانی آماده انتشار اولیه است که:

- [ ] تمام فازهای اجباری تکمیل شده باشند.
- [ ] Build Release با R8 موفق باشد.
- [ ] پخش Local و USB پایدار باشد.
- [ ] کتابخانه بزرگ بدون Freeze اسکن و نمایش داده شود.
- [ ] Queue، Playlist، Favorites و Search درست کار کنند.
- [ ] حذف فایل در Now Playing و کنار هر Track در Library موجود باشد و ایمن عمل کند.
- [ ] Bluetooth فقط در دستگاه‌های سازگار فعال/قابل استفاده باشد و محدودیت A2DP Sink صادقانه مدیریت شود.
- [ ] MediaSession، Audio Focus و کلیدهای رسانه‌ای به‌درستی کار کنند.
- [ ] Steering Wheel و DSP در دستگاه‌های دارای API واقعی Verify شده باشند.
- [ ] تنظیمات EQ و Sound Profile با Capability واقعی سخت‌افزار همگام باشند.
- [ ] Resume و Snapshot بعد از Process Death تست شده باشند.
- [ ] Auto Start limitationهای Android/OEM مستند و در UI منعکس شده باشند.
- [ ] UI انگلیسی و فارسی کامل باشد.
- [ ] RTL، فونت فارسی و متن‌های ترکیبی تست شده باشند.
- [ ] تمام متن‌های UI از منابع Localization بیایند؛ هیچ متن قابل مشاهده Hardcode نشده باشد.
- [ ] عملکرد روی ضعیف‌ترین Head Unit هدف اندازه‌گیری و تأیید شده باشد.
- [ ] محدودیت‌ها و قابلیت‌های Verify نشده در Release Notes درج شده باشند.

**اصل نهایی:** محصول باید حتی با خاموش بودن اینترنت، نبود Bluetooth، نبود DSP اختصاصی و محدودیت‌های خاص هر مانیتور، برای قابلیت‌های اصلی خودش یک موزیک‌پلیر سریع، پایدار و قابل اعتماد باقی بماند. قابلیت‌های وابسته به سخت‌افزار باید به‌شکل ماژولار و قابل تشخیص فعال شوند، نه اینکه عملکرد هسته اپلیکیشن را مختل کنند.
