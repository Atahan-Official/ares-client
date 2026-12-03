#include <jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <dlfcn.h>
#include <cstdlib>
#include <cstring>
#include <string>
#include <unistd.h>

#define LOG_TAG "AresNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static ANativeWindow* g_window = nullptr;
static void* g_pojav_exec_handle = nullptr;

typedef int (*JLI_Launch_t)(
    int argc, char** argv,
    int jargc, const char** jargv,
    int appclassc, const char** appclassv,
    const char* fullversion,
    const char* dotversion,
    const char* pname,
    const char* lname,
    jboolean javaargs,
    jboolean cpwildcard,
    jboolean javaw,
    jint ergo
);

extern "C" {

JNIEXPORT void JNICALL
Java_com_ares_client_nativeruntime_AresNativeBridge_nativeSetEnv(
    JNIEnv* env, jclass, jstring key, jstring value) {
    const char* k = env->GetStringUTFChars(key, nullptr);
    const char* v = env->GetStringUTFChars(value, nullptr);
    if (k && v) {
        setenv(k, v, 1);
    }
    if (k) env->ReleaseStringUTFChars(key, k);
    if (v) env->ReleaseStringUTFChars(value, v);
}

JNIEXPORT void JNICALL
Java_com_ares_client_nativeruntime_AresNativeBridge_nativeAttachSurface(
    JNIEnv* env, jclass, jobject surface) {
    if (g_window != nullptr) {
        ANativeWindow_release(g_window);
        g_window = nullptr;
    }
    if (surface != nullptr) {
        g_window = ANativeWindow_fromSurface(env, surface);
        LOGI("Attached ANativeWindow=%p (%dx%d)",
             g_window,
             ANativeWindow_getWidth(g_window),
             ANativeWindow_getHeight(g_window));
    }
}

JNIEXPORT void JNICALL
Java_com_ares_client_nativeruntime_AresNativeBridge_nativeDetachSurface(JNIEnv*, jclass) {
    if (g_window != nullptr) {
        ANativeWindow_release(g_window);
        g_window = nullptr;
        LOGI("Detached ANativeWindow");
    }
}

JNIEXPORT jint JNICALL
Java_com_ares_client_nativeruntime_AresNativeBridge_nativeLaunchJvm(
    JNIEnv* env, jclass, jstring jliPath, jobjectArray argsArray) {
    const char* jli = env->GetStringUTFChars(jliPath, nullptr);
    if (!jli) return -1;

    void* handle = dlopen(jli, RTLD_NOW | RTLD_GLOBAL);
    if (!handle) {
        LOGE("Failed to dlopen libjli (%s): %s", jli, dlerror());
        env->ReleaseStringUTFChars(jliPath, jli);
        return -2;
    }
    env->ReleaseStringUTFChars(jliPath, jli);

    auto jliLaunch = reinterpret_cast<JLI_Launch_t>(dlsym(handle, "JLI_Launch"));
    if (!jliLaunch) {
        LOGE("JLI_Launch symbol not found: %s", dlerror());
        return -3;
    }

    jsize argc = env->GetArrayLength(argsArray);
    char** argv = new char*[argc];
    for (jsize i = 0; i < argc; ++i) {
        auto jstr = static_cast<jstring>(env->GetObjectArrayElement(argsArray, i));
        const char* utf = env->GetStringUTFChars(jstr, nullptr);
        argv[i] = strdup(utf ? utf : "");
        if (utf) env->ReleaseStringUTFChars(jstr, utf);
        env->DeleteLocalRef(jstr);
    }

    LOGI("Invoking JLI_Launch with %d arguments", argc);
    int rc = jliLaunch(
        argc, argv,
        0, nullptr,
        0, nullptr,
        "1.8.0", "1.8",
        "java", "openjdk",
        JNI_FALSE, JNI_FALSE, JNI_FALSE, 0
    );

    for (jsize i = 0; i < argc; ++i) {
        free(argv[i]);
    }
    delete[] argv;
    return rc;
}

} // extern "C"
