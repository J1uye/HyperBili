# HyperBili ProGuard / R8 Rules

# Keep Kotlinx Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.j1uye.hyperbili.data.model.**$$serializer { *; }
-keepclassmembers class com.j1uye.hyperbili.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.j1uye.hyperbili.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# ZXing
-keep class com.google.zxing.** { *; }
