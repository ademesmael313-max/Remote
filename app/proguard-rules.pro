# Syinix Remote — ProGuard rules
# Keep dadb (ADB client) reflection-free code; no extra rules needed.
-dontwarn org.bouncycastle.**
-keep class com.syinix.remote.** { *; }
