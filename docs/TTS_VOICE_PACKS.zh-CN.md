# 可选语音包（不进主 APK）

**[English](TTS_VOICE_PACKS.md)**

可以。**主包不带 Piper 模型**，只在 Wi‑Fi 下按需下载。

语音本身是 **Piper**（中文 `zh_CN-huayan-medium`、英文 `en_US-lessac-medium` ONNX）。**sherpa-onnx** 只是 Android 上跑这个 ONNX 的 JNI 引擎（含 espeak-ng 注音）——Piper 官方没有适合 TV minSdk 21 的 AAR。

## 主 APK 里有什么

- 游戏本体 + 各语言 **`res/raw` 短配音**（欢迎语、岛屿、鼓励等）
- **`assets/tts/voice_packs.json`**：清单（语言、版本、下载地址、SHA-256、G2P 参数），**不含**大模型文件

## 设备上的位置

```text
/sdcard/Android/data/com.example.tvgame/files/tts/<languageCode>/v1/
  model.onnx
  tokens.txt
  espeak-ng-data/
  .installed
```

实现类：`TtsVoicePackDownloader`、`TtsVoicePackStorage`、`PiperSherpaSpeaker`。

## 一键打包中文 / 英文语音包

```bash
# 中文（产出 /tmp/tts_zh_v1.zip）
./scripts/pack_zh_tts.sh

# 英文（下载 vits-piper-en_US-lessac-medium，产出 /tmp/tts_en_v1.zip 并自动回填 voice_packs.json）
./scripts/pack_en_tts.sh

# 上传到 GitHub Release (tag: tts-packs-v1)，再把同一份 zip 同步到阿里云 OSS
gh release upload tts-packs-v1 /tmp/tts_en_v1.zip --clobber
OSS_TTS_BUCKET=oss://your-bucket/tts OSS_TTS_PUBLIC_BASE=https://your-bucket.oss-cn-hangzhou.aliyuncs.com/tts ./scripts/sync_tts_oss.sh
```

电视会同时请求 OSS 和 GitHub 的前 32KB，谁先返回就用谁，结果记住 7 天。代理地址只作兜底，不参与竞速。把 OSS 地址放进 `downloadUrl`，GitHub 地址留在 `downloadUrls`。改了清单仍要发一版新 APK。

## 维护者发语音包步骤

1. 用 Piper **medium** 模型（中文：`zh_CN-huayan-medium`；英文：`en_US-lessac-medium`）。  
2. zip 根目录直接是 `model.onnx`、`tokens.txt`、`espeak-ng-data/`（**保留子目录**，不要拍平）。  
3. 上传到 GitHub Release（与游戏 APK 分开的 tag：`tts-packs-v1`）。  
4. 在 `voice_packs.json` 填 `downloadUrl`（**国内可访问的加速站 / CDN 优先**）、`downloadUrls`（GitHub 源站作备选）、`sizeBytes`、`sha256`、`dataDir: espeak-ng-data`。镜像文件必须同 SHA-256。需要时 **version +1**。  
5. 仅改 zip 地址时不必重发游戏包；**改了 catalog** 需要新发一版 APK。

详细步骤见 [TTS_VOICE_PACKS.md](TTS_VOICE_PACKS.md)。

## 运行时逻辑

- 有 **`res/raw`** → 固定句继续用 MP3（不依赖下载）。  
- 需要读 **动态文案** 且已下载语音包 → `KidsAudioManager` 用 **sherpa-onnx Piper**（`PiperSherpaSpeaker`）合成，连续快速切遥控器焦点会自动取消未合成完的旧请求；没下载则回退系统 TTS。  
- 优先尝试 `gh-proxy.com` 加速站，失败再试 EdgeOne 镜像和 GitHub 源站；SHA-256 必须一致。电视仍连不上时，可用电脑 `adb push` 解压后的文件到 `files/tts/<lang>/v1/`（写入 `.installed` 内容为 `1`）。

## 权限

已声明 `INTERNET`，**仅用于可选语音包下载**。
