# OneCraft ProGuard / R8 Keep Rules

# Keep native JNI entry points across all bundled engines
-keepclassmembers class * {
    native <methods>;
}

# NewPipeExtractor & Mozilla Rhino JavaScript Engine
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-keep class org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**

# yt-dlp-android / youtubedl-android & bundled FFmpeg native bindings
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.yausername.** { *; }
-dontwarn com.yausername.**

# PDFBox-Android
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**

# Bundled ML Kit Text Recognition (Latin + Devanagari) & Document Scanner
-keep class com.google.mlkit.** { *; }
-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.mlkit.vision.text.devanagari.** { *; }
-keep class com.google.android.gms.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.mlkit.**

# AndroidX Media3 (ExoPlayer, Session, Transformer, Effect) & NextLib FFmpeg renderers
-keep class androidx.media3.decoder.** { *; }
-dontwarn androidx.media3.decoder.**
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.transformer.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Room Database, DAOs & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.tanmaydatta.onecraft.data.local.** { *; }

# Kotlin Serialization (if transitively present)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# AndroidX DataStore Preferences, Biometric & WorkManager
-keep class androidx.datastore.preferences.** { *; }
-keep class androidx.biometric.** { *; }
-keep class com.tanmaydatta.onecraft.downloader.MediaDownloadWorker { *; }

# AndroidX Palette & Coil image loading
-keep class androidx.palette.graphics.** { *; }
-dontwarn coil.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
