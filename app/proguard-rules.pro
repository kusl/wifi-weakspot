# Keep class and method names so stack traces in copied logs are readable without a mapping file.
# R8 still removes unused code and resources.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# kotlinx.serialization: keep generated serializers for our @Serializable models.
-keepclassmembers @kotlinx.serialization.Serializable class com.github.kusl.wifiweakspot.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.github.kusl.wifiweakspot.**$$serializer { *; }
