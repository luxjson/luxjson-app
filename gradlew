#!/usr/bin/env sh
set -eu
VERSION="9.6.0"
SHA256="bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01"

if command -v gradle >/dev/null 2>&1 && gradle --version 2>/dev/null | grep -q "Gradle $VERSION"; then
  exec gradle "$@"
fi

BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/luxjson-bootstrap/$VERSION"
BIN="$BASE/gradle-$VERSION/bin/gradle"
if [ ! -x "$BIN" ]; then
  mkdir -p "$BASE"
  ZIP="$BASE/gradle-$VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl --fail --location --retry 3 "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ZIP"
  else
    wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  fi

  if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL="$(sha256sum "$ZIP" | awk '{print $1}')"
  elif command -v shasum >/dev/null 2>&1; then
    ACTUAL="$(shasum -a 256 "$ZIP" | awk '{print $1}')"
  else
    echo "A SHA-256 utility is required to verify the Gradle distribution." >&2
    exit 1
  fi

  if [ "$ACTUAL" != "$SHA256" ]; then
    rm -f "$ZIP"
    echo "Gradle distribution checksum mismatch; refusing to execute it." >&2
    exit 1
  fi

  unzip -q -o "$ZIP" -d "$BASE"
  rm -f "$ZIP"
fi

exec "$BIN" "$@"
