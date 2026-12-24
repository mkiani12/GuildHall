# GuildHall R8 / ProGuard keep rules (SIZE-02)
# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Kotlin reflection metadata required by Moshi KotlinJsonAdapterFactory and Gson/Firestore models
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}

# Keep all Moshi-serialized game, multiplayer, card, mission, and profile models intact
-keep class com.example.games.**.model.** { *; }
-keep class com.example.core.cards.** { *; }
-keep class com.example.core.multiplayer.** { *; }
-keep class com.example.core.preparation.** { *; }
-keep class com.example.core.missions.** { *; }
-keep class com.example.core.achievements.** { *; }
-keep class com.example.core.profile.** { *; }
-keep class com.example.core.registry.** { *; }

# Moshi codegen adapters & KotlinJsonAdapterFactory
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keep class * implements com.squareup.moshi.JsonAdapter$Factory { *; }
-keep class com.squareup.moshi.** { *; }

# Room entities and generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Firebase Firestore / Auth / Credential Manager / Nearby Connections
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.nearby.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
