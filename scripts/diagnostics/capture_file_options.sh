#!/usr/bin/env bash
set -euo pipefail

# Run only in the disposable GitHub Actions emulator.
[[ "${GITHUB_ACTIONS:-}" == "true" ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]]

viewport="${1:-}"
case "$viewport" in
  320) resolution=640x1440 ;;
  390) resolution=780x1740 ;;
  800) resolution=1600x2200 ;;
  landscape) resolution=720x1280 ;;
  *) echo "Expected 320, 390, 800 or landscape" >&2; exit 2 ;;
esac

package=com.devbehindyou.atomicfilemanager
test_classes="$package.FileOptionsVisualCaptureTest,$package.CatalogVisualCaptureTest,$package.ViewerVisualCaptureTest"
output="build/file-options-visual/$viewport"
mkdir -p "$output"

adb shell wm size "$resolution"
adb shell wm density 320
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

if [[ "$viewport" == landscape ]]; then
  adb shell wm fixed-to-user-rotation enabled
  adb shell wm user-rotation lock 1
  rotation_ready=false
  for attempt in {1..15}; do
    displays="$(adb shell dumpsys input)"
    if grep -Eq 'Viewport INTERNAL: displayId=0,.*orientation=1,' <<< "$displays"; then
      rotation_ready=true
      break
    fi
    sleep 1
  done
  [[ "$rotation_ready" == true ]] || { echo "Landscape display rotation never took effect" >&2; exit 1; }
fi

states=(home tasks storage analysis settings files file-options view sort filter filter-end
  catalog-actions catalog-controls catalog-semantic-colors catalog-file-families catalog-feedback
  catalog-commands catalog-popup catalog-additional-states)
state_crop() {
  case "$1" in
    file-options|view|sort|filter|filter-end) echo popup ;;
    catalog-*) echo full ;;
    viewer-*) echo full ;;
    *) echo surface ;;
  esac
}
states+=(viewer-editor viewer-editor-dirty-exit viewer-markdown-reading viewer-markdown-raw
  viewer-archive-entries viewer-archive-review viewer-archive-destination)
for theme in light dark; do
  if [[ "$theme" == dark ]]; then
    adb shell cmd uimode night yes
  else
    adb shell cmd uimode night no
  fi
  for scale in 1.0 1.5; do
    variant="$output/$theme-$scale"
    mkdir -p "$variant"
    adb shell settings put system font_scale "$scale"
    adb shell am force-stop "$package"
    for state in "${states[@]}"; do
      crop="$(state_crop "$state")"
      adb shell run-as "$package" rm -f "files/atomic-file-options-visual/$state.png" \
        "files/atomic-file-options-visual/$state-$crop.png" \
        "files/atomic-file-options-visual/$state.txt"
    done
    adb shell am instrument -w -e captureAtomicFileOptions true -e class "$test_classes" \
      "$package.test/androidx.test.runner.AndroidJUnitRunner" | tee "$variant/instrumentation.log"
    grep -Fq 'OK (5 tests)' "$variant/instrumentation.log"
    for state in "${states[@]}"; do
      for extension in png txt; do
        remote_file="files/atomic-file-options-visual/$state.$extension"
        if ! adb shell run-as "$package" test -s "$remote_file"; then
          echo "Missing capture: $viewport $theme $scale $state.$extension" >&2
          exit 1
        fi
        adb exec-out run-as "$package" cat "$remote_file" > "$variant/$state.$extension"
        test -s "$variant/$state.$extension"
      done
      crop="$(state_crop "$state")"
      if [[ "$crop" != full ]]; then
        adb exec-out run-as "$package" cat "files/atomic-file-options-visual/$state-$crop.png" > "$variant/$state-$crop.png"
        test -s "$variant/$state-$crop.png"
      fi
      grep -Fxq "fontScale=$scale" "$variant/$state.txt"
      if [[ "$viewport" == landscape ]]; then
        grep -Fxq 'orientation=2' "$variant/$state.txt"
        grep -Fxq 'bitmapPx=1280x720' "$variant/$state.txt"
      else
        grep -Fxq 'orientation=1' "$variant/$state.txt"
        grep -Fxq "widthDp=$viewport" "$variant/$state.txt"
      fi
      ui_mode="$(awk -F= '$1 == "uiMode" {print $2}' "$variant/$state.txt")"
      [[ -n "$ui_mode" ]]
      if [[ "$theme" == dark ]]; then
        (( (ui_mode & 48) == 32 ))
      else
        (( (ui_mode & 48) == 16 ))
      fi
    done
    popup_count="$(sha256sum "$variant/"{file-options,view,sort,filter}-popup.png | cut -d ' ' -f 1 | sort -u | wc -l)"
    [[ "$popup_count" -eq 4 ]] || { echo "Duplicate popup images in $variant" >&2; exit 1; }
    surface_count="$(sha256sum "$variant/"*-surface.png | cut -d ' ' -f 1 | sort -u | wc -l)"
    [[ "$surface_count" -eq 6 ]] || { echo "Duplicate surface images in $variant" >&2; exit 1; }
    catalog_count="$(sha256sum "$variant/"catalog-{actions,commands,popup}.png | cut -d ' ' -f 1 | sort -u | wc -l)"
    [[ "$catalog_count" -eq 3 ]] || { echo "Missing or duplicate catalogue overlays in $variant" >&2; exit 1; }
    viewer_count="$(sha256sum "$variant/"viewer-*.png | cut -d ' ' -f 1 | sort -u | wc -l)"
    [[ "$viewer_count" -eq 7 ]] || { echo "Missing or duplicate viewer images in $variant" >&2; exit 1; }
  done
done
