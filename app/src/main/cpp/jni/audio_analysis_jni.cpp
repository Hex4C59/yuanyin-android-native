#include <jni.h>

#include <array>
#include <mutex>

#include "test.h"

namespace {
constexpr jint kJniFailure = -1099;
std::mutex analysisMutex;

class UtfChars {
public:
    UtfChars(JNIEnv* env, jstring value)
        : env_(env), value_(value), chars_(value == nullptr ? nullptr : env->GetStringUTFChars(value, nullptr)) {}

    ~UtfChars() {
        if (chars_ != nullptr) env_->ReleaseStringUTFChars(value_, chars_);
    }

    const char* get() const { return chars_; }

private:
    JNIEnv* env_;
    jstring value_;
    const char* chars_;
};

jdoubleArray metricResult(JNIEnv* env, jint status, double value) {
    const std::array<jdouble, 2> result{static_cast<jdouble>(status), value};
    jdoubleArray output = env->NewDoubleArray(result.size());
    if (output != nullptr) env->SetDoubleArrayRegion(output, 0, result.size(), result.data());
    return output;
}

jdoubleArray detectSilence(JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(analysisMutex);
    UtfChars soundPath(env, path);
    if (soundPath.get() == nullptr) return metricResult(env, kJniFailure, 0.0);

    float front = 0.0f;
    float end = 0.0f;
    int legacyValue = kJniFailure;
    try {
        legacyValue = GetFrontEnd(soundPath.get(), &front, &end);
    } catch (...) {
        legacyValue = kJniFailure;
    }
    const std::array<jdouble, 4> result{
        legacyValue < 0 ? static_cast<jdouble>(legacyValue) : 0.0,
        static_cast<jdouble>(legacyValue),
        static_cast<jdouble>(front),
        static_cast<jdouble>(end),
    };
    jdoubleArray output = env->NewDoubleArray(result.size());
    if (output != nullptr) env->SetDoubleArrayRegion(output, 0, result.size(), result.data());
    return output;
}

jdoubleArray detectPitch(JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(analysisMutex);
    UtfChars soundPath(env, path);
    double value = 0.0;
    int status = kJniFailure;
    try {
        if (soundPath.get() != nullptr) status = DetectVoicePitch(soundPath.get(), &value);
    } catch (...) {
        status = kJniFailure;
    }
    return metricResult(env, status, value);
}

jdoubleArray detectDuration(JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(analysisMutex);
    UtfChars soundPath(env, path);
    double value = 0.0;
    int status = kJniFailure;
    try {
        if (soundPath.get() != nullptr) status = DetectVoiceDuration(soundPath.get(), &value);
    } catch (...) {
        status = kJniFailure;
    }
    return metricResult(env, status, value);
}

jdoubleArray detectStrength(JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(analysisMutex);
    UtfChars soundPath(env, path);
    double value = 0.0;
    int status = kJniFailure;
    try {
        if (soundPath.get() != nullptr) status = DetectVoiceStrength(soundPath.get(), &value);
    } catch (...) {
        status = kJniFailure;
    }
    return metricResult(env, status, value);
}

jintArray detectTone(
    JNIEnv* env,
    jobject,
    jstring path,
    jstring range,
    jstring feature,
    jstring scaled,
    jstring model) {
    std::lock_guard<std::mutex> lock(analysisMutex);
    UtfChars soundPath(env, path);
    UtfChars rangePath(env, range);
    UtfChars featurePath(env, feature);
    UtfChars scaledPath(env, scaled);
    UtfChars modelPath(env, model);
    int value = 0;
    int status = kJniFailure;
    if (soundPath.get() != nullptr && rangePath.get() != nullptr && featurePath.get() != nullptr &&
        scaledPath.get() != nullptr && modelPath.get() != nullptr) {
        try {
            status = DetectToneWithResources(
                soundPath.get(), rangePath.get(), featurePath.get(), scaledPath.get(), modelPath.get(), &value);
        } catch (...) {
            status = kJniFailure;
        }
    }

    const std::array<jint, 2> result{status, value};
    jintArray output = env->NewIntArray(result.size());
    if (output != nullptr) env->SetIntArrayRegion(output, 0, result.size(), result.data());
    return output;
}

const JNINativeMethod methods[] = {
    {"nativeDetectSilence", "(Ljava/lang/String;)[D", reinterpret_cast<void*>(detectSilence)},
    {"nativeDetectPitch", "(Ljava/lang/String;)[D", reinterpret_cast<void*>(detectPitch)},
    {"nativeDetectDuration", "(Ljava/lang/String;)[D", reinterpret_cast<void*>(detectDuration)},
    {"nativeDetectStrength", "(Ljava/lang/String;)[D", reinterpret_cast<void*>(detectStrength)},
    {"nativeDetectTone", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)[I", reinterpret_cast<void*>(detectTone)},
};
}  // namespace

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    jclass bindings = env->FindClass("com/yuanyin/children/core/audio/analysis/JniVoiceAnalysisBindings");
    if (bindings == nullptr) return JNI_ERR;
    if (env->RegisterNatives(bindings, methods, sizeof(methods) / sizeof(methods[0])) != JNI_OK) return JNI_ERR;
    return JNI_VERSION_1_6;
}
