cmake_minimum_required(VERSION 3.22.1)
project("ares_native")

add_library(ares_native SHARED
    ares_jni_bridge.cpp
)

find_library(log-lib log)
find_library(android-lib android)

target_link_libraries(ares_native
    ${log-lib}
    ${android-lib}
    dl
)
