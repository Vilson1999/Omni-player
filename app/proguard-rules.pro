# VortexPlay ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Media3 FFmpeg Decoder JNI (narrowed keep rules so R8 shrinks unused ExoPlayer classes)
-keep class androidx.media3.decoder.SimpleDecoderOutputBuffer { *; }
-keep class androidx.media3.decoder.VideoDecoderOutputBuffer { *; }
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keepclassmembers class * extends androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer { *; }
-keep class io.github.anilbeesetti.nextlib.media3ext.** { *; }
-keepclassmembers class io.github.anilbeesetti.nextlib.media3ext.** {
    native <methods>;
    <init>(...);
}
-dontwarn io.github.anilbeesetti.nextlib.**
-dontwarn androidx.media3.**
-dontwarn org.checkerframework.**
-dontwarn okhttp3.**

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
