#!/bin/sh
# Builds the mihomo gomobile AAR consumed by the app module.
# Requires Go, JDK 17+, Android SDK and NDK.
set -eu

OUT_DIR=${1:-../app/libs}
mkdir -p "$OUT_DIR"

export GO111MODULE=on
export CGO_ENABLED=1
export GOOS=android

export GOPROXY="${GOPROXY:-https://goproxy.cn,https://proxy.golang.org,direct}"

go mod tidy
# go.sum is generated here; the module graph is pinned by go.mod.
go mod download

if ! command -v gomobile >/dev/null 2>&1; then
  go install golang.org/x/mobile/cmd/gomobile@latest
  go install golang.org/x/mobile/cmd/gobind@latest
  export PATH="$PATH:$(go env GOPATH)/bin"
fi

gomobile init

# netgo avoids the cgo resolver, which does not build against NDK 28+ (socklen_t
# changed width). with_gvisor enables the gVisor TUN stack used at runtime.
gomobile bind \
  -target=android/arm64,android/arm,android/amd64 \
  -androidapi 26 \
  -tags netgo,with_gvisor \
  -javapkg=cool.swise.hoplink \
  -o "$OUT_DIR/hoplink-core.aar" \
  .
