# برنامه توسعه و رفع مشکلات باقی‌مانده — NavaRide Development Phases

> **مبنای کد:** کامیت `6c82ec5` (شاخه `master`)
> **پلتفرم هدف:** Android Head Units (مانیتورهای اندرویدی خودرو — Landscape) و دستگاه‌های اندرویدی (`minSdk = 24`, `targetSdk = 37`)
> **قوانین اجرایی برای توسعه:**
> 1. هر فاز در یک Commit مستقل همراه با تغییر واقعی کد و تست واحد اجرا شود (`./gradlew test assembleDebug` باید پیش از هر Commit پاس شود).
> 2. تمامی رشته‌های متنی جدید در هر دو فایل `app/src/main/res/values/strings.xml` (انگلیسی) و `app/src/main/res/values-fa/strings.xml` (فارسی) با کلید یکسان قرار گیرند؛ هیچ متن یا کاراکتر نمایشی در کد Kotlin به‌صورت Hardcode نوشته نشود.
> 3. هیچ تغییر مخربی در دیتابیس بدون نیاز واقعی داده نشود؛ در صورت تغییر اسکیمای Room، نسخه دیتابیس و فایل Schema به‌روزرسانی گردد.

---

## خلاصه ریشه‌ای ۴ مورد گزارش‌شده از بررسی کد فعلی

| ردیف | عنوان مورد | علت ریشه‌ای در کد فعلی (`HEAD = 6c82ec5`) | فاز مربوطه |
|---|---|---|---|
| **۱** | **هم‌رنگ شدن Status Bar با پس‌زمینه اپ و رنگ داینامیک کاور آهنگ** | در `MainActivity.kt`، کامپوننت `Scaffold` دارای `containerColor` ثابت (`NavaMidnight`) است و با `Modifier.padding(innerPadding)` کل `MainNavigationRoot` را به پایینِ Status Bar هل می‌دهد. در نتیجه گرادیان رنگی `NowPlayingScreen` (که از کاور آهنگ استخراج می‌شود) به پشت Status Bar نمی‌رسد و همچنین `window.statusBarColor` در سیستم‌های دارای نوار وضعیت غیرشفاف آپدیت نمی‌شود. | **Phase 1** |
| **۲** | **عملکرد بلوتوث به‌عنوان میزبان (Host / A2DP Sink) مانند اسپیکر/ایرپاد و نمایش دستگاه‌ها و پخش موزیک موبایل** | ۱) `SystemBluetoothAudioAdapter.kt` فقط پروفایل `BluetoothProfile.A2DP` (مقدار `2` یعنی **فرستنده** صدا به هدفون) را چک می‌کند، نه `A2DP_SINK` (مقدار `11` یعنی **گیرنده** صدا از موبایل) و نه `BluetoothDevice.isConnected()` روی دستگاه‌های جفت‌شده.<br>۲) قابلیت **Discoverable کردن مانیتور** (`ACTION_REQUEST_DISCOVERABLE`) و **اسکن/جفت‌سازی/اتصال** در `BluetoothScreen.kt` وجود ندارد.<br>۳) هیچ اتصالی به سرویس `BluetoothMediaBrowserService` / `AVRCP Controller` یا نشست‌های مدیای بلوتوث و پلیر داخلی/OEM برای دریافت صدای موبایل، نمایش نام آهنگ موبایل و کنترل پخش (Play/Pause/Next/Prev) پیاده‌سازی نشده است. | **Phase 2** |
| **۳** | **عدم تغییر عکس کاور در صفحه Home هنگام عوض شدن آهنگ** | در `ArtworkImage.kt` خط ۳۳: از `produceState(initialValue = cached, contentUri, ...)` استفاده شده و در خط ۳۴ شرط `if (value != null || !loadEnabled) return@produceState` نوشته شده است. در Jetpack Compose، تغییر کلید `contentUri` در `produceState` مقدار قبلی `value` را ریست **نمی‌کند**! بنابراین وقتی آهنگ اول عکس دارد (`value != null`)، با رفتن به آهنگ بعدی، بلاک `produceState` دوباره اجرا می‌شود اما به خاطر `value != null` بلافاصله `return` می‌کند و عکس آهنگ قبلی باقی می‌ماند تا زمانی که کاربر صفحه را ترک کند و کامپوننت Dispose شود. | **Phase 3** |
| **۴** | **عدم نمایش صحیح فولدرها در تب Folders روی برخی مانیتورها و فلش‌های USB** | ۱) در `MediaStoreScanner.kt` روی اندروید ۱۰ به بالا فقط ستون `RELATIVE_PATH` خوانده می‌شود و در `folderPathFrom` فقط مسیر `/storage/emulated/0` حذف می‌شود. روی بسیاری از مانیتورهای خودرو، فایل‌های روی فلش USB مسیرهایی مثل `/storage/UDISK1/...` یا `/storage/1234-5678/...` دارند یا `RELATIVE_PATH` آن‌ها برای ریشه فلش خالی (`""` یا `"/"`) است.<br>۲) فایل‌های موجود در ریشه (Root) فلش USB یا حافظه داخلی نام پوشه ندارند (`folderPath = ""`) و همگی با هم بدون تفکیک نام فلش مموری ادغام می‌شوند.<br>۳) `MediaFileIndexer.kt` فقط `Environment.getExternalStorageDirectory()` را پیمایش می‌کند و درایوهای USB متصل را اسکن نمی‌کند. | **Phase 4** |

---

## Phase 1 — یکپارچه‌سازی رنگ Status Bar و System Bars با پس‌زمینه داینامیک اپ

### ۱.۱ هدف فاز
ایجاد ظاهر کاملاً یک‌دست (Seamless) در تمام صفحات اپ به گونه‌ای که نوار وضعیت بالای صفحه (Android Status Bar) در صفحه **Home (Now Playing)** دقیقاً هم‌رنگ بالای پس‌زمینه داینامیک آهنگ در حال پخش (مثلاً نارنجی، آبی، بنفش و... با تغییر نرم انیمیشنی) باشد و در سایر صفحات (`Library`، `Equalizer`، `Bluetooth`، `Settings`) دقیقاً هم‌رنگ پس‌زمینه تم فعلی (`Dark` یا `Light`) شود.

### ۱.۲ تحلیل فنی مشکل در کد فعلی
1. در فایل `MainActivity.kt` (خطوط ۱۱۴ تا ۱۳۹):
   ```kotlin
   Scaffold(
       modifier = Modifier.fillMaxSize(),
       snackbarHost = { SnackbarHost(snackbarHostState) }
   ) { innerPadding ->
       MainNavigationRoot(
           ...,
           modifier = Modifier.padding(innerPadding)
       )
   }
   ```
   اعمال `Modifier.padding(innerPadding)` روی ریشه `MainNavigationRoot` باعث می‌شود یک نوار افقی به ارتفاع Status Bar در بالای صفحه ایجاد شود که رنگ آن از `Scaffold` (`MaterialTheme.colorScheme.background` = `#080F20`) می‌آید، در حالی که `NowPlayingScreen` در زیر آن، پس‌زمینه‌ای از ترکیب رنگ تیره و هاله رنگ کاور (`glow.copy(alpha = 0.50f)`) رسم می‌کند. این دوگانگی باعث ایجاد یک نوار جداگانه و ناهماهنگ در بالای تصویر می‌شود.
2. علاوه بر این، بسیاری از رام‌های مانیتور خودرو (Android Head Units با اندروید ۸ تا ۱۳) نوار Status Bar سیستم را شفاف (Transparent) نمی‌کنند، بلکه رنگ آن را مستقیماً از `window.statusBarColor` می‌خوانند.

### ۱.۳ طراحی و مراحل پیاده‌سازی
1. **محاسبه رنگ فعال بالای صفحه (`Active Top Color`) در سطح ناوبری:**
   - در `MainNavigationRoot.kt`، رنگ کاور آهنگ جاری با `rememberArtworkAccent(playbackState.currentTrackUri)` استخراج شود و با `animateColorAsState(..., tween(600))` نرم شود (و به عنوان پارامتر به `NowPlayingScreen` هم پاس داده شود تا دوباره‌کاری نشود).
   - در `NowPlayingScreen`، رنگ دقیق نقطه بالای صفحه عبارت است از:
     ```kotlin
     val baseBg = lerp(MaterialTheme.colorScheme.background, Color.Black, 0.55f)
     val glow = lerp(accent, Color.Black, 0.45f)
     val topScreenColor = lerp(baseBg, glow, 0.50f) // دقیقاً معادل نقطه‌ی شروع Brush.verticalGradient در بالای صفحه
     ```
   - در سایر تب‌ها (`LIBRARY`, `EQUALIZER`, `BLUETOOTH`, `SETTINGS`)، رنگ بالای صفحه برابر با `MaterialTheme.colorScheme.background` است.
2. **امتداد پس‌زمینه به زیر Status Bar (True Edge-to-Edge):**
   - در `MainActivity.kt`، به `Scaffold` مقدار `contentWindowInsets = WindowInsets(0, 0, 0, 0)` داده شود (یا فقط Insets پایین/چپ/راست برای کلیدهای ناوبری سیستم اعمال شود) تا پس‌زمینه `NowPlayingScreen` و `NavigationRail` تا بالاترین پیکسل نمایشگر (پشت Status Bar) کشیده شود.
   - در داخل محتوای صفحات (`NowPlayingScreen`، `LibraryScreen`، `EqualizerScreen`، `BluetoothScreen`، `SettingsMenu` و زیرصفحه‌های تنظیمات) از `Modifier.statusBarsPadding()` روی محتوای درونی (Padding داخلی) استفاده شود تا متن‌ها و دکمه‌ها زیر ساعت و آیکون‌های Status Bar نروند، اما رنگ و گرادیان پس‌زمینه کل صفحه و پشت Status Bar را بپوشاند.
3. **همگام‌سازی `Window.statusBarColor` و آیکون‌های Status Bar برای مانیتورهای غیرشفاف:**
   - یک Composable کمکی یا کال‌بک `onStatusBarColorChange: (Color) -> Unit` در `MainActivity` تعریف شود که در `SideEffect`:
     - مقدار `window.statusBarColor = statusBarColor.toArgb()` را تنظیم کند (برای مانیتورهایی که نوار وضعیت را با رنگ Window رنگ‌آمیزی می‌کنند).
     - با استفاده از `WindowCompat.getInsetsController(window, view)`، مقدار `isAppearanceLightStatusBars = statusBarColor.luminance() > 0.5f` را تنظیم کند تا در تم روشن آیکون‌های ساعت/باتری تیره و در تم تیره یا پس‌زمینه آهنگ، آیکون‌ها سفید و خوانا باشند.

### ۱.۴ فایل‌های هدف
- `app/src/main/java/com/mnz/navaride/MainActivity.kt`
- `app/src/main/java/com/mnz/navaride/ui/navigation/MainNavigationRoot.kt`
- `app/src/main/java/com/mnz/navaride/feature/nowplaying/NowPlayingScreen.kt`
- `app/src/main/java/com/mnz/navaride/feature/library/LibraryScreen.kt`
- `app/src/main/java/com/mnz/navaride/feature/equalizer/EqualizerScreen.kt`
- `app/src/main/java/com/mnz/navaride/feature/bluetooth/BluetoothScreen.kt`

### ۱.۵ معیار پذیرش و تست
- در صفحه Home، با پخش آهنگی که کاور نارنجی/قرمز/سبز/آبی دارد، نوار وضعیت بالای مانیتور/موبایل بدون هیچ خط مرزی دقیقاً هم‌رنگ بالای صفحه Home می‌شود و با تغییر آهنگ به نرمی تغییر رنگ می‌دهد.
- با رفتن به صفحه Library یا Settings، رنگ Status Bar بلافاصله هم‌رنگ پس‌زمینه آن صفحه (در هر دو تم تیره و روشن) می‌شود.
- هیچ دکمه یا متنی در زیر آیکون‌های Status Bar قرار نمی‌گیرد.

**Commit message:** `feat: sync status bar color and edge-to-edge background with active screen and artwork accent`

---

## Phase 2 — بازطراحی کامل بخش بلوتوث: حالت میزبان خودرو (Car Host / A2DP Sink)، مدیریت دستگاه‌ها و پخش صدای موبایل

### ۲.۱ تحقیق و بررسی فنی سناریوی بلوتوث در مانیتورهای اندرویدی خودرو
برای اینکه مانیتور خودرو مانند یک اسپیکر بلوتوثی یا ایرپاد (Host / Receiver) عمل کند که موبایل به آن وصل شود و موزیکِ در حال پخش روی موبایل از باندهای خودرو شنیده و روی مانیتور نمایش داده و کنترل شود، باید معماری بلوتوث در اندروید و مانیتورهای خودرو را دقیق شناخت:

#### الف) تفاوت پروفایل‌های بلوتوث در اندروید
در سیستم‌عامل اندروید، پروفایل‌های صوتی بلوتوث دو نقش کاملاً متضاد دارند:
1. **`BluetoothProfile.A2DP` (مقدار ثابت `2` — A2DP Source):** زمانی است که دستگاه اندرویدی خودش **فرستنده** صدا به ایرپاد یا هدفون است.
2. **`BluetoothProfile.A2DP_SINK` (مقدار ثابت `11` — A2DP Sink):** زمانی است که دستگاه اندرویدی (مانیتور خودرو) **گیرنده** صدا از موبایل است (دقیقاً نقش ایرپاد/ضبط ماشین).
3. **`BluetoothProfile.AVRCP_CONTROLLER` (مقدار ثابت `12`):** پروفایلی که به مانیتور خودرو اجازه می‌دهد اطلاعات آهنگ در حال پخش روی موبایل (Title, Artist, Album, Duration, Play State) را دریافت کند و دستورات `Play`، `Pause`، `Next`، `Previous` را به موبایل بفرستد.
4. **`BluetoothProfile.HEADSET_CLIENT` (مقدار ثابت `16` — HFP Client):** پروفایل هندزفری خودرو برای اتصال به موبایل.

> **علت اینکه کد فعلی هیچ دستگاه متصلی را روی مانیتور نشان نمی‌دهد:**
> در `SystemBluetoothAudioAdapter.kt` فقط `queryProfile(adapter, BluetoothProfile.A2DP)` (شماره ۲) و `HEADSET` (شماره ۱) صدا زده شده است! وقتی موبایل به مانیتور وصل می‌شود، موبایل روی پروفایل‌های `11` (`A2DP_SINK`)، `12` (`AVRCP_CONTROLLER`) یا `16` (`HEADSET_CLIENT`) متصل است؛ بنابراین کوئری روی پروفایل `2` لیست خالی برمی‌گرداند! همچنین متد `BluetoothDevice.isConnected` روی دستگاه‌های جفت‌شده (`bondedDevices`) بررسی نمی‌شود.

#### ب) دو معماری سخت‌افزاری/نرم‌افزاری بلوتوث در مانیتورهای اندرویدی بازار
در مانیتورهای اندرویدی خودرو (Head Units) دو ساختار وجود دارد که اپ باید هر دو را پوشش دهد:

1. **معماری ۱ — پشته استاندارد بلوتوث اندروید (AOSP / AAOS / برخی بردهای Qualcomm و MediaTek):**
   - ماژول بلوتوث مستقیماً در اختیار `BluetoothAdapter` اندروید است.
   - سرویس سیستم `com.android.bluetooth` دارای `BluetoothMediaBrowserService` (در پکیج `com.android.bluetooth.avrcpcontroller` یا `com.android.bluetooth.a2dpsink.mbs`) و `A2dpSinkService` است.
   - در این دستگاه‌ها، اپلیکیشن می‌تواند:
     - مانیتور را **Discoverable (قابل مشاهده برای موبایل)** کند.
     - لیست دستگاه‌های متصل و جفت‌شده و در حال اسکن را مدیریت کند و دستور اتصال (`connect`) به پروفایل `A2DP_SINK` بدهد.
     - از طریق `MediaBrowserCompat` / Media3 `MediaBrowser` به `BluetoothMediaBrowserService` سیستم متصل شود، دستور `play()` / درخواست Audio Focus برای باز شدن مسیر صدای A2DP Sink بدهد، و **نام آهنگ، خواننده، وضعیت پخش و کنترل‌های Play/Pause/Next/Previous موبایل** را مستقیماً داخل NavaRide نمایش دهد و کنترل کند.
2. **معماری ۲ — مانیتورهای دارای چیپ بلوتوث مستقل روی MCU (مانند پلتفرم‌های FYT، Topway، TS10، T3، XYAuto، MTCD):**
   - در بسیاری از مانیتورهای افترمارکت خودرو، ماژول بلوتوثِ تماس و موزیک، یک چیپ سخت‌افزاری مجزا است که مستقیماً به آی‌سی صدا (DSP/MCU) وصل است و توسط سرویس اختصاصی سازنده (OEM Bluetooth App/Service مثل `com.syu.bt`، `com.ts.bt`، `com.tw.bt`، `com.autochips.bluetooth`، `com.car.bt` و...) کنترل می‌شود.
   - در این مانیتورها، صدای موبایل زمانی وارد باندهای خودرو می‌شود که سرویس بلوتوثِ OEM فعال باشد یا به آن فرمان باز کردن کانال صدا داده شود، و اطلاعات آهنگ از طریق `MediaSession` فعال سیستم یا Broadcastهای استاندارد AVRCP (`com.android.music.metachanged` / `playstatechanged`) و OEM مخابره می‌شود.

### ۲.۲ طراحی جامع راه‌حل در ۳ لایه (پشتیبانی کامل از هر دو نوع مانیتور)

#### لایه اول: مدیریت کامل بلوتوث، حالت Host (Discoverable)، اسکن و اتصال دستگاه‌ها
1. **حالت میزبان (Make Head Unit Discoverable / Host Mode):**
   - نمایش نام بلوتوث مانیتور (`bluetoothAdapter.name`) در بالای صفحه بلوتوث تا کاربر بداند در موبایل خود به دنبال چه نامی بگردد.
   - دکمه **«قابل مشاهده برای موبایل (Make Discoverable)»** که با اجرای `Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)` مانیتور را برای موبایل‌ها قابل پیدا شدن و جفت‌سازی می‌کند.
2. **تشخیص دقیق دستگاه‌های متصل (Connected Devices Detection):**
   - بررسی اتصال روی **تمام پروفایل‌های خودرویی و استاندارد**:
     - پروفایل‌های `A2DP_SINK = 11`، `AVRCP_CONTROLLER = 12`، `HEADSET_CLIENT = 16`، `A2DP = 2`، `HEADSET = 1` از طریق `getProfileProxy`.
     - بررسی `BluetoothManager.getConnectedDevices(BluetoothProfile.GATT / ...)`.
     - بررسی مستقیم متد `BluetoothDevice.isConnected()` (با Reflection ایمن روی تمام اعضای `bluetoothAdapter.bondedDevices`): در اندروید، متد `isConnected()` روی `BluetoothDevice` وضعیت اتصال سطح ACL را بدون توجه به نوع پروفایل برمی‌گرداند و تضمین می‌کند هر موبایلی که به بلوتوث اندروید وصل است ۱۰۰٪ تشخیص داده شود.
   - گوش دادن به Broadcastهای:
     - `BluetoothDevice.ACTION_ACL_CONNECTED` / `ACTION_ACL_DISCONNECTED`
     - `BluetoothDevice.ACTION_BOND_STATE_CHANGED`
     - `BluetoothDevice.ACTION_FOUND` و `BluetoothAdapter.ACTION_DISCOVERY_STARTED` / `FINISHED`
     - `BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED`
     - `"android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED"` (پروفایل A2DP Sink)
     - `"android.bluetooth.avrcp-controller.profile.action.CONNECTION_STATE_CHANGED"` (پروفایل AVRCP Controller)
     - `"android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED"` (پروفایل HFP Client)
3. **لیست دستگاه‌های جفت‌شده (Paired) و دستگاه‌های موجود در اطراف (Available / Scan):**
   - اضافه کردن مجوز `BLUETOOTH_SCAN` (با `android:usesPermissionFlags="neverForLocation"` برای اندروید ۱۲+ و درخواست مجوز مکان در اندروید ۱۱ و پایین‌تر فقط هنگام زدن دکمه اسکن).
   - نمایش دو لیست مجزا و تعاملی در `BluetoothScreen`:
     1. **دستگاه‌های من / جفت‌شده (Paired & Connected Devices):** نمایش نام، آدرس MAC، آیکون نوع دستگاه (موبایل/صوتی) و وضعیت (`Connected` / `Paired`). با کلیک روی دستگاه جفت‌شده، تلاش برای اتصال (`connect` روی پروفایل `A2DP_SINK` / `A2DP` از طریق متد Reflection روی Proxy پروفایل) و در صورتConnected بودن، امکان قطع اتصال (`disconnect`).
     2. **دستگاه‌های اطراف (Available Devices):** دکمه «جست‌وجوی دستگاه‌ها (Scan)» که `bluetoothAdapter.startDiscovery()` را صدا می‌زند و موبایل‌های اطراف را لیست می‌کند؛ با کلیک روی هر دستگاه، عملیات جفت‌سازی (`device.createBond()`) آغاز می‌شود.

#### لایه دوم: دریافت صدا و کنترل موزیک موبایل (A2DP Audio Sink & AVRCP Media Controller)
1. **اتصال به `BluetoothMediaBrowserService` (در سیستم‌های دارای AOSP A2DP Sink / AVRCP):**
   - ساخت کلاس `BluetoothMediaSessionBridge` که با استفاده از `MediaController` / `MediaBrowser` (از کتابخانه Media3 موجود در پروژه) به سرویس بلوتوث سیستم متصل می‌شود. نام‌های استاندارد کامپوننت در اندروید عبارتند از:
     - `ComponentName("com.android.bluetooth", "com.android.bluetooth.avrcpcontroller.BluetoothMediaBrowserService")`
     - `ComponentName("com.android.bluetooth", "com.android.bluetooth.a2dpsink.mbs.A2dpMediaBrowserService")`
     - یا جست‌وجوی داینامیک با `packageManager.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)` برای یافتن هر سرویس MediaBrowser متعلق به پکیج‌های بلوتوث سیستم (`*bluetooth*` یا `*bt*`).
   - وقتی کاربر وارد حالت پخش بلوتوث می‌شود یا موبایل شروع به پخش می‌کند:
     - پلیر محلی (`Media3PlaybackController`) متوقف (`pause()`) می‌شود تا Audio Focus را اشغال نکند (چون در اندروید اگر ExoPlayer محلی Audio Focus را نگه دارد، سرویس `A2dpSinkStreamHandler` سیستم اندروید اجازه پخش صدای بلوتوث موبایل را روی باندهای خودرو نمی‌دهد!).
     - روی پروفایل `A2DP_SINK` (در صورت وجود متد `setAudioTrackGain` یا از طریق `BluetoothMediaBrowserService` با فرمان `mediaController.prepare()` و `mediaController.play()`) مسیر صدای بلوتوث فعال می‌شود.
2. **رصد متادیتا و کنترل پخش موبایل (AVRCP Metadata & Transport Controls):**
   - دریافت نام آهنگ (`title`)، خواننده (`artist`)، آلبوم (`album`) و وضعیت پخش (`isPlaying`) موبایل از:
     1. `MediaController` متصل به سرویس `BluetoothMediaBrowserService` سیستم.
     2. Broadcastهای استاندارد مدیا و بلوتوث اندروید/مانیتورهای خودرو (مانند `com.android.music.metachanged`، `com.android.music.playstatechanged`، `android.bluetooth.avrcp-controller.profile.action.TRACK_EVENT`).
   - ارسال فرمان‌های **Play / Pause / Next / Previous** به موبایل:
     1. از طریق `BluetoothMediaBrowserService` (`controller.play()`, `pause()`, `seekToNext()`, `seekToPrevious()`).
     2. در صورت عدم اتصال سرویس MediaBrowser، ارسال رویداد کلید رسانه (`AudioManager.dispatchMediaKeyEvent` با `KEYCODE_MEDIA_PLAY_PAUSE`, `KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`) زمانی که بلوتوث متصل است.

#### لایه سوم: پل ارتباطی با بلوتوث اختصاصی مانیتورهای خودرو (OEM Head Unit Bluetooth Fallback)
- از آنجا که برخی مانیتورهای چینی، چیپ بلوتوث را از اندروید جدا کرده‌اند و در اپلیکیشن بلوتوثِ فابریک مانیتور مدیریت می‌کنند، یک تشخیص‌دهنده (`OemBluetoothHelper`) اضافه می‌شود که پکیج‌های شناخته‌شده بلوتوث مانیتورهای خودرو (مانند `com.syu.bt`، `com.ts.bt`، `com.tw.bt`، `com.autochips.bluetooth`، `com.ankai.cardvr`، `com.car.bt`، `com.goodocom.gocsdk` و Intentهای مربوط به بلوتوث خودرو) را شناسایی می‌کند و در صورت وجود، دکمه مستقیم **«باز کردن پنل بلوتوث خودرو (Car BT App)»** را نیز در کنار تنظیمات بلوتوث اندروید در اختیار کاربر قرار می‌دهد.

### ۲.۳ طراحی رابط کاربری جدید `BluetoothScreen.kt`
صفحه بلوتوث به یک داشبورد دو ستونه (مناسب صفحه افقی مانیتور خودرو) تبدیل می‌شود:
- **ستون سمت چپ (پخش‌کننده و وضعیت میزبان بلوتوث — Bluetooth Audio Player & Host Card):**
  - نمایش نام بلوتوث مانیتور خودرو + وضعیت اتصال (متصل به `[نام موبایل]` / آماده اتصال).
  - نمایش اطلاعات موزیک در حال پخش از موبایل (عنوان آهنگ، نام خواننده، آلبوم) و دکمه‌های بزرگ کنترل از راه دور موبایل (**Previous / Play-Pause / Next**) + دکمه **«فعال‌سازی صدای بلوتوث (Start BT Audio)»** (که پلیر محلی را Pause کرده و کانال A2DP Sink را فعال می‌کند).
  - دکمه‌های عملیاتی: **«قابل مشاهده برای موبایل (Discoverable)»** و **«تنظیمات بلوتوث سیستم / خودرو»**.
- **ستون سمت راست (لیست دستگاه‌های متصل، جفت‌شده و اسکن دستگاه‌های جدید):**
  - هدر همراه با دکمه **«اسکن (Scan)»** و نشانگر چرخشی هنگام جست‌وجو.
  - بخش **دستگاه‌های متصل و جفت‌شده (Paired Devices)** با دکمه اتصال/قطع اتصال برای هر ردیف.
  - بخش **دستگاه‌های یافت‌شده (Available Devices)** با قابلیت کلیک برای Pair شدن (`createBond`).

### ۲.۴ فایل‌های هدف
- `app/src/main/AndroidManifest.xml` (افزودن `BLUETOOTH_SCAN` با `neverForLocation` و `BLUETOOTH_ADMIN` برای `maxSdkVersion=30` جهت Discovery و Discoverable)
- `app/src/main/java/com/mnz/navaride/media/bluetooth/BluetoothStatus.kt` (افزودن مدل `BluetoothDeviceItem(name, address, bondState, isConnected, isAudioCapable)`، وضعیت `isDiscovering`، نام آداپتور میزبان `hostName` و وضعیت پخش بلوتوث `BtTrackMetadata`)
- `app/src/main/java/com/mnz/navaride/media/bluetooth/BluetoothAudioSourceAdapter.kt` (پیاده‌سازی کامل پروفایل‌های `A2DP_SINK=11`, `AVRCP_CONTROLLER=12`, `HEADSET_CLIENT=16`، متد `isConnected()` روی `bondedDevices`، اسکن `startDiscovery`، جفت‌سازی `createBond`، اتصال به پروفایل و پل `BluetoothMediaBrowserService`)
- `app/src/main/java/com/mnz/navaride/feature/bluetooth/BluetoothScreen.kt` (بازطراحی کامل به داشبورد دو ستونه خودرویی)
- `app/src/main/java/com/mnz/navaride/MainActivity.kt` و `MainNavigationRoot.kt` (درخواست مجوزهای بلوتوث، لانچر `ACTION_REQUEST_DISCOVERABLE` و توقف پلیر محلی هنگام فعال شدن صدای بلوتوث)

### ۲.۵ معیار پذیرش و تست
- با باز کردن تب بلوتوث روی مانیتور خودرو یا موبایل، نام بلوتوث دستگاه، لیست تمام موبایل‌های جفت‌شده و وضعیت واقعی اتصال (`Connected`) بلافاصله نمایش داده می‌شود.
- با زدن دکمه «قابل مشاهده (Discoverable)»، موبایل کاربر می‌تواند مانیتور را پیدا و به آن وصل شود؛ و با زدن دکمه «Scan»، مانیتور لیست موبایل‌های اطراف را پیدا کرده و با کلیک جفت می‌شود.
- هنگام اتصال موبایل روی A2DP Sink / AVRCP، پلیر محلی مانع پخش صدای موبایل نمی‌شود و در صورت پشتیبانی رام از AVRCP، نام آهنگ موبایل و دکمه‌های Play/Pause/Next/Prev کار می‌کنند.
- تست‌های واحد (`BluetoothStatusTest.kt`) برای منطق تشخیص اتصال چندپروفایلی و لیست دستگاه‌ها پاس می‌شوند.

**Commit message:** `feat: implement car bluetooth host discovery, A2DP sink/AVRCP controller bridge and device manager UI`

---

## Phase 3 — رفع مشکل عدم تغییر عکس کاور در صفحه Home هنگام تغییر آهنگ

### ۳.۱ هدف فاز
وقتی آهنگ به صورت خودکار (تمام شدن آهنگ قبلی) یا دستی (زدن دکمه Next / Previous یا انتخاب آهنگ جدید) تغییر می‌کند، عکس کاور آلبوم در صفحه Home (`NowPlayingScreen`) و مینی‌پلیر و لیست‌ها **بلافاصله و بدون نیاز به جابه‌جایی بین صفحات** به عکس آهنگ جدید تغییر کند.

### ۳.۲ تحلیل دقیق ریشه‌ای باگ در کد فعلی
نگاهی به فایل `app/src/main/java/com/mnz/navaride/ui/components/ArtworkImage.kt` (خطوط ۳۰ تا ۳۸) علت دقیق این باگ را مشخص می‌کند:

```kotlin
val cached = remember(contentUri, sizePx) {
    contentUri?.takeIf { it.isNotEmpty() }?.let { ArtworkLoader.peek(it, sizePx)?.asImageBitmap() }
}
val image by produceState<ImageBitmap?>(initialValue = cached, contentUri, sizePx, loadEnabled) {
    if (value != null || !loadEnabled) return@produceState
    value = if (contentUri.isNullOrEmpty()) null else withContext(Dispatchers.IO) {
        ArtworkLoader.load(context, contentUri, sizePx)?.asImageBitmap()
    }
}
```

**چرا عکس تغییر نمی‌کند؟**
1. در Jetpack Compose، تابع `produceState(initialValue, key1, key2, ...)` در داخل خود فقط **یک بار** در زمان ورود به Composition یک `remember { mutableStateOf(initialValue) }` می‌سازد و از طریق `LaunchedEffect(key1, key2, ...)` بلاک Producer را اجرا می‌کند.
2. وقتی آهنگ عوض می‌شود و `contentUri` تغییر می‌کند:
   - `produceState` مقدار `value` را به `initialValue` جدید (`cached`) بازنشانی **نمی‌کند**! بلکه `value` همچنان حاوی `ImageBitmap` آهنگ قبلی (غیر `null`) است!
   - سپس بلاک `LaunchedEffect` درون `produceState` برای `contentUri` جدید اجرا می‌شود، اما در خط اول به شرط زیر برخورد می‌کند:
     ```kotlin
     if (value != null || !loadEnabled) return@produceState
     ```
   - چون `value` از آهنگ قبلی غیر `null` مانده است، شرط `value != null` برقرار می‌شود و تابع بلافاصله `return@produceState` می‌کند و **هرگز عکس آهنگ جدید را بارگذاری نمی‌کند!**
   - حتی اگر آهنگ جدید اصلاً عکس کاور نداشته باشد، باز هم عکس کاور آهنگ قبلی روی صفحه باقی می‌ماند!
   - و زمانی که کاربر به تب دیگری (مثلاً Library) می‌رود و به Home برمی‌گردد، چون `NowPlayingScreen` از درخت Composition خارج (Dispose) و دوباره ساخته می‌شود، یک `MutableState` جدید ساخته شده و عکس درست نمایش داده می‌شود!

### ۳.۳ طراحی و مراحل پیاده‌سازی راه‌حل
1. **اصلاح اساسی چرخه حیات `ArtworkImage.kt`:**
   - در ابتدای بلاک `produceState(initialValue = cached, contentUri, sizePx, loadEnabled)`:
     - اگر `contentUri.isNullOrEmpty()` است: `value = null` و `return@produceState`.
     - اگر تصویر جدید در کش حافظه موجود است (`cached != null`): بلافاصله `value = cached` قرار داده شود و `return@produceState`.
     - اگر در کش موجود نیست: ابتدا `value = null` قرار داده شود (تا عکس آهنگ قبلی پاک شود و در صورت نبود عکس برای آهنگ جدید، آیکون پیش‌فرض نمایش یابد)، سپس در صورتی که `loadEnabled == true` است، در `withContext(Dispatchers.IO)` تصویر جدید از `ArtworkLoader.load(context, contentUri, sizePx)` بارگذاری شده و در `value` قرار گیرد.
   - کد اصلاح‌شده در `ArtworkImage.kt`:
     ```kotlin
     val cached = remember(contentUri, sizePx) {
         contentUri?.takeIf { it.isNotEmpty() }?.let { ArtworkLoader.peek(it, sizePx)?.asImageBitmap() }
     }
     val image by produceState<ImageBitmap?>(initialValue = cached, contentUri, sizePx, loadEnabled) {
         if (contentUri.isNullOrEmpty()) {
             value = null
             return@produceState
         }
         if (cached != null) {
             value = cached
             return@produceState
         }
         value = null
         if (!loadEnabled) return@produceState
         value = withContext(Dispatchers.IO) {
             ArtworkLoader.load(context, contentUri, sizePx)?.asImageBitmap()
         }
     }
     ```
2. **افزودن انیمیشن نرم هنگام تغییر کاور در `NowPlayingScreen.kt` (اختیاری و سبک):**
   - بررسی شود که در `NowPlayingScreen.kt`، تغییر `playbackState.currentTrackUri` بلافاصله به `ArtworkImage` می‌رسد و بدون هیچ تأخیری تصویر کاور و رنگ پس‌زمینه (`rememberArtworkAccent`) با هم به‌روزرسانی می‌شوند.

### ۳.۴ فایل‌های هدف
- `app/src/main/java/com/mnz/navaride/ui/components/ArtworkImage.kt`
- `app/src/test/java/com/mnz/navaride/ArtworkLoaderTest.kt` (افزودن تست برای اطمینان از صحت کلید کش و تغییر URI)

### ۳.۵ معیار پذیرش و تست
- در صفحه Home، با زدن دکمه Next یا Previous (چه بین دو آهنگ دارای کاور متفاوت، چه از آهنگ دارای کاور به آهنگ بدون کاور و بالعکس)، عکس کاور در همان لحظه تغییر می‌کند و نیازی به رفتن به تب دیگر نیست.

**Commit message:** `fix: update artwork image state when track contentUri changes`

---

## Phase 4 — اصلاح تشخیص و نمایش فولدرها (تب Folders) در مانیتورهای مختلف و درایوهای USB

### ۴.۱ هدف فاز
نمایش دقیق، کامل و قابل فهم تمامی پوشه‌های حاوی موزیک در تب **Folders** روی تمام نسخه‌های اندروید و مانیتورهای خودرو، به شکلی که:
1. روی دستگاه‌هایی که مسیر فایل‌ها را به شکل‌های متفاوت (حافظه داخلی، کارت حافظه، فلش مموری USB اول و دوم) گزارش می‌کنند، تمام فولدرها به درستی تفکیک و نمایش داده شوند.
2. اگر فایل‌های موزیک مستقیماً در **ریشه (Root) فلش مموری USB** (یا کارت SD / حافظه داخلی) قرار داشته باشند، به جای نادیده گرفته شدن یا نمایش نام مبهم، با **نام فلش مموری / درایو مربوطه** (مثلاً `USB Drive` یا برچسب واقعی فلش مموری مثل `KINGSTON` / `UDISK1`) به عنوان یک فولدر مستقل در لیست فولدرها نمایش داده شوند.

### ۴.۲ تحلیل ریشه‌ای مشکل در کد فعلی
در بررسی `MediaStoreScanner.kt`، `MediaFileIndexer.kt` و `LibraryGrouping.kt` چهار علت ریشه‌ای مشخص شد:

1. **اتکای صرف به `RELATIVE_PATH` در اندروید ۱۰ به بالا (`MediaStoreScanner.kt` خط ۳۵):**
   - کد فعلی در API 29+ فقط ستون `MediaStore.Audio.Media.RELATIVE_PATH` را می‌خواند و در API 28 و پایین‌تر فقط `MediaStore.Audio.Media.DATA` را می‌خواند.
   - در بسیاری از مانیتورهای خودرو با اندروید ۱۰ تا ۱۳، سرویس `MediaProvider` سفارشی کارخانه برای فلش‌های USB که در مسیرهای غیرمرسوم مثل `/mnt/media_rw/udisk1`، `/storage/udisk` یا `/storage/USB_DISK0` مانت می‌شوند، ستون `RELATIVE_PATH` را خالی (`null` یا `"/"`) می‌گذارد در حالی که ستون `DATA` حاوی مسیر کامل فایل است! در نتیجه، `toFolderPath` برای همه آن‌ها رشته خالی `""` برمی‌گرداند و کل پوشه‌های فلش USB از بین می‌روند و در یک گروه واحد ادغام می‌شوند.
2. **فرض ثابت بودن ریشه ذخیره‌سازی (`/storage/emulated/0`) در `folderPathFrom` (`MediaStoreScanner.kt` خط ۳۸ و ۲۷۷):**
   - تابع `folderPathFrom(raw, storageRoot)` فقط پیشوند `Environment.getExternalStorageDirectory().path` (یعنی `/storage/emulated/0`) را حذف می‌کند.
   - وقتی فایلی روی فلش USB با مسیر `/storage/1234-5678/song.mp3` یا `/mnt/usb_storage/USB_DISK0/udisk0/Pop/song.mp3` قرار دارد:
     - اگر در ریشه فلش باشد (`/storage/1234-5678/song.mp3`)، یا در `RELATIVE_PATH` مقدار `"/"` می‌گیرد که به `""` تبدیل می‌شود (و با ریشه حافظه داخلی قاطی می‌شود!)، یا در `DATA` به `"storage/1234-5678"` تبدیل می‌شود بدون اینکه نام واقعی فلش مموری تشخیص داده شود.
3. **عدم اسکن درایوهای USB و همه Volumeها در `MediaStoreScanner` و `MediaFileIndexer`:**
   - در `MediaStoreScanner.kt` خط ۸۷: فقط از `MediaStore.VOLUME_EXTERNAL` کوئری گرفته می‌شود و `MediaStore.getExternalVolumeNames(context)` برای کوئری گرفتن از تمام Volumeهای متصل (از جمله فلش‌های USB در اندروید ۱۰+) بررسی نمی‌شود. همچنین `contentUri` همیشه با `EXTERNAL_CONTENT_URI` ساخته می‌شود نه Volume مربوطه.
   - در `MediaFileIndexer.kt` خط ۲۳: فقط `Environment.getExternalStorageDirectory()` پیمایش می‌شود و ریشه‌های USB (قابل دریافت از `StorageManager.storageVolumes` یا `/storage` و `/mnt/usb_storage`) برای ایندکس کردن فایل‌های جدید بررسی نمی‌شوند.
   - همچنین شرط `IS_MUSIC != 0` در برخی رام‌های مانیتور خودرو برای فایل‌های روی USB مقدار `0` دارد؛ بهتر است فایل‌های صوتی معتبر که زنگ/نوتیفیکیشن/آلارم نیستند نیز پذیرفته شوند.

### ۴.۳ طراحی و مراحل پیاده‌سازی راه‌حل
1. **ساختار تشخیص هوشمند منبع و پوشه (`StorageVolumeResolver`):**
   - استفاده از `StorageManager.storageVolumes` (موجود از API 24) برای استخراج لیست تمام حافظه‌های متصل (حافظه داخلی، فلش USB، کارت SD) همراه با:
     - مسیر مانت (`directory?.path` در API 30+ یا از طریق Reflection ایمن `getPath()` در API 24–29 و بررسی مسیرهای استاندارد خودرویی مثل `/storage/*`, `/mnt/usb*`, `/mnt/media_rw/*`).
     - نام قابل نمایش درایو (`StorageVolume.getDescription(context)`، مثلاً `"USB Drive"`، `"KINGSTON"` یا نام پوشه مانت مثل `"UDISK1"`).
     - تشخیص نوع منبع (`SourceType.USB` برای `isRemovable == true` در مقابل `SourceType.INTERNAL`).
2. **خواندن هم‌زمان `DATA`، `RELATIVE_PATH` و `VOLUME_NAME` در `MediaStoreScanner.kt`:**
   - در کوئری MediaStore، همیشه ستون `DATA` را در کنار `RELATIVE_PATH` و `VOLUME_NAME` (در API 29+) بخوانیم.
   - در API 29+، به جای کوئری از یک URI ثابت، از تمام Volumeهای موجود در `MediaStore.getExternalVolumeNames(context)` کوئری بگیریم و `ContentUris.withAppendedId(MediaStore.Audio.Media.getContentUri(volumeName), id)` را بسازیم.
3. **منطق جدید و دقیق استخراج مسیر پوشه (`resolveFolderPath`):**
   - ابتدا از روی مسیر کامل فایل (`DATA`) یا `VOLUME_NAME`، مشخص می‌کنیم فایل روی کدام حافظه (Internal یا فلش USB با نام مشخص مثلاً `USB (KINGSTON)` یا `USB1`) قرار دارد:
     - **حالت ۱ — فایل روی فلش USB / حافظه جانبی است:**
       - اگر فایل **مستقیماً در ریشه (Root) فلش USB** قرار دارد (یعنی زیرپوشه‌ای ندارد): مقدار `folderPath` برابر با نام همان فلش مموری قرار می‌گیرد (مثلاً `"USB: KINGSTON"` یا `"USB Drive (1234-5678)"` یا `"UDISK1"`). به این ترتیب، در تب Folders یک فولدر با نام خود فلش مموری برای آهنگ‌های داخل روت فلش ساخته می‌شود!
       - اگر فایل در یک زیرپوشه داخل فلش USB است (مثلاً `Pop/1403` داخل فلش `KINGSTON`): مقدار `folderPath` برابر با `"KINGSTON/Pop/1403"` ذخیره می‌شود تا در کارت فولدر، نام پوشه `1403` و در زیرنویس (`subtitle`) نام فلش و مسیر والد (`KINGSTON/Pop`) به زیبایی نمایش داده شود!
     - **حالت ۲ — فایل روی حافظه داخلی دستگاه است:**
       - اگر در زیرپوشه است (از `DATA` پس از حذف مسیر ریشه حافظه داخلی، یا در صورت نبود `DATA` از `RELATIVE_PATH`): مسیر نسبی تمیز مثل `"Music/Persian"` برگردانده می‌شود.
       - اگر مستقیماً در ریشه حافظه داخلی است: رشته `""` برگردانده می‌شود که در UI با برچسب ترجمه‌شده `Internal Storage` (`حافظه داخلی`) نمایش داده می‌شود.
4. **گسترش `MediaFileIndexer.kt` برای پشتیبانی از USB:**
   - علاوه بر `Environment.getExternalStorageDirectory()`، مسیرهای درایوهای Removable/USB شناخته‌شده توسط `StorageManager` را نیز پیمایش و ایندکس کند تا اگر کاربر فلش USB را تازه وصل کرده و رام مانیتور هنوز آن را وارد MediaStore نکرده است، تمام فولدرها و آهنگ‌های آن بلافاصله شناسایی شوند.

### ۴.۴ فایل‌های هدف
- `app/src/main/java/com/mnz/navaride/media/scanner/MediaStoreScanner.kt`
- `app/src/main/java/com/mnz/navaride/media/scanner/MediaFileIndexer.kt`
- `app/src/main/java/com/mnz/navaride/feature/library/LibraryGrouping.kt`
- `app/src/main/java/com/mnz/navaride/feature/library/LibraryScreen.kt`
- `app/src/test/java/com/mnz/navaride/MediaStoreScannerTest.kt` و `LibraryGroupingTest.kt`

### ۴.۵ معیار پذیرش و تست
- روی مانیتورهای خودرو (چه رام‌هایی که فقط `DATA` را پر می‌کنند و چه رام‌هایی که `RELATIVE_PATH` دارند)، تمام فولدرهای حاوی موزیک بدون استثنا در تب **Folders** نمایش داده می‌شوند.
- آهنگ‌هایی که مستقیماً در Root فلش USB ریخته شده‌اند، در تب **Folders** زیر یک فولدر به نام همان فلش مموری لیست می‌شوند و با ریشه حافظه داخلی یا سایر پوشه‌ها تداخل ندارند.
- تست‌های واحد برای مسیرهای مختلف (`/storage/emulated/0/...`، `/storage/1234-5678/song.mp3`، `/mnt/usb_storage/USB_DISK0/udisk0/Mix/track.mp3` و مقادیر خالی `RELATIVE_PATH`) نوشته و پاس می‌شوند.

**Commit message:** `fix: resolve USB and device folder paths reliably and group USB root tracks under drive name`

---

## ترتیب پیشنهادی و وضعیت اجرای فازها

| ترتیب | فاز | وضعیت |
|---|---|---|
| **۱** | **Phase 3** — رفع مشکل تغییر نکردن کاور در صفحه Home (`840a634`) | ✅ انجام شد |
| **۲** | **Phase 1** — هم‌رنگ شدن Status Bar با پس‌زمینه اپ و کاور (`0cf8fc5`) | ✅ انجام شد |
| **۳** | **Phase 4** — اصلاح نمایش فولدرها و پشتیبانی از روت فلش USB (`5b03baf`) | ✅ انجام شد |
| **۴** | **Phase 2** — بازطراحی کامل بلوتوث (Host / A2DP Sink / AVRCP / Device List) (`817296e`) | ✅ انجام شد |
| **۵** | **Phase 5** — تداوم نمایش لودینگ اولیه تا بارگذاری کامل اولین موزیک در پلیر | ✅ انجام شد |

---

## Phase 5 — تداوم نمایش لودینگ اسکن اولیه تا زمان لود اولین آهنگ در پلیر

### ۵.۱ هدف فاز
در اولین اجرای پس از نصب، اسکن و ایندکس فایل‌ها روی حافظه ممکن است چند ثانیه تا چند ده ثانیه زمان ببرد. اورلی لودینگ تمام‌صفحه (`ScanLoadingOverlay`) باید تا لحظه‌ای که اولین آهنگ لیست در پلیر لود می‌شود (`playbackState.currentTrackUri != null` یا `queue.isNotEmpty()`) باز بماند تا صفحه Home دچار پرش یا نمایش مقادیر خالی ("Unknown Title") نشود و به محض آماده شدن پلیر، لودینگ به نرمی محو (Fade Out) گردد. در صورت خالی بودن کامل دستگاه، لودینگ پس از پایان اسکن بسته می‌شود تا برنامه معلق نماند.

### ۵.۲ تغییرات کلیدی
1. **`ScanLoadingOverlay.kt`:** افزودن توابع ارزیابی وضعیت `shouldShowInitialScanOverlay` و `isPlayerTrackLoaded`.
2. **`MediaStoreScanner.kt`:** حفظ وضعیت `isScanning = true` در طول فرایند اسکن MediaStore و ایندکس فایل‌ها با پارامتر `keepScanning` و ریست قطعی در بلاک `finally`.
3. **`Media3PlaybackController.kt`:** مقداردهی آنی متادیتای اولین ترک در `playbackState` به محض آماده شدن صف پیش‌فرض و بهینه‌سازی زمان دی‌بانس به ۵۰۰ میلی‌ثانیه.
4. **`MainNavigationRoot.kt`:** نگهداری پرچم `initialLoadCompleted` و اعمال انیمیشن نرم `AnimatedVisibility(fadeIn / fadeOut)` روی `ScanLoadingOverlay`.
5. **تست واحد (`ScanLoadingOverlayTest.kt`):** راستی‌آزمایی تمام حالات نمایش/مخفی‌سازی اورلی در شرایط مختلف اسکن و پلیر.
