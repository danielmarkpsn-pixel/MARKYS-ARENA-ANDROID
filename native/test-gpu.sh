#!/bin/bash
set -eu
cd "$(dirname "$0")"
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
include="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include"
for dir in EGL GLES2 GLES3 KHR;do ln -s "$include/$dir" "$temp/$dir";done
g++ -DWL_EGL_PLATFORM -I. -I"$temp" -std=c++17 gpu-test.cpp -l:libEGL.so.1 -l:libGLESv2.so.2 -ldl -o "$temp/test"
EGL_PLATFORM=surfaceless "$temp/test"
