-keepattributes *Annotation*, InnerClasses
-keepclasseswithmembers class com.safeslot.app.model.** { *; }

# kotlinx.serialization generated serializers
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.safeslot.app.**$$serializer { *; }
