#!/usr/bin/env bash
# Runs Gradle in the version that gradle/wrapper/gradle-wrapper.properties names. It gets it once from gradle.org and
# checks it. The usual way needs a .jar in the project, and here everything can be read.
set -euo pipefail
cd "$(dirname "$0")"

value() { sed -n "s/^$1=//p" gradle/wrapper/gradle-wrapper.properties | sed 's/\\//g'; }
url=$(value distributionUrl)
wanted=$(value distributionSha256Sum)
[ -n "$url" ] && [ -n "$wanted" ] || { echo "The address or the SHA-256 of Gradle is missing."; exit 1; }

home="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/checked/$wanted"
if [ ! -d "$home" ]; then
  mkdir -p "$(dirname "$home")"
  work=$(mktemp -d "$(dirname "$home")/new-XXXXXX")
  trap 'rm -rf "$work"' EXIT
  echo "Getting $url"
  curl -fsSL --proto '=https' --retry 3 -o "$work/gradle.zip" "$url"
  found=$({ sha256sum "$work/gradle.zip" 2> /dev/null || shasum -a 256 "$work/gradle.zip"; } | cut -d ' ' -f 1)
  [ "$found" = "$wanted" ] || { echo "This is not the Gradle that was expected."; exit 1; }
  mkdir "$work/open"
  unzip -q "$work/gradle.zip" -d "$work/open"
  mv "$work"/open/gradle-* "$home"
  rm -rf "$work"
  trap - EXIT
fi
exec "$home/bin/gradle" "$@"
