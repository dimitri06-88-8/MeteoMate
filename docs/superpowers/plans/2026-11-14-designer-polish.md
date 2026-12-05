# MeteoMate designer review fixes

**Goal:** Apply the seven improvements approved in the designer review, preserving the pastel weather identity and existing data/settings behavior.

**Architecture:** Keep the existing Compose screens and shared NeoSurface. Correct shadow rendering at the shared surface, then adjust content hierarchy and selection/accessibility at screen level. No API, storage or location-permission changes.

**Tech stack:** Kotlin, Jetpack Compose 1.7, Material 3, Android API 24+.

The source directory has no Git history. The original UI sources and emulator screenshots served as the review baseline.

- [x] Add and run instrumented regression cases for dry/wet nowcast, compact hero bounds, and visible observation choices. Check that the pre-change tests expose the reviewed issues.
- [x] Correct NeoSurface shadow edges with unbounded blur, preserve minimum constraints for fixed-size controls, and provide visible press feedback. Darken secondary/accent colors and enlarge small labels. Verify shadows in the emulator before continuing.
- [x] Compact WeatherCompanionHero: keep city, temperature/feels-like, character and a weather-specific summary; use a flexible Row for the character instead of an absolute overlay. Put advice in a wrapping row, keep hints dismissible with an explicit close action. Reduce header/search spacing and mark tabs as selected tabs.
- [x] Replace a dry nowcast chart with one summary line; retain the chart and time labels for wet intervals. Move wind trend before the hourly list and make the model selector compact with a visible dropdown indicator.
- [x] Replace vertical radio groups in settings with wrapping selectable options. Rename observations progress to “Ваш дневник”, explain local storage near the form, and wrap weather choices.
- [x] Build the APK and run Android Lint, 60 unit tests and six UI regression tests. Verify weather, wind, observations and settings in the Android 14 emulator. Also check weather at 130% font scale and save representative screenshots.
- [x] Review the before/after source diff, preserve unrelated code, deliver the debug APK and actual validation results.
