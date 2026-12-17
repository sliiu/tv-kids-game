<div align="center">

<a href="https://forest.sliiu.app/"><img src=".github/logo-256.png" width="112" alt="魔法森林探险"></a>

<br>

# 魔法森林探险

### 支持 Android TV 电视、Android 平板与手机的 2.5D 立体绘本早教森林。

**面向 2–6 岁儿童 —— 客厅电视遥控器护眼畅玩，可以说「左边」「第一个」作答，平板与手机直觉触控即开即学。**<br>
九大内置主题岛 + 外置新岛热扩展、四阶 120 天（330 节）分龄螺旋课程、<br>
9 种界面语言、2,967 条离线双语自然配音，题库/插画/音频免重装热扩展。

[![Release](https://img.shields.io/github/v/release/sliiu/tv-kids-game?label=release&color=111111)](https://github.com/sliiu/tv-kids-game/releases/latest) [![Site](https://img.shields.io/badge/site-forest.sliiu.app-286646)](https://forest.sliiu.app/) [![License](https://img.shields.io/badge/license-MIT-111111)](LICENSE)<br>
![Android TV](https://img.shields.io/badge/Android%20TV-3DDC84?logo=android&logoColor=white) ![Android Tablet & Phone](https://img.shields.io/badge/手机%20%26%20平板-38B6E8?logo=android&logoColor=white) ![API](https://img.shields.io/badge/minSdk-21-111111)

**[下载 APK](https://github.com/sliiu/tv-kids-game/releases/latest)** &nbsp;·&nbsp; **[官方网站 (forest.sliiu.app)](https://forest.sliiu.app/)** &nbsp;·&nbsp; [English](README.md) · **简体中文**

</div>

<br>

## 核心特性

- **Android TV · 平板 · 手机全端自适应** — 客厅电视原生支持遥控器（`▲ ▼ ◀ ▶` 移焦、`OK` 确认、`返回` 退出、数字键 `1–5`）；题目播完后可 **按当前界面语言说「左边 / 中间 / 第一个」语音作答**（口语与口音容错，不跨语言误触）；Android 手机、平板与折叠屏支持双向横屏（`sensorLandscape`）、全面屏刘海/挖孔安全避让与 `≥ 864×488dp` 绘本等比舞台缩放，配备 3D 积木按压微缩反馈（触屏自动隐藏首卡常驻电视焦点框防误导）、全局顶栏 `↩` 返回圆章、点击小熊提示气泡一键重听语音，以及走迷宫点格/滑屏/屏幕方向键多维操控；外接蓝牙手柄或键盘时自动切回焦点模式。
- **九大内置主题岛 + 外置新岛无缝翻页** — 首页 `3×3` 一屏直达 **颜色岛、数字岛、逻辑岛、动物岛、交通岛、恐龙岛、蔬果岛、天气岛、音乐岛**；放入外置 JSON 即可免重装拓展第 10+ 座新岛（官方示例：**太空岛**，支持遥控器左右翻页与触屏横滑），并配 `9×2` **贴纸家园**（**17 枚**有声模切贴纸）。
- **2–6 岁四阶 120 天螺旋课程（共 330 节）** — 按 **2 岁、3 岁、4 岁、5–6 岁** 四大认知学段各编排 30 天螺旋课表（*① 新知主课 → ② 艾宾浩斯闪回 → ③ 听觉/百科甜点*），采用蒙氏「认 → 跟 → 测」零挫败引导，内置 `3×10` **家长 30 天可视化课程地图**。
- **2,967 条离线神经配音（`Lite` 按需版 / `Full` 全量版）** — 支持 **9 种界面语言**；由开源 **Qwen3-TTS-12Hz-1.7B**（苏瑶 `Serena` 声线）离线合成 2,967 条中英双语高清 MP3，`O(1)` 内存哈希零卡顿播报，并内置 **Piper ONNX** 离线动态 TTS 兜底。
- **多孩档案与护眼守护** — 支持多宝宝独立头像、星级与贴纸进度；完成当日小节后进入星空小熊晚安护眼界面（家长算式解锁），老旧低内存盒子自动降级动效保障流畅（[`TvPerformanceProfile`](app/src/main/java/com/example/tvgame/ui/theme/TvPerformanceProfile.kt)）。

## 安装说明

前往 **[Releases 发布页](https://github.com/sliiu/tv-kids-game/releases/latest)** 或 **[官方网站 forest.sliiu.app](https://forest.sliiu.app/)** 下载最新安装包：

| 设备类型 | 推荐下载安装包（`lite` 轻量按需语音 / `full` 纯离线全量内置） |
| :--- | :--- |
| **Android 手机 / 平板 / 64 位 4K 电视盒子（`arm64-v8a`）** | `tv-kids-game-v*-lite-arm64-v8a.apk`（约 26 MiB）· 或 `*-full-arm64-v8a.apk`（约 81 MiB） |
| **32 位智能电视（`armeabi-v7a`：小米/索尼/TCL/海信等主流电视）** | `tv-kids-game-v*-lite-armeabi-v7a.apk`（约 25 MiB）· 或 `*-full-armeabi-v7a.apk` |
| **全架构通用包（`armeabi-v7a` + `arm64-v8a` + `x86_64`）** | `tv-kids-game-v*.apk`（Lite 通用包）· 或 `*-full-universal.apk` |

手机与平板可直接点击下载的 APK 安装；电视与盒子可通过 `adb` 侧载（或开发机执行 `./scripts/install_debug_apk.sh`）：

```bash
adb install -r tv-kids-game-v*.apk
```

用 **AI Agent 自动装电视并给孩子定制新题或新岛**：打开 **[forest.sliiu.app/#tutorial](https://forest.sliiu.app/#tutorial)** 填入电视 IP 并一键复制提示词，助手会自动按 [`skills/tv-kids-game/SKILL.md`](skills/tv-kids-game/SKILL.md) 识别架构安装最新 Release 并协助出题。

## 免重装内容热扩展

设备外置目录位于 `/sdcard/Android/data/com.example.tvgame/files/content/`，完整规范见 [EXTERNAL_CONTENT.zh-CN.md](EXTERNAL_CONTENT.zh-CN.md)：

- **`content/islands/*.json`** — 新增第 10+ 座主题岛（如官方示例 `space_island.json`），首页自动开启 `◀ 岛屿 1/2 ▶` 跨页翻页（触屏支持左右横滑）。
- **`content/images/*.png|*.webp`** — 自定义 3D 黏土透明背景插画（内置 `<=512px` 安全下采样与 `16 MB LruCache` 内存保护）。
- **`content/packs/*_manifest.json`** — 增加新选关卡片（[`content_pack_example/`](content_pack_example/) 附带 13 套官方示例包），或在 `content/` 根目录放同名清单覆盖内置题库。
- **`content/audio/`** — `O(1)` 内存索引外置配音（支持 `.mp3`/`.ogg`/`.wav`/`.m4a`），可通过 `python3 scripts/generate_external_audio.py` 任选云端语音（免费 `edge-tts` / 在线 API）、爸妈真声录音、本地 `Qwen3-TTS` 或零音频端侧 Piper TTS（详见 [VOICE_ASSET_GUIDE.zh-CN.md](VOICE_ASSET_GUIDE.zh-CN.md)）。

延伸文档：[产品全景介绍](docs/PRODUCT_INTRO.md) · [绘本 3D 视觉规范](VISUAL_STYLE_3D.zh-CN.md) · [关卡章节对照](LEVELS_BY_CHAPTER.zh-CN.md) · [Lite/Full 语音分包架构](docs/TTS_VOICE_PACKS.zh-CN.md)。

## 本地开发

需要 **JDK 17** 与 Android Studio（**minSdk 21**，**targetSdk 35**）。

```bash
chmod +x gradlew
./gradlew :app:assembleLiteDebug
./gradlew :app:testLiteDebugUnitTest :app:testFullDebugUnitTest
```

可在 **Android TV (1080p)**、**Android 平板** 或 **Android 手机** 模拟器/真机直接运行 `app`。修改图标源文件 [`.github/magic-forest-logo.webp`](.github/magic-forest-logo.webp) 后执行 `./scripts/render_app_icon.sh` 重新渲染启动图标。

### 离线双语绘本语音生成（`llama.cpp` + `Qwen3-TTS-12Hz-1.7B`）

全量 `zh_*` / `en_*` 语音资源（`app/src/main/res/raw/`）、[`VoiceRawResources.kt`](app/src/main/java/com/example/tvgame/audio/VoiceRawResources.kt) 与台词表 [`docs/ENGINE_VOICE_LINES.md`](docs/ENGINE_VOICE_LINES.md) 通过本机 **llama.cpp**（`brew install llama.cpp ffmpeg`）驱动 [`ggml-org/Qwen3-TTS-12Hz-1.7B-Base-GGUF:Q8_0`](https://huggingface.co/ggml-org/Qwen3-TTS-12Hz-1.7B-Base-GGUF)（Apache-2.0）及苏瑶（`Serena`）参考音频（`scripts/voices/serena_suyao_ref.wav`）离线生成：

```bash
./scripts/generate_voice_raw.sh                  # 增量合成 / 断点续跑（Apple Silicon Metal GPU + Unix 套接字并发池）
python3 scripts/split_serena_voice_packs.py      # 切分 580 条核心保底词条 + 3 个 Lite 按需 ZIP 语音分包
```

推送 **`v*`** tag 将自动触发 [`.github/workflows/release.yml`](.github/workflows/release.yml) 构建并发布 Lite / Full 各架构 APK 与按需语音包（默认使用 debug 签名以便直接侧载安装；上架应用商店请替换正式签名）。

## 说明与限制

- 外置 JSON 会改变设备上的展示内容，请仅安装可信题包；场景基于固定原生引擎渲染，不支持执行任意代码。
- 通过 `adb` 更新外置目录文件后，请 **完全停止并重开应用** 以重新建立冷启动岛屿与音频索引。

## 许可证

[MIT](LICENSE) — Copyright (c) Sliiu Inc.
