#!/bin/sh
# Fetch Dear ImGui, the debug overlay's UI library (port/linux/platform/imgui_overlay.cpp).
#
# The overlay needs the core and two of the backends: SDL2's events and GL ES 2's renderer
# (IMGUI_IMPL_OPENGL_ES2). The examples, docs and the other backends are not built, and are
# left out to keep the tree (and the CI cache) small.
set -eu

cd "$(dirname "$0")/.."

VERSION="${IMGUI_VERSION:-1.90.9}"
DEST="third_party/imgui"

if [ ! -f "$DEST/imgui.cpp" ]; then
    echo "fetching Dear ImGui $VERSION ..."
    mkdir -p third_party
    TMP="$(mktemp -d)"
    curl -fL --retry 3 -o "$TMP/imgui.tar.gz" \
        "https://github.com/ocornut/imgui/archive/refs/tags/v$VERSION.tar.gz"
    tar -xzf "$TMP/imgui.tar.gz" -C third_party
    mv "third_party/imgui-$VERSION" "$DEST"
    rm -rf "$TMP"
fi

rm -rf "$DEST/examples" "$DEST/docs" "$DEST/misc" "$DEST/.github"

echo "Dear ImGui ready at $DEST"
