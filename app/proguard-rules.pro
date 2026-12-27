# Keep Kotlin/Java metadata for reflection and kotlinx.serialization
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# AndroidX DataStore Preferences Protobuf
# Required under R8 full mode because datastore-preferences 1.1.x omits consumer keep rules for GeneratedMessageLite.
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keep class androidx.datastore.preferences.PreferencesProto$** { *; }

# AndroidX Glance AppWidget Protobuf
-keepclassmembers class * extends androidx.glance.appwidget.protobuf.GeneratedMessageLite {
    <fields>;
}

# AndroidX Lifecycle AndroidViewModel (prevent R8 from dropping AndroidViewModel.<init>(Application))
-keep class androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Room Database & WorkManager Workers
-keep class it.unina.informatica.app.data.local.UninaDatabase { *; }
-keep class it.unina.informatica.app.data.local.UninaDatabase_Impl { *; }
-keep class it.unina.informatica.app.work.SyncAndNotifyWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# kotlinx.serialization models & generated serializers across the whole app
-keep class it.unina.informatica.app.data.model.** { *; }
-keepclassmembers class it.unina.informatica.app.** {
    *** Companion;
}
-keepclasseswithmembers class it.unina.informatica.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class it.unina.informatica.app.**$$serializer { *; }

# AndroidX Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Optional desktop/JP2 classes referenced by pdfbox-android
-dontwarn org.bouncycastle.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn org.apache.commons.logging.**
-dontwarn com.gemalto.jp2.**
