#!/usr/bin/env bash
# Copy published Piper zips from GitHub Release tts-packs-v1 onto Aliyun OSS.
# The TV races this host against GitHub and keeps whichever returns the first 32KB.
#
# Required:
#   export OSS_TTS_BUCKET=oss://your-bucket/tts
# Optional:
#   export OSS_TTS_PUBLIC_BASE=https://your-bucket.oss-cn-hangzhou.aliyuncs.com/tts
#   export OSS_TTS_PACKS="tts_zh_v1.zip tts_en_v1.zip"
#
# Needs a valid `aliyun` login (`aliyun configure`) and `gh`.
set -euo pipefail

if [[ -z "${OSS_TTS_BUCKET:-}" ]]; then
  echo "Set OSS_TTS_BUCKET, for example oss://tv-kids-game/tts" >&2
  exit 1
fi

REPO="${OSS_TTS_REPO:-sliiu/tv-kids-game}"
TAG="${OSS_TTS_TAG:-tts-packs-v1}"
PACKS=(${OSS_TTS_PACKS:-tts_zh_v1.zip tts_en_v1.zip})
DEST_PREFIX="${OSS_TTS_BUCKET%/}"
WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

for name in "${PACKS[@]}"; do
  echo "Downloading $TAG/$name"
  gh release download "$TAG" --repo "$REPO" --pattern "$name" --dir "$WORKDIR" --clobber
  echo "Uploading to $DEST_PREFIX/$name"
  aliyun oss cp "$WORKDIR/$name" "$DEST_PREFIX/$name" -f --meta "Content-Type:application/zip"
  if [[ -n "${OSS_TTS_PUBLIC_BASE:-}" ]]; then
    echo "Public URL: ${OSS_TTS_PUBLIC_BASE%/}/$name"
  fi
done

echo "Put each public URL first in voice_packs.json downloadUrl, keep the GitHub URL in downloadUrls, then ship a new APK."
