#!/bin/bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
g++ -std=c++17 -I. next-test.cpp -ldl -o "$tmp/next"
for f in geo pcsx_rearmed parallel-n64;do unzip -q "cores/$f.zip" -d "$tmp";done
cd "$tmp"
make -C geolith-libretro-master/libretro -j4
make -C pcsx_rearmed-master -f Makefile.libretro -j4
make -C parallel-n64-master -j4 HAVE_OPENGL=0 HAVE_GLIDE64=0 HAVE_GLIDEN64=0 HAVE_GLN64=0 HAVE_RICE=0
timeout 40 ./next "$tmp/pcsx_rearmed-master/pcsx_rearmed_libretro.so" exe
timeout 40 ./next "$tmp/parallel-n64-master/parallel_n64_libretro.so" z64
timeout 40 ./next "$tmp/geolith-libretro-master/libretro/geolith_libretro.so" neo
