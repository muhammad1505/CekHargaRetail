# R8 rules for CekHarga Retail.
#
# Compose, Room, CameraX, OkHttp, Retrofit and ML Kit ship consumer rules.
# Do not keep entire third-party packages here.

# WorkManager recreates the worker from its class name. Keep the constructor
# and class name so scheduled work survives a minified update.
-keep class app.cekhargaretail.data.SyncWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Enum names are persisted in Room. Renaming constants would make existing
# history, cart, price and report data unreadable after an update.
-keepclassmembers enum app.cekhargaretail.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Open Food Facts DTOs are filled by Gson reflection.
-keep class app.cekhargaretail.data.remote.** { *; }

# Readable crash reports.
-keepattributes SourceFile,LineNumberTable

-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
