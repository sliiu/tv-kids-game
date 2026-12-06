# Optional TTS voice packs (outside the main APK)

**[简体中文](TTS_VOICE_PACKS.zh-CN.md)**

The main **tv-kids-game** APK ships:

- Game + `res/raw` short MP3 cues (welcome, islands, feedback, …)
- A catalog only: `app/src/main/assets/tts/voice_packs.json` (**no** Piper ONNX inside the APK)

Natural **dynamic** speech uses **Piper** ONNX voices (`zh_CN-huayan-medium` for Chinese, `en_US-lessac-medium` for English). On Android TV we load them with **sherpa-onnx** (JNI + espeak-ng G2P); there is no official Piper Android AAR for minSdk 21.

## Layout on device

After download:

```text
/sdcard/Android/data/com.example.tvgame/files/tts/<languageCode>/v<version>/
  model.onnx
  tokens.txt
  espeak-ng-data/     # Piper G2P (required for huayan, lessac, and most Piper voices)
  .installed          # contains version number
```

Code: `TtsVoicePackStorage`, `TtsVoicePackDownloader`, `PiperSherpaSpeaker`.

## One-command packaging scripts

```bash
# Chinese (outputs /tmp/tts_zh_v1.zip)
./scripts/pack_zh_tts.sh

# English (downloads vits-piper-en_US-lessac-medium, outputs /tmp/tts_en_v1.zip, and updates voice_packs.json)
./scripts/pack_en_tts.sh

# Upload to GitHub Release tag tts-packs-v1, then mirror the same zip to Aliyun OSS
gh release upload tts-packs-v1 /tmp/tts_en_v1.zip --clobber
OSS_TTS_BUCKET=oss://your-bucket/tts OSS_TTS_PUBLIC_BASE=https://your-bucket.oss-cn-hangzhou.aliyuncs.com/tts ./scripts/sync_tts_oss.sh
```

The TV races the OSS URL against the GitHub URL with a 32KB ranged read and remembers the winner for 7 days. Proxy URLs stay as fallbacks and are not raced. Put the OSS URL in `downloadUrl` and keep the GitHub URL in `downloadUrls`. A catalog change still needs a new APK.

## Publishing a pack (maintainers)

1. Pick a Piper **medium** voice for that language (see [EMBEDDED_TTS.md](EMBEDDED_TTS.md)).
2. Create a zip whose **root** is the pack (no wrapping folder). Keep `espeak-ng-data/` as a **subdirectory**:
   - `model.onnx`
   - `tokens.txt`
   - `espeak-ng-data/…`
   Set catalog `dataDir` to `espeak-ng-data`.
3. Compute SHA-256 of the zip (`pack_en_tts.sh` automates this and updates `voice_packs.json`).
4. Upload to **GitHub Release** (separate from the game APK), e.g. tag `tts-packs-v1` with asset `tts_en_v1.zip`.
5. Edit `voice_packs.json` for that `languageCode`:
   - `downloadUrl` — first HTTPS URL the TV tries (**China-reachable CDN / accelerator first**)
   - `downloadUrls` — extra mirrors (GitHub origin last). Same zip; SHA-256 still checked.
   - `sizeBytes` — file size (for progress UI)
   - `sha256` — lowercase hex (required for CDN mirrors)
   - bump `version` when you replace the zip (old dirs ignored)
6. Ship a **new game APK** only when the catalog changes (URLs/version), not when you add zips alone.

## App behaviour

| Situation | Speech for fixed cues | Speech for dynamic text |
|-----------|------------------------|-------------------------|
| No pack, has `res/raw` | MP3 | System TTS (or silent if no engine) |
| Pack downloaded | MP3 | Piper via sherpa-onnx (`PiperSherpaSpeaker`). If PCM is empty, fall through to system TTS — do not treat “pack on disk” as success. sherpa-onnx 2.x ignores `vits dataDir`; dynamic speech needs `phoneme_codepoints` or a 1.x engine. |

`TtsVoicePackDownloader.needsDownload(language)` is true when a URL is set and files are missing. Rapid D-pad focus changes cancel stale queued synthesis tasks so audio never lags behind the cursor.

## Permissions

`INTERNET` is required **only** for optional voice pack download, not for built-in gameplay.
