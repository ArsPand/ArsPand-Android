#!/usr/bin/env bash
# Builds ArsPandCore (with the patched BoringSSL, netRectorClient and RizWEB in one archive) for every Android ABI and puts
# the result where app/src/main/jni/Android.mk expects it:  app/native/core/<abi>/{include,lib/libArsPandCore_full.a}
#
#   scripts/build-core-android.sh <path of the ArsPandCore sources> [abi ...]
#
# Needs: ANDROID_NDK_HOME (NDK r27), cmake >= 3.22, git, ninja or make.
set -euo pipefail

CORE_DIR="${1:?usage: $0 <ArsPandCore dir> [abi ...]}"
shift || true
ABIS=("$@")
[ ${#ABIS[@]} -eq 0 ] && ABIS=(armeabi-v7a arm64-v8a x86 x86_64)

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CORE_DIR="$(cd "$CORE_DIR" && pwd)"
NDK="${ANDROID_NDK_HOME:?set ANDROID_NDK_HOME to the NDK directory}"
TOOLCHAIN="$NDK/build/cmake/android.toolchain.cmake"
[ -f "$TOOLCHAIN" ] || { echo "no NDK toolchain file: $TOOLCHAIN" >&2; exit 1; }
[ -f "$CORE_DIR/CMakeLists.txt" ] || { echo "$CORE_DIR is not an ArsPandCore checkout" >&2; exit 1; }

GENERATOR=()
command -v ninja >/dev/null 2>&1 && GENERATOR=(-G Ninja)

for abi in "${ABIS[@]}"; do
    echo "== ArsPandCore for $abi =="
    build="$ROOT/app/native/build/$abi"
    prefix="$ROOT/app/native/core/$abi"
    rm -rf "$prefix"
    cmake -S "$CORE_DIR" -B "$build" "${GENERATOR[@]}" \
        -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
        -DANDROID_ABI="$abi" \
        -DANDROID_PLATFORM=android-21 \
        -DANDROID_STL=c++_static \
        -DCMAKE_BUILD_TYPE=Release \
        -DARSPAND_BUILD_CLI=OFF \
        -DARSPAND_BUILD_TESTS=OFF \
        -DCMAKE_INSTALL_PREFIX="$prefix"
    cmake --build "$build" --parallel
    cmake --install "$build"
    [ -f "$prefix/lib/libArsPandCore_full.a" ] || { echo "libArsPandCore_full.a is missing for $abi" >&2; exit 1; }
    ls -l "$prefix/lib/libArsPandCore_full.a"
done
