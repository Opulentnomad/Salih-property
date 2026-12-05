#!/usr/bin/env bash
# Cross-compiles elboletaire/manga-downloader into
# app/src/main/jniLibs/arm64-v8a/libmangadownloader.so
#
#   UPSTREAM_REF=master|<tag>|<branch>   upstream ref to build (default: master)
#   UPSTREAM_REPO=<git url>              override the upstream repository
#   WORK_DIR=<dir>                       where the upstream is cloned
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
UPSTREAM_REPO="${UPSTREAM_REPO:-https://github.com/elboletaire/manga-downloader}"
UPSTREAM_REF="${UPSTREAM_REF:-master}"
WORK_DIR="${WORK_DIR:-$ROOT/build/upstream}"
OUT="$ROOT/app/src/main/jniLibs/arm64-v8a/libmangadownloader.so"

command -v go >/dev/null || { echo "go is not installed (Go 1.26+ required)" >&2; exit 1; }
# upstream's go.mod asks for 1.26; let the toolchain switch fetch it if needed
export GOTOOLCHAIN="${GOTOOLCHAIN:-auto}"

rm -rf "$WORK_DIR"
mkdir -p "$(dirname "$WORK_DIR")"
echo ">> cloning $UPSTREAM_REPO @ $UPSTREAM_REF"
git clone --depth 1 --branch "$UPSTREAM_REF" "$UPSTREAM_REPO" "$WORK_DIR" 2>/dev/null || {
  # a commit SHA cannot be used with --branch: fall back to a full fetch
  git clone "$UPSTREAM_REPO" "$WORK_DIR"
  git -C "$WORK_DIR" checkout "$UPSTREAM_REF"
}
VERSION="$(git -C "$WORK_DIR" rev-parse --short HEAD)"

# Android has no /etc/resolv.conf: add the DNS overlay (separate file, upstream untouched)
cp "$ROOT/scripts/go-overlay/android_dns.go" "$WORK_DIR/android_dns.go"

mkdir -p "$(dirname "$OUT")"
echo ">> building (go $(go env GOVERSION)) ..."
(
  cd "$WORK_DIR"
  CGO_ENABLED=0 GOOS=android GOARCH=arm64 go build -trimpath -tags nodynamic \
    -ldflags="-s -w -X 'github.com/elboletaire/manga-downloader/cmd.Version=$VERSION' -X 'github.com/elboletaire/manga-downloader/cmd.Tag=mangafold'" \
    -o "$OUT" .
)
chmod 755 "$OUT"
echo ">> done: $OUT ($(du -h "$OUT" | cut -f1)), upstream $VERSION"
