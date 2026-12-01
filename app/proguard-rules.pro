# Keep the Shizuku provider entry point available to Android at runtime.
-keep class rikka.shizuku.ShizukuProvider { *; }

# Preserve the JNI names used by the native demonstration library.
-keepclasseswithmembernames class com.modzone.menu.MainActivity {
    native <methods>;
}
