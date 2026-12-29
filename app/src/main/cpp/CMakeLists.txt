cmake_minimum_required(VERSION 3.22)
project("animega_native")

add_library(animega_lua SHARED custom_button_lua.cpp)
target_link_libraries(animega_lua dl)
target_compile_features(animega_lua PRIVATE cxx_std_17)
