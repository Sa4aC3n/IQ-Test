# =============================================================================
# R8 / ProGuard Configuration for IQ-Test (اختبر ذكاءك)
# Targeted, minimal keep rules for high Obfuscation, Shrinking & Optimization.
# =============================================================================

# Preserve line numbers and anonymized source file names for crash symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database: keep generated implementation & database class instantiated via reflection
-keep class com.example.data.local.AppDatabase { *; }
-keep class com.example.data.local.AppDatabase_Impl { *; }

# Keep BroadcastReceivers declared in AndroidManifest.xml (AAPT2 also keeps these)
-keep class com.example.util.BootReceiver { <init>(); }
-keep class com.example.util.DailyReminderReceiver { <init>(); }

# Enum values used via QuizCategory.valueOf(...) and DifficultyLevel.valueOf(...)
-keepclassmembers enum com.example.domain.model.QuizCategory {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.example.domain.model.DifficultyLevel {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.example.domain.model.QuizGameMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Remove any accidental debug Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
