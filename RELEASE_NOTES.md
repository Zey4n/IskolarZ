## IskolarZ v1.2.0

Safe in-place update over **v1.0.0** and **v1.1.0** — same `applicationId` (`com.aistudio.iskolarz.fgyunw`), same Room database schema (`v2`), and **matching signing certificate**, so installing this APK updates your existing app without losing your saved grades or calculator drafts.

### Highlights
- **UP Manila Grading & Academic Standing Fixes**
  - Fixed **Summa Cum Laude** cutoff from `1.25` to **`1.20`** (Magna `> 1.20–1.45`, Cum Laude `> 1.45–1.75`).
  - Removed non-existent `"Honor Roll"` (`1.75–2.00`); enforced official **≥ 15 academic units** (excluding PE/NSTP & `DRP`) and no grade below `3.00` or uncompleted `INC` in any subject (including PE/NSTP) for **University Scholar** and **College Scholar**.
  - Added **underload warning** under Latin Honors when any regular semester has `< 15` academic units.
  - Added **`INC`** and **`P`** grade options; pending grades (`4.00`, `INC`), `DRP`, and `P` are excluded from GWA until finalized.
- **Upgraded Score Calculator**
  - Three input modes per component: **Raw Scores** (multi-item like `18/20`), **Percent %**, and **Weighted Pts** (100% backward-compatible with v1 drafts).
  - **"What Do I Need?" target solver** for `1.00`, `1.25`, `1.50`, `1.75`, `2.00`, and `3.00` when upcoming assessments are left blank.
  - **Custom UP grade cutoffs** with presets (`93/60`, `96/60`, `92/55`), decimal weight tolerance (`33.3 + 33.3 + 33.4`), and delete confirmations.
- **Backup & Data Safety**
  - Added **Export / Import JSON Backup** inside *Edit Student Profile* with preview confirmation and atomic Room restore.
  - Replaced destructive Room migration fallback with safe `MIGRATION_1_2` and configured Android backup rules (`iskolarz_db`, `iskolarz_db-wal`, `iskolarz_prefs.xml`).
- **Grades, Curriculum & Daily UX**
  - Returning users go straight to the **Dashboard**.
  - **Grades tab** now sorts **newest-first** (`Midyear` after `Second Semester`, `Credited Units` last), sorts courses naturally (`Math 83` before `Math 101`, `Math 10` grouped with GEs), and supports inline **Edit / Delete**.
  - Added **PE (`X/4`)** and **NSTP (`X/2`)** tracking on Dashboard, fixed GWA privacy masking (also hides honor badge), dynamic postrequisites, elective slot matching (`CMSC 170` → `CMSC Elective 1/2`), extra completed courses section, and quick **Log / Edit Grade** buttons on curriculum cards.
  - Fixed PE detection regex (no false triggers on `SPEECH`, etc.), locked core-course checkboxes, scrollable edit dialogs, edge-to-edge dark system bars, and 3-button NavigationBar inset clipping.
- **Optimization & Verification**
  - Modularized `MainActivity.kt` (3,502 → 161 lines), offloaded calculations to `Dispatchers.Default`, removed unused Retrofit/OkHttp/Moshi/Firebase/Secrets dependencies, and verified with unit tests.
