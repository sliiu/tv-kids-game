---
name: tv-kids-game
description: Install Magic Forest Quest on Android TV over adb, launch it, then optionally author and push external JSON question packs. Use when the user gives a TV IP, wants the kids app sideloaded, or asks to add/replace questions without rebuilding the APK.
metadata:
  requires:
    bins: ["adb", "curl"]
---

# Magic Forest Quest — TV install and questions

Android TV kids app, package `com.example.tvgame`. Two tracks: **A. Install + launch**, then **ask** whether to add questions; **B. External JSON** only after they say yes. Do not rebuild the APK for new questions.

Repo: https://github.com/sliiu/tv-kids-game

## Hard rules

1. Install the **current GitHub latest Release APK**. Resolve it at run time from `releases/latest`. Do not use a version, tag, or APK URL from the project site or from chat — it can be stale. Do not clone and compile unless that download fails or the user asks for a debug build.
2. After `adb install`, **you** launch the app. Do not wait for the user to find it in the TV app list.
3. After launch, **ask** whether to add or replace questions. Give the examples below. Do not write JSON until they say yes.
4. JSON only — no Kotlin/Compose unless they ask for a new game type.
5. After every content push: `am force-stop` then launch again.
6. One pack or one override per iteration.
7. Before writing JSON, read [`EXTERNAL_CONTENT.md`](../../EXTERNAL_CONTENT.md) and [`LEVELS_BY_CHAPTER.md`](../../LEVELS_BY_CHAPTER.md). Copy the nearest file under `app/src/main/assets/` or `content_pack_example/`.

## Constants

| | |
|--|--|
| Package | `com.example.tvgame` |
| Activity | `com.example.tvgame/.MainActivity` |
| Device content | `/sdcard/Android/data/com.example.tvgame/files/content/` |
| Game types | `color_match` `number_count` `number_compare` `logic_bear_sort` `color_mix` `music_listen` |
| New-card `plugin.categoryId` | `color` `number` `logic` `music` |
| Fruit ids | `red_apple` `yellow_banana` `blue_berry` `green_pear` `orange_fruit` `purple_grape` `pink_strawberry` |
| Mix `optionIds` / `resultId` | `orange` `green` `purple` |
| Listen `instrument` | `DRUM` `PIANO` `BELL` |
| Sort `initialOrder` | `LARGE` `MEDIUM` `SMALL` |

If the user (or the project site) already filled the TV IP, use it. Do not ask again unless connect fails. Ignore any release tag or APK URL they pasted.

Default ADB target: `{{TV_IP}}:5555` unless the IP already includes a port.

## A. Install and launch

1. **adb on the computer** — [platform-tools](https://developer.android.com/studio/releases/platform-tools) in `PATH`. Same Wi‑Fi as the TV.
2. **TV ADB (user, once)** — Developer options → USB debugging + network / wireless debugging. If they have not done this, walk them through the brand steps on the [project site](https://sliiu.github.io/tv-kids-game/#tutorial). Android 11+ wireless-only: `adb pair IP:PAIR_PORT` (6-digit code) then `adb connect IP:WIRELESS_PORT` — two different ports. Then they must tap **Allow** on the TV.
3. **Connect**
   ```bash
   adb kill-server && adb start-server
   adb connect {{TV_ADB}}
   adb devices -l
   ```
   Expect `{{TV_ADB}} device`. `unauthorized` → Allow on TV. `offline` → toggle network debugging. No route → same LAN / wrong IP.
4. **Download whatever GitHub calls latest** — asset name `tv-kids-game-v*.apk`, never `*-debug.apk`. Do not substitute a version.
   ```bash
   url=$(curl -fsSL -H "Accept: application/vnd.github+json" \
     https://api.github.com/repos/sliiu/tv-kids-game/releases/latest \
     | awk -F'"' '/"name":/ { name=$4 } /"browser_download_url":/ && name ~ /tv-kids-game-.*\.apk$/ && name !~ /debug/ { print $4; exit }')
   curl -fsSL -L -o /tmp/tv-kids-game.apk "$url"
   ```
   If `url` is empty, stop and say the latest release has no sideload APK.
5. **Install**
   ```bash
   adb -s {{TV_ADB}} install -r /tmp/tv-kids-game.apk
   ```
   Failures: unknown sources, uninstall old package, ABI mismatch.
6. **No narration** — follow [## TTS / voice fix](#tts--voice-fix) below; do not stop at “turn up volume” if focus ticks already work.
7. **Launch yourself**
   ```bash
   adb -s {{TV_ADB}} shell am start -n com.example.tvgame/.MainActivity
   ```
   Fallback: `adb -s {{TV_ADB}} shell monkey -p com.example.tvgame -c android.intent.category.LEANBACK_LAUNCHER 1`. D-pad move, OK enter, Back exit.

Debug-from-source (only if they ask, or release download failed): `./scripts/install_debug_apk.sh` then the same launch command.

## After install — ask before authoring

When the app is running, ask whether they want to **add or replace questions**. Do not generate JSON until yes. Offer copy-paste examples:

- “Add five age-3 counting-sheep questions as a new level card titled Spring counting.”
- “Replace Color Island level 1 with red / yellow / blue matching.”

If they skip, stop after install.

## B. Author questions (only after yes)

Ask 1–3 short parent-friendly questions per turn. Collect before writing files.

| Topic | Ask |
|-------|-----|
| Goal | New level card vs replace a built-in level? |
| Game | One of the six `gameType` values |
| Age | 2–6 → `ageMin` / `ageMax` |
| Language | JSON strings at least `zh` + `en` |
| Content | Theme, question count, chapters |
| Labels | Card title/subtitle only for a **new card** (`plugin` block) |

**JSON shapes** (copy nearest built-in, then edit):

- `color_match` — chapter files with `targetItemId` / `optionIds` from the fruit table; manifest + `itemsAsset: "color_match/items_fruits.json"`. Do not invent ids.
- `number_count` — chapters with `sheepCount` (prefer 1–6) and three integer `options` including the answer.
- `number_compare` — `rounds[]` with `left` / `right` counts.
- `logic_bear_sort` — `rounds[].initialOrder` is a permutation of LARGE/MEDIUM/SMALL.
- `color_mix` — `resultId` must be in `optionIds` (`orange|green|purple`).
- `music_listen` — `rounds[].instrument` only DRUM/PIANO/BELL.

**New card:** `generated_content/packs/<name>_manifest.json` with a `plugin` block (`id` unique, prefix `ext_`, never reuse `ext_summer_colors_example` unless they mean that sample). `categoryId` matches the island. Paths in the manifest are relative to the device `content/` root.

**Replace built-in:** same manifest filename as assets at `generated_content/` root (see the table in EXTERNAL_CONTENT.md), plus referenced chapter files.

Localized strings: short sentences a 3–5 year old can hear read aloud.

## C. Deploy

1. Write under `generated_content/` mirroring the device `content/` tree.
2. Valid JSON; unique English `id` / `plugin.id`.
3. Push:
   ```bash
   adb -s {{TV_ADB}} shell mkdir -p /sdcard/Android/data/com.example.tvgame/files/content
   ./scripts/push_content_dir.sh generated_content
   ```
   If the script has no `-s`, prefix commands with `adb -s {{TV_ADB}}` or `export ANDROID_SERIAL={{TV_ADB}}`.
4. Restart:
   ```bash
   adb -s {{TV_ADB}} shell am force-stop com.example.tvgame
   adb -s {{TV_ADB}} shell am start -n com.example.tvgame/.MainActivity
   ```
5. Tell them where to look: new card on the matching island, or the same built-in card with new questions.

## TTS / voice fix

When the user says there is **no voice**, **no read-aloud**, or **only a beep when moving focus**, use this section. Also use it during install support — do not confuse **narration** with **silent media volume**.

### Triage

| What they report | Likely cause | What to do first |
|------------------|--------------|------------------|
| Short **beep** on focus, but no welcome / question voice | Media volume OK; **narration** path broken. **v1.2.1 and older release APKs dropped `res/raw` mp3s** (`shrinkResources` + `getIdentifier`). Piper pack on disk can still be silent: **sherpa-onnx 2.x ignores `vits dataDir`**. | Sideload **current latest Release** (≥ 1.2.2: bundled zh/en MP3s). Do **not** stop at “install system TTS” if they already have a Piper pack. |
| No beep and no voice | **Media / video volume** muted | Raise TV **media** volume, then retest |
| One language silent | Missing `res/raw` for that lang + no TTS data | Try **Simplified Chinese**; add voice files or language pack |

Narration is handled by `KidsAudioManager`: play `res/raw/<langCode>_<rawKey>.mp3` via SoundPool when the file exists, else **TextToSpeech** fallback. Names: [`VOICE_ASSET_GUIDE.md`](../../VOICE_ASSET_GUIDE.md) and `VoiceCue`.

### Fix on the TV (guide the user)

1. **First: install the current latest Release APK** (recent builds ship zh/en cues under `res/raw` so core lines work **without TTS**). Then:
   ```bash
   adb -s {{TV_ADB}} shell am force-stop com.example.tvgame
   adb -s {{TV_ADB}} shell am start -n com.example.tvgame/.MainActivity
   ```
   Home screen should speak a welcome line.

2. **Still no narration but beeps work** (old APK or content that only uses TTS):
   - Install **Google Speech Services** (Google TV) or **iFlytek** voice (common on Chinese TVs).
   - **Xiaomi TV / Mi Box**: Settings → Additional settings → Language & input → **Text-to-speech output** → default engine → download **Chinese** voice data.
   - Other brands: Accessibility / Language → Text-to-speech — same idea.
   - `force-stop` and launch the game again.

3. **Optional adb** (may fail on some ROMs):
   ```bash
   adb -s {{TV_ADB}} shell am start -a android.speech.tts.engine.INSTALL_TTS_DATA
   ```

4. In-game language on the home screen should match bundled files (e.g. **简体中文** ↔ `zh_*` mp3).

### In-app TTS hardening (for agents — do not edit Kotlin unless user asks for a release fix)

`app/.../audio/KidsAudioManager.kt`:

- **AudioFocus** + TTS on **STREAM_MUSIC** (TV “media volume”).
- Prefer installed engines **`com.google.android.tts`**, iFlytek packages; Chinese **locale fallback** on `setLanguage`.
- **pendingTtsText** if TTS init is late; short delay before home welcome.
- UI **beeps** are separate from TTS (user often hears beep but not speech).

### Natural multilingual offline TTS (product direction)

For **natural** voice across all `AppLanguage` values without system TTS: **pre-recorded `res/raw`** for fixed lines + **Piper models (Sherpa-ONNX)** per language for dynamic text — not one universal eSpeak binary. Design: [`docs/EMBEDDED_TTS.md`](../../docs/EMBEDDED_TTS.md). Prefer **Wi‑Fi download per language** to keep the sideload APK small. Chinese pack URLs try a **China-reachable GitHub accelerator first** (`gh-proxy.com`), then GitHub origin; the zip SHA-256 in `voice_packs.json` is the integrity check. Many TVs still cannot reach either — then `adb push` the unzipped pack to `files/tts/zh/v1/` (see [`docs/TTS_VOICE_PACKS.md`](../../docs/TTS_VOICE_PACKS.md)).

### Regenerate voice assets / ship a new APK (only if user wants a build from source)

```bash
./scripts/generate_voice_raw.sh   # macOS: say + ffmpeg → app/src/main/res/raw
```

See [`VOICE_ASSET_GUIDE.md`](../../VOICE_ASSET_GUIDE.md). JSON `audioKey` / `promptAudioKey` map to `<lang>_<key>` raw files.

### Short prompts to ask

- “Do you hear a little beep when you move between islands?” — yes → latest APK or TTS engine.
- “Absolutely no sound at all?” — no → raise **media** volume.

## Start

Connect to `{{TV_ADB}}`, download and install the **current** `releases/latest` APK (not a named version), launch the app, then ask whether to add questions using the examples above.
