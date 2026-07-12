cmake_minimum_required(VERSION 3.22.1)

project(yuanyin_audio LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

set(YUANYIN_AUDIO_CORE_SOURCES
    libdetecttone/legacy/NUM.cpp
    libdetecttone/legacy/NUM2.cpp
    libdetecttone/legacy/NUMcblas.cpp
    libdetecttone/legacy/NUMfft.cpp
    libdetecttone/legacy/NUMfft_core.cpp
    libdetecttone/legacy/NUMmachar.cpp
    libdetecttone/legacy/NUMMatrix.cpp
    libdetecttone/legacy/Pitch.cpp
    libdetecttone/legacy/Sound.cpp
    libdetecttone/legacy/Sound_to_Pitch.cpp
    libdetecttone/legacy/svm.cpp
    libdetecttone/legacy/svm_predict.cpp
    libdetecttone/legacy/svm_scale.cpp
    libdetecttone/legacy/test.cpp
    libdetecttone/legacy/TimeSoundAnalysis.cpp
)

add_library(yuanyin_audio_core SHARED ${YUANYIN_AUDIO_CORE_SOURCES})
target_include_directories(yuanyin_audio_core PUBLIC libdetecttone/legacy)
target_compile_options(yuanyin_audio_core PRIVATE -Wall -Wextra -Werror -Wno-unused-parameter)

add_library(yuanyin_audio_jni SHARED jni/audio_analysis_jni.cpp)
target_link_libraries(yuanyin_audio_jni PRIVATE yuanyin_audio_core)
target_compile_options(yuanyin_audio_jni PRIVATE -Wall -Wextra -Werror)

add_executable(yuanyin_audio_core_probe probe/audio_core_probe.cpp)
target_link_libraries(yuanyin_audio_core_probe PRIVATE yuanyin_audio_core)
