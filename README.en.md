# X Agnt HUB

![X Agnt HUB](docs/homepage.jpg)

An AI hub for Android: multi-model integration, multi-agent collaboration,
and automation task management.

[中文](README.md)

One central orchestrator AI + specialized AI agents + an automation engine.
You state the goal; the system analyzes it, plans, picks models, assigns
agents, and merges the result (the scheduling engine lands step by step,
see the roadmap below).

## V26.12.21 (V1.0) — implemented

- Kotlin + Jetpack Compose + MVVM, layered as app / core / feature / domain /
  data, keeping room for a native HarmonyOS build.
- Five bottom tabs: Home (AI cockpit), AI Chat, Agents, Automation, Profile.
  Apple-style black/white/grey minimal UI with generous whitespace and
  rounded cards.
- Home cockpit: model connection status, agent / conversation / call stats,
  quick actions. Models that are not configured or have not passed a
  connection test are shown as not connected — never faked.
- AI Chat: multi-model switching, chat as a chosen agent, streaming replies
  (SSE), multi-turn context, local history (Room), create/delete
  conversations, stop generation.
- API management: presets for OpenAI, Claude, Gemini, DeepSeek, Qwen,
  Zhipu AI, Ollama, and custom compatible APIs. Per-model name / API key /
  base URL / model ID / temperature / enable switch / call count, plus a
  real connection test.
- Real model access through one OpenAI-compatible adapter covering the
  providers above (Claude / Gemini via their OpenAI-compatible endpoints),
  behind a unified `ModelAdapter` interface for future native adapters.
- Agents: seeded CEO / COO / CTO / Design / Research / Data / Office /
  Execution departments; create / edit / delete, bind a model, set a system
  prompt.
- Automation: create / edit / enable / store tasks locally. The background
  execution engine arrives in V1.3; in V1.0 the enable switch only saves
  state and does not pretend to run anything.
- Security: API keys are encrypted with Android Keystore (AES-256/GCM) and
  stay on device; data is local by default; HTTPS everywhere except local
  Ollama.
- Error handling for invalid keys, missing endpoints, rate limits, timeouts
  and offline states; adapts to different screen sizes including foldables.
  minSdk 26, targetSdk 35.

## Install and use

1. Install the APK (on HarmonyOS devices, install the Android build through
   a container such as Zhuoyitong).
2. Open Profile, pick a model (e.g. DeepSeek), enter your own API key,
   enable it, and tap "Test connection".
3. Go to AI Chat, choose a model (and optionally an agent), start a
   conversation, and send your message. Replies stream in.
4. Your API key stays on your phone. Never share it with anyone.

## Build from source

Requires JDK 17 and Android SDK (compileSdk 35):

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

The repo does not include gradle-wrapper.jar (binary); CI builds with system
Gradle 8.9. Locally, run `gradle wrapper` once or use system Gradle directly.

## Roadmap

- V1.0: app frame, home, navigation, AI chat, API management, real model
  access. (This release)
- V1.1: richer multi-model management, agent roles, native provider adapters.
- V1.2: orchestrator AI, smart task assignment, multi-agent collaboration.
- V1.3: automation center, scheduled tasks, workflows, human approval.
- V2.0: deeper system automation and native HarmonyOS adaptation.

Sensitive actions (deleting important files, sending messages, payments,
changing important system settings) always require explicit user
confirmation and never bypass Android permissions.

## Author

![YONGXIN TECHNOLOGY](docs/logo-yongxin-light.jpg)

**YONGXIN TECHNOLOGY**

Zhou Yongxin ([zhouyongxin7](https://github.com/zhouyongxin7))
