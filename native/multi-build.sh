#!/bin/bash
set -eu
cd "$(dirname "$0")"
ndk=${ANDROID_NDK_HOME:?}
tc=$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26
out=$PWD/../src/main/jniLibs/arm64-v8a
"$tc-clang++" -O2 -std=c++17 -static-libstdc++ -I. -shared -fPIC multi.cpp -Wl,-z,max-page-size=16384,--no-undefined -ldl -laaudio -landroid -lvulkan -lEGL -lGLESv3 -o "$out/libarena_multi.so"
if [ "${1:-}" = bridge ];then exit 0;fi
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
for file in cores/*.zip;do unzip -q "$file" -d "$dir";done
cd "$dir"
build(){
 (cd "$1"; "$ndk/ndk-build" NDK_PROJECT_PATH="$PWD" -j4 APP_ABI=arm64-v8a APP_PLATFORM=android-26 APP_SUPPORT_FLEXIBLE_PAGE_SIZES=true APP_STL=c++_static
 cp libs/arm64-v8a/libretro.so "$out/libmarkys_$2.so")
}
build Gearsystem-master/platforms/libretro sms
# SNES: três perfis do mesmo motor aberto embutidos (desempenho é o
# padrão; equilibrado e precisão máxima são escolha do jogador).
build bsnes-mercury-master/target-libretro sfc
(cd bsnes-mercury-master/target-libretro; "$ndk/ndk-build" NDK_PROJECT_PATH="$PWD" -j4 APP_ABI=arm64-v8a APP_PLATFORM=android-26 APP_SUPPORT_FLEXIBLE_PAGE_SIZES=true APP_STL=c++_static PROFILE=balanced
 cp libs/arm64-v8a/libretro.so "$out/libmarkys_sfc_balanced.so")
(cd bsnes-mercury-master/target-libretro; "$ndk/ndk-build" NDK_PROJECT_PATH="$PWD" -j4 APP_ABI=arm64-v8a APP_PLATFORM=android-26 APP_SUPPORT_FLEXIBLE_PAGE_SIZES=true APP_STL=c++_static PROFILE=accuracy
 cp libs/arm64-v8a/libretro.so "$out/libmarkys_sfc_accuracy.so")
build stella2014-libretro-master a26
build pcsx_rearmed-master psx
build parallel-n64-master n64
build geolith-libretro-master/libretro neo
cd clownmdemu-libretro-master
"$tc-clang" -O2 -std=gnu11 -Ilibretro-common/include -shared -fPIC unity.c -Wl,-z,max-page-size=16384,--no-undefined -lm -o "$out/libmarkys_md.so"
