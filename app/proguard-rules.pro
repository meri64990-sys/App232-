# Aura Keyboard — release build (minification currently disabled in build.gradle.kts).
# Keep the IME service entry points intact if R8 is enabled later.
-keep class com.aurakeyboard.AuraInputMethodService { *; }
-keep class com.aurakeyboard.MainActivity { *; }
