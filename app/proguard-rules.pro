# Keep kotlinx.serialization serializers & @Serializable models/NavKeys
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.example.banggaiterkini.**$$serializer { *; }
-keepclassmembers class com.example.banggaiterkini.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.banggaiterkini.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep WorkManager worker
-keep class com.example.banggaiterkini.notifications.NewsCheckWorker { *; }
