# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.juvenzhu.shortcutsidebar.data.**$$serializer { *; }
-keepclassmembers class com.juvenzhu.shortcutsidebar.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.juvenzhu.shortcutsidebar.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.juvenzhu.shortcutsidebar.update.**$$serializer { *; }
-keepclassmembers class com.juvenzhu.shortcutsidebar.update.** {
    *** Companion;
}
-keepclasseswithmembers class com.juvenzhu.shortcutsidebar.update.** {
    kotlinx.serialization.KSerializer serializer(...);
}
