# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keep,includedescriptorclasses class qafila.**$$serializer { *; }
-keepclassmembers class qafila.** { *** Companion; }
-keepclasseswithmembers class qafila.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class qafila.** { *; }
-dontwarn org.slf4j.**
