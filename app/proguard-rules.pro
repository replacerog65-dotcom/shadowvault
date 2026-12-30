# SQLCipher
-keep class net.zetetic.database.** { *; }

# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keepattributes *Annotation*
-keepattributes Signature

# Room — keep entity and DAO classes so reflection-based queries still work
-keep class com.shadowvault.models.** { *; }
-keep class com.shadowvault.data.local.** { *; }

# libphonenumber — contains heavy resources; keep all to avoid stripping
-keep class com.google.i18n.phonenumbers.** { *; }

# Preserve stack traces in crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile