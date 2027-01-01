#!/bin/bash
set -eu
core=$(realpath "${1:?Provide the Linux x86_64 PPSSPP libretro core}")
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cp -R ../src/main/assets/PPSSPP "$tmp/"
g++ -std=c++17 -I. psp-test.cpp -ldl -o "$tmp/probe"
cd "$tmp"
timeout 25 ./probe "$core"
