#!/usr/bin/env bash
# Builds the engine from its source, as engine/README.md says. Needs the Android NDK, CMake and Java.
set -euo pipefail
[ -n "${ANDROID_NDK_HOME:-}" ] || { echo "Set ANDROID_NDK_HOME to the Android NDK r29."; exit 1; }
# CMake 4 cannot build the binding any more. The Android SDK still has a CMake 3: sdkmanager "cmake;3.31.6"
[ -d "${ANDROID_HOME:-}/cmake/3.31.6" ] && PATH="$ANDROID_HOME/cmake/3.31.6/bin:$PATH"
cmake --version | grep -q "version 3\." || { echo "This needs CMake 3: sdkmanager \"cmake;3.31.6\""; exit 1; }

binding=0036c451ceea507c12636df561156155de26fe3a   # it has 7-Zip 26.06 inside
old=d3296e39e1f1f92c7b41c0c3848e65640428d42d       # 7-Zip 26.06
new=c1cca6e5e2f62b5db537c5ab7c2d918e6718cc9b       # 7-Zip 26.07
version=26.07-2.4

home="$(cd "$(dirname "$0")" && pwd)/com/cleanzip/engine"
android="$home/sevenzipjbinding-android/$version/sevenzipjbinding-android-$version.aar"
linux="$home/sevenzipjbinding-linux/$version/sevenzipjbinding-linux-$version.jar"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# Fetches one commit, and nothing else
fetch() {
  git init -q "$1"
  git -C "$1" fetch -q --depth 1 "$2" "$3"
  git -C "$1" checkout -q FETCH_HEAD
}
fetch "$work/source" https://github.com/borisbrodski/sevenzipjbinding "$binding"
fetch "$work/7zip" https://github.com/ip7z/7zip "$old"
git -C "$work/7zip" fetch -q --depth 1 https://github.com/ip7z/7zip "$new"

# The changes of the official 7-Zip. TarUpdate.cpp stays out: the binding already has the same repair
git -C "$work/7zip" diff --binary "$old" "$new" -- . ':!CPP/7zip/Archive/Tar/TarUpdate.cpp' > "$work/new.patch"
git -C "$work/source" apply --directory=7zip --ignore-whitespace --whitespace=nowarn "$work/new.patch"
sed -i "s/26\.06-2\.4)/$version)/" "$work/source/CMakeLists.txt"
sed -i "s/VERSION = \"26\.06-2\.4\"/VERSION = \"$version\"/" "$work/source/jbinding-java/src/net/sf/sevenzipjbinding/SevenZip.java"

# The binding leaves out the part that opens .zst files, but it has all that this part needs
sed -i 's|^\( *\)\(.*/Archive/\)XzHandler.cpp$|&\n\1\2ZstdHandler.cpp|' "$work/source/jbinding-cpp/CMakeLists.txt"
sed -i 's|^    Z("Z", false),$|&\n\n    ZSTD("zstd", false),|' "$work/source/jbinding-java/src/net/sf/sevenzipjbinding/ArchiveFormat.java"
grep -q "ZstdHandler.cpp" "$work/source/jbinding-cpp/CMakeLists.txt"
grep -q 'ZSTD("zstd"' "$work/source/jbinding-java/src/net/sf/sevenzipjbinding/ArchiveFormat.java"

# Java prints these into the engine's own list of facts, and then it cannot be built
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
"$work/source/android/build-aar.sh" "$work/build"
mkdir -p "$(dirname "$android")" "$(dirname "$linux")" "$work/jar"
cp "$work/build/sevenzipjbinding-android-$version.aar" "$android"

# The same for a computer with Linux, so that the tests run on what is in the app
cmake -S "$work/source" -B "$work/linux" -DCMAKE_BUILD_TYPE=Release > /dev/null
make -C "$work/linux" -j"$(nproc)" > /dev/null
cd "$work/jar"
jar xf "$work/linux/jbinding-java/sevenzipjbinding.jar"
jar xf "$work/linux/sevenzipjbinding-Linux-amd64.jar"
rm -rf META-INF
jar cf "$linux" .

echo "Ready. After a change of the version, look if the two .pom files have it too:"
sha256sum "$android" "$linux"
