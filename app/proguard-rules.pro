# Keep kotlinx.serialization serializers & @Serializable models/NavKeys
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.banggaiterkini.app.**$$serializer { *; }
-keepclassmembers class com.banggaiterkini.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.banggaiterkini.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep WorkManager worker
-keep class com.banggaiterkini.app.notifications.NewsCheckWorker { *; }
