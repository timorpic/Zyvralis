#!/bin/sh
# Builds the mihomo gomobile AAR consumed by the app module.
# Requires Go, JDK 17+, Android SDK and NDK.
set -eu

OUT_DIR=${1:-../app/libs}
mkdir -p "$OUT_DIR"

export GO111MODULE=on
export CGO_ENABLED=1
export GOOS=android

go mod tidy

if ! command -v gomobile >/dev/null 2>&1; then
  go install golang.org/x/mobile/cmd/gomobile@latest
  go install golang.org/x/mobile/cmd/gobind@latest
  export PATH="$PATH:$(go env GOPATH)/bin"
fi

gomobile init

gomobile bind \
  -target=android/arm64,android/arm,android/amd64 \
  -androidapi 26 \
  -javapkg=cool.swise.hoplink \
  -o "$OUT_DIR/hoplink-core.aar" \
  .
