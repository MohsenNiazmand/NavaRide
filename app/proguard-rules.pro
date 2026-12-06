# Room entities & DAOs
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class com.mnz.navaride.data.local.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class ** { @kotlinx.coroutines.InternalCoroutinesApi *; }

# Keep annotations / signatures / exceptions for reflection & diagnostics
-keepattributes *Annotation*, Signature, Exception
