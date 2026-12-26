# GuildHall R8 / ProGuard keep rules (SIZE-01 / SIZE-02)
# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Kotlin reflection metadata required by Moshi KotlinJsonAdapterFactory and @JsonClass adapters
-keep class kotlin.Metadata { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}

# Moshi reflective & codegen serialized app DTOs (never blanket-keep third-party SDKs)
-keep class com.example.games.**.model.** { *; }
-keep class com.example.games.hokm.stats.** { *; }
-keep class com.example.core.storage.SavedLocalMatchRecord { *; }
-keep class com.example.core.storage.SavedLocalMatchSummary { *; }
-keep class com.example.core.storage.ActiveOnlineSessionPointer { *; }
-keep class com.example.core.multiplayer.model.** { *; }
-keep class com.example.core.multiplayer.nearby.NearbyWirePacket { *; }
-keep class com.example.core.preparation.GamePreparationState { *; }
-keep class com.example.core.preparation.GamePreparationAction { *; }
-keep class com.example.core.preparation.PreparationSeatState { *; }
-keep class com.example.core.preparation.PreparationTieBracket { *; }
-keep class com.example.core.preparation.PreparationColorOption { *; }
-keep class com.example.core.voice.VoiceSignalPacket { *; }
-keep class com.example.core.update.GitHubReleaseApiDto { *; }
-keep class com.example.core.update.GitHubReleaseAssetApiDto { *; }
-keep class com.example.core.cards.GuildDeckSkin { *; }
-keep class com.example.core.cards.GuildSuit { *; }
-keep class com.example.core.cards.GuildRank { *; }
-keep class com.example.core.cards.GuildPlayingCard { *; }

# Moshi codegen adapters & factory interfaces (third-party Moshi AAR supplies its own consumer rules)
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keep class * implements com.squareup.moshi.JsonAdapter$Factory { *; }

# Room entities and generated database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Firestore @Keep / @PropertyName annotated models (Firebase/Nearby/Credentials AARs supply their own consumer rules)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
