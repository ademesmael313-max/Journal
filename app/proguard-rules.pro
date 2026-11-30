# Ledgerline – R8 / ProGuard rules
# Firebase and Play Services ship their own consumer rules; the entries below are safety nets.

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# kotlinx-coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Firebase (Auth + Cloud Firestore) and Google Play Services
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Google Sign-In
-keep class com.google.android.gms.auth.** { *; }

# Data-model enums are persisted to Firestore by name
-keepclassmembers enum com.ledgerline.journal.data.model.** { *; }
-keep class com.ledgerline.journal.data.model.** { *; }
