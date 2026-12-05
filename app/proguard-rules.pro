# Shizuku is called via reflection (Shizuku.newProcess is private in API 13+)
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.api.** { *; }
-keep class moe.shizuku.server.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**
