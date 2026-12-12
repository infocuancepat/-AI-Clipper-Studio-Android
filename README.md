# AI Clipper Studio Android

Independent Android app inspired by creator workflows. No private Mageran source code or backend is copied.

## Target
- Android phones including Samsung Galaxy A33 5G
- Kotlin + Jetpack Compose
- Minimum Android 8.0 (API 26), target API 35

## MVP foundation
- Creator dashboard and navigation
- Video URL entry and local video picker
- Clip duration choices: 30 / 45 / 60 / 90 seconds
- Clipper, Story Recap, Editor, and Account screens

## Important
This first build is the Android UI foundation. AI moment detection, transcription, rendering, URL ingestion, accounts/campaigns, and social publishing require a processing backend and provider credentials. The app must not claim a clip was generated until that pipeline is connected and verified.

## Build
GitHub Actions builds a debug APK on pushes to `main`. Download it from the successful workflow run's **Artifacts** section.
