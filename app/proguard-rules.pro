# Project specific ProGuard / R8 Full Mode DEX optimization, shrinking, and obfuscation rules

# Optimize DEX bytecode aggressively
-optimizationpasses 5
-allowaccessmodification
-repackageclasses 'o'
-overloadaggressively

# Keep Room entities, DAOs, and database for reflection / generated code
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}

# Keep ViewModels and State models used by Compose and SavedStateHandle
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class com.example.ui.viewmodel.** { *; }

# Strip verbose/debug/info logging in release builds to shrink DEX size and reduce runtime overhead
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Suppress harmless optional warnings from OkHttp optional TLS providers
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 / ExoPlayer, AdMob, and Coil warning suppression (consumer rules are provided by AARs)
-dontwarn androidx.media3.**
-dontwarn com.google.android.gms.ads.**
-dontwarn coil3.**

# Strip original source file names in release builds for full obfuscation and smaller DEX
-renamesourcefileattribute SourceFile
