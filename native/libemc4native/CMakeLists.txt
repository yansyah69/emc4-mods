cmake_minimum_required(VERSION 3.22.1)
project(emc4native)

add_library(emc4native SHARED
    emc4_config.cpp
    emc4_inline_hook.cpp
    emc4_props.cpp
    emc4_art.cpp
    emc4_jni.cpp
)

find_library(log-lib log)
target_link_libraries(emc4native ${log-lib})
target_compile_options(emc4native PRIVATE -fvisibility=hidden -O2 -Wall)
