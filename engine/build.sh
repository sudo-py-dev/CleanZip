#!/usr/bin/env bash
# Builds the engine from its source, as engine/README.md says. Needs the Android NDK, CMake and Java.
set -euo pipefail
[ -n "${ANDROID_NDK_HOME:-}" ] || { echo "Set ANDROID_NDK_HOME to the Android NDK r29."; exit 1; }
commit=0036c451ceea507c12636df561156155de26fe3a
version=26.06-2.4
place="$(cd "$(dirname "$0")" && pwd)/com/cleanzip/engine/sevenzipjbinding-android/$version"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
git init -q "$work/source"
git -C "$work/source" fetch -q --depth 1 https://github.com/borisbrodski/sevenzipjbinding "$commit"
git -C "$work/source" checkout -q FETCH_HEAD
# Java prints these into the engine's own list of facts, and then it cannot be built
env -u JAVA_TOOL_OPTIONS -u _JAVA_OPTIONS "$work/source/android/build-aar.sh" "$work/build"
cp "$work/build/sevenzipjbinding-android-$version.aar" "$place/"
echo "Ready. Write this SHA-256 into engine/README.md:"
sha256sum "$place/sevenzipjbinding-android-$version.aar"
