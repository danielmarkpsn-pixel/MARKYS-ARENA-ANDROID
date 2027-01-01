#!/bin/bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
g++ -std=c++17 -I. multi-test.cpp -ldl -o "$tmp/diagnostic"
for f in cores/*.zip; do unzip -q "$f" -d "$tmp";done
cd "$tmp"
make -C Gearsystem-master/platforms/libretro -j4
make -C stella2014-libretro-master -j4
make -C bsnes-mercury-master -j4
(cd clownmdemu-libretro-master; gcc -std=gnu11 -O2 -fPIC -shared -Ilibretro-common/include unity.c -lm -o ../md.so)
./diagnostic "$tmp/Gearsystem-master/platforms/libretro/gearsystem_libretro.so" sms
./diagnostic "$tmp/stella2014-libretro-master/stella2014_libretro.so" a26
./diagnostic "$tmp/bsnes-mercury-master/bsnes_mercury_performance_libretro.so" sfc
./diagnostic "$tmp/md.so" md
