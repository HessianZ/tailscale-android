#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
core_commit=c4061bbe41ba97f1bafd5ea2a0c41deeb6dc781a
if [[ "$(git -C ../tailscale rev-parse HEAD)" != "$core_commit" ||
      -n "$(git -C ../tailscale status --porcelain)" ]]; then
    echo "Check out a clean ../tailscale at $core_commit." >&2
    exit 1
fi

export ANDROID_HOME="${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/28.2.13676358"
export GOTOOLCHAIN=local GOWORK=off
export GOBIN="$PWD/android/build/go/bin"
export PATH="$PWD/tool:$GOBIN:$PATH"

# Use the version stamp from the backport's validated AAR build.
export TS_VERSION_LONG=1.104.5-t73a48057a-gd8673104f
export TS_VERSION_GIT_HASH=73a48057aaf5f60e4f770b398e9b7af576b01dbe
export TS_VERSION_EXTRA_GIT_HASH=d8673104f600c05b8c20b64d0e70951ed670236a

mkdir -p "$GOBIN" android/libs
go run tailscale.com/cmd/mkversion > tailscale.version
go install golang.org/x/mobile/cmd/gomobile golang.org/x/mobile/cmd/gobind
gomobile bind -target android/arm64 -androidapi 26 \
    -tags "$(./build-tags.sh) ts_omit_cachenetmap" \
    -ldflags "-linkmode=external -extldflags=-Wl,-z,max-page-size=16384 $(./version-ldflags.sh)" \
    -o android/libs/libtailscale.aar ./libtailscale
