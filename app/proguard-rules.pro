# Production R8 / ProGuard Rules — GESTION PRO AFRICA (Pressing Pro)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Domain models & Firestore DTOs (reflection/toObjects serialization)
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Firebase & Firestore SDK
-keepclassmembers class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.** { *; }

# Google Sign-In / Jetpack Credential Manager
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# OkHttp / GeniusPay networking
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# ML Kit Barcode Scanning & CameraX
-keep class com.google.mlkit.** { *; }
-keep class androidx.camera.** { *; }
