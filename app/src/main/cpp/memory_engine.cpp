#include <jni.h>
#include <android/log.h>

namespace {
constexpr const char* kLogTag = "ModZoneNative";
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_modzone_menu_MainActivity_nativeInit(JNIEnv*, jobject) {
    __android_log_print(
        ANDROID_LOG_INFO,
        kLogTag,
        "Native demonstration loaded; process memory operations are disabled."
    );
    return JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_modzone_menu_MainActivity_nativeReadInt(
    JNIEnv*,
    jobject,
    jint,
    jlong
) {
    __android_log_print(
        ANDROID_LOG_WARN,
        kLogTag,
        "nativeReadInt is an inert demonstration stub."
    );
    return 0;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_modzone_menu_MainActivity_nativeWriteInt(
    JNIEnv*,
    jobject,
    jint,
    jlong,
    jint
) {
    __android_log_print(
        ANDROID_LOG_WARN,
        kLogTag,
        "nativeWriteInt is an inert demonstration stub."
    );
    return JNI_FALSE;
}
