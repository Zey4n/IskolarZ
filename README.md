# IskolarZ
### UP Manila BS Computer Science Academic Tracker

[![Version](https://img.shields.io/badge/Version-1.3.0-00E676?style=for-the-badge)](https://github.com/Zeyan/IskolarZ/releases)
[![UP Manila](https://img.shields.io/badge/UP%20Manila-BSCS-7B0000?style=for-the-badge)](https://www.upm.edu.ph/)
[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android)](https://developer.android.com/)
[![Built with Kotlin & Compose](https://img.shields.io/badge/Built%20with-Kotlin%20%26%20Compose-7F52FF?style=for-the-badge&logo=kotlin)](https://kotlinlang.org/)
[![Database](https://img.shields.io/badge/Database-Room%20SQLite-4F5B93?style=for-the-badge&logo=sqlite)](https://developer.android.com/training/data-storage/room)

**IskolarZ** is an offline-first Android academic tracker built for Bachelor of Science in Computer Science (BSCS) students at the **University of the Philippines Manila (DPSM, College of Arts and Sciences)**. Track grades, monitor official UP academic standings and curriculum progress, forecast course scores and target GWAs, and back up all records locally as JSON.

---

## 1. Core Curricular & UP Grading Rules

* **Dual-Track BSCS Curriculum (AY 2018–2019):** Supports **Health Informatics (HI)** and **Statistical Computing (SC)** — verified at **158 academic units**, **8 PE units (4 courses)**, and **6 NSTP units (2 courses)** per track.
* **Official UP Grading Scale:** Supports `1.00`–`3.00`, `4.00` (conditional), `5.00` (failing), `INC`, `DRP`, and `P`. Only finalized numeric grades (`1.00–3.00` and `5.00`) count in GWA; `4.00`, `INC`, `DRP`, and `P` are excluded until finalized.
* **Latin Honors GWA Brackets:** Summa Cum Laude (`≤ 1.20`), Magna Cum Laude (`> 1.20–1.45`), and Cum Laude (`> 1.45–1.75`), with an underload warning when any regular semester falls below 15 academic units (Revised UP Code, Art. 414) and an **Approved Underload Toggle** to account for officially excused terms.
* **Honorific Scholarship Rules (US / CS):** University Scholar (`≤ 1.45`) and College Scholar (`> 1.45–1.75`) require a regular semester (`First` / `Second Semester`), **≥ 15 academic units** (excluding PE/NSTP & `DRP`), and **no grade below `3.00` or uncompleted `INC`** in any academic or non-academic subject (including PE/NSTP).

---

## 2. Features by Tab

### Dashboard
* **Masked Cumulative GWA & Trend Sparkline:** Privacy toggle hides both the GWA value and Latin Honors badge by default for returning users, paired with a **Semestral GWA Trend Sparkline** to visualize academic trajectory across terms.
* **Progress Metrics:** Tracks academic units (`158` target, plus failed and pending `INC`/`4.00` unit indicators), **PE (`X/4`)**, and **NSTP (`X/2`)** completion.
* **GWA "What-If" Planner:** Project how future unit loads and target grades affect your cumulative GWA and Latin Honors standing without mutating your saved records.
* **Recent Grades & Quick Actions:** Shows the 3 most recently added records, **View All**, **Add Grade**, and **Edit Profile / JSON Backup**.
* **Direct-to-Dashboard Launch:** Returning users bypass the onboarding screen immediately with zero main-thread startup I/O.

### Grades (Semestral Ledger)
* **Newest-First Ordering:** Latest semester appears first (`Midyear` after `Second Semester`), with `Credited Units` always last.
* **Natural Course Sorting:** Grouped by priority (`CMSC` → other majors → `GE` / `Math 10` / `PI 100` → `PE` → `NSTP`) and sorted numerically (`Math 83` before `Math 101`, `CMSC 21` before `CMSC 123`).
* **Inline Management & Standing Indicators:** Edit or delete grades directly inside each semester table, with live standing notes (`University Scholar`, `College Scholar`, `Needs ≥15u for US/CS`, `Pending / Failed Subject`, `Non-Regular Term`) and the **Approved Underload Toggle** for officially waived underload semesters.

### Curriculum Checklist Explorer
* **Live Search & Filters:** Filter by *All Checklist*, *GE courses*, *PE courses*, or *NSTP courses*, or search any course by code or name.
* **Dynamic Slot Mapping:** Automatically fills GE, PE, NSTP, and `CMSC Elective 1/2` slots (including actual elective codes like `CMSC 170` without double-counting required track courses) and displays extra completed courses under *EXTRA COMPLETED*.
* **Auto-Derived Postrequisites & Quick Logging:** Expand any card to inspect description, prerequisites, dynamically generated postrequisites, and log/edit its grade.

### Score Calculator (Weighted Scratchpad)
* **3 Input Modes per Component:** **Raw Scores** (multiple sub-items like `Quiz 1: 18/20`, `Quiz 2: 22/25`), **Percent %**, or **Weighted Pts**.
* **"What Do I Need?" Target Solver:** Leave upcoming exams/components blank to view current standing and the exact percentage needed on remaining weight for `1.00`, `1.25`, `1.50`, `1.75`, `2.00`, or `3.00`.
* **Custom UP Grade Cutoffs & Log Shortcut:** Presets (`93/60`, `96/60`, `92/55`) plus per-draft editable cutoffs, decimal weight tolerance (`33.3 + 33.3 + 33.4`), delete confirmations, a direct **Calculator → Grades Log Shortcut**, and backward compatibility with v1 saved drafts.

---

## 3. Performance, Data Safety & Architecture (v1.3.0)

* **Release Optimization:** Built with **R8 minification & resource shrinking** (`isMinifyEnabled = true`, `isShrinkResources = true`) for a dramatically smaller, faster APK, keeping readable crash traces via `SourceFile,LineNumberTable`.
* **Modern Jetpack Compose:** Upgraded to **Compose BOM `2025.12.00` (Compose 1.10)** with a **Strong Skipping stability configuration** (`app/compose_compiler_config.conf`), preserved tab scroll states, and `contentType` annotations for smooth, jank-free scrolling.
* **Zero Main-Thread Startup I/O:** Startup preferences, database initialization, and calculations stay off the UI thread for instant launches.
* **Local JSON Export / Import & Safe Upgrades:** Back up and restore your profile, grades, calculator drafts, and academic settings via *Edit Student Profile* (atomic Room transaction restore with preview & skipped-entry reporting). Safe in-place upgrades over **v1.0.0 / v1.1.0 / v1.2.0** are guaranteed with the unchanged `applicationId` (`com.aistudio.iskolarz.fgyunw`), matching signing certificate, non-destructive Room migrations, and exported schemas (`app/schemas/`).
* **Modular Architecture:**
  * `domain/` — Pure-Kotlin business logic (`AcademicCalculator`, `CourseClassifier`, `ScoreCalculatorEngine`, `CurriculumMapper`, `BackupManager`, `SimpleJson`) verified with JUnit unit tests.
  * `data/` — Room entities, DAOs, safe migrations, repository, exported schemas (`app/schemas/`), and UP Manila BSCS curriculum catalog.
  * `viewmodel/` — Reactive `StateFlow` orchestration on `Dispatchers.Default` with `distinctUntilChanged()`.
  * `ui/` — Black & neon-green Material 3 Jetpack Compose screens (`DashboardTab`, `GradesTab`, `CurriculumTab`, `CalculatorTab`, `OnboardingScreen`), dialogs, and shared components.
