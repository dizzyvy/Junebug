#!/usr/bin/env bash
set -euo pipefail

package="com.junebug.emulator.debug"
activity="com.junebug.emulator.app.mobile.feature.main.MainActivity"
workspace="${GITHUB_WORKSPACE:?GITHUB_WORKSPACE is required}"
apk="${JUNEBUG_APK_PATH:?JUNEBUG_APK_PATH is required}"
temporary="${RUNNER_TEMP:?RUNNER_TEMP is required}"
output="$workspace/ui-verification"
reference="$output/references"
screenshots="$output/emulator"
comparisons="$output/comparisons"
device_files="/storage/emulated/0/Android/data/$package/files/ui-reference"
database_copy="$temporary/junebug-ui.db"

mkdir -p "$reference" "$screenshots" "$comparisons" "$temporary/ui-cover"

for reference_file in "$workspace"/ui-reference-assets/*.svg; do
    name="$(basename "$reference_file" .svg)"
    if [[ "$name" == "junebug-logo-reference" ]]; then
        rsvg-convert "$reference_file" --output "$reference/$name.png"
    else
        rsvg-convert --width 390 --height 844 "$reference_file" \
            --output "$reference/$name.png"
    fi
done

# The home design's two supplied card illustrations become deterministic cover fixtures.
convert "$reference/home-reference.png" -crop 167x150+21+254 +repage "$temporary/ui-cover/cover-one.png"
convert "$reference/home-reference.png" -crop 167x150+202+254 +repage "$temporary/ui-cover/cover-two.png"

adb shell wm size 390x844
adb shell wm density 160
adb shell settings put system font_scale 1.0
adb install -r "$apk"
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS
adb shell pm grant "$package" android.permission.RECORD_AUDIO
adb shell am force-stop "$package"
adb shell am start -W -n "$package/$activity"
sleep 5

# Let Room create its real version 10 schema, then seed only this disposable emulator.
adb shell am force-stop "$package"
adb exec-out run-as "$package" cat databases/junebug > "$database_copy"
if adb shell run-as "$package" test -f databases/junebug-wal; then
    adb exec-out run-as "$package" cat databases/junebug-wal > "$database_copy-wal"
fi
if adb shell run-as "$package" test -f databases/junebug-shm; then
    adb exec-out run-as "$package" cat databases/junebug-shm > "$database_copy-shm"
fi

adb push "$temporary/ui-cover/cover-one.png" /sdcard/junebug-ui-cover-one.png
adb push "$temporary/ui-cover/cover-two.png" /sdcard/junebug-ui-cover-two.png
adb shell mkdir -p "$device_files"
adb push "$temporary/ui-cover/cover-one.png" "$device_files/cover-one.png"
adb push "$temporary/ui-cover/cover-two.png" "$device_files/cover-two.png"

python3 "$workspace/.github/scripts/seed-junebug-ui-db.py" \
    "$database_copy" \
    "file://$device_files/cover-one.png" \
    "file://$device_files/cover-two.png"

adb shell run-as "$package" rm -f databases/junebug databases/junebug-wal databases/junebug-shm
adb shell "run-as $package sh -c 'cat > databases/junebug'" < "$database_copy"
adb shell am start -W -n "$package/$activity"
sleep 5
adb shell input keyevent KEYCODE_BACK
sleep 1
adb shell am start -W -n "$package/$activity"
sleep 3

assert_screen_text() {
    local expected="$1"
    local ui_dump="$temporary/junebug-ui-window.xml"
    adb shell uiautomator dump /sdcard/junebug-ui-window.xml >/dev/null 2>&1
    adb exec-out cat /sdcard/junebug-ui-window.xml > "$ui_dump"
    python3 - "$expected" "$ui_dump" <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

expected = sys.argv[1]
root = ET.parse(Path(sys.argv[2])).getroot()
visible_text = [node.get("text", "") for node in root.iter()]
if any("Pixel Launcher" in value for value in visible_text):
    raise SystemExit("Pixel Launcher overlay is covering the Junebug screen")
if not any(expected in value for value in visible_text):
    raise SystemExit(f"Expected {expected!r} in visible UI, found: {visible_text}")
print(f"Verified visible screen text: {expected}")
PY
}

capture() {
    local name="$1"
    local expected_text="$2"
    assert_screen_text "$expected_text"
    adb exec-out screencap -p > "$screenshots/$name.png"
    test -s "$screenshots/$name.png"
}

tap() {
    adb shell input tap "$1" "$2"
    sleep 2
}

# Home: launch state and recent-game carousel.
capture home Discover

# Systems: exercise bottom-tab navigation and show the seeded system card.
tap 242 777
capture systems Systems

# Favorites: exercise tab navigation, then activate its Discover button to open Systems.
tap 148 777
capture favorites "No favorites yet"
tap 195 517
capture favorites-discover-navigation Systems

# Settings: return Home, open the toolbar settings action, toggle Autosave, then scroll.
tap 54 777
tap 350 66
sleep 2
capture settings Settings
tap 334 408
capture settings-toggle-interaction Settings
adb shell input swipe 195 690 195 414 500
sleep 1
adb shell input swipe 195 690 195 414 500
sleep 1
adb shell input swipe 195 690 195 414 500
sleep 5
capture settings-scrolled "HD mode quality"

# Build paired and pixel-difference views for direct visual review.
for screen in home systems favorites settings settings-scrolled; do
    case "$screen" in
        settings-scrolled) reference_name="settings-scrolled-reference" ;;
        *) reference_name="$screen-reference" ;;
    esac
    montage "$reference/$reference_name.png" "$screenshots/$screen.png" \
        -tile 2x1 -geometry 390x844+8+0 "$comparisons/$screen-side-by-side.png"
    compare -metric MAE "$reference/$reference_name.png" "$screenshots/$screen.png" \
        "$comparisons/$screen-difference.png" 2> "$comparisons/$screen-mae.txt" || true
done

python3 - "$screenshots" <<'PY'
from pathlib import Path
import sys

directory = Path(sys.argv[1])
expected = {
    "home.png",
    "systems.png",
    "favorites.png",
    "settings.png",
    "settings-scrolled.png",
}
missing = sorted(name for name in expected if not (directory / name).is_file())
blank = sorted(name for name in expected if (directory / name).stat().st_size < 1000)
if missing or blank:
    raise SystemExit(f"Missing emulator screenshots: {missing}; incomplete screenshots: {blank}")
print("Captured all five required screen states:", ", ".join(sorted(expected)))
PY
