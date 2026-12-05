#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.loomtag"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK (expected package: $APP_ID)..."
adb install -r "$APK"
adb shell pm path "$APP_ID"

dismiss_system_anr() {
  adb shell settings put global anr_show_background 0 || true
  adb shell wm dismiss-keyguard || true
  for _attempt in 1 2 3; do
    DUMP=$(adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb shell cat /sdcard/ui.xml 2>/dev/null || true)
    if echo "$DUMP" | grep -qE "aerr_close|Close app|isn't responding"; then
      echo "Dismissing Android system ANR dialog (attempt $_attempt)..."
      COORDS=$(python3 -c '
import re, sys
xml = sys.stdin.read()
for pat in [
    r"resource-id=\"android:id/aerr_close\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"",
    r"text=\"Close app\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"",
    r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\".{0,160}?aerr_close",
]:
    m = re.search(pat, xml)
    if m:
        x1, y1, x2, y2 = map(int, m.groups())
        print(f"{(x1+x2)//2} {(y1+y2)//2}")
        break
' <<< "$DUMP")
      if [ -n "$COORDS" ]; then
        adb shell input tap $COORDS || true
      else
        adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
      fi
      sleep 1
    else
      break
    fi
  done
}

dismiss_system_anr

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
  find . "$HOME/.maestro" -type f -name '[0-9][0-9]_*.png' -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

BUTTON_COUNT=$(find maestro-artifacts/buttons -maxdepth 1 -name '*.png' | wc -l)
echo "Collected $BUTTON_COUNT button screenshots in maestro-artifacts/buttons/"
if [ "$BUTTON_COUNT" -eq 0 ]; then
  echo "ERROR: No button screenshots were collected!"
  MAESTRO_EXIT=1
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
if kill -0 "$REC_PID" 2>/dev/null; then
  adb shell pkill -2 screenrecord || true
  wait "$REC_PID" || true
  sleep 2
fi
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

echo "=== Running 13-Language Emulator Screenshot Sweep ==="
I18N_EXIT=0
for LOCALE in "${LOCALES[@]}"; do
  echo "--- Testing locale: $LOCALE ---"
  adb logcat -c || true
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  sleep 1

  # 1. Home / Scan Lab screen
  dismiss_system_anr
  adb shell am start -W -n "$APP_ID/.MainActivity"
  sleep 3
  dismiss_system_anr
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # 2. Stain SOS screen via LaunchExtras intent
  adb shell am start -W -n "$APP_ID/.MainActivity" --es extra_launch_mode stain_sos
  sleep 2
  dismiss_system_anr
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_stain.png"

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_EXIT=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

echo "=== Generating Contact Sheets ==="
if ! python3 -c "import PIL" 2>/dev/null; then
  (sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil) \
    || python3 -m pip install --break-system-packages --quiet pillow
fi

python3 - <<'PY'
import glob
import math
import os
from PIL import Image, ImageDraw

def make_contact_sheet(pattern: str, out_path: str, cols: int = 4) -> None:
    paths = sorted(glob.glob(pattern))
    if not paths:
        print(f"No images for {pattern}")
        return
    thumb_w, thumb_h, label_h = 360, 760, 36
    rows = math.ceil(len(paths) / cols)
    sheet = Image.new("RGB", (cols * thumb_w, rows * (thumb_h + label_h)), (24, 24, 28))
    draw = ImageDraw.Draw(sheet)
    for idx, p in enumerate(paths):
        r, c = divmod(idx, cols)
        x, y = c * thumb_w, r * (thumb_h + label_h)
        try:
            with Image.open(p) as im:
                im_resized = im.convert("RGB").resize((thumb_w - 8, thumb_h - 8), Image.Resampling.LANCZOS)
                sheet.paste(im_resized, (x + 4, y + 4))
        except Exception as exc:
            draw.text((x + 12, y + 20), f"ERR: {exc}", fill=(255, 100, 100))
        label = os.path.basename(p)
        draw.text((x + 10, y + thumb_h + 6), label, fill=(235, 235, 240))
    sheet.save(out_path, optimize=True)
    print(f"Saved {out_path} ({len(paths)} tiles)")

make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
PY

if [ "$MAESTRO_EXIT" -ne 0 ]; then
  exit "$MAESTRO_EXIT"
fi
exit "$I18N_EXIT"
