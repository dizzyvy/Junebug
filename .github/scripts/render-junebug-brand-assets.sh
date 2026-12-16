#!/usr/bin/env bash
set -euo pipefail

workspace="${GITHUB_WORKSPACE:?GITHUB_WORKSPACE is required}"
output="${1:-$workspace/ui-verification/brand}"
mkdir -p "$output"

logo="$workspace/docs/assets/junebug-logo.svg"
rendered_logo="$RUNNER_TEMP/junebug-logo-social.png"
rsvg-convert --width 560 --height 331 "$logo" --output "$rendered_logo"
rsvg-convert "$workspace/docs/assets/junebug-logo-light.svg" \
    --output "$output/junebug-logo-light-preview.png"

convert -size 1280x640 xc:'#182235' \
    \( "$rendered_logo" \) -geometry +48+154 -composite \
    -fill '#DEF67C' -draw 'roundrectangle 690,180 706,460 8,8' \
    -font DejaVu-Sans-Bold -pointsize 40 -fill '#F3F5F8' \
    -gravity northwest -annotate +750+230 'Your retro library,' \
    -font DejaVu-Sans-Bold -pointsize 40 -fill '#DEF67C' \
    -annotate +750+292 'everywhere you play.' \
    -strip -define png:compression-level=9 \
    "$output/junebug-social-preview.png"

identify -regard-warnings -format '%m %w %h %b\n' "$output/junebug-social-preview.png"
size="$(wc -c < "$output/junebug-social-preview.png")"
if [[ "$size" -ge 1048576 ]]; then
    echo "Social preview is $size bytes; expected under 1 MB" >&2
    exit 1
fi
