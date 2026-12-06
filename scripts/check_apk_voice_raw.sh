#!/usr/bin/env bash
# Fail if a release APK is missing bundled VoiceCue / instrument resources.
# AAPT2 shortens zip entry names (res/6z.mp3); check resources.arsc names instead.
set -euo pipefail

APK="${1:-}"
if [[ -z "$APK" || ! -f "$APK" ]]; then
  echo "usage: $0 <path-to.apk>" >&2
  exit 2
fi

REQUIRED=(
  zh_home_welcome
  zh_island_color
  zh_island_number
  zh_island_logic
  zh_island_home
  zh_color_hub_welcome
  zh_mix_red_yellow
  zh_mix_blue_yellow
  zh_mix_red_blue
  zh_feedback_great
  zh_feedback_retry
  zh_eye_care_sleep
  zh_exit_confirm
  en_home_welcome
  en_island_color
  en_island_number
  en_island_logic
  en_island_home
  en_color_hub_welcome
  en_mix_red_yellow
  en_mix_blue_yellow
  en_mix_red_blue
  en_feedback_great
  en_feedback_retry
  en_eye_care_sleep
  en_exit_confirm
  instrument_drum
  instrument_piano
  instrument_bell
)

TABLE=$(unzip -p "$APK" resources.arsc | strings -n 8)
MISSING=()
for key in "${REQUIRED[@]}"; do
  if ! grep -qxF "$key" <<< "$TABLE"; then
    MISSING+=("$key")
  fi
done

MP3_COUNT=$(unzip -Z1 "$APK" | grep -cE '\.mp3$' || true)

if (( ${#MISSING[@]} > 0 )); then
  echo "APK is missing bundled narration resource names: ${MISSING[*]}" >&2
  echo "--- raw-like strings in resources.arsc ---" >&2
  grep -E '^(zh_|en_|instrument_)' <<< "$TABLE" | sort -u >&2 || true
  exit 1
fi

if (( MP3_COUNT < 29 )); then
  echo "APK has only $MP3_COUNT mp3 files (need >= 29 VoiceCue+instrument cues)" >&2
  exit 1
fi

echo "OK: $APK contains ${#REQUIRED[@]} named cues ($MP3_COUNT mp3 files)"
