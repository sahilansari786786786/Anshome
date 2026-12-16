# R8 / ProGuard hardening for Answer Home release builds
-repackageclasses 'o'
-allowaccessmodification

# Strip debug/verbose logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Moshi & Kotlin reflection
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.ai.StructuredAnswer { *; }
-keep class com.example.data.AnswerEntity { *; }
-keep class com.example.data.FriendEntity { *; }
-keep class com.example.data.ChatMessageEntity { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Kotlin reflection / metadata needed for Moshi KotlinJsonAdapterFactory
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings {
    <fields>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
