# Preserve stack trace line numbers & source file names for crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin metadata & annotations for reflection-based serializers and DI
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firebase Firestore & Auth models
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.cloud.** { *; }
-keepnames class com.example.data.cloud.**
-dontwarn com.google.firebase.**

# Google Identity Services & Jetpack Credential Manager
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Moshi & Retrofit / OkHttp
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Firebase AI Logic & App Check
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-dontwarn com.google.firebase.ai.**

# Nex AI pure Kotlin & local serialization data classes
-keep class com.example.ai.** { *; }
-keep class com.example.data.local.** { *; }

# Coroutines & JVM checks
-dontwarn kotlinx.coroutines.debug.**
-dontwarn java.lang.instrument.**

