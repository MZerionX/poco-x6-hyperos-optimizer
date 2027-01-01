#!/bin/sh
set -eu

DIR=$(cd "$(dirname "$0")" && pwd)
OUT_DIR="$DIR/../module/zygisk"
TMP_STUB="/tmp/android_arm64_stubs"
INC_DIR="$TMP_STUB/inc"
mkdir -p "$OUT_DIR" "$TMP_STUB" "$INC_DIR/sys"

cat << 'EOF' > "$INC_DIR/stdio.h"
#pragma once
typedef struct __sFILE FILE;
EOF

cat << 'EOF' > "$INC_DIR/sys/types.h"
#pragma once
#include <stdint.h>
#include <stddef.h>
typedef long ssize_t;
typedef long off_t;
typedef uint64_t dev_t;
typedef uint64_t ino_t;
EOF

# Minimal Android Bionic stub shared libraries so ld.lld emits clean DT_NEEDED: libc.so & liblog.so
cat << 'EOF' > "$TMP_STUB/libc_stub.c"
int open(const char *p, int f, ...) { return 0; }
long read(int fd, void *b, unsigned long c) { return 0; }
long write(int fd, const void *b, unsigned long c) { return 0; }
int close(int fd) { return 0; }
int access(const char *p, int m) { return 0; }
int getpagesize(void) { return 4096; }
void *mmap(void *a, unsigned long l, int p, int f, int fd, long o) { return 0; }
int mprotect(void *a, unsigned long l, int p) { return 0; }
void *memcpy(void *d, const void *s, unsigned long n) { return d; }
void *memset(void *s, int c, unsigned long n) { return s; }
unsigned long strlen(const char *s) { return 0; }
int strcmp(const char *a, const char *b) { return 0; }
int strncmp(const char *a, const char *b, unsigned long n) { return 0; }
const void *__system_property_find(const char *n) { return 0; }
int __system_property_get(const char *n, char *v) { return 0; }
EOF

cat << 'EOF' > "$TMP_STUB/liblog_stub.c"
int __android_log_print(int p, const char *t, const char *f, ...) { return 0; }
EOF

clang --target=aarch64-linux-android29 -ffreestanding -shared -fPIC -nostdlib -fuse-ld=lld \
  -Wl,-soname,libc.so -o "$TMP_STUB/libc.so" "$TMP_STUB/libc_stub.c"
clang --target=aarch64-linux-android29 -ffreestanding -shared -fPIC -nostdlib -fuse-ld=lld \
  -Wl,-soname,liblog.so -o "$TMP_STUB/liblog.so" "$TMP_STUB/liblog_stub.c"

JAVA_INC="/usr/lib/jvm/java-21-openjdk-amd64/include"
[ -d "$JAVA_INC" ] || JAVA_INC="/usr/lib/jvm/java-11-openjdk-amd64/include"

clang++ --target=aarch64-linux-android29 \
  -ffreestanding -nostdinc++ \
  -std=c++17 -O2 -fPIC -fvisibility=hidden \
  -fno-exceptions -fno-rtti -fno-use-cxa-atexit -fno-threadsafe-statics \
  -ffunction-sections -fdata-sections -Wall -Wextra \
  -I"$INC_DIR" -I"$JAVA_INC" -I"$JAVA_INC/linux" \
  -c "$DIR/main.cpp" -o "$TMP_STUB/main.o"

ld.lld -shared -o "$OUT_DIR/arm64-v8a.so" \
  --gc-sections -s -z max-page-size=16384 -z now -z relro \
  --hash-style=both \
  -soname arm64-v8a.so \
  "$TMP_STUB/main.o" \
  -L"$TMP_STUB" -lc -llog

echo "Built $OUT_DIR/arm64-v8a.so ($(wc -c < "$OUT_DIR/arm64-v8a.so") bytes)"
