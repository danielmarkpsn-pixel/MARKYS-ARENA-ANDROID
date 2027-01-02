#!/bin/bash
# Headless: ordem contexto HW x load_game, env/VFS, quadro/áudio grandes.
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
g++ -std=c++17 -I. -shared -fPIC fake-core.cpp -o "$tmp/fake-core.so"
g++ -std=c++17 -I. hw-test.cpp -ldl -o "$tmp/hw-test"
for mode in early late; do
  mkdir -p "$tmp/$mode"
  "$tmp/hw-test" "$tmp/fake-core.so" "$mode" "$tmp/$mode"
done
