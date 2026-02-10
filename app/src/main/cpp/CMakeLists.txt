cmake_minimum_required(VERSION 3.22.1)
project("san")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(ROOT_DIR ${CMAKE_CURRENT_SOURCE_DIR})
set(GGML_DIR ${ROOT_DIR}/ggml)

if(NOT EXISTS ${ROOT_DIR}/whisper.cpp)
    message(FATAL_ERROR "Ne nalazim whisper.cpp u ${ROOT_DIR}. Kopiraj: ~/whisper.cpp/src/whisper.cpp -> app/src/main/cpp/whisper.cpp")
endif()

if(NOT EXISTS ${ROOT_DIR}/whisper.h)
    message(FATAL_ERROR "Ne nalazim whisper.h u ${ROOT_DIR}. Kopiraj: ~/whisper.cpp/include/whisper.h -> app/src/main/cpp/whisper.h")
endif()

if(NOT EXISTS ${GGML_DIR}/CMakeLists.txt)
    message(FATAL_ERROR "Ne nalazim ggml/CMakeLists.txt u ${GGML_DIR}. Kopiraj ceo folder: ~/whisper.cpp/ggml -> app/src/main/cpp/ggml")
endif()

set(GGML_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_BENCH OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(GGML_INSTALL OFF CACHE BOOL "" FORCE)

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

add_subdirectory(${GGML_DIR} ${CMAKE_CURRENT_BINARY_DIR}/ggml_build)

add_library(
        whisper_jni
        SHARED
        ${ROOT_DIR}/whisper.cpp
        ${ROOT_DIR}/whisper_jni.cpp
)

target_include_directories(whisper_jni PRIVATE
        ${ROOT_DIR}
        ${GGML_DIR}/include
)

target_compile_definitions(whisper_jni PRIVATE
        GGML_USE_CPU
        GGML_VERSION="unknown"
        GGML_COMMIT="unknown"
        WHISPER_VERSION="unknown"
        WHISPER_COMMIT="unknown"
)

find_library(log-lib log)
find_library(dl-lib dl)

target_link_libraries(whisper_jni
        ggml
        ggml-cpu
        ${log-lib}
        ${dl-lib}
        atomic
        m
)