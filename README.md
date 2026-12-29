# MetaLens

Android camera HUD & EXIF/XMP metadata studio (`com.sanchit.metalens`) designed for Ray-Ban Meta and Oakley smart-glasses style captures.

## Key Modules
- `camera/CameraController.kt` — Camera capture workflow.
- `metadata/` — `MetaExifInjector`, `XmpInjector`, `VideoMetadataInjector`, `MediaConverter`, and `MetaGlassesPreset`.
- `ui/` — Jetpack Compose `CameraScreen`, `StoryViewerScreen`, `GlassesFrameEffect`, `GlassesHudOverlay`, and `MetaSettingsDialog`.
- `instagram/InstagramStoriesShare.kt` — Direct Stories share helper.

## Build
Open in Android Studio (or provide your own `local.properties` with `sdk.dir`) and run:
```bash
./gradlew assembleDebug
```

## License
MIT — Sanchit Sharma (@07essi).
