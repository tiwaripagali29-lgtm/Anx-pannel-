cmake_minimum_required(VERSION 3.22.1)
project(ffhack)

add_library(native SHARED native.cpp)
target_link_libraries(native log)
