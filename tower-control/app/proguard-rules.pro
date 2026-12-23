# Engine and app code use no reflection except kotlinx.serialization (generated serializers).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.saudinomad.towercontrol.** {
    *** Companion;
}
-keepclasseswithmembers class com.saudinomad.towercontrol.** {
    kotlinx.serialization.KSerializer serializer(...);
}
