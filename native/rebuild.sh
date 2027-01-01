#!/bin/bash
set -eu
cd "$(dirname "$0")"
echo '3fab14b53a8db9039ab20335518d007a0bfe3bd632029ad04a1477a93d67b2a4  nestopia-source.zip' | sha256sum -c -
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
unzip -q nestopia-source.zip -d "$dir"
cp Makefile bridge.cpp test.cpp "$dir/"
if [ "${1:-}" = test ]; then
  (cd "$dir"; make -C nestopia-master/libretro -j4
   g++ -std=c++17 -Inestopia-master/libretro/libretro-common/include test.cpp nestopia-master/libretro/nestopia_libretro.so -o smoke
   ./smoke)
else
  : "${ANDROID_NDK_HOME:?}"
  make -C "$dir" -j4
  cp "$dir/libarena_nes.so" ../src/main/jniLibs/arm64-v8a/
fi
