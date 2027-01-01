CORE_DIR := nestopia-master
include $(CORE_DIR)/libretro/Makefile.common
TC := $(ANDROID_NDK_HOME)/toolchains/llvm/prebuilt/linux-x86_64/bin
CXX := $(TC)/aarch64-linux-android26-clang++
CC := $(TC)/aarch64-linux-android26-clang
FLAGS := -O2 -fPIC -DNDEBUG -DANDROID -D__LIBRETRO__ -DNST_NO_ZLIB $(INCFLAGS) -I$(CORE_DIR)/source
objs := $(SOURCES_CXX:.cpp=.o) $(SOURCES_C:.c=.o)
all: libarena_nes.so
libarena_nes.so: $(objs) bridge.o
	$(CXX) -shared -static-libstdc++ -Wl,-z,max-page-size=16384,--no-undefined -o $@ $^ -lz -llog
%.o: %.cpp
	$(CXX) $(FLAGS) -Wno-c++11-narrowing -std=c++17 -c $< -o $@
%.o: %.c
	$(CC) $(FLAGS) -std=gnu99 -c $< -o $@
core: $(objs)
