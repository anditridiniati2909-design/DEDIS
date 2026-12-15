# DEDIS ProGuard / R8 Keep Rules (Kondisi B - Release Hardening)

# Keep Retrofit & Gson data models / DTOs so JSON serialization works under R8
-keep class com.example.dedis.data.network.** { *; }
-keep class com.example.dedis.data.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Gson
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * extends com.google.gson.internal.bind.TreeTypeAdapter

# Retrofit & OkHttp
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# EncryptedSharedPreferences / Tink
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# Firebase
-dontwarn com.google.firebase.**
-keep class com.google.firebase.** { *; }

# ML Kit / CameraX / ZXing
-dontwarn com.google.mlkit.**
-dontwarn com.google.zxing.**
