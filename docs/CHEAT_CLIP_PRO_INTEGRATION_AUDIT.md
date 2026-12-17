# Cheat Clip Pro Integration Audit

Date: 2026-12-12

## Decision

Use `galihjuansaputra/cheat-clip-pro` as a functional reference and selectively port its workflows. Do not copy the full desktop/web application into the Android APK and do not bundle its Python backend into the phone.

The Android product remains a native Kotlin + Jetpack Compose application targeting Samsung Galaxy A33 5G (Android 8+, API 26 minimum).

## Repositories inspected

- Upstream: https://github.com/galihjuansaputra/cheat-clip-pro
- Upstream default branch: `master`
- Upstream commit inspected: `3717027cdd1f7f03282517cb47ce67a27abaebf9`
- Upstream license: MIT. Preserve the original copyright and license notice when porting or adapting code.
- Android app: this repository, default branch `main`
- Android baseline commit inspected: `76907cfeff5d84f639970ff9b9bd253fc0bbd1f1`

## What the upstream project contains

- React + TypeScript + Vite web interface.
- FastAPI backend for analysis, media ingestion, download, rendering, and system status.
- Google Gemini integration and OpenAI-compatible provider plumbing.
- YouTube / Google Drive / Twitch / uploaded-video workflows.
- Transcript and AI-assisted clip candidate selection.
- FFmpeg rendering, animated captions, audio mixing, watermark, crop/aspect-ratio controls, and face tracking.
- Browser-side FFmpeg WebAssembly and WebCodecs rendering paths exist in the current source.

## Android feasibility findings

The upstream repository is not an Android application. Its README requires Node.js, Python 3.10-3.12, FFmpeg, yt-dlp, and a separately running FastAPI backend. Its Python requirements include PyTorch, OpenAI Whisper, OpenCV, stable-ts, and other desktop/server-oriented packages. Bundling this stack into an Android APK is not an acceptable first implementation for a 6 GB phone.

The Android repository currently has:
- Kotlin + Jetpack Compose UI.
- Android document picker.
- A local MediaExtractor / MediaMuxer trim routine.
- Duration choices 30 / 45 / 60 / 90 seconds.
- GitHub Actions debug APK workflow.

The current Android trim routine is explicitly a deterministic cut from the start of the source video. It is not AI highlight detection, does not analyze transcripts, and does not generate animated subtitles. UI labels must remain honest until those functions are implemented and tested.

## Target architecture

1. **Native Android shell:** keep Kotlin + Compose, local file picker, progress, history, and export/share.
2. **AI analysis adapter:** provider interface for Gemini first (user-supplied key), with optional OpenAI-compatible endpoints and NVIDIA Nemotron only when a compatible endpoint/key is configured. Never hardcode keys in the APK or repository.
3. **Local media pipeline:** use Android media APIs / Media3 Transformer for supported local video trim, crop, text/caption overlays, audio mix, and MP4 export. Avoid downloading a desktop FFmpeg distribution into the APK.
4. **URL ingestion:** treat remote YouTube/Drive/Twitch acquisition as a separate backend capability. Do not claim arbitrary URL support until a lawful and reliable ingestion path is tested. Do not store or upload browser cookies by default.
5. **Optional remote worker:** if a remote worker is later needed for URL downloads or heavy processing, make its URL configurable and keep it optional. No paid hosting or API spend without explicit user approval.
6. **Fallback behavior:** local file selection and basic local editing must continue to work when the network or AI provider is unavailable.

## Delivery phases and acceptance gates

### Phase 0 — Audit and safe integration plan
- [x] Inspect upstream repository metadata, README, dependency manifest, backend entrypoint, render routes, client renderer, and Android baseline.
- [x] Confirm upstream MIT license and record attribution requirement.
- [x] Create an isolated feature branch for integration work.

### Phase 1 — Stable native media foundation
- [ ] Validate source video metadata, duration, audio/video tracks, and supported formats before processing.
- [ ] Add user-selectable start/end range; do not silently always trim from 00:00.
- [ ] Add deterministic export validation (file exists, non-zero size, readable MP4 metadata).
- [ ] Add tests for short source, no audio, unsupported codec, cancellation/error cleanup, and selected duration.
- [ ] Verify APK build and instrumented test on emulator/device.

### Phase 2 — AI highlight analysis
- [ ] Extract/compress audio on-device with bounded memory and file size.
- [ ] Add secure user-entered Gemini API key storage using Android Keystore-backed encrypted preferences.
- [ ] Request timestamped transcript/highlight candidates from the selected provider.
- [ ] Validate and clamp all AI timestamps against actual media duration.
- [ ] Keep deterministic/manual clip selection available when AI is unavailable.

### Phase 3 — Native clip rendering
- [ ] Port 9:16 / 1:1 / 16:9 layout and crop controls.
- [ ] Add subtitle import/generated subtitle rendering and style presets.
- [ ] Add optional watermark and audio mix.
- [ ] Add face tracking only after device performance and accuracy tests.
- [ ] Add batch queue with cancel/retry and storage cleanup.

### Phase 4 — Remote sources and release
- [ ] Add remote URL support through a separately deployed, secured worker only after policy/legal review.
- [ ] Test on Samsung A33 5G, Android 13/14/15 as available, including long videos and low-storage conditions.
- [ ] Build release APK/AAB, verify install/launch/export, and publish checksums and clear limitations.

## Non-negotiable quality rules

- Never display “AI analyzed”, “render complete”, or “download ready” unless the corresponding operation really succeeded.
- Never embed API keys, cookies, tokens, or credentials in source code, build logs, or APK assets.
- No paid API, server, or hosting usage without explicit user approval.
- Preserve upstream MIT license and attribution for any copied or adapted upstream code.
- Keep the APK installable and local-file workflow usable without an account or backend.
