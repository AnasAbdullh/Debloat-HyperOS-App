# ----------------------------------------------------
# Shizuku API, Service & Binder Reflection
# ----------------------------------------------------
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-keep class moe.shizuku.server.** { *; }
-keepclassmembers class * implements rikka.shizuku.Shizuku$* { *; }
-keep class * extends android.os.IInterface { *; }
-keep class com.debloat.hyperos.core.executor.** { *; }
-dontwarn rikka.shizuku.**

# ----------------------------------------------------
# Room Database, Entities & DAOs
# ----------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep interface * extends androidx.room.RoomDatabase
-keep class com.debloat.hyperos.data.entity.** { *; }
-keep interface com.debloat.hyperos.data.dao.** { *; }
-dontwarn androidx.room.paging.**

# ----------------------------------------------------
# Kotlinx Serialization & App Data Models
# ----------------------------------------------------
-keepattributes *Annotation*, InnerClasses, Signature

# Presets & Profile Models Serialization
-keepclasseswithmembers class com.debloat.hyperos.data.PresetRoot { *; }
-keepclasseswithmembers class com.debloat.hyperos.data.PresetCategory { *; }
-keepclasseswithmembers class com.debloat.hyperos.data.PresetApp { *; }
-keep class com.debloat.hyperos.data.profile.** { *; }
-keep,includedescriptorclasses class com.debloat.hyperos.data.**$$serializer { *; }
-keep,includedescriptorclasses class com.debloat.hyperos.data.profile.**$$serializer { *; }

-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class com.debloat.hyperos.core.safety.SafetyLevel { *; }
-keep class com.debloat.hyperos.core.safety.SafetyLevel$$serializer { *; }

# ----------------------------------------------------
# Coroutines & Flow Internals
# ----------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
