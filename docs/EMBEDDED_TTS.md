# Natural multilingual offline voice

**[简体中文](EMBEDDED_TTS.zh-CN.md)**

For **natural** narration on Android TV without relying on system TTS (common on Xiaomi and other boxes), use a **two-layer** stack:

```text
Layer 1 — res/raw/<lang>_<key>.mp3   (fixed UI + VoiceCue; best quality, small)
Layer 2 — Piper via Sherpa-ONNX      (dynamic text per AppLanguage)
Layer 3 — System TextToSpeech        (fallback only)
```

Do **not** use eSpeak-ng if natural voice is the goal; it is multi-language in one binary but sounds robotic for kids content.

## Why Piper + Sherpa-ONNX

| Option | Naturalness | Multi-language | In APK |
|--------|-------------|----------------|--------|
| Pre-recorded MP3 | ★★★★★ | One file per lang + phrase | ✅ (~1–3 MB per language for core cues) |
| **Piper** (ONNX) | ★★★★ | **One model per language/voice** | ✅ or download on first use |
| System TTS | ★★–★★★★ | If user installed data | ❌ engine not bundled |
| eSpeak-ng | ★★ | One library, many langs | ✅ small |

[Sherpa-ONNX](https://github.com/k2-fsa/sherpa-onnx) runs Piper models on Android (API 21+) with a stable C API / JNI bindings.

## Map `AppLanguage` → Piper models

Use **medium** quality models (good balance for TV SoCs). Example Hugging Face / Piper names (verify checksums when pinning releases):

| AppLanguage | Suggested Piper voice (example) | Approx. size |
|-------------|----------------------------------|--------------|
| `ZH` | `zh_CN-huayan-medium` | ~30–50 MB |
| `ZH_TW` | `zh_TW-huayan-medium` or ZH model + phrasing | similar |
| `EN` | `en_US-lessac-medium` or `en_GB-alan-medium` | ~20–40 MB |
| `JA` | `ja_JP-...` medium tier | ~30+ MB |
| `KO` | `ko_KR-...` medium tier | ~30+ MB |
| `ES` / `FR` / `PT` | `es_ES-...`, `fr_FR-...`, `pt_BR-...` | each ~20–40 MB |
| `VI` | smaller community models; test quality | varies |

There is **no single ONNX file** that speaks all nine languages naturally. The app selects `model.onnx` + `tokens.txt` (and optional `espeak-ng-data` for some models) based on `KidsAudioManager` / `AppLanguage`.

## APK size strategy (recommended)

**Yes — optional Wi‑Fi voice packs; main APK does not ship ONNX.** Implemented catalog + downloader; see **[TTS_VOICE_PACKS.md](TTS_VOICE_PACKS.md)**.

1. **Main APK:** game + `res/raw` cues + `assets/tts/voice_packs.json` (URLs/versions only).
2. **Voice packs:** one zip per language on GitHub Release → downloaded to `files/tts/`.
3. Bundling all nine Piper models in the APK is usually **200 MB+**; on-demand keeps the sideload APK small.

## Integration sketch (`KidsAudioManager`)

Implemented in `KidsAudioManager.speakByKey`:

1. Play `res/raw/<lang>_<key>.mp3` via SoundPool when present (**Layer 1**). Release builds keep these files with static `R.raw` in `VoiceRawResources` plus `res/raw/keep.xml` (`isShrinkResources` would otherwise drop `getIdentifier`-only assets). CI/`assembleRelease` runs `scripts/check_apk_voice_raw.sh`.
2. If the language pack is on disk, queue **Piper**. `speak()` returning true only means work was **scheduled**. Empty PCM or a throw runs `onFailure` on the main thread so Layer 3 can still speak. **sherpa-onnx 2.0.3 ignores `vits dataDir`** — Piper may produce no audio until `GenerationConfig.phoneme_codepoints` is wired; do not treat “pack installed” as success.
3. System TextToSpeech last (optional on Xiaomi).

- **Threading:** synthesize off main thread; play PCM via `AudioTrack` `MODE_STREAM` (same `voiceAttributes` / AudioFocus as today).
- **Latency:** warm up engine when language changes; cache last sentence hash optional.
- **Kids tuning:** slightly slower `length_scale` / speed in Piper config (~0.9–0.95) for clarity.

## Naturalness for fixed lines

For welcome, islands, praise, retry lines:

1. **Best:** human recording → `res/raw` (see [`VOICE_ASSET_GUIDE.md`](../VOICE_ASSET_GUIDE.md)).
2. **Good automated:** generate MP3 with Piper **offline on a Mac/CI**, commit to `res/raw` (script can call `piper` CLI instead of `say`).
3. Use **live Piper in the app** only for **dynamic** JSON (`spokenPrompt`, option names, user-authored questions).

## JSON / external content

| Field | Natural approach |
|-------|------------------|
| `promptAudioKey` | Prefer MP3 in pack or `res/raw` |
| Long `zh` / `en` text only | Piper at runtime or pre-bake MP3 when pushing content |

## Licensing

- **Piper** / ONNX models: check each voice’s license on the model card (many are CC / permissive).
- **Sherpa-ONNX:** Apache 2.0.
- Ship `NOTICE` files for bundled models in `assets/tts/`.

## Implementation phases

1. **Done / ongoing:** `res/raw` zh + en via `scripts/generate_voice_raw.sh`; dual-track in `KidsAudioManager`.
2. **Next:** Add `EmbeddedPiperEngine` wrapper (Sherpa-ONNX AAR), load one EN model + one ZH model from `assets` for proof of concept.
3. **Then:** per-language download manager + UI on first use; expand `generate_voice_raw.sh` to optional Piper CLI for all `AppLanguage` cues.

## When helping users on TV

If they hear **beeps but no speech** on an **old** APK: latest Release with `res/raw` fixes most fixed lines without Piper.  
If **dynamic** lines are silent: need Release with Piper layer or system TTS installed — see [`skills/tv-kids-game/SKILL.zh-CN.md`](../skills/tv-kids-game/SKILL.zh-CN.md) TTS section.
