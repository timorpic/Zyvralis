#!/bin/sh
# Builds the mihomo gomobile AAR consumed by the app module.
# Requires Go, JDK 17+, Android SDK and NDK.
set -eu

OUT_DIR=${1:-libs}
mkdir -p "$OUT_DIR"

export GO111MODULE=on
export GOPROXY="${GOPROXY:-https://proxy.golang.org,direct}"

# The module graph is pinned by go.mod and go.sum.
go mod download
go mod verify

# mihomo leaves constant.Version at its "1.10.0" placeholder unless the linker
# injects it; official builds pass the module version via -X.
MIHOMO_VERSION=$(go list -m -f '{{.Version}}' github.com/metacubex/mihomo)

GOMOBILE_VERSION=${GOMOBILE_VERSION:-v0.0.0-20261202152028-1141fba19917}
if ! command -v gomobile >/dev/null 2>&1; then
  go install "golang.org/x/mobile/cmd/gomobile@${GOMOBILE_VERSION}"
  go install "golang.org/x/mobile/cmd/gobind@${GOMOBILE_VERSION}"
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
  -ldflags="-s -w -X github.com/metacubex/mihomo/constant.Version=${MIHOMO_VERSION}" \
  -javapkg=cool.swise.zyvralis.bridge \
  -o "$OUT_DIR/zyvralis-core.aar" \
  .
