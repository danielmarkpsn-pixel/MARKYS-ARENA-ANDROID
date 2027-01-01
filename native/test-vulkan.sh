#!/bin/bash
set -eu
core=$(realpath "$1")
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
include="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include"
for dir in vulkan vk_video;do ln -s "$include/$dir" "$tmp/$dir";done
cp -R ../src/main/assets/PPSSPP "$tmp/"
g++ -DVK_TEST -std=c++17 -I. -I"$tmp" psp-test.cpp -ldl -l:libvulkan.so.1 -o "$tmp/probe"
cd "$tmp"
timeout 40 ./probe "$core"
