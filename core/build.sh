#!/bin/sh
# Builds the mihomo gomobile AAR consumed by the app module.
# Requires Go, JDK 17+, Android SDK and NDK.
set -eu

OUT_DIR=${1:-../app/libs}
mkdir -p "$OUT_DIR"

export GO111MODULE=on

export GOPROXY="${GOPROXY:-https://proxy.golang.org,direct}"

go mod tidy
# go.sum is generated here; the module graph is pinned by go.mod.
go mod download

if ! command -v gomobile >/dev/null 2>&1; then
  go install golang.org/x/mobile/cmd/gomobile@latest
  go install golang.org/x/mobile/cmd/gobind@latest
  export PATH="$PATH:$(go env GOPATH)/bin"
fi

gomobile init

# The cgo resolver is kept enabled (no netgo): on Android the pure-Go resolver
# has no resolv.conf, and Tailscale resolves its control plane through Go's
# resolver. with_gvisor enables the gVisor TUN stack. cmfa switches sing-tun's
# Android package manager to a no-op instead of reading /data/system/packages.xml,
# which is not readable by normal apps.
gomobile bind \
  -target=android/arm64,android/arm \
  -androidapi 26 \
  -tags with_gvisor,cmfa \
  -ldflags="-s -w" \
  -javapkg=cool.swise.hoplink.bridge \
  -o "$OUT_DIR/hoplink-core.aar" \
  .
