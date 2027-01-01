#!/bin/bash
set -eu
core=$(realpath "$1")
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
inc="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include"
for dir in vulkan vk_video;do ln -s "$inc/$dir" "$tmp/$dir";done
unzip -q ../src/main/assets/dolphin-sys.zip -d "$tmp"
sed '/bytes.resize/,$d' psp-test.cpp > "$tmp/test.cpp"
cat >> "$tmp/test.cpp" <<'CPP'
bytes.resize(320);
for(auto [offset,value]:std::vector<std::pair<int,unsigned>>{{0,256},{72,0x80003100},{144,64},{224,0x80003100},{256,0x48000000}}){unsigned a=__builtin_bswap32(value);memcpy(bytes.data()+offset,&a,4);}
assert(boot(argv[1],"dol"));
assert(arena_vk::start(nullptr,false));
fprintf(stderr,"DOLPHIN DEVICE OK\n");
for(int i=0;i<10;i++)render();
fprintf(stderr,"DOLPHIN FRAMES %u\n",arena_vk::count.load());
assert(arena_vk::count>0&&!arena_vk::error);
shutdownCore();
}
CPP
g++ -DVK_TEST -std=c++17 -I. -I"$tmp" "$tmp/test.cpp" -ldl -l:libvulkan.so.1 -o "$tmp/probe"
cd "$tmp"
timeout -k 2 18 ./probe "$core"
