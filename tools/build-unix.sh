#!/usr/bin/env bash
# Build ShinobiMate for macOS (.dmg) or Linux (.deb / app-image) with jpackage.
# Run ON the target OS with a JDK 21+ (jpackage cannot cross-build).
#
#   tools/build-unix.sh mac            -> output/unix/ShinobiMate-<version>.dmg
#   tools/build-unix.sh linux          -> output/unix/shinobimate_<version>_amd64.deb
#   tools/build-unix.sh linux-image    -> output/unix/ShinobiMate/ (portable app-image)
#   add --public to include only packs listed in conf/public-packs.txt
#
# Platform notes (see docs/IMPLEMENTATION-1.0.md, Phase 10):
#   - macOS: uses the existing mac/ environment; window collision with other apps is limited.
#   - Linux X11: uses the x11/ environment (full features).
#   - Linux Wayland: compositors forbid global window positioning; companions fall back to the
#     "virtual" environment (a desktop-sized window). This is a Wayland limit, not a bug.
#   - Windows-only features (do-not-disturb probes, Ctrl+Alt+H hotkey, DPAPI key storage) degrade
#     gracefully: companions stay visible; the chat key is kept for the session only.
set -euo pipefail
TARGET="${1:-}"
PUBLIC="${2:-}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 21+}"
"$JAVA_HOME/bin/java" -version 2>&1 | head -1

MVN="tools/maven/apache-maven-3.9.9/bin/mvn"
"$MVN" -q clean package
VERSION="$(grep '^version=' target/classes/build-info.properties | cut -d= -f2 | sed 's/[^0-9.].*//')"
[ -n "$VERSION" ] || VERSION="0.9.5"

STAGE="output/unix/input"
rm -rf output/unix && mkdir -p "$STAGE"
cp target/ShinobiMate.jar "$STAGE/"

# Resources live next to the JAR inside the app image ($APPDIR), so -Dapp.dir=$APPDIR finds them.
APPDATA="$STAGE"
mkdir -p "$APPDATA/conf" "$APPDATA/img"
cp -R audio "$APPDATA/audio"
find conf -maxdepth 1 -type f \( -name 'language*.properties' -o -name 'schema*.properties' -o -name 'logging.properties' -o -name 'theme.properties' -o -name 'Mascot.xsd' \) -exec cp {} "$APPDATA/conf/" \;
for pack in img/*/; do
  name="$(basename "$pack")"
  [ -f "$pack/conf/actions.xml" ] && [ -f "$pack/conf/behaviors.xml" ] || continue
  if [ "$PUBLIC" = "--public" ] && ! grep -qx "$name" <(grep -v '^#' conf/public-packs.txt | sed 's/[[:space:]]//g'); then continue; fi
  cp -R "$pack" "$APPDATA/img/$name"
done
cp img/icon.png "$APPDATA/img/icon.png"
cp LICENSE NOTICE.md "$APPDATA/"
[ -d cosmetics ] && cp -R cosmetics "$APPDATA/cosmetics"

COMMON=(--name ShinobiMate --app-version "$VERSION" --input "$STAGE" --main-jar ShinobiMate.jar
        --main-class com.group_finity.mascot.Main --dest output/unix
        --java-options "-Dapp.dir=\$APPDIR" --java-options "-Xmx512m"
        --vendor "ShinobiMate" --description "Desktop companion")

case "$TARGET" in
  mac)
    "$JAVA_HOME/bin/jpackage" "${COMMON[@]}" --type dmg --icon conf/ShinobiMate.icns 2>/dev/null \
      || "$JAVA_HOME/bin/jpackage" "${COMMON[@]}" --type dmg
    ;;
  linux)
    "$JAVA_HOME/bin/jpackage" "${COMMON[@]}" --type deb --icon img/icon.png --linux-shortcut --linux-menu-group Utility
    ;;
  linux-image)
    "$JAVA_HOME/bin/jpackage" "${COMMON[@]}" --type app-image --icon img/icon.png
    ;;
  *)
    echo "usage: tools/build-unix.sh mac|linux|linux-image [--public]" >&2
    exit 2
    ;;
esac
echo "Done. Artifacts in output/unix/"
