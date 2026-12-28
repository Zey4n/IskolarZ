## IskolarZ v1.3.0

100% safe in-place upgrade over **v1.0.0**, **v1.1.0**, and **v1.2.0** — unchanged `applicationId` (`com.aistudio.iskolarz.fgyunw`), **matching signing certificate**, and non-destructive Room migrations with exported schemas (`app/schemas/`), so installing this APK updates your existing app without losing any saved grades, settings, or calculator drafts.

### New Academic Planning Features
- **GWA "What-If" Planner:** Simulate future semesters, unit loads, and target grades to preview their exact impact on your cumulative GWA and Latin Honors standing without altering your saved records.
- **Semestral GWA Trend Sparkline:** Added a compact trend sparkline to visualize how your semestral GWA moves across terms.
- **Approved Underload Toggle:** Mark officially approved regular-semester underloads so Latin Honors warnings accurately reflect your real academic status.
- **Calculator → Grades Log Shortcut:** Send a calculated course grade straight from the Score Calculator into your Grades log with fewer taps.

### Performance, R8 & Compose Modernization
- **R8 Minification & Resource Shrinking:** Enabled `isMinifyEnabled = true` and `isShrinkResources = true` on release builds with tailored ProGuard rules for Room, Coroutines, and Compose — producing a massively smaller, faster APK while keeping readable crash traces (`SourceFile,LineNumberTable`).
- **Zero Main-Thread Startup I/O:** Eliminated blocking disk/preference reads on app launch for snappier cold starts straight to the Dashboard.
- **Compose BOM `2025.12.00` (Compose 1.10):** Upgraded the Compose stack alongside a dedicated **Strong Skipping stability configuration** (`app/compose_compiler_config.conf`) to reduce unnecessary recompositions.
- **Smoother Lists & Tab Navigation:** Preserved scroll states across tabs and added `contentType` hints to lazy lists for fluid scrolling performance.

### Build, Schema & Release Hardening
- **Room Schema Export:** Configured KSP `room.schemaLocation` to export versioned database schemas under `app/schemas/` for safer future migrations.
- **CI Release Verification:** Release workflow now builds minified release APKs (`./gradlew testDebugUnitTest assembleRelease`) and verifies both signing certificates (`apksigner`) and version metadata (`aapt2`).
- **Template Cleanup:** Updated project name to `IskolarZ`, replaced unused purple/teal template XML colors with IskolarZ black/green palette entries, and removed leftover template files (`.env.example`, `metadata.json`).
