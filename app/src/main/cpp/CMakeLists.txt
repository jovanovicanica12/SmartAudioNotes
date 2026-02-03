cmake_minimum_required(VERSION 3.22.1)
project("san")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(ROOT_DIR ${CMAKE_CURRENT_SOURCE_DIR})
set(GGML_DIR ${ROOT_DIR}/ggml)

# ---------------- Sanity checks ----------------
if(NOT EXISTS ${ROOT_DIR}/whisper.cpp)
    message(FATAL_ERROR "Ne nalazim whisper.cpp u ${ROOT_DIR}. Kopiraj: ~/whisper.cpp/src/whisper.cpp -> app/src/main/cpp/whisper.cpp")
endif()

if(NOT EXISTS ${ROOT_DIR}/whisper.h)
    message(FATAL_ERROR "Ne nalazim whisper.h u ${ROOT_DIR}. Kopiraj: ~/whisper.cpp/include/whisper.h -> app/src/main/cpp/whisper.h")
endif()

if(NOT EXISTS ${ROOT_DIR}/whisper-arch.h)
    message(FATAL_ERROR "Ne nalazim whisper-arch.h. Kopiraj: ~/whisper.cpp/src/whisper-arch.h -> app/src/main/cpp/whisper-arch.h (i ostale whisper-*.h iz src/)")
endif()

if(NOT EXISTS ${GGML_DIR}/src)
    message(FATAL_ERROR "Ne nalazim ggml/src u ${GGML_DIR}. Kopiraj ceo folder: ~/whisper.cpp/ggml -> app/src/main/cpp/ggml")
endif()

# ---------------- Whisper sources ----------------
# Ako si kopirala samo whisper.cpp + whisper-*.h, dovoljno je samo whisper.cpp
set(WHISPER_SOURCES
        ${ROOT_DIR}/whisper.cpp
        ${ROOT_DIR}/whisper_jni.cpp
)

# ---------------- GGML sources ----------------
file(GLOB GGML_C_SOURCES
        ${GGML_DIR}/src/*.c
)
file(GLOB GGML_CPP_SOURCES
        ${GGML_DIR}/src/*.cpp
)

# ggml-cpu (core)
file(GLOB GGML_CPU_SOURCES
        ${GGML_DIR}/src/ggml-cpu/*.c
        ${GGML_DIR}/src/ggml-cpu/*.cpp
)

# ---------------- Exclude problematic parts ----------------
# 1) repack => često pravi duple simbole (videla si ggml_quantize_mat_* duplikate)
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/repack\\.cpp$")

# 2) izbaci platform specifične / ekst. backendove (ne trebaju za Android CPU build)
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/hexagon/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/kleidiai/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/spacemit/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/amx/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/cuda/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/metal/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/opencl/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/vulkan/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/sycl/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/llamafile/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/wasm/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/riscv/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/loongarch/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/powerpc/.*")
list(FILTER GGML_CPU_SOURCES EXCLUDE REGEX ".*/s390/.*")

# 3) KLJUČNI FIX: arch folder NE SME ceo napolje.
#    Izbacujemo sve arch/* pa vraćamo samo ARM za Android ARM ABI.
file(GLOB GGML_CPU_ARCH_SOURCES
        ${GGML_DIR}/src/ggml-cpu/arch/*/*.c
        ${GGML_DIR}/src/ggml-cpu/arch/*/*.cpp
)

# prvo izbaci sve arch izvore (da ne uđe x86/…)
# (ne diramo GGML_CPU_SOURCES ovde jer arch fajlovi nisu u njemu – držimo ih odvojeno)
# a onda uslovno dodaj ARM

set(GGML_CPU_ARCH_SELECTED "")

if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "armeabi-v7a")
    file(GLOB GGML_CPU_ARCH_ARM
            ${GGML_DIR}/src/ggml-cpu/arch/arm/*.c
            ${GGML_DIR}/src/ggml-cpu/arch/arm/*.cpp
    )
    # izbacimo ARM repack ako postoji (dupli simboli sa core repack ili drugim implementacijama)
    list(FILTER GGML_CPU_ARCH_ARM EXCLUDE REGEX ".*/repack\\.cpp$")
    set(GGML_CPU_ARCH_SELECTED ${GGML_CPU_ARCH_ARM})
endif()

# ---------------- Build JNI shared lib ----------------
add_library(
        whisper_jni
        SHARED
        ${WHISPER_SOURCES}
        ${GGML_C_SOURCES}
        ${GGML_CPP_SOURCES}
        ${GGML_CPU_SOURCES}
        ${GGML_CPU_ARCH_SELECTED}
)

target_include_directories(whisper_jni PRIVATE
        ${ROOT_DIR}
        ${GGML_DIR}/include
        ${GGML_DIR}/src
        ${GGML_DIR}/src/ggml-cpu
        ${GGML_DIR}/src/ggml-cpu/arch/arm
)

# Definiši verzije da ne puca na GGML_VERSION/WHISPER_VERSION
target_compile_definitions(whisper_jni PRIVATE
        GGML_VERSION="unknown"
        GGML_COMMIT="unknown"
        WHISPER_VERSION="unknown"
        WHISPER_COMMIT="unknown"
)

# Android log
find_library(log-lib log)
target_link_libraries(whisper_jni ${log-lib} -latomic -lm)