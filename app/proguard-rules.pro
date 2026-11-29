# DAYFLOW keeps no reflection-driven surface except Room and Hilt, both of which ship their own rules.
# The rules below protect the two places where we rely on names at runtime.

# kotlinx.serialization generates serializers as nested classes; without this, release builds fail
# only at runtime, which is exactly the class of bug R8 rules exist to prevent.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.dayflow.**$$serializer { *; }
-keepclasseswithmembers class com.dayflow.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities are instantiated by generated code that references them by name in schema checks.
-keep class com.dayflow.data.db.entity.** { *; }

# The backup format is part of the user's data contract: keep its field names stable.
-keepclassmembers class com.dayflow.data.backup.** { <fields>; }

# Hilt navigation factories are looked up by generated names.
-keep class * extends androidx.hilt.navigation.compose.** { *; }
