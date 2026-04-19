# Keep kotlinx.serialization generated classes
-keepattributes *Annotation*
-keepclassmembers,allowshrinking,allowobfuscation class kotlinx.serialization.** {
    *;
}
-keep,includedescriptorclasses class com.emergent.stryker.**$$serializer { *; }
-keepclassmembers class com.emergent.stryker.** {
    *** Companion;
}
-keepclasseswithmembers class com.emergent.stryker.** {
    kotlinx.serialization.KSerializer serializer(...);
}
