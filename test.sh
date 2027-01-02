#!/bin/bash
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -8); else compiler=(javac); fi
"${compiler[@]}" -d "$out" src/main/java/{ArtIndex,FileArt,GameFiles,DeckPlan,PadGeometry,DolphinAssets,Bios,Identity,Disc,Multi,Cartridge,Atari,Snake,Draughts,Blocks,Classic,Chess,Domino,Pool,Sweets,SpaceAttack}.java tests/*.java
for test in AtariTest Check Rules AllGames CartridgeTest MultiTest DiscTest RoutesTest BiosTest GpuTest PadTest DeckTest GameFilesTest ArtTest FileArtTest;do java -ea -cp "$out" com.markys.arena.$test;done
