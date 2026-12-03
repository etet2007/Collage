cmake_minimum_required(VERSION 3.22.1)
project(collage_jpeg C)
include(ExternalProject)
set(JPEG_SOURCE "${CMAKE_CURRENT_BINARY_DIR}/jpeg-source")
set(JPEG_BUILD "${CMAKE_CURRENT_BINARY_DIR}/jpeg-build")
set(JPEG_SIMD OFF)
# AArch64 guarantees NEON; enable libjpeg-turbo acceleration without a NASM dependency.
if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(JPEG_SIMD ON)
endif()
ExternalProject_Add(jpeg_dependency
    URL "${CMAKE_CURRENT_SOURCE_DIR}/vendor/libjpeg-turbo-3.1.3.tar.gz"
    URL_HASH SHA256=075920b826834ac4ddf97661cc73491047855859affd671d52079c6867c1c6c0
    SOURCE_DIR "${JPEG_SOURCE}" BINARY_DIR "${JPEG_BUILD}"
    CMAKE_ARGS
        -DCMAKE_TOOLCHAIN_FILE=${CMAKE_TOOLCHAIN_FILE}
        -DANDROID_ABI=${ANDROID_ABI}
        -DANDROID_PLATFORM=android-29
        -DCMAKE_BUILD_TYPE=Release
        -DCMAKE_POSITION_INDEPENDENT_CODE=ON
        -DCMAKE_MAKE_PROGRAM=${CMAKE_MAKE_PROGRAM}
        -DENABLE_SHARED=OFF -DENABLE_STATIC=ON
        -DWITH_TURBOJPEG=OFF -DWITH_JAVA=OFF -DWITH_SIMD=${JPEG_SIMD}
    BUILD_COMMAND ${CMAKE_COMMAND} --build <BINARY_DIR> --target jpeg-static --parallel 4
    INSTALL_COMMAND ""
    BUILD_BYPRODUCTS "${JPEG_BUILD}/libjpeg.a")
add_library(jpeg_library STATIC IMPORTED)
set_target_properties(jpeg_library PROPERTIES IMPORTED_LOCATION "${JPEG_BUILD}/libjpeg.a")
add_dependencies(jpeg_library jpeg_dependency)
add_library(collage_jpeg SHARED jpeg_writer.c)
add_dependencies(collage_jpeg jpeg_dependency)
target_include_directories(collage_jpeg PRIVATE "${JPEG_SOURCE}/src" "${JPEG_BUILD}")
target_compile_options(collage_jpeg PRIVATE -O2 -Wall -Wextra -Werror)
target_link_libraries(collage_jpeg jpeg_library)
