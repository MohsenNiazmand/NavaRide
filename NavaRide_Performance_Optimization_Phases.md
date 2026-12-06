# NavaRide — Performance Optimization Plan for Weak Head Units

> **مخاطب این سند:** یک AI agent (یا برنامه‌نویس) که باید مرحله‌به‌مرحله این اصلاحات را روی پروژه انجام دهد.
> **هدف:** روان‌شدن UI و پخش بدون قطعی روی مانیتورهای چینی ضعیف اندروید (نمونه‌ی مرجع: *Burmester 4K/1080 Full HD, 2022, RAM 2GB, Storage 32GB*).
> **تاریخ بررسی:** 2026-12-06 — بر اساس کد فعلی (`git HEAD = 12af0b1`).

---

## 0. خلاصه‌ی اجرایی (Executive Summary)

سخت‌افزار هدف معمولاً این‌طور است: SoC چهار‌هسته‌ای Cortex‑A7/A53 (Allwinner / Rockchip PX30‑RK3326 / Unisoc / MediaTek MT8163‑like)، GPU ضعیف (Mali‑400/450، GE8300 یا مشابه)، رزولوشن 1280×720 تا 1920×720/1080، اندروید 8–12 (اغلب Go‑like، گاهی userspace 32‑bit)، heap محدود (`heapgrowthlimit` ≈ 128–192MB) و RAM آزاد واقعی کمتر از ~700MB چون خودِ launcher/نقشه/ماشین‌سرویس‌های سازنده جا را می‌گیرند.

**مشکل اصلی اپ، نه منطق پخش موزیک، بلکه «هزینه‌ی رندر + recomposition + کار پس‌زمینه‌ی غیرضروری» است.** پخش (ExoPlayer) سبک است. چیزی که روی این دستگاه کُند می‌شود صفحه‌ی **Now Playing / Home** است که همزمان ~۷ لایه‌ی تمام‌صفحه، blur، لایه‌ی Offscreen، visualizer 30fps و انیمیشن رنگ سراسری دارد.

### مهم‌ترین یافته‌ها به ترتیب اثر (Impact)

| # | یافته | شدت | فایل |
|---|---|---|---|
| 1 | آیا همیشه APK **Release** تست می‌شود؟ نسخه‌ی Debug در Compose ۳ تا ۱۰ برابر کندتر است. بدون Baseline Profile هم اولین اجرا/اسکرول JIT‑bound است. | 🔴 | `app/build.gradle.kts` |
| 2 | `Modifier.blur(60.dp)` روی یک لایه‌ی تمام‌صفحه‌ی scale‑شده (1.35×) در Now Playing؛ (روی API<31 بی‌اثر است ولی روی API≥31 بسیار سنگین برای GPU ضعیف) | 🔴 | `NowPlayingScreen.kt:229-245` |
| 3 | انیمیشن‌های رنگ accent (600ms) که در **ریشه‌ی** `MainNavigationRoot` خوانده می‌شوند ⇒ در هر فریمِ ۶۰۰ms بعد از هر تغییر آهنگ کل درخت UI (و `MaterialTheme`) recompose می‌شود + `SideEffect` که state اکتیویتی را در هر فریم تغییر می‌دهد و `window.statusBarColor` را ست می‌کند | 🔴 | `MainNavigationRoot.kt:339-349` |
| 4 | Visualizer: ۳۰fps، ۳۲ باند، ۳ `drawRoundRect` برای هر peak (aura/halo/core) روی Canvas تمام‌صفحه که لایه‌ی جدا ندارد؛ و **FFT روی thread صوتی** همیشه اجرا می‌شود حتی وقتی UI دیده نمی‌شود (+ `FloatArray` جدید در هر فریم، `pow()` برای هر باند در هر فریم) | 🔴 | `VisualizerBackground.kt`, `SpectrumAudioProcessor.kt`, `SpectrumAnalyzer.kt` |
| 5 | کاور اصلی با `CompositingStrategy.Offscreen` + `BlendMode.DstIn` (mask) و `AnimatedContent` با scale+slide+fade روی بیتمپ 640px | 🟠 | `NowPlayingScreen.kt:476-542` |
| 6 | Overdraw: پس‌زمینه + گرادیان + backdrop + vignette + visualizer + glow شعاعی + کاور + گرادیان عنوان | 🟠 | `NowPlayingScreen.kt:218-260, 468-474, 546-553` |
| 7 | کش آرت‌ورک بر اساس **URI هر آهنگ** است نه آلبوم ⇒ آلبومی با ۱۲ آهنگ ۱۲ بار decode می‌شود؛ روی API<29 هر بار `MediaMetadataRetriever` کل تصویر embedded را می‌خواند. کش دیسکی ندارد. `albumArtCacheKey` همیشه `null` است. | 🟠 | `ArtworkLoader.kt`, `MediaStoreScanner.kt:280` |
| 8 | قوانین R8 که shrink را خنثی می‌کنند (`-keep class kotlin.** {*;}`, `kotlinx.**`, `androidx.media3.**`) ⇒ dex بزرگ‌تر، startup و RAM بدتر | 🟠 | `app/proguard-rules.pro` |
| 9 | `animateDpAsState` عرض sidebar ⇒ هر فریم re‑layout کل صفحه (شامل `BoxWithConstraints` که subcompose است) | 🟡 | `MainNavigationRoot.kt:357` |
| 10 | `AnimatedContent` تب‌ها: هر دو صفحه حین transition همزمان composed/drawn | 🟡 | `MainNavigationRoot.kt:445` |
| 11 | `observeAllTracks()` همه‌ی ستون‌ها (`SELECT *`) برای همه‌ی آهنگ‌ها؛ هر `setFavorite` کل لیست را دوباره emit می‌کند؛ جستجو با `lowercase()` چهار فیلد برای هر کاراکتر روی main thread | 🟡 | `TrackDao.kt:15`, `LibraryScreen.kt:142-147` |
| 12 | Progress tracker هر 500ms حتی وقتی UI دیده نمی‌شود `StateFlow` را آپدیت می‌کند | 🟢 | `Media3PlaybackController.kt:283-316` |

> ✅ چیزهایی که **خوب هستند** و نباید خراب شوند: جدا بودن `positionFlow` از `playbackState`؛ `loadArtwork = !isScrollInProgress`؛ `key`/`contentType` در LazyColumn؛ Semaphore(2) در ArtworkLoader؛ bypass در `SoftwareEqProcessor` وقتی EQ flat است؛ تأخیر ۱۵۰۰ms برای اولین اسکن؛ debounce اسکن؛ lazy بودن اکثر وابستگی‌های `AppContainer`.

---

## قواعد کار برای agent

1. **قبل از هر تغییر بنچمارک بگیر** (فاز ۰) و بعد از هر فاز دوباره. بدون عدد، بهینه‌سازی حدسی است.
2. تغییرات را **فاز به فاز** و با commit جدا انجام بده؛ پس از هر فاز: `./gradlew :app:testDebugUnitTest :app:assembleRelease` باید سبز باشد.
3. رفتار قابل‌مشاهده‌ی کاربر روی دستگاه‌های قوی نباید خراب شود: همه‌ی افکت‌های سنگین پشت یک **Performance Profile** قرار می‌گیرند (فاز ۱)، نه اینکه برای همه حذف شوند — مگر مواردی که صراحتاً «حذف» نوشته شده.
4. تست‌های موجود (`SpectrumAnalyzerTest`, `ArtworkLoaderTest`, `LibraryGroupingTest`, …) را نشکن؛ اگر امضای تابعی تغییر کرد تست را به‌روز کن.
5. گذرواژه‌ی keystore داخل `app/build.gradle.kts` hard‑code شده است (خط ~25-30). **جزو این کار نیست** ولی در گزارش نهایی به کاربر یادآوری کن که به `local.properties`/env منتقل کند و پسورد را تعویض کند (اگر repo عمومی است، پسورد لو رفته فرض شود).

---

## فاز 0 — اندازه‌گیری بدون adb (داخل خود اپ)

> **محدودیت مهم:** دستگاه هدف به کامپیوتر وصل نیست؛ فقط APK **Release** ساخته و روی مانیتور نصب می‌شود. پس هیچ دستور `adb`/Android Studio Profiler/Macrobenchmark قابل استفاده نیست. اندازه‌گیری باید **داخل اپ** باشد و نتیجه با صفحه‌ی موجود *App Logs* (`AppLogsScreen`، دکمه‌ی Copy) یا اسکرین‌شات به توسعه‌دهنده برگردد.
> در کل این سند هر جا فرمان adb دیده شود، فقط توضیح است و agent نباید به آن تکیه کند.

### 0.1 Build
- فقط `assembleRelease` با signingConfig موجود (R8 فعال). Debug هرگز برای ارزیابی عملکرد استفاده نشود.
- buildType اضافه (benchmark) **لازم نیست**.

### 0.2 «Perf HUD» داخل اپ (قابل روشن/خاموش در Settings → Advanced، پیش‌فرض خاموش، فعال در release)
فایل جدید `core/perf/PerfMonitor.kt` + overlay کوچک گوشه‌ی صفحه (یک `Text` ساده، بدون انیمیشن) + نوشتن خلاصه در `BtLog`:

1. **فریم‌ها:** با `Choreographer.getInstance().postFrameCallback` فاصله‌ی فریم‌ها را بگیر (بدون وابستگی اضافه؛ یا `androidx.metrics:metrics-performance` JankStats اگر ترجیح می‌دهی). هر ۵ ثانیه محاسبه و نمایش بده: `FPS`, `janky% (فریم > 32ms)`, `p95 frame ms`, `max ms`. فقط وقتی HUD روشن است callback ثبت شود (هزینه‌ی صفر در حالت عادی).
2. **حافظه:** `ActivityManager.getProcessMemoryInfo` / `Debug.getMemoryInfo()` → `totalPss` (MB)، و `Runtime.maxMemory()` و `ActivityManager.memoryClass`، `MemoryInfo.availMem/totalMem/lowMemory`.
3. **Startup:** در `CarMusicApplication.onCreate` مقدار `SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()` (API 24+) را ذخیره کن و در اولین فریم رسم‌شده‌ی Home (`reportFullyDrawn()` یا اولین `withFrameNanos` در `MainNavigationRoot`) اختلاف را در لاگ بنویس: `startup_to_first_frame_ms`.
4. **اطلاعات دستگاه** (یک بار، در لاگ): `Build.MODEL/MANUFACTURER/SDK_INT/SUPPORTED_ABIS`، تعداد هسته، `isLowRamDevice`، `memoryClass`، `totalMem`، `Display` (اندازه/دانسیته/refreshRate)، **و پروفایلی که تشخیص خودکار انتخاب کرد (Lite/Full)**. این برای تنظیم آستانه‌های فاز 1 حیاتی است چون روی Burmester هنوز اندازه نگرفته‌ایم.
5. **زمان‌بندی بخش‌ها:** `BtLog.perf("tag", ms)` برای: اولین بار باز شدن Library، تعویض آهنگ تا نمایش کاور، اولین load آرت‌ورک (مدت `ArtworkLoader.loadBlocking`)، زمان `groupBy*`. فقط وقتی HUD روشن است.
6. دکمه‌ی «Copy perf report» در همان صفحه (از مکانیزم Copy موجود در `AppLogsScreen`) تا کاربر متن را بفرستد.

### 0.3 روش تست دستی برای کاربر (سناریوی ثابت، هر دور ~۶۰ ثانیه)
1. HUD را روشن کن، اپ را کامل ببند و دوباره باز کن (cold start).
2. Home با پخش فعال ۳۰ ثانیه + ۵ بار Next.
3. رفتن به Library و ۱۰ ثانیه اسکرول سریع.
4. بازگشت به Home، Copy perf report.
همین سناریو قبل (baseline) و بعد از هر فاز تکرار و اعداد در «Results Log» ثبت شود.

### 0.4 معیار موفقیت کلی
| معیار | هدف روی دستگاه 2GB |
|---|---|
| Janky frames (Home، پخش فعال) | < 15٪ (در حالت Lite) |
| p95 frame time | < 33ms |
| Cold start تا اولین فریم | < 2.5s |
| PSS هنگام پخش | < 180MB |
| glitch صوتی هنگام تعویض تب | صفر (شنیداری) |

> چون هر ارزیابی نیاز به build و نصب دستی دارد، **تغییرات را در بسته‌های بزرگ (فازهای 3+4+5 با هم) تحویل بده** و هر تغییر مهم را پشت سوییچ Performance mode (فاز 1) بگذار تا کاربر بتواند بدون build جدید Lite/Full را مقایسه کند.

---

## فاز 1 — Performance Profile (زیرساخت تنظیم خودکار)

**ایده:** یک مدل ساده که بگوید «این دستگاه ضعیف است» و UI بر اساس آن افکت‌ها را کم کند. کاربر هم بتواند دستی عوضش کند.

### 1.1 فایل جدید `app/src/main/java/com/mnz/navaride/core/perf/PerformanceProfile.kt`
```kotlin
enum class PerformanceMode { AUTO, LITE, FULL }

@Immutable
data class PerformanceProfile(
    val isLite: Boolean,
    val enableBlur: Boolean,          // blur پس‌زمینه
    val enableVisualizer: Boolean,    // visualizer روی Home
    val visualizerFps: Int,           // 30 / 20 / 15
    val visualizerBands: Int,         // 32 / 20 / 16
    val enableTransitions: Boolean,   // AnimatedContent / animate*AsState غیرضروری
    val artworkMaxPx: Int,            // سقف اندازه‌ی کاور بزرگ: 640 / 400
    val animateAccent: Boolean        // انیمیشن رنگ accent (در lite = false)
) {
    companion object {
        val Full = PerformanceProfile(false, true, true, 30, 32, true, 640, true)
        val Lite = PerformanceProfile(true, false, true, 15, 16, false, 400, false)
    }
}

val LocalPerformanceProfile = staticCompositionLocalOf { PerformanceProfile.Full }
```

### 1.2 تشخیص خودکار `DevicePerformanceDetector`
`isLite = true` اگر **هر‌کدام** درست باشد:
- `ActivityManager.isLowRamDevice`
- `ActivityManager.memoryClass <= 192` (مگابایت heap)
- `MemoryInfo.totalMem <= 3L * 1024 * 1024 * 1024` (حدود ۲ تا ۳GB؛ دقت: totalMem روی دستگاه 2GB معمولاً ~1.8–2.0GB گزارش می‌شود)
- `Runtime.getRuntime().availableProcessors() <= 4` **و** `Build.VERSION.SDK_INT <= 29`
- `Build.SUPPORTED_64_BIT_ABIS.isEmpty()` (OS ۳۲ بیتی)
- (اختیاری) `HeadUnitDetector` موجود پروفایل دستگاه را کش می‌کند؛ اگر خروجی چینی/ناشناخته بود امتیاز بده — ولی ملاک اصلی سخت‌افزار باشد، نه برند.

نتیجه را یک بار محاسبه و در `AppSettings` کش کن (`performance_mode`: AUTO/LITE/FULL، پیش‌فرض AUTO).

### 1.3 اتصال به UI
- در `MainActivity.setContent { ... }` قبل از `NavaRideTheme` مقدار `CompositionLocalProvider(LocalPerformanceProfile provides profile)` بگذار.
- در `AppContainer` یک `val performance: PerformanceProfileProvider by lazy {...}` اضافه کن.

### 1.4 تنظیمات کاربر
در `feature/settings/` یا `AdvancedPlaybackScreen.kt` (ساختار همان‌جا) یک گزینه‌ی «Performance mode: Auto / Lite / Full» با رشته‌ها در `values/strings.xml` و `values-fa/strings.xml` (فارسی: «حالت عملکرد: خودکار / سبک / کامل»). تغییر آن باید بلافاصله اعمال شود (state در MainActivity مثل `theme`).

### 1.5 تست
Unit test برای تابع خالص `decideProfile(isLowRam, memClass, totalMem, cores, sdk, is32Bit)`.

**معیار پذیرش:** روی emulator با RAM 1.5GB، Auto ⇒ Lite؛ روی دستگاه قوی ⇒ Full؛ دستی قابل override.

---

## فاز 2 — Build، R8، Baseline Profile (بیشترین اثر برای startup و jank اولیه)

### 2.1 اصلاح `app/proguard-rules.pro`
قوانین زیر shrink/optimize را غیرفعال می‌کنند و باید **حذف** شوند (کتابخانه‌ها consumer rules خودشان را دارند):
```
-keep class androidx.media3.** { *; }     # حذف
-dontwarn androidx.media3.**              # حذف
-keep class kotlin.** { *; }              # حذف
-keep class kotlinx.** { *; }             # حذف
```
نگه‌دار: قوانین Room (`@Entity/@Dao`)، `-keepattributes *Annotation*, Signature, Exception`، و `-keepnames` های coroutines.
اگر کلاس‌هایی با reflection لازم شد (مثلاً `BroadcastReceiver`/`Service` که در manifest هستند خودکار keep می‌شوند)، فقط همان را اضافه کن.
بعد از تغییر: `assembleRelease`، app را اجرا کن؛ Bluetooth، EQ، پخش، power‑resume، Room را دستی تست کن (خطای R8 معمولاً در runtime ظاهر می‌شود).

### 2.2 Baseline Profile (دو لایه)
**الف) ساده و بدون نیاز به دستگاه (اجباری):**
1. وابستگی: `implementation("androidx.profileinstaller:profileinstaller:1.4.1")` (از version catalog استفاده کن؛ ورژن را با آخرین stable تطبیق بده).
2. فایل `app/src/main/baseline-prof.txt` با قوانین wildcard:
```
HSPLcom/mnz/navaride/**;->**(**)**
HSPLandroidx/compose/runtime/**;->**(**)**
HSPLandroidx/compose/ui/**;->**(**)**
HSPLandroidx/compose/foundation/**;->**(**)**
HSPLandroidx/compose/material3/**;->**(**)**
HSPLandroidx/compose/animation/**;->**(**)**
HSPLandroidx/media3/exoplayer/**;->**(**)**
HSPLandroidx/room/**;->**(**)**
Lcom/mnz/navaride/**;
```
(`HSPL` = Hot, Startup, Post‑startup، Loaded؛ AGP این فایل را خودکار در APK/AAB قرار می‌دهد.)

**ب) پروفایل واقعی (اختیاری؛ نیاز به emulator/دستگاه متصل روی سیستم توسعه دارد و اگر در دسترس نیست رد شود — الف کافی است):** ماژول `:baselineprofile` با `androidx.baselineprofile` plugin + `BaselineProfileGenerator` که مسیر: launch → Home → عوض‌کردن آهنگ → Library اسکرول → Equalizer → Settings را اجرا کند. خروجی جایگزین فایل بالا شود.

> این کار روی دستگاه‌های API 24+ اثر می‌گذارد (ProfileInstaller)، بهترین نتیجه روی API 28+. روی اندروید ≤ 8 اثر Baseline Profile محدودتر است، پس کاهش افکت‌ها (فاز 3–5) مهم‌تر است.

### 2.3 تنظیمات کوچک Gradle
```kotlin
android {
    // فقط انگلیسی و فارسی؛ ریسورس‌های اضافه‌ی کتابخانه‌ها حذف می‌شود
    androidResources { localeFilters += listOf("en", "fa") }
    packaging { resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin", "kotlin-tooling-metadata.json") }
    buildTypes { release { isDebuggable = false; isJniDebuggable = false } }
}
```
`debugImplementation(libs.androidx.compose.ui.tooling)` را نگه‌دار (فقط debug).
`ndk.abiFilters` لازم نیست (اپ native ندارد) — **اضافه نکن**، چون می‌تواند نصب روی دستگاه‌های ۳۲بیتی را خراب کند.

### 2.4 `gradle.properties` (فقط سرعت build؛ اثر روی runtime ندارد)
`org.gradle.jvmargs=-Xmx3g`، `org.gradle.caching=true`، `org.gradle.parallel=true` — اختیاری.

**معیار پذیرش:** حجم APK release کمتر شود؛ `am start -W` بهتر شود؛ همه‌ی تست‌ها سبز.

---

## فاز 3 — پاک‌سازی Now Playing / Home (بزرگ‌ترین اثر بر روانی)

فایل: `app/src/main/java/com/mnz/navaride/feature/nowplaying/NowPlayingScreen.kt`

### 3.1 حذف blur و جایگزینی با backdrop ارزان
**مشکل (خط 229–245):** `graphicsLayer{scale 1.35; alpha .18}` + `.blur(60.dp)` روی `ArtworkImage` تمام‌صفحه.
- در `Lite` (و به‌طور کلی برای همه): **blur را حذف کن**. چون alpha فقط 0.18 است، تفاوت بصری ناچیز است.
- جایگزین ارزان (برای Full و Lite): بیتمپ کوچک‌شده (مثلاً `sizePx = 64`, که خودش بزرگ‌نمایی می‌شود و ذاتاً نرم/blur به نظر می‌رسد) را با `ContentScale.Crop`, `alpha = 0.18f` رسم کن بدون blur و بدون scale 1.35 اضافه. فیلتر bilinear در بزرگ‌نمایی ۶۴→۱۲۸۰px عملاً همان ظاهر blur را می‌دهد.
- یا اگر `profile.enableBlur && SDK >= 31` و `!isLite` بود، همان blur قبلی (ولی با شعاع 24.dp) باقی بماند.

### 3.2 ادغام لایه‌های پس‌زمینه در **یک** draw (کاهش overdraw)
الان پس‌زمینه از این‌ها ساخته شده: `background(color)` → `background(verticalGradient)` → backdrop → vignette radial → glow radial (خط 468–474) → گرادیان عنوان (خط 550).
- پس‌زمینه‌ی Home را در یک `Modifier.drawWithCache { ... onDrawBehind { drawRect(bg); drawRect(verticalGradient); drawRect(vignetteRadial) } }` ادغام کن. `Brush` ها را داخل `drawWithCache` بساز تا فقط با تغییر size/accent دوباره ساخته شوند (نه هر فریم).
- glow شعاعی پشت کاور (`Box(size(side*1.25f)).background(radialGradient)`) را در Lite حذف کن یا با یک `drawCircle` با alpha ثابت جایگزین کن.
- گرادیان نوار عنوان (خط 546–553) را در Lite با `Color.Black.copy(alpha = 0.25f)` ثابت جایگزین کن.
- در Lite از `shadow()`، `border` با alpha و … روی المان‌های زیاد پرهیز کن (`ProgressSection` خط ~931 `shadow(4.dp, CircleShape)` روی thumb: در Lite حذف شود).

### 3.3 کاور: حذف Offscreen + DstIn
**مشکل (خط 510–533):** `graphicsLayer { compositingStrategy = Offscreen }` + `drawWithContent { drawRect(verticalGradient, DstIn) }` ⇒ یک لایه‌ی offscreen با اندازه‌ی کاور در **هر فریم** (مخصوصاً حین AnimatedContent). برای GPU‌های Mali‑400 بسیار گران.
- در Lite: به جای mask، یک گرادیان تیره **روی** کاور رسم کن (بدون DstIn و بدون Offscreen):
```kotlin
.drawWithContent {
    drawContent()
    drawRect(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.25f)))
}
```
- در Full: همان mask را نگه‌دار ولی `Brush` را با `drawWithCache` بساز.
- `border(1.dp, Color.White.copy(alpha=.18f), RoundedCornerShape(26.dp))` + `clip(RoundedCornerShape)`: clip با گوشه‌ی گرد روی بیتمپ در GPU ضعیف هزینه دارد. در Lite با ترجیح `RoundedCornerShape(16.dp)` و بدون border، یا بیتمپ را از قبل گوشه‌گرد نکن و فقط `clip` را نگه‌دار (یکی از دو).

### 3.4 انیمیشن تعویض کاور
**خط 476–508:** `AnimatedContent` با slide + scale + fade + `SizeTransform`.
- در `!profile.enableTransitions` ⇒ فقط `fadeIn(tween(120)) togetherWith fadeOut(tween(90))` (بدون scale و slide)، یا حتی `Crossfade`/تعویض فوری.
- در Full نگه‌دار ولی فقط از `graphicsLayer`‑based (که الان هست) استفاده شود.

### 3.5 جلوگیری از recomposition اضافه
- `animateColorAsState(artColor ?: NavaElectricCyan, tween(600))` (خط 205) و همین در `MainNavigationRoot` (خط 340). در Lite: **بدون انیمیشن** (مقدار مستقیم). در Full: انیمیشن را به جایی منتقل کن که فقط draw را invalidate کند (پایین‌تر بخوان؛ مثلاً accent را به‌صورت `() -> Color` lambda یا `State<Color>` پاس بده و در `drawBehind`/`graphicsLayer` بخوان، نه در بدنه‌ی composable).
- `BoxWithConstraints` (خط 463) subcompose دارد؛ می‌توان با `Layout`/`onSizeChanged` یا فقط `Modifier.fillMaxSize().aspectRatio(1f, matchHeightConstraintsFirst = true)` جایگزین کرد تا `side` بدون subcomposition محاسبه شود.

**معیار پذیرش:** `dumpsys gfxinfo` روی Home با پخش فعال: janky% حداقل ۵۰٪ نسبت به baseline کم شود؛ ظاهر در Full تقریباً بدون تغییر.

---

## فاز 4 — حذف recomposition سراسری هنگام تغییر آهنگ

فایل: `ui/navigation/MainNavigationRoot.kt` و `MainActivity.kt`

### 4.1 رنگ accent
خطوط 339–349:
```kotlin
val unifiedAccent by animateColorAsState(artColor ?: NavaElectricCyan, tween(600), ...)
...
MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = unifiedAccent, secondary = unifiedAccent), ...)
```
مشکل: `unifiedAccent` در بدنه‌ی composable ریشه خوانده می‌شود، پس **۶۰۰ms × 60fps** بار `MainNavigationRoot` و همه‌ی فرزندانی که `MaterialTheme.colorScheme.primary` می‌خوانند recompose می‌شوند و `colorScheme.copy` در هر فریم ساخته می‌شود.
راه‌حل (به ترتیب ترجیح):
1. در Lite: `val unifiedAccent = artColor ?: NavaElectricCyan` (بدون anim) ⇒ فقط **یک** recomposition در هر تعویض آهنگ.
2. در Full: مدت anim را به 250ms کاهش بده و `colorScheme` را `remember(unifiedAccentTarget)` کن (مقدار نهایی نه مقدار انیمیت‌شده) تا تم یک‌بار عوض شود؛ انیمیشن نرم فقط برای المان‌های خاص (Now Playing glow) با خواندن در لایه‌ی draw انجام شود.

### 4.2 Status bar
خطوط 341–349 + `MainActivity.kt` (`SideEffect { window.statusBarColor = ... }` و `onStatusBarColorChange = { statusBarColor = it }`): هر فریم یک state در Activity می‌نویسد ⇒ `Scaffold` و کل `MainNavigationRoot` باز recompose می‌شوند.
- `animateColorAsState` برای status bar را حذف کن (مقدار فوری).
- `onStatusBarColorChange` را فقط وقتی رنگ **واقعاً** تغییر کرد صدا بزن (`LaunchedEffect(targetStatusBarColor)` به جای `SideEffect`) و در `MainActivity` فقط اگر رنگ عوض شده `window.statusBarColor` را ست کن.

### 4.3 Sidebar
خط 357: `animateDpAsState(tween(200))` برای `sidebarWidth` ⇒ re‑layout کل صفحه در ۲۰۰ms. در Lite تعویض فوری؛ در Full می‌توان با `graphicsLayer`/`offset` (بدون تغییر layout) انجام داد.

### 4.4 Tab transition
خط 445: `AnimatedContent(selectedTab)` ⇒ دو صفحه‌ی سنگین همزمان. در Lite: `when (selectedTab) { ... }` بدون انیمیشن (یا `Crossfade` با 100ms). همچنین جلوی ساخت Library/Equalizer در پس‌زمینه را بگیر (الان فقط تب فعال compose می‌شود؛ همین را حفظ کن).

**معیار پذیرش:** با Layout Inspector/«Recomposition counts» یا `Log` موقت: تعویض یک آهنگ نباید `MainNavigationRoot` را بیش از ۲ بار recompose کند.

---

## فاز 5 — Visualizer (UI + پردازش صوتی)

### 5.1 UI: `feature/nowplaying/VisualizerBackground.kt`
1. **لایه‌ی جدا:** `Canvas(modifier.graphicsLayer { })` (یا `compositingStrategy = Auto` با یک `graphicsLayer {}` خالی) تا هر فریم invalidation فقط این لایه را دوباره draw کند و بقیه‌ی Home را نه.
2. **نرخ فریم از پروفایل:** `33_000_000L` را با `1_000_000_000L / profile.visualizerFps` عوض کن.
3. **تعداد باند** از پروفایل (`16` در Lite). `VisualizerBus.BANDS` const است؛ آن را به مقدار قابل‌تنظیم (`@Volatile var bands`) تبدیل کن یا همیشه ۳۲ باند محاسبه شود ولی UI هر دو باند را میانگین بگیرد (ساده‌تر و بی‌خطر برای تست‌ها).
4. **Peak caps ساده:** در Lite فقط **یک** `drawRect` برای هر peak (حذف aura و halo). در Full همان ۳ لایه ولی `drawRoundRect` → `drawRect` برای aura.
5. از `drawRoundRect` با `Brush` برای هر ستون در Lite استفاده نکن؛ با `drawRect(color)` تک‌رنگ یا گرادیان مشترک (الان مشترک است، خوب).
6. وقتی `isPlaying == false` و همه‌ی مقدارها صفر شد، loop پایان می‌یابد (الان درست است؛ حفظ شود) — **ولی** بعد از `break`، با شروع دوباره‌ی پخش `LaunchedEffect(isPlaying)` دوباره اجرا می‌شود؛ این رفتار را تست کن.
7. اگر `!profile.enableVisualizer` ⇒ composable اصلاً ساخته نشود.
8. گزینه‌ی کاربر: «Visualizer: Off / Low / High» در تنظیمات (می‌تواند همان Performance mode را override کند).

### 5.2 پردازش صوتی: `audio/visualizer/*`
**مشکل:** `SpectrumAudioProcessor` در `PlaybackService` همیشه در pipeline است. روی هر hop (۳۰ بار در ثانیه) یک FFT ۱۰۲۴ نقطه‌ای + `FloatArray(32)` جدید + ۶۴ بار `Math.pow` + کپی `ordered` با modulo برای هر عنصر انجام می‌دهد — **روی thread صوتی/sink**؛ روی CPU ضعیف زیر بار UI می‌تواند باعث underrun شود. و وقتی UI دیده نمی‌شود هم اجرا می‌شود.

اصلاحات:
1. **Gate با دیده‌شدن UI:** در `VisualizerBus` یک `@Volatile var enabled = false` اضافه کن. `VisualizerBackground` در `DisposableEffect` آن را true/false کند (و اگر اکتیویتی `onStop` شد false). در `SpectrumAudioProcessor.analyse` اگر `!VisualizerBus.enabled` فقط `return` (بدون کپی در ring و FFT). همچنین وقتی صفحه‌ی Home نیست (تب دیگر) disabled باشد.
2. **FFT کوچک‌تر در Lite:** `size = 512` (به‌جای 1024) و `hop = sampleRate / profile.visualizerFps`. اگر `SpectrumAnalyzerTest` به 1024 وابسته است ورودی سازنده را پارامتر کن (الان `size` پارامتر دارد).
3. **پیش‌محاسبه در `onConfigure`/سازنده:** `firstBin/lastBin` هر باند، و مقادیر `ratio.pow(b)` را یک بار برای هر `sampleRate` در آرایه‌های `IntArray` بساز؛ در `analyze` دیگر `pow` نباشد. جدول twiddle (cos/sin) را هم یک بار برای `size` بساز (الان با recurrence ضرب‌های انباشته در هر فریم محاسبه و دقت float کم می‌شود).
4. **حذف allocation:** `out` را یک آرایه‌ی reusable کن و در `VisualizerBus.publish` یک double‑buffer بچرخان (یا `levels` را `MutableStateFlow` نگه‌دار ولی آرایه‌ی جدید فقط وقتی مصرف‌کننده هست). ساده‌ترین: `publish(FloatArray)` را نگه‌دار ولی `out` را بعد از `copyOf()` بفرست و فقط وقتی `enabled`.
5. **کپی `ordered`:** به‌جای modulo در هر عنصر، دو `System.arraycopy` (بخش دوم ring + بخش اول ring).
6. Downmix به mono را با حلقه‌ی ساده انجام بده؛ `inputBuffer.duplicate()` ارزان است، ولی `buffer.short` برای هر کانال می‌تواند با `asShortBuffer()`+`get(array)` بلوکی شود.
7. اولویت: تحلیل را از thread صوتی خارج کن — یک `HandlerThread`/`Executor` تک‌نخی با `THREAD_PRIORITY_BACKGROUND` که فقط PCM ring را بخواند (نمونه‌ها را thread‑safe در یک ring ذخیره کن و FFT را آنجا بزن). این تغییر بزرگ‌تر است؛ فقط اگر مراحل ۱–۵ کافی نبود (روی دستگاه underrun دیده شد) انجام شود.

**معیار پذیرش:** `SpectrumAnalyzerTest` سبز؛ با visualizer خاموش، `top -H` هیچ CPU برای FFT نشان ندهد؛ در حالت Lite میانگین CPU thread صوتی کمتر از baseline.

---

## فاز 6 — Artwork (کش، decode، حافظه)

فایل‌ها: `media/artwork/ArtworkLoader.kt`, `ui/components/ArtworkImage.kt`, `ui/components/ArtworkPalette.kt`, `media/scanner/MediaStoreScanner.kt`

### 6.1 کلید کش بر اساس آلبوم
الان `key = "$uriString#$sizePx"`. همه‌ی آهنگ‌های یک آلبوم یک بار decode شوند:
- یک `artworkKey` به `Track` اضافه کن (یا از `albumArtCacheKey` که الان همیشه `null` است استفاده کن): `albumArtCacheKey = "${albumArtist.ifBlank{artist}}|$album".lowercase()` وقتی `album` خالی نیست؛ وگرنه `contentUri`. این را در `MediaStoreScanner.kt:280` پر کن (به **Room migration** توجه: ستون از قبل وجود دارد، نیازی به schema change نیست، ولی ردیف‌های قدیمی `null` هستند ⇒ در لودر `track.albumArtCacheKey ?: track.contentUri` استفاده شود یا یک اسکن force بعد از آپدیت انجام شود؛ `fallbackToDestructiveMigration` هم هست).
- `ArtworkImage(contentUri, ...)` را با پارامتر `cacheKey: String? = contentUri` گسترش بده و در `TrackListItem` / `GroupCard` کلید آلبوم را پاس بده. در Now Playing همان کلید آلبوم یا URI (اگر آلبوم مخلوط است) باشد.
- برای فایل‌هایی که آلبوم مشترک دارند ولی آرت‌شان متفاوت است (Various Artists): در `Now Playing` همچنان per‑track بماند.

### 6.2 کش دیسکی کوچک (مهم برای API < 29)
روی API<29 هر load یعنی `MediaMetadataRetriever.setDataSource` + خواندن کل embedded picture (گاهی چند MB) از eMMC/USB کُند.
- بعد از اولین decode، نسخه‌ی `256px` را در `context.cacheDir/artwork/<sha1(key)>.webp` (یا JPEG کیفیت 85) ذخیره کن؛ دفعه‌ی بعد اول دیسک چک شود (خواندن ~15KB).
- «missing» (`HashSet` در حافظه) هم باید persist شود (فایل خالی `.none`) تا هر بار اجرا retriever دوباره برای آهنگ‌های بدون آرت اجرا نشود.
- سقف اندازه‌ی کش دیسکی ~۵۰MB با پاک‌سازی LRU (بر اساس `lastModified`).
- در API≥29 `loadThumbnail` سیستم خودش کش می‌کند؛ ولی اندازه‌ی درخواست را کاهش بده (6.3).

### 6.3 اندازه‌ها
- `sizePx` کاور اصلی: `min(640, profile.artworkMaxPx)` (400 در Lite). لیست‌ها: 128 → در Lite 96. `GroupCard`: 384 → 256.
- `ArtworkLoader.loadBlocking` در API<29 از `RGB_565` استفاده می‌کند (خوب)؛ در مسیر `loadThumbnail` (API≥29) هم از `ImageDecoder`‑based بیتمپ ARGB_8888 می‌آید (۴ برابر حافظه). اختیاری: بعد از load در Lite اگر `config != RGB_565` یک `copy(RGB_565)` بگیر **فقط** برای thumbnail‌های لیست (نه کاور اصلی که گرادیان‌اش band می‌شود).
- ظرفیت `LruCache` الان `maxMemory/16`؛ برای ۱۲۸MB heap یعنی ۸MB. پیشنهاد: `maxMemory/10` با سقف ۲۴MB.

### 6.4 Palette
`ArtworkPalette.kt`: `Palette.from(bitmap).maximumColorCount(12)` روی بیتمپ 128px با `ArtworkLoader.load(…,128)` یک **بار دیگر** decode می‌کند. اصلاح:
- از همان بیتمپ کش‌شده‌ی 128/256 استفاده کن (کلید یکسان با لیست) و `Palette.from(bitmap).resizeBitmapArea(64*64)` را بگذار.
- accent را در کش دیسکی/`AppSettings` ذخیره کن (یک `Int` برای هر کلید آلبوم) تا بار دوم اصلاً Palette اجرا نشود. (`accentCache` فعلی فقط RAM و 128 مورد است.)

### 6.5 `ArtworkImage`
- `mutableStateOf<ImageBitmap?>` + `asImageBitmap()` هر بار ساخته می‌شود؛ ارزان است. ولی `fallback()` برای هر ردیف یک `ArtworkPlaceholder` با `Brush.linearGradient` و `border` می‌سازد: در Lite از رنگ ساده (بدون گرادیان و border) استفاده کن و `Brush` را `remember` کن.
- جلوگیری از decode هنگام fling: الان `loadArtwork = !isScrollInProgress` (خوب)؛ یک تأخیر 50–80ms (`delay`) قبل از شروع load اضافه کن تا ردیف‌هایی که فوراً از صفحه خارج می‌شوند اصلاً load نشوند (`LaunchedEffect` خودش cancel می‌شود).

**معیار پذیرش:** اسکرول لیست با ۱۰۰۰+ آهنگ بدون jank محسوس؛ باز کردن دوباره‌ی اپ، آرت‌ها بدون تأخیر؛ `ArtworkLoaderTest` سبز و تست جدید برای کلید آلبوم.

---

## فاز 7 — Library و دیتابیس

### 7.1 جستجو
`LibraryScreen.kt:142-147`: `it.title.lowercase().contains(query)` برای ۴ فیلد × همه‌ی آهنگ‌ها روی main thread در هر کاراکتر.
- `searchQuery` را با `debounce(200ms)` اعمال کن (در ViewModel/`LaunchedEffect`/`snapshotFlow`).
- `Track` یک فیلد `searchKey` (lowercase از title+artist+album+displayName) محاسبه‌شده‌ی lazy داشته باشد (یا `Map<Long,String>` که با `remember(tracks)` ساخته می‌شود)، و فیلتر در `Dispatchers.Default` از طریق `produceState`/`derivedStateOf`+`withContext` انجام شود.
- سقف `tracks.size <= 150` برای اجرا روی main (خط 133–135) را کاهش بده (مثلاً ۴۰) — روی CPU ضعیف همان ۱۵۰ هم محسوس است.

### 7.2 Room
- `TrackDao.observeAllTracks()` با `SELECT *` همه‌ی ستون‌ها را می‌آورد. اگر لیست > ~2000 است، یک `TrackListRow` projection (id, contentUri, title, artist, album, folderPath, isFavorite, durationMs, sourceType, displayName) بساز؛ یا حداقل از Paging 3 برای تب Songs.
- ایندکس‌ها: `Index(isFavorite)` (برای تب Favorites) و در صورت لزوم `Index(title COLLATE NOCASE)` — نیاز به **Room schema version bump** و migration (الان `fallbackToDestructiveMigration` دارد؛ **هشدار:** این یعنی با bump، داده‌ی کاربر (favorite/playCount/playlists) پاک می‌شود. پس یا Migration واقعی بنویس یا این ایندکس را اجرا نکن.)
- `setFavorite` کل لیست را دوباره emit می‌کند؛ `distinctUntilChanged()` اینجا کمکی نمی‌کند. با `key = { it.id }` در LazyColumn، Compose فقط ردیف تغییر‌یافته را recompose می‌کند (خوب) ولی `groupByX` برای تب‌های دیگر دوباره اجرا می‌شود؛ با پروجکشن بدون `isFavorite` برای Artists/Albums/Folders این را حذف کن (اولویت پایین).

### 7.3 SharedPreferences
`AppSettings` در `attachBaseContext` هر بار ساخته و prefs از دیسک خوانده می‌شود (روی main thread در startup). کم‌هزینه است ولی روی eMMC کُند ممکن است ۲۰–۵۰ms باشد؛ از یک singleton (از `AppContainer`/`Application`) استفاده کن و در `Application.onCreate` (ترجیحاً background) آن را warm کن.

**معیار پذیرش:** تایپ در جستجو با ۳۰۰۰ آهنگ بدون لگ؛ تست‌های `LibraryGroupingTest` سبز.

---

## فاز 8 — پخش و پس‌زمینه (کار غیرضروری، glitch صوتی)

### 8.1 Progress tracker
`Media3PlaybackController.kt:283-316`: هر 500ms حتی اگر UI دیده نمی‌شود `_playbackState.update`.
- در `ProcessLifecycleOwner`/`MainActivity.onStop` یک پرچم `uiVisible` بگذار؛ وقتی UI پنهان است فقط هر 10 ثانیه برای checkpoint/play‑count بیدار شو و `_playbackState` را آپدیت نکن (یا فاصله‌ی ۵ثانیه). هنگام `onStart` فوراً یک آپدیت بزن.
- ترجیح `delay(1000)` در Lite برای seek bar (۱ بار در ثانیه کافی است؛ نمایش زمان به ثانیه است). در Full 500ms بماند.

### 8.2 بافر صوتی ضد glitch
در `PlaybackService.kt` `DefaultAudioSink.Builder` را با بافر بزرگ‌تر بساز تا اگر CPU لحظه‌ای مشغول UI بود صدا نپرد:
```kotlin
.setAudioTrackBufferSizeProvider(
    DefaultAudioTrackBufferSizeProvider.Builder()
        .setMinPcmBufferDurationUs(500_000)    // پیش‌فرض ~250ms
        .setMaxPcmBufferDurationUs(1_500_000)  // پیش‌فرض 750ms
        .build()
)
```
(این API در Media3 1.5.x موجود است؛ اگر نام متد در نسخه‌ی فعلی فرق داشت، از مستندات `DefaultAudioTrackBufferSizeProvider.Builder` استفاده کن.) هزینه: کمی تأخیر در pause/seek (چند صد ms) که برای پخش‌کننده‌ی ماشین قابل‌قبول است.

### 8.3 اولویت thread‌ها
- `ExoPlayer.Builder(...).setPriorityTaskManager(null)` لازم نیست. ولی مطمئن شو تحلیل Visualizer (فاز 5) هرگز thread صوتی را مسدود نمی‌کند.
- `PowerResumeReceiver` از `CoroutineScope(Dispatchers.Main)` استفاده می‌کند؛ کارهای طولانی (I/O) آنجا نباید روی Main باشد (بررسی و در صورت لزوم `withContext(Dispatchers.IO)`).

### 8.4 BtLog
`core/log/BtLog.kt`: هر flush کل `snapshot` (۵۰۰ خط) را `writeText` می‌کند. اگر لاگ‌ها زیاد و پشت‌سرهم هستند (Bluetooth) روی eMMC کُند هزینه دارد:
- نوشتن را debounce کن (حداکثر هر ۵ ثانیه، و در `onStop`/crash).
- در release سطح لاگ را محدود کن (فقط WARN/ERROR + رویدادهای کلیدی) مگر کاربر «Diagnostics» را روشن کرده باشد.

---

## فاز 9 — اقدامات روی خود دستگاه (بدون adb، فقط از منوی دستگاه)

> به کاربر گزارش شود؛ agent نمی‌تواند انجام دهد.

1. **Developer options** (اگر منوی تنظیمات سازنده اجازه می‌دهد؛ Build number را ۷ بار بزن): Window / Transition / Animator duration scale = 0.5x یا Off. اثر سراسری روی همه‌ی اپ‌ها.
2. **Limit background processes** (اگر موجود است) = حداکثر ۲–۳؛ اپ‌های سنگین سازنده (نقشه‌ی پیش‌فرض و …) را از Auto‑start خارج کن.
3. NavaRide را در لیست **Auto‑start / Battery whitelist** سازنده بگذار (برای power‑resume).
4. حافظه‌ی ذخیره‌سازی ≥ 85٪ پر نباشد (eMMC پر ⇒ I/O کُند).
5. آهنگ‌ها روی USB سریع‌تر یا SD کلاس 10 باشند و آرت embedded بزرگ (>1MB) نداشته باشند (با tag editor به ≤500×500 کوچک شود).
6. بعد از نصب APK جدید یک بار اپ را باز کن و ~۱ دقیقه رها کن/ریست دستگاه بزن: روی اندروید 7+ نصب پروفایل Baseline و کامپایل پس‌زمینه (dexopt) بعد از نصب و در idle/شارژ انجام می‌شود؛ اولین اجرای بعد از نصب همیشه کندتر است و **نباید** برای ارزیابی ملاک باشد. (دستور `cmd package compile` و تغییر `wm density/size` نیاز به adb دارند و در این سناریو **حذف شده‌اند**.)

---

## ترتیب پیشنهادی اجرا و تخمین اثر

| ترتیب | فاز | تلاش | اثر روی روانی |
|---|---|---|---|
| 1 | 0 (baseline) | کم | — |
| 2 | 3.1 + 3.3 + 4.1 + 4.2 (blur، Offscreen، accent، status bar) | کم‑متوسط | ⭐⭐⭐⭐⭐ |
| 3 | 1 (Performance Profile) | متوسط | ⭐⭐⭐⭐ (زیرساخت بقیه) |
| 4 | 5.1 + 5.2 مراحل ۱–۵ (visualizer) | متوسط | ⭐⭐⭐⭐ |
| 5 | 2 (R8 + Baseline Profile) | کم | ⭐⭐⭐⭐ (startup) |
| 6 | 3.2 + 3.4 + 4.3 + 4.4 | متوسط | ⭐⭐⭐ |
| 7 | 6 (artwork) | متوسط‑زیاد | ⭐⭐⭐ (لیست‌ها) |
| 8 | 7, 8 | متوسط | ⭐⭐ |
| 9 | اقدامات دستگاه | کاربر | ⭐⭐⭐⭐ |

> اگر وقت محدود است، **فقط ردیف‌های ۱–۵** را انجام بده؛ همین‌ها ریشه‌ی کندی روی Home هستند.

---

## چک‌لیست نهایی برای agent

- [x] فاز 0: Perf HUD + گزارش داخل اپ پیاده شد (بدون adb)
- [x] فاز 1: `PerformanceProfile` + تشخیص خودکار + تنظیم کاربر + unit test
- [x] فاز 2: proguard اصلاح، `profileinstaller` + `baseline-prof.txt`، release بیلد شد (تست دستی Bluetooth/EQ/پخش/Room روی دستگاه توسط کاربر)
- [x] فاز 3: blur حذف/جایگزین، Offscreen حذف در Lite، ادغام لایه‌ها
- [x] فاز 4: accent/status bar بدون recomposition سراسری
- [x] فاز 5: visualizer gate + لایه‌ی جدا + fps/باند از پروفایل + بهینه‌سازی FFT
- [x] فاز 6: کلید آلبوم + کش دیسکی + اندازه‌ها + Palette کش‌شده
- [x] فاز 7: جستجوی debounce/background + ایندکس `isFavorite` با migration امن ۱→۲
- [x] فاز 8: progress tracker هوشمند، بافر صوتی، BtLog debounce
- [x] `./gradlew :app:testDebugUnitTest :app:assembleRelease` سبز
- [ ] بنچمارک نهایی روی مانیتور واقعی (کاربر با Perf HUD ثبت کند)
- [x] گزارش به کاربر: خلاصه‌ی تغییرات + اقدامات فاز 9 + یادآوری امنیتی keystore

---

## Results Log (agent پر کند)

| تاریخ | فاز | Janky % | p95 (ms) | Cold start (ms) | PSS (MB) | یادداشت |
|---|---|---|---|---|---|---|
| | baseline | | | | | |
| | | | | | | |
