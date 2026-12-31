# Preserve Media3 & ExoPlayer classes
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Preserve Room entities & generated classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <fields>;
}

# Preserve Parcelable / Serializable data models
-keepclassmembers class com.lumora.media.data.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
