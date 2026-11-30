-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,AnnotationDefault

-keepclassmembers @kotlinx.serialization.Serializable class ro.pub.cs.systems.eim.trailbuddy.** {
    static ** Companion;
    public static ** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class ro.pub.cs.systems.eim.trailbuddy.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ro.pub.cs.systems.eim.trailbuddy.**$$serializer { *; }

-keepclassmembers class ro.pub.cs.systems.eim.trailbuddy.data.weather.** { *; }

-keep interface ro.pub.cs.systems.eim.trailbuddy.data.weather.OpenMeteoApi { *; }
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

-keep public class * extends androidx.fragment.app.Fragment { public <init>(); }

-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.jetbrains.annotations.**
