# Keep kotlinx.serialization serializers & models
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class net.robertoaiello.spiagge_italia_v2.data.remote.**$$serializer { *; }
-keepclassmembers class net.robertoaiello.spiagge_italia_v2.data.remote.** {
    *** Companion;
}

# Room entities
-keep class net.robertoaiello.spiagge_italia_v2.data.local.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# MapLibre
-dontwarn org.maplibre.**
-keep class org.maplibre.** { *; }
