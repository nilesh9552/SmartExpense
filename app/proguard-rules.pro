# SmartExpense ProGuard / R8 Rules

# View Constructors for layout inflation
-keepclassmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Android Architecture Components & Lifecycle
-keep class * implements androidx.lifecycle.LifecycleObserver { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep @androidx.room.Entity class * { *; }
-keep class * implements androidx.room.Entity { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * {
    @androidx.room.Query *;
    @androidx.room.Insert *;
    @androidx.room.Update *;
    @androidx.room.Delete *;
}
-keep class com.smartexpense.models.** { *; }
-keep class com.smartexpense.database.** { *; }

# WorkManager
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.smartexpense.workers.** { *; }

# Guava / ListenableFuture
-dontwarn com.google.common.util.concurrent.ListenableFuture
-keep class com.google.common.util.concurrent.** { *; }

# Firebase & Google Play Services Auth
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# Prevent obfuscation of Firestore POJO serialization
-keepclassmembers class com.smartexpense.models.** {
    public <init>();
    public <init>(...);
    !static !transient <fields>;
    public <methods>;
}
