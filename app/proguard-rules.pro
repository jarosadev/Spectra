# Spectra ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Domain Enums persisted as Strings in Room / DataStore
-keepclassmembers enum com.spectra.app.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ML Kit Barcode Scanning (bundled offline model)
-keep class com.google.mlkit.vision.barcode.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_barcode.** { *; }
-dontwarn com.google.mlkit.**

# ZXing Core
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# CameraX
-keep class androidx.camera.** { *; }
-keepclassmembers class * implements androidx.camera.core.impl.Quirk { *; }

# Jetpack Compose & Haze
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn dev.chrisbanes.haze.**
-keepclassmembers class androidx.compose.** { *; }

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.debug.**
