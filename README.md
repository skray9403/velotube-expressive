# VeloTube — Material 3 Expressive + Jetpack Compose

A 100% Material 3 Expressive and Jetpack Compose Android implementation of the VeloTube traditional-header, Search-FAB prototype.

## Architecture & Material 3 Expressive Highlights
- **Theme & Motion (`ui/theme/Theme.kt`)**: Built on `MaterialExpressiveTheme` with `MotionScheme.expressive()` spring physics, an OLED-first dark `ColorScheme`, and tactile rounded `Shapes`.
- **Navigation & 1:1 Predictive Back (`ui/VeloTubeApp.kt`)**: Traditional `TopAppBar` with zero bottom tab bar and zero Home hero banner. `PredictiveBackHandler` drives edge-aware horizontal offset, scale (`1.0 → 0.89`), corner morphing (`0dp → 28dp`), and underlay reveal (`0.94 → 1.0`).
- **Floating Overlays**:
  - Bottom-right `MediumFloatingActionButton` using `Modifier.animateFloatingActionButton` and spring-animated vertical lift whenever the `FloatingMiniPlayer` is active.
  - `LayeredVideoContextMenu` with an elevated playlist submenu that dims and scales the parent menu.
- **Expressive Player (`ui/screens/WatchScreen.kt`)**: Ambient color glow, shape-morphing Play/Pause button (`28dp ↔ 14dp` via `fastSpatialSpec`), `LinearWavyProgressIndicator` scrubber with SponsorBlock green segment overlay and auto-skip, captions toggle, Return YouTube Dislike toggle, inline comments, and fullscreen mode.
- **UX Copy**: Sentence case, active verbs, and concise toggle labels with redundant UI explanations stripped.

## Opening in Android Studio
1. Open the extracted `velotube-expressive` folder in Android Studio (Meerkat / Narwhal or newer with JDK 17).
2. Let Gradle sync `material3:1.4.0-alpha14` and Compose BOM `2025.04.01`.
3. Run on an Android 8.0+ (API 26+) device or emulator (Android 14+ recommended for full 1:1 Predictive Back gestures).
