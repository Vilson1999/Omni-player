# VortexPlay ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Media3 / ExoPlayer & FFmpeg Decoder JNI
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.session.** { *; }
-keepclassmembers class * extends androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer { *; }
-dontwarn androidx.media3.**
-dontwarn org.checkerframework.**

# Keep JNI native methods intact
-keepclasseswithmembernames class * {
    native <methods>;
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Coroutines
-dontwarn kotlinx.coroutines.**
