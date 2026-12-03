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

# FFmpegKit (full-gpl) native JNI bindings & smart-exception companion
-keep class com.arthenica.ffmpegkit.** { *; }
-dontwarn com.arthenica.ffmpegkit.**
-keep class com.arthenica.smartexception.** { *; }
-dontwarn com.arthenica.smartexception.**

# yt-dlp-android / youtubedl-android native bindings
-keep class com.yausername.** { *; }
-dontwarn com.yausername.**

# AndroidX Media3 (ExoPlayer, Session, Transformer, Effect) & NextLib FFmpeg renderers
-keep class androidx.media3.decoder.** { *; }
-dontwarn androidx.media3.decoder.**
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.transformer.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Next-Gen Image Codecs (AVIF & JPEG XL native JNI bindings)
-keep class com.radzivon.bartoshyk.** { *; }
-dontwarn com.radzivon.bartoshyk.**
-keep class io.github.awxkee.** { *; }
-dontwarn io.github.awxkee.**

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.tanmaydatta.onecraft.data.local.** { *; }

# AndroidX DataStore Preferences & WorkManager
-keep class androidx.datastore.preferences.** { *; }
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
