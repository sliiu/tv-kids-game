<div align="center">

<a href="https://forest.sliiu.app/"><img src=".github/logo-256.png" width="112" alt="Magic Forest Quest"></a>

<br>

# Magic Forest Quest

### A tactile 2.5D picture-book learning forest for Android TV, Tablets & Phones.

**Built for ages 2–6 — couch D-pad remote on TV, spoken answers in the current UI language, intuitive touch on tablets & phones.**<br>
9+ themed islands, a 4-tier 120-day (330-part) spiral curriculum, 9 UI languages,<br>
2,967 offline bilingual neural voice cues, and zero-reinstall JSON/image/audio hot-expansion.

[![Release](https://img.shields.io/github/v/release/sliiu/tv-kids-game?label=release&color=111111)](https://github.com/sliiu/tv-kids-game/releases/latest) [![Site](https://img.shields.io/badge/site-forest.sliiu.app-286646)](https://forest.sliiu.app/) [![License](https://img.shields.io/badge/license-MIT-111111)](LICENSE)<br>
![Android TV](https://img.shields.io/badge/Android%20TV-3DDC84?logo=android&logoColor=white) ![Android Tablet & Phone](https://img.shields.io/badge/Phone%20%26%20Tablet-38B6E8?logo=android&logoColor=white) ![API](https://img.shields.io/badge/minSdk-21-111111)

**[Download APK](https://github.com/sliiu/tv-kids-game/releases/latest)** &nbsp;·&nbsp; **[Site (forest.sliiu.app)](https://forest.sliiu.app/)** &nbsp;·&nbsp; **English** · [简体中文](README.zh-CN.md)

</div>

<br>

## Highlights

- **Android TV, Tablet & Phone Adaptive** — Native 10-foot D-pad remote play (`▲ ▼ ◀ ▶`, `OK`, `Back`, number keys `1–5`) on Smart TVs and boxes; after each quiz prompt kids can **say “left” / “the first one” in the current UI language** (filler-tolerant, no cross-language misfires); plus full touch & cutout-safe landscape scaling (`sensorLandscape`, `≥ 864×488dp` virtual canvas, 3D squishy toy-block press feedback, top-left `↩` back pill, tap-to-replay Bear prompt bubble, and touch/swipe/D-pad controls) on Android phones, tablets, and foldables. Automatically switches back to focus rings when a Bluetooth controller or keyboard is used.
- **9 Built-In Islands + External 10th+ Island Paging** — Zero-scroll `3×3` home grid covering **Color**, **Number**, **Logic**, **Animal**, **Vehicle**, **Dino**, **Garden**, **Weather**, and **Music** Islands, plus zero-reinstall external islands (official **Space Island** example) and a `9×2` **Sticker Home** wall with **17 talking die-cut stickers**.
- **4-Tier, 120-Day Spiral Curriculum (330 Daily Parts)** — Separate 30-day developmental paths for **Age 2**, **Age 3**, **Age 4**, and **Ages 5–6** (*Primary Theater Lesson → Ebbinghaus Flashback → Cross-Skill Treat*), complete with Montessori *Watch → Follow → Quiz* fading guidance and a `3×10` **30-Day Parent Skill Map**.
- **2,967 Offline Neural Voice Cues (`Lite` & `Full` Editions)** — **9 UI languages**, warm bilingual (*Serena* / 苏瑶) neural MP3 cues generated offline with **Qwen3-TTS-12Hz-1.7B** and indexed in `O(1)` memory, plus offline **Piper ONNX** dynamic TTS fallback.
- **Family Care** — Independent sibling profiles, a moonlit **Starry Eye-Care Rest Screen** with a parent math gate after daily sessions, and automatic low-RAM / legacy TV performance scaling ([`TvPerformanceProfile`](app/src/main/java/com/example/tvgame/ui/theme/TvPerformanceProfile.kt)).

## Install

Grab the latest APK from **[Releases](https://github.com/sliiu/tv-kids-game/releases/latest)** or directly from **[forest.sliiu.app](https://forest.sliiu.app/)**:

| Device | Recommended Release APK (`lite` Wi‑Fi on-demand / `full` 100% offline) |
| :--- | :--- |
| **Android Phone / Tablet / 64-bit 4K TV Box (`arm64-v8a`)** | `tv-kids-game-v*-lite-arm64-v8a.apk` (~26 MiB) · or `*-full-arm64-v8a.apk` (~81 MiB) |
| **32-bit Smart TV (`armeabi-v7a`: Xiaomi / Sony / TCL / Hisense)** | `tv-kids-game-v*-lite-armeabi-v7a.apk` (~25 MiB) · or `*-full-armeabi-v7a.apk` |
| **Universal (`armeabi-v7a` + `arm64-v8a` + `x86_64`)** | `tv-kids-game-v*.apk` (Lite Universal) · or `*-full-universal.apk` |

Sideload over `adb` (or open the downloaded APK directly on your Android phone/tablet):

```bash
adb install -r tv-kids-game-v*.apk
```

To **install on an Android TV and author custom questions or islands with an AI Agent**, copy the one-click prompt from **[forest.sliiu.app/#tutorial](https://forest.sliiu.app/#tutorial)**. It binds your TV IP and language, pointing your assistant at [`skills/tv-kids-game/SKILL.md`](skills/tv-kids-game/SKILL.md).

## Play & Extend Without Rebuilding

External content lives under `/sdcard/Android/data/com.example.tvgame/files/content/` — see [EXTERNAL_CONTENT.md](EXTERNAL_CONTENT.md):

- **`content/islands/*.json`** — Add a 10th+ themed island (such as the official `space_island.json` example) with automatic `◀ Islands 1/2 ▶` home paging (or horizontal swipe on touchscreens).
- **`content/images/*.png|*.webp`** — Custom 3D clay transparent illustrations (`<=512px` safe downsampling + `16 MB LruCache`).
- **`content/packs/*_manifest.json`** — Add new level cards (13 official example packs in [`content_pack_example/`](content_pack_example/)), or place same-named manifests at `content/` root to override built-in questions.
- **`content/audio/`** — External MP3/WAV/M4A/OGG voice cues indexed in `O(1)` memory. Use `python3 scripts/generate_external_audio.py` with cloud TTS (`edge-tts` / custom API), parent recordings, local `Qwen3-TTS`, or zero-MP3 on-device Piper TTS ([VOICE_ASSET_GUIDE.md](VOICE_ASSET_GUIDE.md)).

Further docs: [Product Intro](docs/PRODUCT_INTRO.en.md) · [3D Picture-Book Style](VISUAL_STYLE_3D.md) · [Levels by Chapter](LEVELS_BY_CHAPTER.md) · [Lite/Full Voice Packs](docs/TTS_VOICE_PACKS.md).

## Develop

Requires **JDK 17** and Android Studio (**minSdk 21**, **targetSdk 35**).

```bash
chmod +x gradlew
./gradlew :app:assembleLiteDebug
./gradlew :app:testLiteDebugUnitTest :app:testFullDebugUnitTest
```

Run `app` on an **Android TV (1080p)**, **Android Tablet**, or **Android Phone** emulator/device. After editing [`.github/magic-forest-logo.webp`](.github/magic-forest-logo.webp), regenerate launcher icons via `./scripts/render_app_icon.sh`.

### Regenerating Offline Storybook Voices (`Qwen3-TTS-12Hz-1.7B`)

Bundled `zh_*` / `en_*` voice cues (`app/src/main/res/raw/`), [`VoiceRawResources.kt`](app/src/main/java/com/example/tvgame/audio/VoiceRawResources.kt), and [`docs/ENGINE_VOICE_LINES.md`](docs/ENGINE_VOICE_LINES.md) are synthesized locally via **llama.cpp** (`brew install llama.cpp ffmpeg`) using [`ggml-org/Qwen3-TTS-12Hz-1.7B-Base-GGUF:Q8_0`](https://huggingface.co/ggml-org/Qwen3-TTS-12Hz-1.7B-Base-GGUF) (Apache-2.0) and the bundled `Serena` (苏瑶) reference voice (`scripts/voices/serena_suyao_ref.wav`):

```bash
./scripts/generate_voice_raw.sh                  # Incremental synthesis (Metal GPU + persistent Unix-socket workers)
python3 scripts/split_serena_voice_packs.py      # Shard 580 Tier-0 cues + 3 on-demand Lite ZIP voice packs
```

Pushing a **`v*`** tag builds and publishes Lite & Full release APKs + Serena voice pack ZIPs via [`.github/workflows/release.yml`](.github/workflows/release.yml) (debug-signed for direct sideloading; use your own keystore for store distribution).

## Trust & Limits

- External JSON changes what children see—only install packs you trust. Scenes run fixed native engines (`color_match`, `number_count`, `animal_world`, etc.); arbitrary code execution is not supported.
- After pushing external files via `adb`, **force-stop and reopen the app** so cold-start island/pack/audio indexing runs.

## License

[MIT](LICENSE) — Copyright (c) Sliiu Inc.
