## 2026-12-30 — AKSESORIS Widget Contract Freeze (CL2361)

### Documented
- Recorded the AKSESORIS / Device & TWS Battery Hub ownership freeze as **TERKUNCI (FROZEN) — READ-ONLY at CL2361** in `WIDGET_CONTRACTS.md`.
- The frozen contract is based on runtime commit `a8f8291af57b6f8b9c6039a67c98d8fe349f4774`, CI Run ID `52727321798`, and physical-device QA approval by `SUPPERDENOT` on `2026-12-30`.
- This is a documentation-only record; no runtime source, tests, build configuration, or workflow files are changed.

### Verification status
- The documentation integration commit on `main` is `435cc8be33f622ef752a4da892e5bee2af1a5bb3`.
- GitHub Actions Run #2363 / Run ID `52758370715`: Anti-Slop UI Audit Gate and Build, Unit Tests & APK Provenance **SUCCESS**; Changelog Validation **FAILED** because the preceding integration changed `WIDGET_CONTRACTS.md` without updating this changelog.
- Validation of this changelog follow-up and the resulting exact-HEAD CI run: PENDING.
- No application runtime behavior or APK provenance is changed by this entry.

---

## 2026-12-15 — Final CI Verification: In-App Build Provenance

### Added
- Verified embedded asset extraction, CL and PR-head SHA binding, offline-safe reader tests, and APK checksum traceability on the latest implementation head.

### Verification status
- PR CI CL1887 / Run ID 49479387185: Changelog Validation, Anti-Slop UI Audit Gate, Build/Unit Tests/APK Provenance all COMPLETED / SUCCESS.
- JUnit XML: 605 tests passed, 0 failures, 0 errors, 0 skipped.
- Embedded Provenance Gate: PASS; artifact android-debug-build-set-CL1887 ID 16851235676; APK SHA-256 733365d037519083fb2a183116c3d5599e9e70a65e0a45de133c7bc8d8f59b8c.
- Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113 remains NOT RUN.

---

## 2026-12-15 — Keep In-App Changelog Highlight Focused on Changes

### Fixed
- Restrict the embedded changelog highlight to the first non-verification change section so historical CI-pending text is not presented as the current build's feature summary.

### Verification status
- The preceding PR HEAD 44967b5 passed PR CI CL1885: all three required jobs SUCCESS; 605 unit tests passed; Embedded Provenance Gate and APK SHA-256 verification passed.
- The current metadata-highlight correction is pending exact-HEAD CI.
- Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113 remains NOT RUN.

---

## 2026-12-15 — Isolate Provenance Reader Tests from WorkManager Startup

### Fixed
- Configured the Robolectric reader test to use a minimal test Application. The default manifest Application initializes WorkManager during Robolectric startup and caused all four reader tests to fail before assertions ran.

### Verification status
- Root cause confirmed from GitHub Actions CL1882 logs: four reader tests failed at WorkManagerImpl.java:179; 601 unrelated tests were not reported as failing.
- Minimal Application isolation committed on feat/in-app-version-provenance-card; latest-HEAD CI rerun pending.

---

## 2026-12-15 — CI Correction: Embedded Asset Path & Reader Test Runtime

### Fixed
- Corrected the Gradle-generated asset destination from the nested app/app/src/main/assets path to the Android module's actual src/main/assets directory so the asset is included in the APK.
- Configured BuildProvenanceReaderTest to run with Robolectric because org.json is an Android API and the plain local JVM test runtime returned the Android stub behavior.

### Verification status
- Root causes were confirmed from GitHub Actions CL1881 logs.
- Corrected source is committed on feat/in-app-version-provenance-card; exact-HEAD CI rerun is pending.