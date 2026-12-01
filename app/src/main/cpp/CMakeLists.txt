cmake_minimum_required(VERSION 3.22.1)

project(modzone_native LANGUAGES CXX)

add_library(
    modzone_native
    SHARED
    memory_engine.cpp
)

find_library(android-log log)

target_link_libraries(
    modzone_native
    ${android-log}
)
