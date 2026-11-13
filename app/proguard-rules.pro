# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room entities
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class com.mnz.navaride.data.local.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class ** { @kotlinx.coroutines.InternalCoroutinesApi *; }

# Kotlin metadata
-keepattributes *Annotation*, Signature, Exception
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
