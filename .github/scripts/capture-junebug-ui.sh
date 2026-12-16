#!/usr/bin/env bash
set -euo pipefail

package="com.junebug.emulator.debug"
activity="com.junebug.emulator.app.mobile.feature.main.MainActivity"
workspace="${GITHUB_WORKSPACE:?GITHUB_WORKSPACE is required}"
apk="${JUNEBUG_APK_PATH:?JUNEBUG_APK_PATH is required}"
temporary="${RUNNER_TEMP:?RUNNER_TEMP is required}"
output="$workspace/ui-verification"
reference="$output/references"
screenshots="$output/artifacts"
comparisons="$output/comparisons"
icon_previews="$output/icon-previews"
database_copy="$temporary/junebug-ui.db"
device_fixtures="/data/local/tmp/junebug-covers"
device_cover_directory="files/covers"

mkdir -p "$reference" "$screenshots" "$comparisons" "$icon_previews" "$temporary/ui-cover"

references=(
    home-reference
    systems-reference
    favorites-reference
    settings-reference
    settings-scrolled-reference
    junebug-logo-reference
)
captures=(home systems favorites settings settings-scrolled junebug-logo-reference)

for index in "${!references[@]}"; do
    source="$workspace/ui-reference-assets/${references[$index]}.svg"
    destination="$reference/${references[$index]}.png"
    if [[ "${references[$index]}" == "junebug-logo-reference" ]]; then
        rsvg-convert "$source" --output "$destination"
    else
        rsvg-convert --width 390 --height 844 "$source" --output "$destination"
    fi
done

# Neutral, deterministic fixture art keeps the capture free of commercial game art.
convert -size 167x150 xc:'#FFB955' \
    -stroke '#D7953D' -strokewidth 2 -fill none \
    -draw 'path "M112,0 L112,150 M122,0 L122,150 M132,0 L132,150 M142,0 L142,150 M112,42 L167,97 M112,72 L167,127"' \
    -stroke none -fill '#182235' -font DejaVu-Sans-Bold -pointsize 38 \
    -gravity center -annotate +0+0 'ONE' "$temporary/ui-cover/cover-one.png"
convert -size 167x150 xc:'#DEF67C' \
    -stroke '#B9D45F' -strokewidth 2 -fill none \
    -draw 'path "M112,0 L112,150 M122,0 L122,150 M132,0 L132,150 M142,0 L142,150 M112,42 L167,97 M112,72 L167,127"' \
    -stroke none -fill '#182235' -font DejaVu-Sans-Bold -pointsize 38 \
    -gravity center -annotate +0+0 'TWO' "$temporary/ui-cover/cover-two.png"

adb wait-for-device
boot_deadline=$((SECONDS + 180))
until [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
    if (( SECONDS >= boot_deadline )); then
        echo 'Timed out waiting for sys.boot_completed=1' >&2
        exit 1
    fi
    sleep 1
done

adb shell input keyevent KEYCODE_HOME
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
launcher_deadline=$((SECONDS + 120))
until adb shell dumpsys activity activities | tr -d '\r' | \
    grep -q 'mResumedActivity.*com.google.android.apps.nexuslauncher'; do
    if (( SECONDS >= launcher_deadline )); then
        echo 'Timed out waiting for Pixel Launcher to become the resumed home activity' >&2
        exit 1
    fi
    sleep 1
done
echo 'Pixel Launcher is resumed; allowing the emulator UI to settle.'
sleep 10

adb shell wm size 390x844
adb shell wm density 160
adb shell settings put system font_scale 1.0
adb install -r "$apk"
adb shell pm clear "$package"
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS
adb shell pm grant "$package" android.permission.RECORD_AUDIO
package_details="$(adb shell dumpsys package "$package")"
grep -q DEBUGGABLE <<< "$package_details" || {
    echo "Installed package $package is not debuggable" >&2
    exit 1
}
adb shell run-as "$package" id >/dev/null

adb shell rm -rf "$device_fixtures"
adb shell mkdir -p "$device_fixtures"
adb push "$temporary/ui-cover/cover-one.png" "$device_fixtures/cover-one.png"
adb push "$temporary/ui-cover/cover-two.png" "$device_fixtures/cover-two.png"
adb shell chmod -R a+rX "$device_fixtures"
adb shell run-as "$package" mkdir -p "$device_cover_directory"
adb shell run-as "$package" cp "$device_fixtures/cover-one.png" "$device_cover_directory/cover-one.png"
adb shell run-as "$package" cp "$device_fixtures/cover-two.png" "$device_cover_directory/cover-two.png"

mapfile -t device_cover_files < <(adb shell run-as "$package" ls -1 "$device_cover_directory" | tr -d '\r' | sort)
expected_cover_files=(cover-one.png cover-two.png)
if [[ "${#device_cover_files[@]}" -ne "${#expected_cover_files[@]}" ]] || \
    [[ "${device_cover_files[*]}" != "${expected_cover_files[*]}" ]]; then
    printf 'Unexpected fixture count/content: %s\n' "${device_cover_files[*]}" >&2
    exit 1
fi
echo "Verified ${#device_cover_files[@]} app-private cover fixtures in files/covers"

window_dump="$temporary/junebug-ui-window.xml"
read_ui_hierarchy() {
    adb shell uiautomator dump /data/local/tmp/junebug-ui-window.xml >/dev/null 2>&1 || return 1
    adb exec-out cat /data/local/tmp/junebug-ui-window.xml > "$window_dump"
}

wait_for_text() {
    local expected="$1"
    local timeout_seconds="${2:-30}"
    local deadline=$((SECONDS + timeout_seconds))
    while (( SECONDS < deadline )); do
        if read_ui_hierarchy && python3 - "$expected" "$window_dump" <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

expected = sys.argv[1]
root = ET.parse(Path(sys.argv[2])).getroot()
texts = [node.get("text", "") or node.get("content-desc", "") for node in root.iter()]
if any("Pixel Launcher" in text for text in texts):
    raise SystemExit(1)
if not any(expected in text for text in texts):
    raise SystemExit(1)
PY
        then
            return 0
        fi
        if grep -q "Pixel Launcher isn't responding" "$window_dump" 2>/dev/null; then
            echo 'Closing a nonresponsive Pixel Launcher dialog before retrying the app UI.' >&2
            adb shell am force-stop com.google.android.apps.nexuslauncher || true
            adb shell input keyevent KEYCODE_BACK
        fi
        sleep 0.5
    done
    echo "Timed out waiting for visible UI text: $expected" >&2
    if [[ -f "$window_dump" ]]; then cat "$window_dump" >&2; fi
    return 1
}

capture() {
    local name="$1"
    local expected_text="$2"
    wait_for_stable_ui "$expected_text"
    sleep 1
    read_ui_hierarchy
    cp "$window_dump" "$screenshots/$name-hierarchy.xml"
    adb exec-out screencap -p > "$screenshots/$name.png"
}

wait_for_stable_ui() {
    local expected="$1"
    local previous=""
    local stable_count=0
    local deadline=$((SECONDS + 20))
    while (( SECONDS < deadline )); do
        if wait_for_text "$expected" 3 && read_ui_hierarchy; then
            local current
            current="$(sha256sum "$window_dump" | cut -d ' ' -f 1)"
            if [[ "$current" == "$previous" ]]; then
                stable_count=$((stable_count + 1))
                if (( stable_count >= 2 )); then return 0; fi
            else
                previous="$current"
                stable_count=0
            fi
        fi
        sleep 0.5
    done
    echo "Timed out waiting for stable UI: $expected" >&2
    return 1
}

dismiss_immersive_prompt() {
    local deadline=$((SECONDS + 15))
    while (( SECONDS < deadline )); do
        if read_ui_hierarchy && grep -q 'text="Got it"' "$window_dump"; then
            adb shell input tap 330 190
            wait_for_stable_ui 'Junebug logo'
            return 0
        fi
        if grep -q 'Junebug logo' "$window_dump" 2>/dev/null; then return 0; fi
        sleep 0.5
    done
    return 0
}

tap_and_wait() {
    adb shell input tap "$1" "$2"
    wait_for_text "$3"
}

adb shell am start -W -n "$package/$activity"
if ! wait_for_text Discover 20; then
    adb shell input keyevent KEYCODE_BACK
    adb shell am start -W -n "$package/$activity"
    wait_for_text Discover
fi

# Seed Room only after its real schema exists, then relaunch the clean debug app.
adb shell am force-stop "$package"
adb exec-out run-as "$package" cat databases/junebug > "$database_copy"
if adb shell run-as "$package" test -f databases/junebug-wal; then
    adb exec-out run-as "$package" cat databases/junebug-wal > "$database_copy-wal"
fi
if adb shell run-as "$package" test -f databases/junebug-shm; then
    adb exec-out run-as "$package" cat databases/junebug-shm > "$database_copy-shm"
fi
app_files_directory="$(adb shell run-as "$package" pwd | tr -d '\r')/files"
python3 "$workspace/.github/scripts/seed-junebug-ui-db.py" \
    "$database_copy" \
    "file://$app_files_directory/covers/cover-one.png" \
    "file://$app_files_directory/covers/cover-two.png"
adb shell run-as "$package" rm -f databases/junebug databases/junebug-wal databases/junebug-shm
adb shell "run-as $package sh -c 'cat > databases/junebug'" < "$database_copy"
adb shell am start -W -n "$package/$activity"
if ! wait_for_text Discover 20; then
    adb shell input keyevent KEYCODE_BACK
    adb shell am start -W -n "$package/$activity"
    wait_for_text Discover
fi

# The six captures follow the six supplied references in their fixed order.
capture home Discover
tap_and_wait 242 777 'Browse your games by console'
capture systems 'Browse your games by console'
tap_and_wait 148 777 'No favorites yet'
capture favorites 'No favorites yet'
tap_and_wait 195 517 Systems
tap_and_wait 54 777 Discover
tap_and_wait 350 66 Preferences
capture settings Settings
tap_and_wait 334 408 'Autosave state'
wait_for_text 'Autosave state'
adb shell input swipe 195 690 195 414 500
wait_for_text 'HD mode quality'
adb shell input swipe 195 690 195 414 500
wait_for_text 'HD mode quality'
adb shell input swipe 195 690 195 360 500
capture settings-scrolled 'HD mode quality'
adb shell am start -W -n "$package/com.junebug.emulator.app.debug.DesignAssetPreviewActivity"
dismiss_immersive_prompt
capture junebug-logo-reference 'Junebug logo'
adb shell am start -W -n "$package/com.junebug.emulator.app.debug.DesignAssetPreviewActivity" --es mode icons
capture junebug-icon-previews 'Launcher icon previews'
for icon_file in legacy-mdpi.png legacy-mdpi-round.png legacy-hdpi.png legacy-hdpi-round.png \
    legacy-xhdpi.png legacy-xhdpi-round.png legacy-xxhdpi.png legacy-xxhdpi-round.png \
    legacy-xxxhdpi.png legacy-xxxhdpi-round.png launcher-preview-sheet.png; do
    adb exec-out run-as "$package" cat "files/icon-previews/$icon_file" > "$icon_previews/$icon_file"
done

# Compare the visible logo mark/wordmark crop from the supplied brand-board reference.
convert "$reference/junebug-logo-reference.png" -crop 545x140+100+150 +repage \
    -resize 330x78! "$temporary/junebug-logo-reference-crop.png"

comparison_screens=(home systems favorites settings settings-scrolled junebug-logo-reference)
comparison_references=(home-reference systems-reference favorites-reference settings-reference settings-scrolled-reference junebug-logo-reference-crop)
for index in "${!comparison_screens[@]}"; do
    screen="${comparison_screens[$index]}"
    reference_name="${comparison_references[$index]}"
    screenshot="$screenshots/$screen.png"
    if [[ "$screen" == "junebug-logo-reference" ]]; then
        reference_image="$temporary/junebug-logo-reference-crop.png"
        screenshot_image="$temporary/junebug-logo-capture-crop.png"
        convert "$screenshot" -crop 330x78+30+383 +repage "$screenshot_image"
    else
        reference_image="$reference/$reference_name.png"
        screenshot_image="$screenshot"
    fi
    montage "$reference_image" "$screenshot_image" -tile 2x1 -geometry +8+0 \
        -define png:compression-level=0 \
        "$comparisons/$screen-side-by-side.png"
    compare_status=0
    compare -metric MAE "$reference_image" "$screenshot_image" \
        -define png:compression-level=0 \
        "$comparisons/$screen-difference.png" 2> "$comparisons/$screen-mae.txt" || compare_status=$?
    if (( compare_status > 1 )) || ! grep -Eq '^[0-9]+([.][0-9]+)? \([0-9]+([.][0-9]+)?\)$' \
        "$comparisons/$screen-mae.txt"; then
        echo "Unable to compare $screen with its reference" >&2
        exit 1
    fi
    printf '%s: %s\n' "$screen" "$(cat "$comparisons/$screen-mae.txt")" \
        | tee -a "$GITHUB_STEP_SUMMARY"
done

for png in "$output"/**/*.png; do
    minimum_bytes=10000
    if [[ "$png" == "$icon_previews/legacy-"* ]]; then minimum_bytes=1; fi
    if [[ ! -s "$png" ]] || (( $(wc -c < "$png") < minimum_bytes )); then
        echo "Missing or under minimum PNG size: $png" >&2
        exit 1
    fi
    metadata="$(identify -regard-warnings -format '%m %w %h %k' "$png")"
    read -r format width height colors <<< "$metadata"
    if [[ "$format" != PNG || "$width" -lt 1 || "$height" -lt 1 || "$colors" -le 1 ]]; then
        echo "Malformed or single-colour PNG: $png ($metadata)" >&2
        exit 1
    fi
    echo "Validated $(basename "$png"): $width x $height, $colors colours"
done

echo 'All six ordered reference captures and comparison images are complete.' >> "$GITHUB_STEP_SUMMARY"
