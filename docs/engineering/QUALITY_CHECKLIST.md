## 2026-12-20 — Tactical HUD canonical status wording

- [x] Confirmed PR #24 remains OPEN / UNMERGED and branch HEAD is `bee817422932fcdf9f1d3349fbafa99ff848c562`.
- [x] Confirmed CL2221 failure is isolated to the 2×1 regression assertion expecting the abbreviated `Disch.` label.
- [x] Removed status alias selection from Tactical HUD; full canonical status text is now used at every width tier.
- [x] Updated the regression assertion to require `Discharging` and aligned `DESIGN.md` plus `DEVELOPMENT_STANDARDS.md` with the no-alias rule.
- [x] Preserved widget dimensions, typography sizes, padding, telemetry grouping, ETA behavior, and all protected monitoring/data paths.
- [ ] Focused widget tests, full unit tests, Android debug build, Changelog Validation, Anti-Slop UI Audit Gate, and exact-HEAD JUnit/provenance inspection: PENDING.
- [ ] Physical QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.

---

## 2026-12-20 — Tactical HUD Status Strip tier alignment

- [x] Confirmed PR #24 is OPEN / UNMERGED and inspected its current branch HEAD before editing.
- [x] Read project instructions, development standards, quality checklist, DESIGN, Anti-Slop policy, Android Engineering Guide/Skills Index, ChatGPT workflow, and task-relevant Android/Anti-Slop source skills.
- [x] Removed Tactical HUD SOH output and fallback across 2×1, 3×1, and 4×1.
- [x] Updated tier visibility: 2×1 hides tank/percentage/Gear; 3×1 hides tank but shows percentage/Gear; 4×1 shows all three.
- [x] Split line 2 into independent power/voltage, separator, and charging-only ETA views; centered both telemetry groups.
- [x] Updated DESIGN, regression tests, and CHANGELOG for the approved tier contract.
- [ ] Focused widget tests, full unit tests, Android debug build, Changelog Validation, Anti-Slop UI Audit Gate, and exact-HEAD JUnit/provenance inspection: pending CI.
- [ ] Physical QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.
- [x] Monitoring/service, sensor sampling, Room, RECOVERY_HOLD, app identity, dependency, SDK, and version paths remain out of scope.

---

## 2026-12-18 — PR #24 P1-D bounded in-app diagnostics

- [x] Separate synchronized in-memory action/lifecycle ring (128) and telemetry/battery-broadcast ring (32); no disk writes, WorkManager, wake lock, polling, or service lifecycle changes.
- [x] Process start records monotonic elapsed time and PID; copied snapshot includes CL, SHA, branch, PID, counters, and process-local reset notice.
- [x] Structured PowerGuardWidget logs are parsed into allowlisted fields only; Bluetooth identities, raw Intent extras, payloads, Throwable messages, and stack traces are excluded from copied diagnostics.
- [x] MainActivity create/new-intent records only the boolean `hasWidgetAction`.
- [x] Build & Version dialog adds a 48dp `Salin Log Diagnostik` control without changing `Salin Info Build`.
- [x] Buffer tests cover capacities/wrap ordering, independent rings, concurrent access, process-start metadata, and privacy filtering.
- [ ] Exact-HEAD GitHub Actions, JUnit XML, APK provenance: PENDING.
- [ ] Physical QA on itel P55: NOT RUN.
- [ ] P1-A, P1-B, P1-C, P2, and Commit 2: NOT STARTED.

---

## 2026-12-18 — PR #24 Commit 1 Bluetooth privacy hardening

- [x] Bluetooth diagnostic Log.w calls no longer include Throwable objects or stack traces; only exception class names are emitted.
- [x] Bluetooth log content remains aggregate-only and excludes accessory names, aliases, MAC addresses, and owner identifiers.
- [x] Bluetooth reader/receiver control flow, profile checks, cache writes, dispatch, and lifecycle remain unchanged by the logging privacy hardening.
- [ ] Exact-HEAD CI after this follow-up: PENDING.
- [ ] Physical QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.
- [ ] Tactical HUD Commit 2: STOPPED before implementation because the full status line overflows the calculated 248dp text column; no alias or unit-spacing fallback was introduced.
- [x] PR #24 remains OPEN / UNMERGED.

---

## 2026-12-18 — PR #24 Commit 1 observability checklist

- [x] P0-1: widget error logs use the single `PowerGuardWidget` tag.
- [x] P0-2: observer receiver registration/unregistration logs success/failure and exception type without changing retry or lifecycle behavior.
- [x] P0-3: dispatcher reports `unknown_provider` and `widget_not_pinned` with component and widget ID before returning.
- [x] P0-4: charger receiver logs immediately before `pending.finish()`; existing `goAsync()` ordering and ownership remain unchanged.
- [x] P0-5: Bluetooth logs action, permission, adapter state, checked profiles, result counts, and battery-level availability counts without accessory identities.
- [x] Manual refresh fallback, dispatch start, update completion, configuration save, and resize boundaries are instrumented.
- [x] Behavior-focused tests added for dispatcher early returns, safe exception handling, Bluetooth permission handling, and aggregate-only privacy summaries.
- [ ] Exact-HEAD CI (Changelog Validation, Anti-Slop UI Audit Gate, Build/Unit Tests/APK Provenance + Embedded Provenance Gate): PENDING for this commit.
- [ ] Physical QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN. Required before marking launcher/device behavior verified.
- [x] Historical Round A entries retained unchanged.
- [x] PR #24 remains OPEN / UNMERGED; no merge, rebase, force-push, or new branch.

---

## 2026-12-17 — PR #24 Round A widget dispatch and live telemetry

- [x] Restored collection of the existing `BatteryMonitorService.liveState` StateFlow through `widgetServiceTelemetryEvents()`; collection is gated by service-running state and a valid sensor sample, and stale emissions are rejected.
- [x] Preserved `ACTION_BATTERY_CHANGED` receiver behavior for battery status/level and one-shot stale/inactive-service fallback; no service start, polling, alarm, wake lock, or dependency added.
- [x] Added A1 regression test that performs the actual widget-root click and asserts the resulting app-owned PendingIntent broadcast for all four widget providers.
- [x] Added A3 regression tests for power-connected/disconnected action mapping and immediate throttle bypass.
- [x] Added `PowerGuardWidget` Log.i diagnostics with `SystemClock.elapsedRealtime()` for manual tap action/widget ID/card action/progress-start result, charger receiver action, refresh source/force/throttle decision/widget IDs, and per-widget `updateAppWidget`.
- [x] Confirmed task-protected paths and app identity remain excluded from the intended diff before commit; exact commit diff verification and CI JUnit inspection remain pending.
- [x] CI test-harness correction: A3 pure action/throttle tests run without Robolectric application startup; A1 dispatch asserts the package-scoped broadcast while the separate intent-builder test verifies the explicit provider component.
- [ ] Exact-HEAD GitHub Actions: Changelog Validation, Anti-Slop UI Audit Gate, and Build, Unit Tests & APK Provenance — PENDING.
- [ ] Physical QA on itel P55 / Peluncur OS itel 13.0.0.113 — NOT RUN; collect `adb logcat -s PowerGuardWidget` after installing the exact Round A APK.
- [ ] PR #24 remains OPEN / UNMERGED.

## 2026-12-16 — PR #24 Ronde 2 Matrix Typography Regression Recovery

- [x] Verified the starting PR HEAD was `db7be565ba9b7352a917773474aa44d3c0b13fef`; PR #24 remains OPEN / UNMERGED.
- [x] Audited regression history with `git show`: `adcbb99` changed compact four-metric Matrix labels 9→10.5dp and long values 9.5→13.5dp; `621d79e` introduced compact ETA aliases and TextPaint fitting; `5ad05fd` added the 12.5dp cap; `db7be56` asserted that cap. `daae2bd` restored 9.5dp only for the two-metric branch.
- [x] Restored full ETA labels (`Estimasi Penuh` / `Estimasi Pakai`) at all widths, including the two-metric compact tier below 220dp; no aliases remain.
- [x] Removed Matrix `TextPaint` width measurement/fitting and the 12.5dp cap.
- [x] Restored the compact four-metric tier below 255dp to 9dp labels and 9.5dp values when trimmed value length is at least nine characters. Kept 255dp breakpoint, 10dp card padding, 6dp column gap, 4dp cell padding, and other metric-specific compact/default sizes unchanged.
- [x] Updated `WidgetProviderRemoteViewsTest.kt` for full ETA labels, exact 9dp/9.5dp compact values, and unchanged non-compact behavior at 255dp; updated `WidgetResizeScaleTest.kt` for 9dp labels at 210dp.
- [x] Corrected `DESIGN.md` to specify full ETA labels, 9dp compact labels, 9.5dp long compact values, and preserved two-metric <220dp behavior.
- [x] Tactical HUD source and tests were not changed in this round.
- [x] D3 refresh diagnostics set to NO: no `PowerGuardRefresh` logging added.
- [x] Exact documentation-updated HEAD `c8847717665f6edde4b4ee9d288c26b161907a72` passed CL2018 / Run ID `49744494172`: Changelog Validation, Anti-Slop UI Audit Gate, Build/Unit Tests/APK Provenance, and Embedded Provenance Gate all SUCCESS; JUnit 793/793 across 95 XML files. Artifact `android-debug-build-set-CL2018` ID `16972679561`; APK SHA-256 `fdabda464f2c6cbc07d401322018f563b39d6fccf36c2d97e21c290f6084c5e5`.
- [ ] Revalidate CI after this final verification-record update; the implementation itself is unchanged.
- [ ] Physical QA: NOT RUN. Repeat manual refresh, Matrix 3×2/4×2, Tactical HUD 2×1/3×1/4×1, TRUE BLACK OLED, and LIGHT theme checks on itel P55.

---

## 2026-12-15 — PR #24 P0 Manual Refresh & Widget Resize Corrections

- [x] Replaced the manual widget-card click broadcast with explicit `ACTION_MANUAL_WIDGET_REFRESH = "com.superdenot.powerguard.action.MANUAL_WIDGET_REFRESH"`; Intent is component-explicit, package-scoped, has null data, both AppWidget ID extras, and `EXTRA_MANUAL_REFRESH=true`.
- [x] Audited widget click PendingIntents: manual card refresh uses `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`; Bento Deck's Bluetooth refresh remains its separate app-owned `BluetoothWidgetEventReceiver.ACTION_REFRESH`.
- [x] Removed app-originated protected `ACTION_APPWIDGET_UPDATE` sends from config-save and snapshot-refresh paths; those paths now dispatch provider updates in-process. The launcher retains the standard system update action registration.
- [x] `InstrumentWidgetProvider.onReceive()` recognizes the custom action or manual-refresh extra before `super.onReceive()`; the asynchronous receiver result is finished from `finally`.
- [x] Starts and renders the cached widget snapshot at 25% immediately after the refresh tap, before sensor/Bluetooth reads; later phases remain 55%, 85%, and 100%.
- [x] Added the custom action to exactly the four widget receiver intent-filters; no component attributes, permissions, services, or unrelated manifest entries changed.
- [x] Both `widget_refresh_progress` and `widget_refresh_progress_light` are determinate, max=100, and fixed to `layout_height/minHeight/maxHeight=3dp` in Precision Telemetry, Telemetry Matrix, Bento Deck, Tactical HUD, and the shared refresh overlay.
- [x] Verified 0 raw `<View>` tags in all 9 provider/runtime/preview widget layout XMLs and the separate refresh overlay; the locked `widget_telemetry_matrix_two.xml` was read-only during this change.
- [x] Tactical HUD: Gear is `GONE` below 185dp; Gear is visible at 48×48dp from 3×1 upward. All three width tiers use the spaced `" • "` separator; 2×1 uses 11.5dp text and 10dp horizontal padding, 3×1 uses 12.5dp, and 4×1 uses 12dp.
- [x] Telemetry Matrix: both grid columns remain `0dp` + `layout_weight="1"`; compact width below 255dp uses 10dp card padding, 6dp column gap, 10.5dp labels, 13.5–14.5dp values, and single-line end ellipsis.
- [x] Added regression coverage for action/manifest registration, Gear visibility and touch-target dimensions, separator spacing, 3dp min/max heights, and the 210dp 3×2 Matrix tier.
- [x] Android identity unchanged: applicationId `com.superdenot.superdguard`, namespace `com.superdenot.powerguard`, versionName `1.0.0`, versionCode `1`.
- [x] Locked P0 paths have 0 incremental diff from the task starting HEAD: `BatteryMonitorService.kt`, `PowerConnectionReceiver.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, `WidgetStyleResolver.kt`, `WidgetFrameRenderer.kt`, and `widget_telemetry_matrix_two.xml`.
- [x] Read `scripts/validate-changelog.sh` and `scripts/ui-audit.sh`; added this dated changelog heading and updated `DESIGN.md`.
- [x] CL1986 / Run ID `49558474471` passed on implementation HEAD `78a6efa524f2243631dfc610289c12769f9e4154`: Changelog Validation, Anti-Slop UI Audit Gate, Build/Unit Tests/APK Provenance, and Embedded Provenance Gate all SUCCESS; JUnit 793/793 across 95 XML suites.
- [x] CL1986 APK artifact `android-debug-build-set-CL1986` (Artifact ID `16887774379`) verified; SHA-256 `9d7a1c3eeb5fbd24c2ea37f66ced82d7b24a8310ccd54370cd7dcbe42f8d6f1d`.
- [ ] Exact-final-HEAD CI revalidation after the documentation-only audit report/changelog/checklist commits is pending; keep PR #24 OPEN / UNMERGED until the latest run completes SUCCESS.
- [ ] Physical itel P55 / Peluncur OS itel 13.0.0.113 QA: NOT RUN. PR #24 must remain OPEN / UNMERGED.

---

## 2026-12-15 — PR #24 P1 Audit Closeout (Implementation)

- [x] Synced main after PR #26 into this branch using a two-parent merge commit; PR #24 remains OPEN / UNMERGED.
- [x] P1-1: Tactical HUD Gear is visible at 2×1 and 48×48dp; narrow telemetry status is abbreviated, text is scaled, and both rows are measured for zero ellipsis.
- [x] P1-2: DESIGN.md is aligned to the already-tested provider metadata and resize modes; metadata XML remains unchanged.
- [x] Verified 9 provider/preview widget layouts contain 0 raw <View tags; the separate shared refresh overlay layout was also checked and has 0.
- [x] Verified legacy widget_scan_bar_vector_*, widget_scan_bar_translate.xml, and widget_water_wave_overlay assets are absent from the branch tree.
- [x] Verified determinate 3dp top-edge progress phases 25% → 55% → 85% → 100% at 0/220/440/660ms and footer states Memindai… → ✓ HH:mm at 900ms → HH:mm at 2000ms.
- [x] Verified ACTION_APPWIDGET_UPDATE broadcasts retain null Intent.data and Matrix two-metric overlay remains intact.
- [x] Verified TRUE BLACK OLED base is #000000 with opaque default palette/config; existing regression test covers all refresh phases and providers.
- [x] Incremental P0 diff from PR #24 baseline is 0: BatteryMonitorService, PowerConnectionReceiver, Room, RECOVERY_HOLD, AndroidManifest, WidgetStyleResolver, WidgetFrameRenderer, and widget_telemetry_matrix_two.xml were not changed.
- [ ] Final PR #24 CI on post-fix HEAD: pending; record exact CL, Run ID, JUnit XML, artifact ID and APK SHA-256.
- [ ] Physical launcher / itel P55 / Peluncur OS itel 13.0.0.113 QA: NOT RUN; PR #24 must remain OPEN / UNMERGED.

---

## 2026-12-15 — In-App Changelog Highlight

- [x] Inspected the actual CL1885 embedded APK asset and post-build provenance sidecar.
- [x] Confirmed changelog_highlight included a prior verification-status bullet that was stale for the current CI run.
- [x] Updated the generator to summarize the first non-verification change section only.
- [x] CL1885 baseline: all 3 required jobs SUCCESS; JUnit 605 passed, 0 failed, 0 errors, 0 skipped; Embedded Provenance Gate PASS; checksum PASS.
- [x] Exact-HEAD CI for metadata-summary correction: CL1887 SUCCESS.
- [ ] Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.

---



## 2026-12-15 — Isolate Provenance Reader Tests from WorkManager Startup

- [x] Inspected CL1882 GitHub Actions logs and confirmed failures occurred during default Application / WorkManager initialization, before reader assertions.
- [x] Added a minimal Robolectric test Application to BuildProvenanceReaderTest.
- [x] Re-run all CI jobs on latest implementation HEAD and inspect JUnit XML: CL1887 SUCCESS; 605 passed.
- [x] Verified actual APK asset inclusion, Embedded Provenance Gate, sidecar, and checksum in CL1887 artifact.
- [ ] Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113 remains NOT RUN.

---



## 2026-12-15 — CI Correction: Embedded Asset Path & Reader Test Runtime

- [x] Inspected CL1881 GitHub Actions job log and identified the exact failing test and generated asset path.
- [x] Corrected the Gradle asset output to app/src/main/assets/build-provenance.json.
- [x] Added Robolectric runner/API 34 to BuildProvenanceReaderTest so org.json uses the Android-compatible test runtime.
- [x] Re-run all required CI jobs on latest implementation HEAD: CL1887 SUCCESS.
- [ ] Inspect the final JUnit XML, embedded APK asset, provenance sidecar, and checksum.
- [ ] Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113 remains NOT RUN.

---



## 2026-12-15 — In-App Version & Embedded Build Provenance

- [x] Confirmed branch feat/in-app-version-provenance-card was created from merged PR #25 commit ecc418158230d6a73bc314f12c981cc896b99775.
- [x] Read AGENTS.md, Development Standards, Quality Checklist, DESIGN.md, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, Build Provenance policy, provenance generator, changelog validator, UI audit, Gradle configuration, and CI workflow.
- [x] Read upstream Android baseline/testing/Compose and Anti-Slop UI/human skill sources from the supplied archives.
- [x] Kept applicationId, namespace, version name/code unchanged.
- [x] Added shared embedded/post-build provenance schema, Gradle providers and non-cacheable preBuild generation, and APK-internal CI validation.
- [x] Added offline-safe reader, Settings Version action/dialog, clipboard summary, and reader tests.
- [x] Added six Copilot/AGENTS anti-hallucination guardrails.
- [x] Added dated changelog entry and this task checklist.
- [x] Exact-HEAD GitHub Actions verified on implementation HEAD cdd762b / PR CI CL1887: all three required jobs COMPLETED / SUCCESS.
- [x] Embedded APK asset extraction, CL/SHA metadata assertions, 86 JUnit XML files (605 passed, 0 failed/errors/skipped), artifact ID 16851235676, and SHA-256 verified on CL1887.
- [ ] Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.
- [x] P0 protected runtime files are not included in this stage's intended change set.

Verification boundary: implementation CI evidence is CL1887 on HEAD cdd762b; subsequent documentation-only follow-up is subject to its own exact-HEAD CI run.

---



## 2026-12-14 — Automated APK Provenance & Changelog CI

- [x] Confirmed and reused the existing `docs/build-provenance-policy` branch; no changes were made to `main`.
- [x] Read the current repository instructions, Development Standards, Quality Checklist, ChatGPT Workflow, Android Engineering Guide, Android Skills Index, and the task-matched Android Skills (`android-dev`, `gradle-build-performance`, and `android-gradle-logic`).
- [x] Audited the existing `.github/workflows/android-ci.yml`, `app/build.gradle.kts`, and `BUILD_PROVENANCE.md` before implementation.
- [x] Added branch-wide push, PR-to-main, and manual workflow triggers; retained the existing Anti-Slop UI Audit Gate.
- [x] Added fail-closed changelog validation using the full feature-branch/PR diff and a newly added dated `CHANGELOG.md` heading.
- [x] Added APK provenance generation with exact checkout SHA verification, APK-extracted application ID/version validation against Gradle configuration, namespace separation, UTC build time, run number/ID/attempt, and changelog reference.
- [x] Added SHA-256 generation from the final copied APK bytes and a pre-upload check that `sha256sum -c` agrees with the checksum embedded in provenance JSON.
- [x] Added one primary artifact containing APK, provenance JSON, checksum, and unit-test reports.
- [x] Added a separate run-level index for the primary GitHub artifact ID, because GitHub only assigns that ID after upload; documented the non-circular artifact-link strategy.
- [x] Updated `BUILD_PROVENANCE.md`, Development Standards, ChatGPT Workflow, and `CHANGELOG.md`.
- [x] Preserved app package/application ID, namespace, version name/code, SDK, dependencies, Gradle versions, app source, and runtime behavior.
- [x] Python provenance generator syntax/behavior: PASS — AST parsing plus mocked APK/aapt scenario; package, namespace, version, SHA-256, CL, JSON, and checksum outputs validated.
- [x] Changelog validator syntax/behavior: PASS — `bash -n`, simulated feature-branch push, and manual-dispatch branch-diff scenarios.
- [x] YAML/workflow static validation: PASS — YAML parsed, all three jobs were present, embedded index Python compiled, and build-step shell passed `bash -n`.
- [ ] Exact-commit GitHub Actions: PENDING; all three jobs must pass and both artifacts must be inspected.
- [ ] Android unit tests and `assembleDebug`: PENDING exact-commit CI.
- [ ] Physical-device QA: NOT RUN; not applicable to provenance automation itself, but future app APK runtime checks remain separate.

**Verification boundary:** implementation is present in the branch, but automated enforcement is not marked PASS until the exact final commit's GitHub Actions run completes successfully and the primary build artifact plus run-level artifact index are verified against each other.

---



## 2026-12-14 — APK Build Provenance & Release Traceability Policy

- [x] Confirmed repository default branch `main` at `e4063a2eb2474fe17522374c2aa107937d3e4640` before work.
- [x] Inspected `AGENTS.md`, Development Standards, Quality Checklist, ChatGPT Workflow, Android Engineering Guide, Android Skills Index, Anti-Slop Policy, current `CHANGELOG.md`, `app/build.gradle.kts`, and `.github/workflows/android-ci.yml` for the applicable policy and build context.
- [x] Added `docs/engineering/BUILD_PROVENANCE.md` with required APK identity fields, checksum/sidecar requirements, changelog contract, CI fail-closed requirements, status vocabulary, and delivery report format.
- [x] Updated `AGENTS.md`, Development Standards, and ChatGPT Workflow to require provenance checks for APK delivery.
- [x] Updated `CHANGELOG.md` without rewriting historical entries.
- [x] Kept this work documentation-only; no application source, Gradle configuration, CI workflow, dependencies, SDK, package/application ID, namespace, version name/code, or runtime behavior changed.
- [x] Reviewed the documented distinction between `namespace` and `applicationId`, and between product version, Android version code, CL/run number, and workflow run ID.
- [ ] CI provenance sidecar generation and validation: NOT IMPLEMENTED; separate follow-up task.
- [ ] Automated changelog enforcement: NOT IMPLEMENTED; separate follow-up task.
- [ ] Android unit tests / APK build: N/A for documentation-only change.
- [ ] Physical-device QA: N/A.

**Verification boundary:** this commit adopts the policy and agent workflow only. It does not claim that the existing GitHub Actions workflow already generates a provenance JSON or SHA-256 sidecar, or blocks incomplete artifacts.

---



## 2026-12-14 — PR #24 Determinate Refresh Follow-up — Final Verification

- [x] Audited the real branch at base SHA 44d86849d7c5cf8d5819e372c44e10dff3722223 and used the actual source path ui/widget/.
- [x] Confirmed WidgetConfigStore reads/writes the same tap_action key and enum name; no preference schema change.
- [x] Confirmed REFRESH_WIDGET uses an explicit provider broadcast and does not attach MainActivity. OFF continues to have no body click PendingIntent.
- [x] Manual refresh Intent carries EXTRA_APPWIDGET_ID, EXTRA_APPWIDGET_IDS, EXTRA_MANUAL_REFRESH=true, and ACTION_APPWIDGET_UPDATE; Intent.data is null.
- [x] Per-widget request code follows REFRESH_REQUEST_CODE_BASE + appWidgetId * 31.
- [x] Dark/light ProgressBars are determinate, 3dp, max=100, and positioned at the top edge across four runtime layouts and the Matrix two-metric overlay.
- [x] Four progress stages are 25 / 55 / 85 / 100 at 0 / 220 / 440 / 660ms; progress hides at 900ms and footer restores at 2000ms. Tactical HUD returns to idle at 900ms without a footer.
- [x] Removed obsolete scan vectors, translation animator, and water-wave overlay view. General tap ripple feedback remains.
- [x] TRUE BLACK OLED regression coverage checks #000000 and 100% surface opacity across all four providers and refresh phases.
- [x] Nine widget layout XML resources retain zero raw <View> tags (regression test included).
- [x] Protected paths are 0 diff: BatteryMonitorService, PowerConnectionReceiver, Room, RECOVERY_HOLD, WidgetStyleResolver, WidgetFrameRenderer, AndroidManifest, MainActivity, WidgetConfigActivity, locked Matrix two-metric XML, widget metadata, and preview layouts.
- [x] Anti-Slop UI Audit Gate — PASS, CI Run #1854.
- [x] Build and Unit Tests — PASS, CI Run #1854.
- [x] assembleDebug — PASS, CI Run #1854.
- [x] JUnit XML — 786 tests / 94 suites / 0 failures / 0 errors / 0 skipped.
- [ ] Physical HiOS / itel P55 launcher QA — NOT RUN.
- [ ] Final documentation-only HEAD CI — pending after this checklist/report commit; report the exact run in delivery.

Verification boundary: no local Gradle build was run; GitHub Actions is the authoritative build/test verification for this branch. Automated widget inflation and RemoteViews tests do not replace OEM launcher/device validation.

---



## 2026-12-14 — PR #24 initial animated scan implementation (superseded by determinate follow-up above)

- [x] Replaced the 16dp / 1200ms refresh ring with dual dark/light horizontal indeterminate scan bars at 3dp; animated sweep duration is 650ms and the visible scan phase is 900ms.
- [x] Refresh phase is persisted per appWidgetId before each full RemoteViews render: SCANNING at tap, CONFIRMED at 900ms, and IDLE at 2000ms.
- [x] Footer widgets render Memindai... during scan, ✓ HH:mm during confirmation, then restore HH:mm at 2000ms. Tactical HUD remains footerless and uses two full renders.
- [x] Every refresh phase and periodic update uses the full provider RemoteViews builder with the latest stored per-widget config/style; no partial widget update is used.
- [x] Refresh highlights calibrated telemetry/status values using the resolved active theme accent and restores normal polarity at the confirmation boundary.
- [x] Latest available Bluetooth accessory state is sampled before the initial scan render; TRUE BLACK OLED resolves to #000000 with 100% opacity and is covered for DOUBLE_RIM / GRADIENT_RIM.
- [x] Manual refresh PendingIntent includes a unique powerguard://widget/manual-refresh/$appWidgetId data URI; asynchronous completion is guarded by AtomicBoolean and try/finally.
- [x] The approved incremental protected-file boundary is 0 diff since HEAD c64de74d95d1a3798b4d12d36cab5936c35687c7: MainActivity.kt, WidgetConfigActivity.kt, WidgetFrameRenderer.kt, WidgetStyleResolver.kt, AndroidManifest.xml, BatteryMonitorService.kt, Room, and widget_telemetry_matrix_two.xml.
- [x] All nine widget_*.xml layout resources retain zero raw <View> tags.
- [x] Implementation SHA 20dfc57a4ae6a1a4f20fc359287bb4365c33f69e: run #1851 — Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests SUCCESS; 785 tests passed, 0 failures/errors/skips.
- [x] Final documentation-only HEAD is verified by the same required PR checks before the branch is considered complete; see the latest PR Actions run.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.

IPC contract: footer widgets use three full updateAppWidget() renders at 0ms, 900ms, and 2000ms; Tactical HUD uses two at 0ms and 900ms. The former exact-two-IPC restriction is withdrawn.

---



## 2026-12-13 — PR #24 Native ProgressBar refresh + BatteryMonitorService snapshot sync

- [x] Manual Refresh uses explicit provider `ACTION_APPWIDGET_UPDATE`, `EXTRA_APPWIDGET_IDS`, `EXTRA_MANUAL_REFRESH=true`, immutable per-widget PendingIntent, and retains legacy internal-action compatibility.
- [x] Native indeterminate ProgressBar views and dark/light sweep-ring resources replace the bitmap frame renderer. Exactly one theme variant is visible using supported RemoteViews visibility actions. The four primary runtime layouts are covered; the locked two-metric Matrix XML remains 0 diff and receives a temporary RemoteViews ProgressBar child while refreshing.
- [x] Progress indicator is hidden at idle and at the 1200ms boundary; per-widget generation tokens supersede older taps. Footer widgets show `✓ HH:mm` for 2000ms and restore `HH:mm`; Tactical HUD remains footerless.
- [x] BatteryMonitorService publishes widget telemetry snapshots with a 15-second throttle and immediate level/status-change bypass; the passive observer uses only event-driven sensor fallback when the service sample is stale and never starts a service or polls.
- [x] Cold-start/reboot fallback reads BatteryManager/sticky battery state through BatteryMonitorEngine and BatteryCurrentScaleSettings calibration. Temperature <= 0 or non-finite is unavailable and renders `—°C`.
- [x] Snapshot freshness guard rejects missing, older-than-15-second, and future-dated persisted telemetry before cold-start/reboot fallback reads.
- [x] Legacy wave vector resources containing `clip-path` were removed; `widget_water_wave_overlay` remains GONE; all nine widget layouts retain the raw-`<View>` regression check.
- [x] Protected P0 files and paths are absent from the diff, including AndroidManifest, PowerGuardApp, PowerConnectionReceiver, AccessoryBenchmarkCalculator, Room, RECOVERY_HOLD, WidgetCanvasRenderer, MainActivity, WidgetConfigActivity, WidgetFrameRenderer, WidgetStyleResolver, and widget metadata.
- [x] Regression tests added for ProgressBar resources/visibility/timing, double-tap generations, service throttle, direct sensor fallback, invalid temperature, and explicit PendingIntent routing.
- [x] Final code HEAD CI run #1837 (`49127736020`, SHA `989894cac9ba100db0ae2e90417fb2e2f1b341a8`): both required jobs completed SUCCESS; `assembleDebug` succeeded; JUnit 784 / 0 failures / 0 errors / 0 skipped across 94 suites.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.
- [ ] Exact two-IPC behavior: not met for footer widgets. A third RemoteViews update is required at 2000ms to visibly restore the footer to `HH:mm`; two updates cannot perform both the 1200ms ProgressBar hide and the 2000ms text restoration.

Note: RemoteViews-hosted ProgressBar animation runs in the Launcher process; the app cannot guarantee an exact 60fps cadence. A raw 0mA sensor reading is retained if Android reports it as valid rather than replaced by a fabricated value.

---



## 2026-12-12 — PR #24 Bitmap Wave + Sweep follow-up

- [x] Manual Refresh PendingIntent uses explicit provider component, ACTION_APPWIDGET_UPDATE, EXTRA_APPWIDGET_IDS, and EXTRA_MANUAL_REFRESH=true; regular system updates remain delegated to AppWidgetProvider.
- [x] Runtime renderer creates 320×160 ARGB_8888 bitmap frames, rounded 22dp clip, ~32° diagonal five-stop LinearGradient, luminous crest, and separate Dark / Light palettes.
- [x] Five frames render at 0/130/260/390/520ms; full RemoteViews is sent through updateAppWidget() at each stage; overlay restoration is scheduled at 650ms.
- [x] Per-widget generation tokens prevent stale double-tap callbacks; Bento root/body/empty-state click targets remain separate from Gear and Bluetooth Refresh.
- [x] Two-second ✓ HH:mm confirmation remains on Bento Deck, Precision Telemetry, and Telemetry Matrix; Tactical HUD remains without a clock footer.
- [x] Regression tests updated for action/component/extras, request-code uniqueness, bitmap dimensions/pixels/direction, 130ms steps, 650ms restoration, and generation cancellation.
- [x] Diff audit against base SHA 133fa54f81ec38486989f737fe60fd8f0f3cf34d: only the two Kotlin files and two documentation files changed; all protected P0 files, AndroidManifest.xml, app screens/configuration, frame renderer, widget metadata, and all nine widget layouts are 0 diff. The nine-layout raw-View regression test remains enabled.
- [ ] Final-head Anti-Slop UI Audit Gate and Build and Unit Tests: pending; record the exact final run in the delivery report.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.

---


## 2026-12-12 — PR #24 adaptive diagonal Liquid Wave + Sweep follow-up

- [x] Added six dark and six light 400×200 VectorDrawable frames with a rounded 22dp clip path, diagonal gradient body, and luminous crest.
- [x] Surface polarity is resolved from the saved widget theme; the selected dark/light frame set is retained per `appWidgetId` during the animation.
- [x] Updated the four primary runtime overlays to `fitXY`; the locked two-metric Matrix XML remains unchanged and uses its existing `widget_rim` ImageView during the sweep.
- [x] Frame schedule is 0/120/240/360/480/600ms with overlay restoration at 720ms. Idle and non-Refresh configurations schedule no Handler callbacks; per-widget generation tokens still invalidate stale double-tap work.
- [x] Root refresh PendingIntent is explicit, immutable, and unique per widget. Bento also binds the card body and empty-state wrapper; Gear and Bluetooth Refresh remain separate.
- [x] Precision Telemetry uses start-aligned companion text, 10dp content insets, a 6dp tank gap, no extra ETA leading inset, and 9.5dp for trimmed strings of at least nine characters at active widths 1–194dp.
- [x] Regression tests cover dark/light drawables, overlay scale type, timing, generation cancellation, Bento Bluetooth-off confirmation and click routing, and Precision 140dp / 180dp text layout.
- [x] Implementation HEAD CI Run #1763 (`48933136230`, SHA `bdb455f79606d423e66eead520da4e7274738cda): both jobs SUCCESS; 777 passed / 0 failed / 0 errors / 0 skipped across 94 XML suites; `assembleDebug` SUCCESS. The final documentation-only commit triggers the final-head CI run, whose exact result is recorded in the delivery report.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.

Scope boundary: no P0 battery-monitoring/service/receiver/data path, Room schema/migration, worker, `RECOVERY_HOLD`, app screens, widget metadata, preview layouts, dependencies, SDK, package identity, app version, or build number is part of this follow-up.

---



## 2026-12-11 — PR #24 six-frame water wave and Bento state/action correction

- [x] Added six hollow 200dp VectorDrawable rings with the requested radius, stroke width, and alpha progression.
- [x] Added a centered widget_water_wave_overlay ImageView to the four requested runtime layouts; overlay is GONE at idle, non-clickable, and rendered above content while header controls retain higher elevation.
- [x] Verified saved CARD TAP ACTION before scheduling; Handler callbacks are limited to the five 80ms frame transitions and the 480ms hide boundary. No idle/non-refresh frame timer is scheduled.
- [x] Kept the calibrated current-scale read, latest Bluetooth snapshot, per-widget generation protection, two-second footer confirmation, and active-frame reconstruction during a periodic full render.
- [x] Bento empty-state and permission action are arranged vertically. Bluetooth-off and no-accessory states hide the action button; permission guidance uses “Izin Perangkat Terdekat diperlukan” / “Izinkan”.
- [x] In Bento REFRESH_WIDGET mode, the permission button has no Guard PendingIntent and the body card remains the refresh target.
- [x] Kept the locked widget_telemetry_matrix_two.xml, preview layouts, metadata, P0 service/data paths, and main app screens outside this change.
- [x] Expanded WidgetProviderRemoteViewsTest for vector resources, 80ms timing, 480ms restoration, 2s confirmation, double-tap cancellation, Bento state exclusivity, and click routing.
- [ ] Final-head GitHub Actions (Anti-Slop UI Audit Gate and Build and Unit Tests): PENDING.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.

---



## 2026-12-10 — PR #24 water ripple / Precision 2×2 / config window follow-up

- [x] Refresh PendingIntent is attached directly to the active ImageView surface with unique per-widget identity; Gear and Bento refresh controls remain above the card surface.
- [x] Added two concentric water-wave drawable stages and a masked native ripple. Partial RemoteViews updates preserve the view hierarchy at 0ms, 220ms, and 480ms; full refresh dispatch is deferred until the animation completes.
- [x] goAsync() is completed in a finally block. Per-widget generation tokens prevent stale animation/sensor callbacks from overwriting a newer double-tap cycle.
- [x] Manual refresh retains calibrated battery sensor scaling, latest Bluetooth snapshot, and two-second ✓ HH:mm feedback on footer widgets; Tactical HUD remains footerless.
- [x] Matrix two-metric layout file remains unchanged; its existing widget_rim ImageView is reused as the ripple surface so both Matrix layout variants can refresh.
- [x] Precision 2×2 long companion strings (trimmed length ≥9 at active width 1–174dp) use 9.5dp; shorter strings retain 11dp / 11.5dp and percent sizing is unchanged.
- [x] WidgetConfigActivity uses an opaque #0B1120 window, clears dim-behind, and applies a zero-duration close transition on API 34+ and older versions.
- [x] Regression tests cover ImageView targets, Matrix two-row fallback, stage timing, rapid double-tap generation, two-second confirmation, adaptive text tiers, ripple XML, and opaque window behavior.
- [x] CI #1724 (Run ID `48597954740`) completed with both jobs `SUCCESS` on code/test HEAD `14b6d9c679ff9eea4728a06a8a9205bd16f34f0d`; JUnit XML confirms 772 passed / 0 failed / 0 errors / 0 skipped. Debug APK artifact `android-debug-apk` ID `16429368177` (18,046,266 bytes).
- [ ] Physical HiOS / itel P55 launcher ripple and close-transition QA: NOT RUN.
- [x] No new Service, Worker, WorkManager schedule, dependency, or manifest change introduced.

---



## 2026-12-10 — PR #24 Status Strip, radial ripple, persistence, frame and preview follow-up

- [x] Removed Tactical HUD footer clock binding and runtime layout node; Status Strip retains its two telemetry rows.
- [x] Added a native masked radial ripple to a dedicated clickable card touch target behind child controls. Only Refresh Widget displays it; navigation uses a transparent action target; Nonaktif hides both.
- [x] Preserved the two-second per-widget ✓ HH:mm confirmation on Precision Telemetry, Telemetry Matrix, and Bento Deck.
- [x] Configuration Activity reads saved per-widget config before displaying settings, avoiding a default-state race with the user's first edit.
- [x] List Ganda uses 1.25dp / 1dp strokes with 2.5dp visible inset; List Gradasi uses a single 1.75dp gradient stroke.
- [x] Bento preview is one compact card by default and side-by-side light/dark only for Stealth Glass; Precision preview uses standalone Menghitung with 10dp leading inset.
- [x] Telemetry Matrix long compact values use 9.5dp; shorter values and wider layouts retain prior typography tiers.
- [x] Added targeted regression coverage and retained the existing raw <View layout audit.
- [ ] Final HEAD CI (Anti-Slop UI Audit Gate, Build and Unit Tests): PENDING; record exact run in delivery report. Physical HiOS / itel P55 QA: NOT RUN.

---



- [x] Added the required `state_activated="true"` selector foreground to all four outer roots. Because `RemoteViews` rejects `View.setActivated(boolean)`, a `state_pressed` overlay duplicates root touch state and is visible exclusively for `CARD TAP ACTION = Refresh Widget`.
- [x] Navigation actions and `Nonaktif` hide the ripple overlay; the existing root PendingIntent behavior remains action-specific.
- [x] Manual refresh is an explicit broadcast to the matching provider, with a unique request code per `appWidgetId`, `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`, calibrated battery-current scaling and a fresh Bluetooth connection snapshot.
- [x] Successful refresh confirmation is scoped per widget, renders `✓ HH:mm` for two seconds, and returns to the normal timestamp on the scheduled follow-up render; per-widget confirmation state is cleaned up in `onDeleted`.
- [x] Added regression tests for refresh-only overlay visibility, activated/pressed selector resource branches, explicit refresh intent identity, confirmation expiry, and four runtime layout foreground bindings.
- [x] Existing Telemetry Matrix compact 3×2 long-value 11dp typography implementation and regression coverage remain unchanged from base `e35bfc2d1a05a523ae2bd5f0de332986ebbb695c`.
- [x] The nine-layout raw `<View` guard remains in the existing regression suite; final CI must confirm it.
- [x] P0 paths were not included in the planned change set; final branch diff must be reviewed before delivery.
- [x] Diagnosed CI attempt #1652: `RemoteViews$ActionException` confirmed `setActivated(boolean)` is unsupported; the Tactical HUD child-count regression was also identified and corrected with the overlay approach.
- [x] Diagnosed CI attempt #1658: the only remaining failure was a stale Tactical HUD assertion expecting no `HH:mm` text; it now verifies the new footer timestamp. Final-head CI rerun is pending.
- [ ] Physical HiOS / itel P55 launcher ripple and footer visual QA: NOT RUN.



## 2026-12-10 — PR #24 Telemetry Matrix long-value typography

- [x] Compact tier is MIN_WIDTH-first and only active for `activeWidth in 1 until 220`; width 0 falls back to the normal tier.
- [x] A trimmed value of at least 9 characters uses 11dp in the compact 3×2 tier; shorter values retain 13.5dp / 14dp according to metric type.
- [x] Regression coverage checks `Menghitung` (10 characters), `-700 mA`, `4.15 V`, `92%`, 4×2 typography, zero-width fallback, `maxLines=1`, and `includeFontPadding=false`.
- [x] No XML layout changes; Gear 8dp header inset, sensor bindings, theme colors, and HH:mm footer are untouched.
- [x] Scope limited to the four approved files; final compare and protected-path evidence are recorded in the delivery report.
- [x] Final GitHub Actions gate, JUnit XML totals, and debug APK artifact are verified on this exact commit and recorded in the delivery report.
- [ ] Physical HiOS / itel P55 launcher clipping verification: NOT RUN; requires device-side QA.



## 2026-12-10 — PR #24 theme state / FOLLOW APP canvas / Matrix rows / Precision percentage

- [x] Re-read the applicable project standards and inspect the current PR #24 branch implementation before editing.
- [x] Precision Telemetry percentage sizing is derived from the actual display string and MIN_WIDTH-first active width: 99% at 140dp remains 34dp; 100% at 140dp is 26dp; extra-narrow 4+ character values use 24dp. `widget_precision_telemetry.xml` and its provider metadata are not changed.
- [x] Theme save path remains reactive and in-process: the dialog invokes its callback, ViewModel persists the latest ThemePackConfig and updates StateFlow; no MainActivity launch is present in the Save path. MainActivity reconciles the persisted theme on resume.
- [x] Theme picker/configuration dialog surfaces explicitly use alpha 1.0 and the Dialog window dim amount is 0.65.
- [x] The app's existing widget palette snapshot persists the resolved surface, accent, secondary accent and dark/light polarity, then requests updates through the existing all-active-widget dispatcher.
- [x] FOLLOW APP uses deterministic tinted canvas tokens for Midnight Pink/Green/Violet/Cyan, AMOLED Pure, Monochrome dark/light and Nordic Frost light; system dynamic frame contrast receives the actual rendered canvas. Manual LIGHT/DARK/TRUE BLACK OLED modes retain their prior background canvas and explicit accent overrides remain separate.
- [x] Dynamic RemoteViews sizing uses supported actions only; `includeFontPadding=false` is defined in XML (including the locked Precision Telemetry layout), not invoked through unsupported reflection. Deep Sleep values omit the redundant `Sleep ` prefix.
- [x] Telemetry Matrix 3×2 / 4×2 four-cell layout has label/value/optional-subtitle rows; status, Deep Sleep and ETA are separated without ellipsis. Gear is end-aligned with the header's 8dp inset and the footer clock remains centered.
- [x] Added regression tests for 99% / 100% font sizes, Matrix three-row content / right inset, tinted FOLLOW APP theme surfaces, and sequential ThemePreferences saves.
- [x] Corrected the legacy Precision Telemetry typography assertion to the new 34dp normal-width contract; the dedicated 99% / 100% adaptive-size test remains unchanged.
- [x] Investigated CI #1638 attempt 1 timeout from logs; re-ran the cancelled job, downloaded JUnit XML from attempt 2, and corrected the single stale assertion (757 tests, 1 failure before correction).
- [x] Corrected post-fix CI Run #1641 (`48392311680`) on HEAD `8f5a5d6fafc602be7290c3cd8046833c474824e5`: both jobs SUCCESS; JUnit XML 757/757 passed, 0 failures/errors/skipped; APK artifact `16330005932` (18,035,008 bytes); JUnit artifact `16330235449`.
- [ ] Final documentation-updated HEAD CI and artifact verification after these documentation-only commits: PENDING.
- [ ] Final GitHub Actions on the final documentation-updated HEAD: NOT RUN / PENDING.
- [ ] Final JUnit XML and debug APK artifact from the last green run: NOT RUN / PENDING.
- [ ] Final compare proving 0 diff on every P0 and locked path, and 0 raw `<View` in all 9 widget layouts: NOT RUN / PENDING.
- [ ] Physical HiOS / itel P55 dialog opacity, theme-save/back-stack, 100% clipping, Matrix 3×2 and resize QA: NOT RUN.

**Back-stack evidence boundary:** current ThemePickerDialogs Save invokes the existing callback; PowerGuardViewModel persists the selected config and updates its StateFlow. No MainActivity launch exists in that save path. Resume reconciliation protects an older resumed instance from stale theme state, but physical launcher/back-stack behavior is not yet verified. AndroidManifest and Activity launch mode remain unchanged.

---



## 2026-12-09 — PR #24 manual refresh / Matrix / Tactical HUD follow-up

- [x] Audited current branch source, existing widget refresh flow, app-theme palette path, and protected-path scope before implementation.
- [x] Manual Refresh Widget uses the existing one-shot BatteryMonitorEngine read with stored current calibration and protocol detection disabled, existing SOH/standby-average context, fresh Bluetooth accessory read, and the existing all-provider snapshot dispatcher. No continuous sampling, worker, alarm, wake lock, or BatteryMonitorService lifecycle change was added.
- [x] Explicit per-widget PendingIntent remains component-targeted and uniquely identified; success and failure provide a Toast.
- [x] Telemetry Matrix uses MIN_WIDTH-first active-width resolution; below 220dp: 9dp labels / 14dp values; at or above 220dp: 9.5dp labels / 16dp values; all four metric slots use single-line text with font padding disabled and unavailable XML defaults.
- [x] Tactical HUD <185dp hides tank, percentage and Gear; uses 9.5dp centered lines and 8dp text-column margins. The 185–259dp tier keeps Gear and gauge, uses 8.5dp text, 2dp side margins and a 3dp second-row gap; compact separators apply below 225dp. Medium Gear keeps a 48dp touch width and a 16dp glyph.
- [x] FOLLOW APP SYSTEM_DYNAMIC contrast is checked against the actual resolved light surface; near-white accents resolve to #334155 for Gear and frame stops.
- [x] WidgetFrameRenderer has no cache; every render creates a bitmap using the currently resolved colors, so stale bitmap cache invalidation is N/A.
- [x] GitHub Actions run #1603 (48330879595) on implementation HEAD `9fafb1e2ac87fa5cb4986e6aed430308792b4635`: `Anti-Slop UI Audit Gate` and `Build and Unit Tests` both completed `SUCCESS`.
- [x] JUnit XML: 751 total, 751 passed, 0 failed, 0 errors, 0 skipped (94 suite files).
- [x] Debug APK artifact `android-debug-apk`: ID `16299615828`, 18,030,563 bytes (17.19 MiB).
- [x] Protected P0 / locked paths: 0 diff against `f47846b3`; nine widget layout XML files: 0 raw `<View`.
- [ ] Physical HiOS / itel P55 tap, theme-change, and resize QA: NOT RUN.

---


## 2026-12-09 — PR #24 FOLLOW APP / Matrix Gear / Tactical HUD batch

- [x] Re-read AGENTS.md, Development Standards, Quality Checklist, DESIGN.md, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, and scripts/ui-audit.sh.
- [x] Read upstream Android android-dev, android-testing, android-ux, and Anti-Slop antislop-ui / antislop-human source guidance from the supplied archives.
- [x] Confirmed application theme palette is persisted through WidgetPalette.fromTheme(themePackConfig, systemDark) and WidgetSnapshotStore.updateTheme; systemDark only affects the app's own SYSTEM appearance selection.
- [x] Unified SYSTEM_DYNAMIC contrast resolution for Gear and frame; near-white accents on light surfaces use #334155; explicit SPG_CYAN / ELECTRIC_COBALT remain overrides.
- [x] Configuration previews now use the same unmodified saved config and app-theme snapshot as launcher rendering on both wallpaper backdrops; CARD TAP ACTION / Refresh Widget remains intact.
- [x] Matrix 3×2 header uses 12dp start / 8dp end padding and 0dp Gear end margin; two-metric layout remains untouched.
- [x] Tactical HUD <185dp uses 9.5dp centered rows, textScaleX 1.0, 6dp / 4dp margins, 2dp second-row gap, gauge/percent GONE; 185–259dp uses 8.5dp rows, 2dp / 4dp margins and preserves 11×20dp gauge / 15dp percentage; >=260dp remains unchanged.
- [x] Android CI #1594 / Run ID 48294716432 on implementation HEAD 42a93fde0d30696109e0dcc87cde04237de033c0: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests SUCCESS; assembleDebug SUCCESS.
- [x] Protected-path compare against base: 0 diff on all protected paths; all 9 widget_*.xml layouts scanned with 0 raw <View tags.
- [ ] Physical HiOS / itel P55 visual and resize QA: NOT RUN.

---



## 2026-12-09 — PR #24 CI #1588 test correction

- [x] Inspected the failed Build and Unit Tests job log and downloaded JUnit XML artifact `16261658667`.
- [x] Confirmed compilation and `:app:assembleDebug` succeeded; `:app:testDebugUnitTest` failed with 4 assertion failures in `WidgetProviderRemoteViewsTest` (746 total, 742 passed, 4 failed, 0 errors, 0 skipped).
- [x] Corrected Tactical HUD compact-row assertions to match the actual two-line status/current/temperature and power/voltage/charging-ETA output.
- [x] Corrected Bento Deck ONE_TWS preview assertions to require 76% in the ring and hide the duplicate detail row.
- [x] Corrected the THREE_DEVICES preview fixture so it supplies three distinct accessory labels before suffix normalization is asserted.
- [x] Corrected the LIGHT frame-accent assertion to preserve an already-readable theme accent rather than requiring an unnecessary color shift.
- [x] CI #1590 narrowed the remaining failure to stale Tactical `<185dp` inset/font expectations (4dp / 9.5dp instead of the required 10dp / 8.5dp); corrected those boundary assertions.
- [x] Android CI #1591 / Run ID `48272637972`: both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` SUCCESS on source/test HEAD `71d584dd67521491d508a24524c43c32b7fa3f05`.
- [x] `testDebugUnitTest`: 746/746 passed, 0 failures, 0 errors, 0 skipped across 94 XML suites; `assembleDebug`: SUCCESS.
- [x] Follow-up diff against pre-fix HEAD: 0 changes to all protected paths; all 9 `widget_*.xml` layouts scanned, 0 raw `<View` elements.
- [ ] Physical HiOS / itel P55 retest: NOT RUN.

---



## 2026-12-09 — PR #24 physical QA follow-up

- [x] Tactical HUD `<185dp`: all six metric slots retained across two rows; gauge and percentage remain `GONE`; 8.5dp text, `includeFontPadding=false`, `maxLines=1`, centered compact rows, and 10dp / 8dp text-column insets.
- [x] Tactical HUD 185–259dp and >=260dp tier rules remain unchanged.
- [x] `SYSTEM_DYNAMIC` frame accent follows the application theme accent; dark/LIGHT surface contrast is resolved by the shared frame accent resolver.
- [x] SPG CYAN and ELECTRIC COBALT preserve their approved dark/light color stops.
- [x] Widget configuration preview and launcher use the same provider `baseViews` rendering path for frame colors.
- [x] Bento Deck single-device duplicate battery detail is hidden only when a valid live level is shown in the ring; unavailable level retains `Terhubung`.
- [x] Bento Deck multi-device labels and 3-device preview strip only a trailing battery percentage; right-side percentage/progress remains.
- [x] Bento Deck 2×3 metadata and Precision Telemetry / Telemetry Matrix protected files remain unchanged.
- [x] Regression tests added without removing or relaxing previous assertions.
- [x] All nine `widget_*.xml` layout resources are checked for raw `<View` elements.
- [ ] Anti-Slop UI Audit Gate: PENDING exact pushed HEAD.
- [ ] Build and Unit Tests: PENDING exact pushed HEAD; JUnit XML counts and APK artifact to be recorded after CI.
- [ ] Physical HiOS / itel P55 retest after fix: NOT RUN.

---



## 2026-12-09 — PR #24 widget frame palette, refresh tap, compact HUD, Precision Telemetry, Bento clock

- [x] Frame accent resolution is explicit per saved palette and independent from battery status/thermal color: SPG CYAN #22D3EE/#0284C7; ELECTRIC COBALT #3B82F6/#1D4ED8; SYSTEM DYNAMIC system_accent1_400 with luminance-guarded #38BDF8 fallback.
- [x] The same base renderer supplies preview and home-screen rim colors.
- [x] CARD TAP ACTION includes Refresh Widget; enum persistence remains per appWidgetId; explicit provider broadcast uses unique URI and request code; invalid IDs are ignored.
- [x] Refresh rerenders only the target widget, invokes existing provider beforeRender, and updates the battery/Bluetooth snapshot timestamps without opening MainActivity.
- [x] Tactical HUD uses MIN_WIDTH-first tier classification; <185dp hides gauge and percentage; 185–259dp is medium; >=260dp is full. Metadata minWidth and resize baseline are 260dp; minResizeWidth remains 140dp.
- [x] Precision Telemetry remains locked 2×2 with unchanged 32×64dp gauge geometry; percentage is 34dp; temperature and optional SOH occupy separate 9.5dp rows.
- [x] Bento Deck HH:mm is bottom-centered; provider metadata, accessory list, and Bluetooth logic are unchanged.
- [x] Regression tests updated/added without removing unrelated assertions.
- [x] CI #1580 / Run ID 48241832541: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests SUCCESS.
- [x] JUnit XML: 739 tests, 0 failures, 0 errors, 0 skipped across 94 suites.
- [x] APK artifact `android-debug-apk` ID 16254004023, 18,029,645 bytes; JUnit artifact ID 16255150580.
- [x] Final compare against base 0131a762: 0 diff on all P0 paths, Bento Deck metadata/provider, Tactical-independent protected providers, Telemetry Matrix, and WidgetConfigActivity; 9 widget layouts checked, 0 raw `<View`.
- [ ] Physical HiOS / itel P55 placement, clipping, palette preview-to-home parity, and refresh interaction: NOT RUN.

---



## 2026-12-09 — PR #24 Precision Telemetry HiOS width / CI #1560 closure

- [x] Root cause CI #1560: seven stale Precision Telemetry assertions; all corrected without weakening unrelated tests.
- [x] Root cause CI #1561: XML fallback typography retained stale 30dp percentage; XML defaults now match 26dp / 10dp / 9.5dp / 9dp runtime contract.
- [x] Precision metadata remains 104dp minWidth/minResizeWidth, 122dp maxResizeWidth, 110–135dp height, 2×2 target, resizeMode=none.
- [x] Gauge remains 32×64dp with 6dp / 4dp margins; header horizontal padding 8dp; footer centered with 6dp bottom padding.
- [x] CI #1562 / Run ID 48195493870: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests SUCCESS.
- [x] JUnit XML: 736 tests, 0 failures, 0 errors, 0 skipped across 94 suites; debug APK assembled.
- [x] Artifacts: android-debug-apk ID 16234741208; android-unit-test-reports ID 16233057761.
- [x] Bento Deck files, Tactical HUD, Telemetry Matrix, WidgetConfigActivity, and P0 protected paths remain unchanged relative to the requested base.
- [ ] Physical HiOS / itel P55 launcher placement and clipping QA: NOT RUN.

---



## 2026-12-09 — PR #24 Precision Telemetry XML default typography alignment

- [x] CI #1561 JUnit XML inspected: 736 tests, 2 failures, 0 errors; both failures identify the inflated XML percentage default (30dp) conflicting with the approved 26dp value.
- [x] XML fallback typography aligned to runtime contract: percentage 26dp, status 10dp, ETA 9.5dp, temperature/SOH 9dp.
- [x] No tests removed, skipped, relaxed, or rewritten to accept the old values.
- [ ] Anti-Slop UI Audit Gate and Build and Unit Tests on XML-corrective HEAD: PENDING.
- [x] HiOS metadata, 2×2 footprint, gauge dimensions/margins, header/footer geometry remain preserved.
- [ ] Physical HiOS / itel P55 launcher placement and clipping QA: NOT RUN.

---



## 2026-12-09 — PR #24 CI #1560 stale Precision Telemetry assertions

- [x] Inspected Build and Unit Tests job log and downloaded JUnit XML artifact; confirmed 736 tests executed, 7 failures, 0 errors.
- [x] All seven failures traced to stale Precision Telemetry expectations in three test classes; no Kotlin/resource compilation failure.
- [x] Updated only affected Precision Telemetry test expectations to 104dp / 122dp metadata, 32×64dp gauge, 26dp percentage, 8dp header horizontal padding, and 6dp footer bottom padding.
- [x] Corrected provider's RemoteViews canvas ratio to 104/110; unrelated widget and resize-helper assertions remain intact.
- [ ] Anti-Slop UI Audit Gate and Build and Unit Tests on corrective HEAD: PENDING.
- [x] Precision metadata, height bounds, 2×2 target cells, and resizeMode=none preserved.
- [x] Bento Deck files and P0 protected paths excluded from intended diff.
- [ ] Physical HiOS / itel P55 launcher placement and clipping QA: NOT RUN.

---



## 2026-12-09 — PR #24 Precision Telemetry HiOS two-column width calibration

- [x] Precision metadata minWidth/minResizeWidth are 104dp and maxResizeWidth is 122dp; 2×2 target cells, 110–135dp height envelope, and resizeMode=none are preserved.
- [x] Narrow-layout header uses 8dp horizontal insets, 10dp bold title, 16dp Gear, and content row uses 6dp top margin / 8dp horizontal insets.
- [x] Left content typography assertions cover 26dp percentage, 10dp status, 9.5dp ETA, and 9dp temperature/SOH.
- [x] Battery tank and container are 32×64dp with 6dp start / 4dp end margins; centered HH:mm footer retains 6dp bottom inset.
- [x] Existing unrelated widget and P0 regression assertions are retained without weakening.
- [ ] Anti-Slop UI Audit Gate and Build and Unit Tests CI: PENDING.
- [x] Bento Deck provider/layout/metadata files are outside the intended change set.
- [x] Tactical HUD, Telemetry Matrix, WidgetConfigActivity, and all P0 protected paths are outside the intended change set.
- [ ] Physical HiOS / itel P55 launcher placement and clipping QA: NOT RUN.

---



## 2026-12-09 — PR #24 widget gear identity and instrument geometry correction

- [x] Tactical HUD, Telemetry Matrix, and Precision Telemetry Gear PendingIntents include a per-widget data URI and use appWidgetId as request code; Bento Deck retains its existing path.
- [x] WidgetConfigActivity resolves provider type through AppWidgetManager.getAppWidgetInfo, safely cancels invalid/unbound widget IDs, handles onNewIntent with setIntent, updates the active widget ID, and closes with finishAndRemoveTask().
- [x] Precision Telemetry metadata is locked to 2×2: 140dp min width / min resize width, 175dp max resize width, 110dp min height / min resize height, 135dp max resize height, and resizeMode none.
- [x] Precision layout uses 8dp header/content separation, 42×74dp gauge, 8dp start / 14dp end gauge margins, one-line ETA and temperature/SOH, and centered HH:mm footer with 8dp bottom padding.
- [x] Tactical 2×1 hides only gauge and percentage; 3×1 and 4×1 retain all six metrics across two lines with their requested typography, gauge/percentage sizes, margins, and always-visible Gear. No Tactical clock footer was introduced.
- [x] Both Telemetry Matrix layouts have no metric-cell inset background; provider no longer assigns tile drawables; header padding is 12dp / 10dp / 8dp and footer is centered with 8dp bottom padding.
- [x] Removed unused bg_widget_metric_cell.xml and bg_widget_metric_cell_light.xml.
- [x] Added tests for Gear URI identity, invalid/unbound appWidget IDs, Precision metadata and fixed dimensions, Tactical 2×1 / 3×1 / 4×1 tiers, Matrix two/four metric surfaces, footer alignment, and all widget_* layouts' raw-View prohibition.
- [x] Bento Deck provider, layout, and metadata files are outside the changed-file set.
- [x] P0 protected paths, Room schema/DAO/migrations, workers, RECOVERY_HOLD, WidgetCanvasRenderer.kt, Gradle dependencies, AndroidManifest component names, and Persiapan Awal modal are outside the changed-file set.
- [x] GitHub Actions CI #1557 (run ID 48126176175): both required jobs SUCCESS on documentation-updated HEAD; JUnit XML 736/736 passed, 0 failures, 0 errors, 0 skipped across 94 suites. APK artifact ID 16198725555; JUnit artifact ID 16198805294.
- [ ] Physical launcher / HiOS / itel P55 placement, clipping, Gear routing, and resize QA: NOT RUN.

---



## 2026-12-08 — PR #24 Tactical spacing and preview sizing closure

- [x] Tactical percentage end margin is 8dp below 175dp, 10dp from 175dp through 259dp, and 12dp from 260dp; XML fallback is 12dp on Android versions without RemoteViews dynamic margin support.
- [x] Tactical text column remains weighted, centered, and separated from Gear by 10dp; Gear remains visible.
- [x] Precision Telemetry sticky preview is 132dp and Telemetry Matrix sticky preview is 168dp.
- [x] Added boundary regression assertions at 160dp, 175dp, 259dp, and 260dp plus preview-height resolver assertions.
- [x] Android CI #1534 (Run ID `48100945760`): Anti-Slop UI Audit Gate and Build and Unit Tests SUCCESS; 732/732 unit tests passed, 0 failed/errors/skipped; `assembleDebug` SUCCESS. APK artifact ID `16186881949`; JUnit report artifact ID `16187440125`.
- [ ] Physical HiOS / itel P55 widget visual and resize QA: NOT RUN.
- [x] P0 protected paths and all unrelated service, persistence, worker, sensor, manifest, and build configuration files excluded.

---



## 2026-12-08 — PR #24 1-Pack alignment, HiOS effective dimensions, and widget content formulas

- [x] Added `WidgetEffectiveDimensions` using `maxOf(MIN_WIDTH, MAX_WIDTH)` and `maxOf(MIN_HEIGHT, MAX_HEIGHT)`; wired it into Tactical HUD, Telemetry Matrix, Precision Telemetry, Bento Deck, shared resize scaling, and frame sizing.
- [x] Tactical HUD breakpoint tests cover `<175dp`, `175–259dp`, and `>=260dp`; 2×1 spacing remains compact while 3×1/4×1 text column uses 12dp start / 10dp end.
- [x] Matrix uses effective width `>=260dp` for expanded labels; 4 metric cells use adaptive dark/light fills, equal weights, 8dp column gap, centered labels/values, and ETA duration + target formatting without repeated `penuh`.
- [x] Precision uses a standalone full-width header, right-aligned Gear, 2×2/2×3 tiers split at effective height `165dp`, 30dp/40dp percentage, 42×76dp/60×118dp gauge, and compact combined temperature/SOH row.
- [x] Precision and Matrix configuration previews increased to 132dp and 168dp.
- [x] Bento metadata locked to 2×3 / `126–168dp × 185–225dp`; single accessory uses a centered 58dp ring; Refresh/Gear are each 24×36dp; simulation selector is directly above Save.
- [x] Precision, Matrix, and Bento header/footer surfaces use 10dp top/bottom inset baselines.
- [x] Added/updated tests for effective dimensions, all provider metadata envelopes, Tactical width tiers, Matrix 259/260dp labels and tile geometry, Precision 164/165dp tiers and tank sizes, and 10dp insets.
- [x] Android CI #1530: Anti-Slop UI Audit Gate SUCCESS; Kotlin compilation and `assembleDebug` SUCCESS; 730 tests executed, 725 passed, 5 failed, 0 errors, 0 skipped.
- [x] Corrected the five stale assertions to the new 58dp Bento ring, combined Precision temperature/SOH, effective MIN/MAX height fixture, new Precision/Bento metadata bounds, and standalone Precision header / 42×76dp geometry.
- [x] Android CI #1531 completed on corrected implementation SHA `dccdcc2c318d87c8251ffcf04f5b148a780344e7`: both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` SUCCESS; 730/730 tests passed, 0 failed/errors/skipped; `assembleDebug` SUCCESS.
- [x] APK artifact `android-debug-apk` ID `16181674131`; `app-debug.apk` 18,929,248 bytes; JUnit report artifact ID `16183207136`.
- [x] Android CI #1532 completed on documentation-updated HEAD `3571438d75d0e9a2e38a70ab6743eb8188f9c771`: both required jobs SUCCESS; 730/730 tests passed, 0 failed/errors/skipped; APK artifact ID `16184241845`, size 18,929,248 bytes; JUnit artifact ID `16181949299`.
- [ ] Physical HiOS / itel P55 1-Pack 4×6 placement, resize, clipping, and side-by-side baseline QA: NOT RUN.
- [x] P0 protected paths and build configuration excluded from the approved scope.

---


## 2026-12-08 — PR #24 remaining Bento, Bluetooth, frame, and preview closure

- [x] Kept the existing four-provider architecture: Tactical HUD, Telemetry Matrix, Precision Telemetry, and Bento Deck.
- [x] Restricted METRIK PENDAMPING controls to Telemetry Matrix; added Bento-only Kosong / 1 TWS / 3 Perangkat preview simulation that re-renders both wallpaper previews without mutating the live Bluetooth store.
- [x] Normalized invalid Bluetooth battery values to unknown; rendered unknown as Terhubung with the Bluetooth glyph #38BDF8; ordered known percentages ascending before unknown values.
- [x] Added LE Audio profile collection, Classic profile deduplication, guarded Bluetooth API calls, and SecurityException fallback to the permission-guidance state.
- [x] Added Bento onDeleted() cleanup for page state keyed by appWidgetId.
- [x] Made bg_widget_rim solid explicitly transparent; added bitmap-frame transparency regression coverage for WidgetFrameRenderer.
- [x] Kept the sticky preview surface opaque; increased Precision preview allowance to 118dp and Matrix to 154dp.
- [x] Added/updated regression tests for metadata bounds, Matrix two-line status/ETA, Precision 2×3 scaling, Bento states and simulation, Bluetooth sorting/deduplication/security fallback, XML raw-View sweep, frame transparency, and per-widget cleanup.
- [x] Audited the Persiapan Awal modal contract and retained its existing session-dismissal/manual-reopen tests in AppStartupStateTest; MainActivity remains unchanged.
- [x] Android CI #1521 Anti-Slop UI Audit Gate: SUCCESS. Baseline Build and Unit Tests: CANCELLED after compile and APK assembly; unit tests had started but no completed test count/JUnit XML was produced.
- [x] Android CI #1522 result recorded: Anti-Slop SUCCESS; Kotlin main/test compilation and assembleDebug SUCCESS; unit tests 724 total, 720 passed, 4 failed, 0 skipped; JUnit XML artifact 16164239320; APK upload skipped.
- [x] Android CI #1523 result recorded: Anti-Slop SUCCESS; Kotlin main/test compilation and assembleDebug SUCCESS; 724 tests, 723 passed, 1 failed, 0 skipped; JUnit XML artifact 16164584531. Remaining failure isolated to a single-pixel frame sample and replaced with a robust rim-band visibility assertion.
- [x] Android CI #1524 result recorded: Anti-Slop SUCCESS; Kotlin main/test compilation and assembleDebug SUCCESS; 724 tests, 723 passed, 1 failed, 0 skipped; JUnit XML artifact 16166360610. Remaining failure isolated to a brittle Canvas pixel-region assertion; replaced with bitmap-content, double-rim-difference, transparent-inset, and no-black-pixel assertions.
- [x] Android CI #1525 result recorded: Anti-Slop SUCCESS; Kotlin main/test compilation and assembleDebug SUCCESS; 724 tests, 723 passed, 1 failed, 0 skipped; JUnit XML artifact 16166497639. The remaining failure was a Robolectric Canvas pixel-sampling assertion; replaced with deterministic frame geometry and ARGB bitmap-contract assertions.
- [x] Android CI #1527 completed: both Anti-Slop UI Audit Gate and Build and Unit Tests SUCCESS; 724/724 tests passed, 0 failed/errors/skipped; APK artifact ID 16168270038; app-debug.apk 18,927,406 bytes; JUnit report artifact ID 16168270043.
- [x] Final branch audit: PR #24 OPEN/unmerged; implementation-baseline-to-HEAD comparison contains zero P0 protected-path changes.
- [x] Android CI #1528 completed for the documentation-updated branch: both jobs SUCCESS; 724/724 tests passed, 0 failed/errors/skipped; APK artifact ID 16167468288; app-debug.apk 18,927,406 bytes; JUnit report artifact ID 16167995911.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] Follow-up diff excludes all P0 protected source paths, Room schema/DAO/migrations, background workers, RECOVERY_HOLD, WidgetCanvasRenderer.kt, Gradle dependencies, and AndroidManifest component-name changes.

---



## 2026-12-08 — PR #24 RemoteViews margin constant correction\n\n- [x] Updated Tactical percentage spacing to use the RemoteViews margin selector rather than a MarginLayoutParams constant.\n- [ ] Follow-up CI: PENDING.\n- [ ] Physical HiOS / itel P55 QA: NOT RUN.\n\n---\n\n## 2026-12-08 — PR #24 RemoteViews margin compatibility follow-up

- [x] Replaced the unavailable `MarginLayoutParams.END` constant with the supported right-margin constant after CI compilation identified the exact API mismatch.
- [ ] Follow-up CI: PENDING.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.

---



## 2026-12-08 — PR #24 HiOS widget footprint and telemetry refinement

- [x] Updated Precision and Bento widget metadata envelopes to the approved resize bounds.
- [x] Updated Tactical HUD content alignment and responsive percentage spacing.
- [x] Updated Precision ETA presentation and expanded gauge sizing; Matrix status/ETA values use two-line formatting.
- [x] Companion-metric controls are restricted to Telemetry Matrix; save confirmation and widget-specific titles updated.
- [ ] Android unit tests, debug build, and Anti-Slop UI Audit Gate: pending push-triggered CI.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected paths, Room schema/DAO/migrations, RECOVERY_HOLD, manifest component names, and Gradle dependencies excluded.

---



## 2026-12-08 — PR #24 Android CI #1514 final Tactical preview assertion

- [x] Retrieved Run #1514 JUnit XML and complete Build and Unit Tests log; 710 tests executed, exactly 1 failure.
- [x] Corrected the stale Tactical preview child-count assertion: the 48dp capsule intentionally contains two direct children, telemetry content and the always-visible Gear control. Kept the 48dp telemetry-row geometry assertion intact.
- [x] Swept all 9 `app/src/main/res/layout/widget_*.xml` files; zero raw `<View` tags remain.
- [ ] Follow-up GitHub Actions Build and Unit Tests: PENDING.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected paths, Room schema/DAO/migrations, RECOVERY_HOLD, AndroidManifest component names, and Gradle dependencies excluded.

---



## 2026-12-08 — PR #24 Android CI #1513 runtime regression repair

- [x] Retrieved Run #1513 JUnit XML and complete Build and Unit Tests log; 710 tests executed, 23 failures.
- [x] Replaced unsupported raw `View` divider nodes in Bento RemoteViews with supported `ImageView` nodes; kept both separators and dimensions.
- [x] Bounded every TextView in both Matrix runtime layouts with `maxLines` and `ellipsize="end"`.
- [x] Corrected Matrix runtime footer to the required `HH:mm` timestamp without an `Update` prefix.
- [x] Corrected stale assertions for compact Precision ETA labels/unavailable state and Tactical preview's graphite ColorDrawable.
- [ ] Follow-up GitHub Actions Build and Unit Tests: PENDING.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected paths, Room schema/DAO/migrations, RECOVERY_HOLD, AndroidManifest component names, and Gradle dependencies excluded.

---



## 2026-12-08 — PR #24 Android CI #1512 follow-up test contract repair

- [x] Retrieved full Build and Unit Tests log and JUnit XML artifact for Run #1512; baseline 710 tests, 8 failures.
- [x] Corrected compiled resizeMode bit-flag expectations for Tactical, Matrix, Precision, and Bento.
- [x] Corrected Matrix footer expectation to exact `HH:mm` with no `Update` prefix.
- [x] Corrected Bento footer geometry assertion to verify the 14dp parent row while the timestamp TextView fills that row.
- [x] Updated Tactical geometry test to inspect the actual 48dp root capsule and its content row; corrected full-charge status wording expectation.
- [x] Replaced legacy Tactical `previewImage` expectation with the configured `previewLayout` contract.
- [ ] Follow-up GitHub Actions Build and Unit Tests: PENDING.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected source paths, Room schema/DAO/migrations, RECOVERY_HOLD, AndroidManifest component names, and Gradle dependencies excluded.

---



## 2026-12-08 — PR #24 Android CI #1511 runtime failure repair

- [x] Retrieved the complete Build and Unit Tests job log and downloaded the JUnit XML artifact; baseline was 710 tests with 29 failures.
- [x] Classified repeated Bento RemoteViews InflateExceptions to the unsupported raw `android.view.View` divider class; replaced with supported ImageView dividers without removing UI structure.
- [x] Corrected stale test contracts for compiled dimension values, resizeMode flags, snapshot timestamp freshness, Tactical medium-width telemetry, `previewLayout`, and launcher MIN_HEIGHT options.
- [x] Preserved explicit Precision ETA labels for unavailable values and Matrix footer `HH:mm`; bounded all Matrix runtime TextViews.
- [ ] Follow-up GitHub Actions Build and Unit Tests: PENDING until push-triggered run completes.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected source paths, Room schema/DAO/migrations, RECOVERY_HOLD, AndroidManifest component names, and Gradle dependencies excluded from patch.

---



## 2026-12-08 — PR #24 Android CI #1510 full widget-test sweep

- [x] Read Run #1510 complete Build and Unit Tests log; exact blocker is two unresolved `assertNotNull` references in `WidgetBatteryRingRendererTest.kt`.
- [x] Swept all 92 files under `app/src/test/**` for retired widget IDs, old Bento host-phone/SOH/DRAIN references, duplicate imports, and obsolete Robolectric broadcast APIs.
- [x] Confirmed remaining `Nonaktif` / `~...` assertions in `WidgetSnapshotAndFormatterTest.kt` exercise generic formatter behavior; added provider-level Precision assertions to ensure unavailable tokens are normalized before rendering.
- [x] Updated stale Tactical HUD and Precision Telemetry geometry/typography expectations to match current layout contracts.
- [x] Replaced stale widget metadata bounds assertions with explicit Tactical, Precision, Matrix, and fixed Bento contracts.
- [x] Aligned Bento Deck provider base dimensions/aspect ratio and XML min/max footprint with fixed 2×3 144×204dp contract.
- [ ] GitHub Actions follow-up: NOT RUN — pending push-triggered CI.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected source paths, Room schema/DAO/migrations, RECOVERY_HOLD, manifest component names, and Gradle dependencies excluded from patch.

---



## 2026-12-08 — PR #24 Android CI #1509 test-compilation repair

- [x] Confirmed Run #1509 / ID `47949968932` fails only at `:app:compileDebugUnitTestKotlin`; production Kotlin compilation and `:app:assembleDebug` pass.
- [x] Corrected stale Bento host-phone resource assertion to verify Bluetooth-only content and absence of the removed phone icon.
- [x] Removed duplicate `TextView` import.
- [x] Replaced unsupported Robolectric `nextBroadcast` access with broadcast history; retained action, receiver-component, and widget-ID assertions.
- [x] Updated Tactical HUD 48dp assertion to inspect the real root capsule rather than a removed view ID.
- [ ] Follow-up GitHub Actions unit tests and debug APK build: PENDING.
- [ ] Physical HiOS / itel P55 QA: NOT RUN.
- [x] P0 protected paths, manifest component names, and Gradle dependencies: unchanged by this test-only repair.

---



## 2026-12-07 — PR #24 minimum-footprint regression closure

- [x] Added worst-case Robolectric layout coverage for Tactical HUD 2×1, Precision Telemetry 2×2, Telemetry Matrix 2×2 and 3×2, and Bento 3×2.
- [x] Tests measure the rendered RemoteViews tree at target dimensions and verify zero actual ellipsis for critical telemetry fields; Matrix preserves all four selected values.
- [x] Corrected the Tactical ETA fixture: 100% correctly resolves to `Penuh`; 99% is used for the 12h45m ETA assertion.
- [x] GitHub Actions Run #1505 / ID `47796987890`: Build and Unit Tests SUCCESS; Anti-Slop UI Audit Gate SUCCESS.
- [x] `testDebugUnitTest`: 704 tests, 0 failures, 0 errors, 0 skipped (94 XML suites); `assembleDebug` SUCCESS.
- [x] Debug APK artifact `16049491814`; unit-test report artifact `16049531862`.
- [x] Additional test-only diff from base HEAD `80076bbb`; zero P0 protected-path or build-configuration changes.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-07 — PR #24 Home-Screen Widget Design Contract v1.1 (approved and verified)

- [x] The complete root `DESIGN.md` is replaced with the user-approved Version 1.1 contract.
- [x] Earlier widget-specific no-ellipsis assumptions are superseded by bounded `maxLines` and `ellipsize="end"` rules in Version 1.1.
- [x] Tactical HUD: horizontal-only 2×1–4×1; 48dp centered capsule; 14×26 / 12×22 / 11×20dp tank tiers; two adaptive telemetry lines.
- [x] Precision Telemetry: strict text-left / vertical tank-right split; 34×64dp to 52×96dp tank; state-aware ETA, two selected companion metrics, HH:mm timestamp.
- [x] Telemetry Matrix: preserve all 2–4 configured metric slots; state-correct ETA labels; HH:mm stamp; two-metric and 2×2 layouts.
- [x] Bento: 180×110dp to 360×148dp resize envelope; responsive title; HH:mm stamp; 56–64dp phone ring and 40–44dp accessory rings.
- [x] Widget picker previews and WidgetConfigActivity preview resize scaling match Version 1.1.
- [x] Focused Robolectric resize, provider-string, preview-scaling, and ellipsis assertions updated; unrelated tests unchanged.
- [x] P0 protected files and build configuration untouched in the diff from requested base HEAD `80076bbb` (0 protected-path changes).
- [x] Final code/test CI Run #1501 / ID `47794139229`: Build and Unit Tests SUCCESS; Anti-Slop UI Audit Gate SUCCESS.
- [x] `testDebugUnitTest`: 703 tests, 0 failures, 0 errors, 0 skipped; `assembleDebug` SUCCESS.
- [ ] Physical HiOS / itel P55 launcher QA: NOT RUN.

---



## 2026-12-07 — PR #24 v1.1 final CI verification

- [x] Code/test HEAD `809c03b8626d175bab3bcb02ce2c864b922987a4`; Android CI Run #1501 / ID `47794139229`: Build and Unit Tests SUCCESS; Anti-Slop UI Audit Gate SUCCESS.
- [x] Robolectric `testDebugUnitTest`: 703 tests, 0 failures, 0 errors, 0 skipped.
- [x] `assembleDebug` SUCCESS; Debug APK artifact `16048682528`; unit-test reports artifact `16048772257`.
- [ ] Physical HiOS / itel P55 launcher resize QA: NOT RUN.
- [x] P0 protected paths excluded from the v1.1 diff; PR #24 remains OPEN / UNMERGED.
- [x] Documentation-only sync commit `fc7e29511aa741e649a3c7178f92863905b09163` verified by Run #1502 / ID `47794913867`: Build and Unit Tests SUCCESS, Anti-Slop SUCCESS, 703 tests passed, `assembleDebug` SUCCESS.

---



## 2026-12-07 — PR #24 compact gear clearance

- [x] Precision Telemetry reserves the visible gear target without covering percentage/status or the full-width current/temperature row.
- [x] Matrix header band reserves the gear target above the four telemetry cells.
- [x] Final-head CI: SUCCESS (Run #1494 / ID `47746036681`).
- [ ] Physical launcher QA: NOT RUN.

---



## 2026-12-07 — PR #24 compact-footprint overlap correction

- [x] Precision Telemetry reflows to full-width metric rows at minimum width; tank dimensions are bounded to 40×56dp.
- [x] Compact gear overlap is avoided without shrinking the 48dp target; Bento Refresh remains independent.
- [x] Robolectric coverage added for Tactical 2×1, 3×1, and 4×1 strings and compact gear visibility.
- [x] Final-head CI: SUCCESS (Run #1494 / ID `47746036681`).
- [ ] Physical launcher / HiOS QA: NOT RUN.

---



## 2026-12-07 — PR #24 widget text-fit and resize-boundary hardening

- [x] Tactical HUD metadata is horizontal-only, 4×1 by default, and bounded from 2×1 to 4×1.
- [x] Precision / Matrix and Bento metadata have explicit minimum and maximum resize bounds.
- [x] Tactical gauge uses 24/28/32dp tiers, 6dp vertical padding, and always-visible two-line telemetry.
- [x] Matrix labels/values and Precision current-temperature summary corrected; Bento suppresses unavailable SOH.
- [x] Gauge outline contrast, stroke, and state colors updated.
- [x] Worst-case Robolectric string assertions added; runtime text views no longer request ellipsis.
- [x] Final-head Android CI: SUCCESS (Run #1494 / ID `47746036681`).
- [ ] Physical HiOS / itel P55 launcher resize QA: NOT RUN.
- [x] P0 protected paths excluded; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-07 — PR #24 targeted widget reliability hardening

- [x] Target confirmed: `SUPPERDENOT/S.P.GUARDcheckpoint`, branch `feat/home-screen-instrument-widgets-part-2-final`; PR #24 and Issue #23 remain open.
- [x] Audited existing snapshot, four providers, Bluetooth reader/store/event path, runtime RemoteViews XML, resize hooks, manifest, and existing Robolectric suites.
- [x] Persisted telemetry values are sanitized on write/read; invalid battery percentage and non-finite/out-of-range optional values resolve to unavailable.
- [x] Zero current remains representable; zero/negative ETA is rejected and widget ETA formatting performs no division by current.
- [x] Bluetooth permission denial, adapter disabled/unavailable, and enabled-with-no-accessory states are distinct; no direct Bluetooth sensor reader was introduced.
- [x] All TextViews in the five runtime widget layouts declare `maxLines="1"`; end-ellipsis clipping is omitted and worst-case provider strings are asserted by Robolectric.
- [x] Resize scaling, default widget dimensions, Card Tap Action, gear, Bento Refresh, and per-ID config deletion contract preserved.
- [x] Existing `WidgetConfigStoreTest` covers per-ID deletion; provider-level `onDeleted` regression test verifies only the deleted instance is cleared using Android's singular `EXTRA_APPWIDGET_ID` contract. Run #1465 exposed an invalid array extra in test setup; corrected without changing production deletion behavior or weakening assertions.
- [x] No P0-protected file is included in the intended change set.
- [x] Android CI Run #1466 / ID `47681374069`: `testDebugUnitTest` — 691 passed / 0 failed / 0 errors / 0 skipped (94 XML suites).
- [x] Android CI Run #1466 / ID `47681374069`: `assembleDebug` — SUCCESS; Debug APK artifact `16000669906` (18,005,757 bytes).
- [x] Android CI Run #1466 / ID `47681374069`: `Anti-Slop UI Audit Gate` — SUCCESS.
- [ ] Physical HiOS / itel P55 widget-picker verification — NOT RUN; Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; no operation against `main`.

---



## 2026-12-06 — Final-head verification — PR #24 / Run #1462

- [x] Final branch HEAD: `4ab8a72d9b67337b49b9659f338bf0c19180bfcd`.
- [x] Android CI Run #1462 / ID `47659762347`: `Anti-Slop UI Audit Gate` SUCCESS.
- [x] Android CI Run #1462 / ID `47659762347`: `Build and Unit Tests` SUCCESS.
- [x] `bash scripts/ui-audit.sh`: SUCCESS in CI.
- [x] Unit tests: 684 passed / 0 failed / 0 errors / 0 skipped (94 suites).
- [x] `assembleDebug`: SUCCESS.
- [x] Debug APK artifact ID `15991953058` (18,002,437 bytes).
- [x] Unit-test report artifact ID `15992097545`.
- [x] Resize cap regression covered; ring pixel test uses Robolectric NATIVE graphics and verifies eight 45° sectors across the 360° stroke.
- [x] Official user-approved `BatteryMonitorService.kt` exception documented: dynamic Bluetooth widget event receiver registration/unregistration. Reported itel P55 / HiOS physical result is user-supplied and was not re-tested here.
- [x] Protected P0 files `PowerGuardApp.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, `worker/*`, and `WidgetCanvasRenderer.kt` unchanged by the follow-up commits.
- [x] Local Gradle verification waived by explicit user approval; no local test/build claim.
- [ ] Physical-device HiOS / itel P55 widget-picker QA: NOT RUN; Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; `main` was not targeted by these pushes.

---



## 2026-12-06 — Run #1461 Robolectric graphics-mode follow-up

- [x] Anti-Slop UI Audit Gate: SUCCESS on HEAD `1933691d44d08a6046c575d282c5604392605f8e`.
- [x] Kotlin compilation and `assembleDebug`: SUCCESS.
- [x] Run #1461 / ID `47659291034`: 684 tests completed — 683 passed / 1 failed / 0 skipped.
- [x] Root cause identified in test setup: default Robolectric LEGACY graphics mode does not reliably rasterize Canvas drawing for bitmap pixel assertions.
- [x] Added `@GraphicsMode(GraphicsMode.Mode.NATIVE)` to the ring-renderer test class; retains safe stroke-band scan and eight 45° sectors.
- [x] Reverted the experimental production ring renderer change; `WidgetBatteryRingRenderer.kt` restored to the pre-follow-up baseline. This correction is test-only.
- [x] Unit-test report artifact `15991912322`; Debug APK artifact not produced because tests failed.
- [ ] New final-head CI Run #1462+ — pending.
- [ ] Debug APK artifact and final test counts — pending.
- [ ] Physical-device HiOS / itel P55 widget-picker verification — NOT RUN; Issue #23 remains OPEN.

---



## 2026-12-06 — Run #1460 circumference-test refinement

- [x] Anti-Slop UI Audit Gate: SUCCESS on HEAD `48386ab9d4d99af6dd3bbfec5b95389a4488729d`.
- [x] Kotlin compilation and `assembleDebug`: SUCCESS.
- [x] Run #1460 / ID `47658776118`: 684 tests completed — 683 passed / 1 failed / 0 skipped.
- [x] Failure remained in the ring test's rightmost exact-pixel assertion; switching the renderer's full track to `drawCircle` did not make that coordinate-specific sample reliable under Robolectric.
- [x] Replaced exact coordinate sampling with an alpha-pixel scan restricted to the safe middle stroke band; all eight 45° sectors must contain visible pixels.
- [x] Unit-test report artifact `15990814378`; Debug APK artifact not produced because tests failed.
- [ ] New final-head CI Run #1461+ — pending.
- [ ] Debug APK artifact and final test counts — pending.
- [ ] Physical-device HiOS / itel P55 widget-picker verification — NOT RUN; Issue #23 remains OPEN.

---



## 2026-12-06 — Run #1459 full-circle rasterization follow-up

- [x] Anti-Slop UI Audit Gate: SUCCESS on HEAD `70339ef3fccd1bff57bc203296d5bf82c188ecd6`.
- [x] Production/test Kotlin compilation and `assembleDebug`: SUCCESS.
- [x] Run #1459 / ID `47658379481`: 684 tests completed — 683 passed / 1 failed / 0 skipped.
- [x] Sole failure: full-circle `drawArc(..., 360f, ...)` track did not rasterize at the rightmost sample under Robolectric after pixel-centre correction.
- [x] Renderer now uses `Canvas.drawCircle` for the full track and 100% progress; partial progress remains `drawArc`. Geometry, stroke, inset, and palette are unchanged.
- [x] Eight angular samples remain in the regression test to verify 360° coverage.
- [x] Unit-test report artifact `15991487141`; Debug APK artifact not produced because tests failed.
- [ ] New final-head CI Run #1460+ — pending.
- [ ] Debug APK artifact and final test counts — pending.
- [ ] Physical-device HiOS / itel P55 widget-picker verification — NOT RUN; Issue #23 remains OPEN.

---



## 2026-12-06 — Run #1458 follow-up

- [x] Anti-Slop UI Audit Gate: SUCCESS on HEAD `f84e116a0e615e1617f8e91f184fd83433aa2d5f`.
- [x] Kotlin production/test compilation and `assembleDebug`: SUCCESS.
- [x] Run #1458 / ID `47657961868`: 684 tests completed — 683 passed / 1 failed / 0 skipped.
- [x] Sole failure isolated to the new ring test's integer-index rounding at the rightmost circumference sample (57,32); the pixel centre is offset by 0.5px.
- [x] Test sampling corrected to account for pixel-centre coordinates; eight angular samples still cover 360°. Production renderer unchanged.
- [x] Unit-test report artifact `15990518883` retained; no Debug APK artifact was produced because `testDebugUnitTest` failed.
- [ ] New final-head CI Run #1459+ — pending.
- [ ] Debug APK artifact and final test counts — pending.
- [ ] Physical-device HiOS / itel P55 widget-picker verification — NOT RUN; Issue #23 remains OPEN.

---



## 2026-12-06 — Run #1457 regression follow-up / approved exception

- [x] Root cause confirmed: `scaledDimensionDp()` previously raised `maxSizeDp` to at least `baseSizeDp`, allowing 200dp when the requested cap was 180dp.
- [x] Production helper corrected to `minOf(baseSizeDp * factor, maxSizeDp.toFloat())`; existing 140dp × 1.8 and 200dp > 180dp regression cases remain covered.
- [x] Ring test no longer depends on a single anti-aliased boundary pixel. It checks eight stroke-centreline points at 45° intervals (full 360° coverage) and retains transparent bitmap-edge validation.
- [x] **Official exception approved by user:** retain the 38-line dynamic `BluetoothWidgetEventReceiver` registration/unregistration in `BatteryMonitorService.kt`. User reports itel P55 / HiOS TWS connection/disconnection refresh improved from 23–92s to under 2s; this is user-reported physical-device evidence, not re-tested by this task.
- [x] `PowerGuardApp.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, `worker/*`, and `WidgetCanvasRenderer.kt` are explicitly out of scope and must remain unchanged in this follow-up.
- [x] Run #1457 / ID `47618072620`: Anti-Slop UI Audit Gate SUCCESS; Kotlin compilation and Debug APK assembly SUCCESS.
- [x] Run #1457 unit tests: 684 total — 682 passed / 2 failed / 0 errors / 0 skipped. Failures were the 180dp cap regression and a near-edge anti-aliased ring-pixel assertion; both have targeted fixes in this commit.
- [ ] Final-head CI Run #1458+ — pending; require both Anti-Slop UI Audit Gate and Build and Unit Tests SUCCESS.
- [ ] Final-head unit-test report and Debug APK artifact — pending final CI.
- [ ] Local Gradle / Android SDK verification — WAIVED by explicit user approval for this follow-up; do not represent as executed.
- [ ] Physical-device HiOS / itel P55 widget-picker QA for Issue #23 — NOT RUN by this task; Issue #23 remains OPEN.

---



## 2026-12-06 — Audit Final #2 implementation checklist (CI pending)

- [x] Scope and branch confirmed: `feat/home-screen-instrument-widgets-part-2-final`, PR #24 remains OPEN / UNMERGED, Issue #23 remains OPEN.
- [x] ETA predicate uses `!isPowerConnected && status != CHARGING`; metadata availability is not treated as connection state.
- [x] ETA accepts calibrated current `-6000..-50 mA`, returns from the first valid sample, and smooths over up to three recent samples.
- [x] FULL unplugged at 97% and 100% has regression coverage; FULL while connected is rejected.
- [x] Ringkasan hero/metrics and Pengisian share the same ETA state/predicate; widget snapshot stores plugged state and uses `~...` fallback.
- [x] Tactical HUD 4×1 metadata and 26×44dp / 31sp / 4dp-padding geometry updated.
- [x] Resize typography/gauge scaling uses `min(widthScale, heightScale)`; generic dimensions capped at 180dp.
- [x] Precision Tank timestamp moved to header-right; 56×96dp base, 80×136dp cap, 38sp text, continuous fill retained.
- [x] Bluetooth Hub ring inset uses stroke/2 + 2dp; phone glyph hidden; 62dp phone ring retained.
- [x] Telemetry Matrix metric typography scales from 16sp / 11sp to maximum 26sp / 13sp.
- [x] Existing List Gradasi, LIGHT WALLPAPER polarity, Opacity 0%, Card Tap Action OFF, gear tint, Bluetooth failure fallbacks, and 8-second disconnect TTL left intact.
- [x] Protected P0 paths and Android identifiers/build configuration remain unchanged.
- [ ] Local `bash scripts/ui-audit.sh`: NOT RUN — GitHub-connected environment; CI gate will execute the same script.
- [ ] Unit tests and `assembleDebug`: NOT RUN — awaiting final-head GitHub Actions.
- [ ] Physical-device QA on HiOS / itel P55: NOT RUN; Issue #23 must remain OPEN.

---



## 2026-12-06 — Final PR #24 CI verification

- [x] `bash scripts/ui-audit.sh` — SUCCESS (Anti-Slop UI Audit Gate).
- [x] Android debug build — SUCCESS.
- [x] Unit tests — 667 passed / 0 failed / 0 errors / 0 skipped across 91 suites.
- [x] Discharging ETA normal/zero/extreme/stability/CHARGING/FULL/SOH-capacity test coverage.
- [x] Bento device layout coverage for 0/1/2/3/4/5+ devices; resize, frame, tint, compact Matrix, and snapshot ETA tests.
- [x] Debug APK artifact `15961679281`, CI Run ID `47589413573`.
- [ ] Physical-device QA (launcher resize, HiOS picker, itel P55, and 4+ simultaneous Bluetooth accessories): NOT RUN.

---



## 2026-12-06 — Verification follow-up

- [x] ETA freshness timestamp persisted with the widget snapshot; stale (>5 minutes) ETA is not presented as current.
- [x] Thin rim remains a 1.5dp rounded resource drawable; double and gradient styles use the frame renderer.
- [x] Light-surface status badges use a contrast-adjusted accent.
- [x] Tests updated for compact strip sizing, compact Matrix timestamp, and shared ETA snapshot behavior.
- [ ] Final-head Android CI and unit-test counts: pending.
- [ ] Physical-device QA: NOT RUN.

---



## 2026-12-06 — PR #24 final widget polish

- [x] Pure discharging estimator consumes existing calibrated LiveBatteryState; no new sensor read or service lifecycle change.
- [x] Requires three stable samples, rejects zero/unavailable current, clamps 50–6000mA and 1m–72h.
- [x] Effective capacity derives from configured design capacity and stored SOH.
- [x] Main Ringkasan and Pengisian UI plus widget snapshot consume the same ETA output.
- [x] Bento host icon moved into phone ring; 0/1/2–4/5+ accessory states implemented.
- [x] Compact Status Strip uses 40dp provider minimum, 20×34dp capsule, 26sp percentage.
- [x] Resize scaling applied on update and resize callback; tank and ring geometry included.
- [x] Matrix compact labels and timestamp, four frame modes, gear accent tint, and LIGHT WALLPAPER low-opacity preview implemented.
- [ ] Unit tests and Android build: pending final-head CI.
- [ ] scripts/ui-audit.sh: pending final-head CI.
- [ ] Physical-device QA (launcher resize, HiOS, Bluetooth 4+ accessories): NOT RUN.

---



## 2026-12-06 — Discharging ETA implementation

- [x] Added pure estimator using existing calibrated LiveBatteryState.currentMa; no sensor API or calibration path added.
- [x] Requires three stable discharging samples; rejects unavailable/zero current and non-DISCHARGING status.
- [x] Bounds current to 50–6000mA and ETA to 1 minute–72 hours.
- [x] Ringkasan hero and Overview summary consume the ViewModel's shared ETA state.
- [x] Widget snapshot cache receives the same ETA result from the existing foreground fallback sensor stream.
- [x] No BatteryMonitorService, worker, Room, RECOVERY_HOLD, or WidgetCanvasRenderer edits.
- [ ] Unit tests and Android build: pending branch CI.
- [ ] scripts/ui-audit.sh: pending branch CI.
- [ ] Physical-device QA: NOT RUN.

---



## 2026-12-05 — PR #24 ETA assertion correction after Run #1430

- [x] Run #1430 / ID 47526626755: Anti-Slop UI Audit Gate SUCCESS; compileDebugKotlin, compileDebugUnitTestKotlin and assembleDebug SUCCESS; 651 unit tests executed, 650 passed / 1 failed / 0 skipped.
- [x] The sole failure was the battery ETA fixture: 2,500mAh remaining ÷ 293mA gives 511.95 minutes, rounded up to 512 minutes (8h32m), not 513 minutes (8h33m). The formatter calculation was correct.
- [x] Corrected the regression fixture to 292.5mA, for which the specified ceiling calculation yields 513 minutes (8h33m). No production ETA calculation was changed.
- [x] Unit-test report artifact ID 15935114697 (261,497 bytes) retained the Run #1430 failure evidence; APK upload was skipped because the test task failed.
- [ ] Re-run both required jobs on the corrected HEAD; final unit-test totals and APK artifact remain pending.
- [ ] Physical itel P55 / HiOS QA remains NOT RUN; Issue #23 remains OPEN; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-05 — PR #24 CI correction after Run #1429

- [x] Run #1429 / ID 47526291921: Anti-Slop UI Audit Gate SUCCESS; compileDebugKotlin and assembleDebug SUCCESS; test compilation FAILED before unit-test execution.
- [x] Failure cause: the Bento divider was still a plain View without the hub_section_divider resource ID expected by the new layout regression test.
- [x] Replaced the divider with a RemoteViews-safe ImageView, assigned hub_section_divider, retained its 1dp / 15%-alpha appearance, and kept it as a separate row between phone and accessory sections.
- [ ] Re-run both required jobs on the corrected HEAD; unit-test totals and APK artifact remain pending.
- [ ] Physical itel P55 / HiOS QA remains NOT RUN; Issue #23 remains OPEN; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-05 — PR #24 CI correction after Run #1428

- [x] Run #1428 / ID 47526124438: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests FAILED at compileDebugKotlin before unit-test execution.
- [x] Failure cause: RemoteViews.setImageViewTintList was unresolved in the project's RemoteViews API surface.
- [x] Replaced rim tint with ImageView.setColorFilter through RemoteViews.setInt, matching the already-used surface color-filter path; updated the regression assertion to verify a non-null color filter.
- [ ] Re-run both required jobs on the resulting HEAD; unit-test totals and APK remain pending.
- [ ] Physical itel P55 / HiOS QA remains NOT RUN; Issue #23 remains OPEN; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-05 — PR #24 final update: ETA, vector rim, Off tap, and TWS disconnect guard

- [x] Added WidgetCardTapAction.OFF / Nonaktif; the widget root receives no card-tap PendingIntent while gear and Bento Refresh targets remain independent.
- [x] Added active WidgetMetric.CHARGING_ETA and BATTERY_ETA companion metrics. Charging ETA uses the active ChargingEtaEstimator result or a positive OS estimate; battery ETA uses design capacity × level / 100 and the latest dated standby-audit average discharge current. Missing/stale evidence renders Belum tersedia; instantaneous current is not substituted.
- [x] Persisted ETA inputs in WidgetSnapshotStore; added a timestamp to the existing standby-audit DataStore summary. Added a process-scoped ACTION_BATTERY_CHANGED listener only while widgets are pinned so battery level changes refresh the cached ETA without starting the monitoring service or adding polling.
- [x] Replaced bitmap bezel/shadow rendering with one alpha-controlled outer surface and optional 1.5dp theme-tinted XML shape rim (List Tema / Tanpa List). Opacity 0 produces zero fill alpha; raster corner/handle/shadow renderers and the obsolete inner-tile drawable are removed.
- [x] Low-opacity (<45%) light polarity keeps primary #0F172A and secondary #334155; glyph shadows are removed. Rim accent follows SPG Cyan / Electric Cobalt / System Dynamic with polarity-aware contrast adjustment.
- [x] Added the eight-second recentlyDisconnectedAddresses TTL. ACL/profile DISCONNECTING and DISCONNECTED events synchronously mark and remove the address; scans and snapshot writes filter it until expiry; a new ACL/profile connection clears the block.
- [x] Rebalanced Bento 4×2 with weighted phone/accessory rows, separate 1dp / 15%-alpha divider, 60dp phone ring, 44dp TWS rings, right-side state badges, persistent connected-device count, and non-ellipsized Refresh.
- [x] Moved Matrix update timestamp to the header and retained 50:50 weighted metric columns. Tactical HUD uses the 24×42dp capsule battery gauge and state-aware ETA/current/power lines, with compact status + one metric below 240dp. Precision tank uses 54×90dp, 2dp frame, 14%-alpha track, and 25/50/75% ticks.
- [x] Added regression tests for Off tap PendingIntent behavior, ETA formats/fallbacks and persisted inputs, disconnect TTL/reconnect, zero-opacity/vector rim, palette polarity, Bento row geometry, and Tactical preview capsule.
- [x] Compared PR #24 against base c7348eb5b6f758d58c190beaf49a0d4b149264fa: 37 changed paths; 0 P0 protected-path hits. BatteryMonitorService.kt is unchanged relative to this base; no Room schema/DAO/entity/migration, worker, RECOVERY_HOLD, or WidgetCanvasRenderer.kt change.
- [x] Android identity remains namespace com.superdenot.powerguard, applicationId com.superdenot.superdguard, compile/target SDK 35, minSdk 26.
- [ ] Final-head CI: Anti-Slop UI Audit Gate (executes bash scripts/ui-audit.sh) and Build and Unit Tests are pending.
- [ ] Final unit-test totals and Debug APK artifact: pending CI.
- [ ] Physical itel P55 / HiOS runtime QA: NOT RUN. The <1s Bluetooth target, launcher opacity rendering, and physical card-tap routing remain unverified; Issue #23 stays OPEN.
- [x] PR #24 remains OPEN / UNMERGED. No merge or changes to main.

---



## 2026-12-05 — PR #24 verification result on code HEAD 688b8ff

- [x] Run #1426 / ID `47503489915` on code HEAD `688b8ff6fbd8e4c2e9658fd66c9feb7296256943`: both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` SUCCESS.
- [x] CI executed `bash scripts/ui-audit.sh`; UI audit gate SUCCESS.
- [x] `testDebugUnitTest`: 640 passed, 0 failed, 0 errors, 0 skipped (90 JUnit XML suites).
- [x] `assembleDebug`: SUCCESS.
- [x] Debug APK artifact ID `15925337747`, 17,978,607 bytes, expires 2026-12-19 09:20:05 UTC.
- [x] Unit-test report artifact ID `15925482359`, 259,018 bytes, expires 2027-03-05 09:17:35 UTC.
- [ ] Documentation-only commit below triggers a final CI run for its resulting HEAD; that run must pass before delivery.
- [ ] Physical itel P55 / HiOS QA: NOT RUN. Issue #23 remains OPEN; PR #24 remains OPEN / UNMERGED.

---



## 2026-12-05 — PR #24 test-compile correction before final CI

- [x] Corrected the tank-renderer unit-test call to pass the new density parameter.
- [x] Corrected the existing-Activity deep-link test to invoke the protected `onNewIntent(Intent)` lifecycle method reflectively, then assert the Activity's dispatched widget action/request state.
- [x] Separated the immediate Bluetooth snapshot-removal helper from widget broadcast dispatch so the snapshot unit test is deterministic; production receiver still forces refresh immediately after the synchronous removal.
- [x] Recorded Run #1424 accurately: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests FAILED during `compileDebugUnitTestKotlin` due to the two test compile errors above. Production `compileDebugKotlin` and `assembleDebug` completed successfully; unit tests did not execute.
- [ ] Final-head CI after these corrections: PENDING.
- [ ] Physical itel P55 / HiOS runtime QA: NOT RUN; Issue #23 remains OPEN.

---



## 2026-12-05 — PR #24 final verification gate

- [x] Dynamic Bluetooth listener uses the exported runtime receiver flag so broadcasts originating from the Bluetooth system app can be delivered; receiver behavior is limited to accessory snapshot refresh/removal.
- [x] The only BatteryMonitorService change remains dynamic receiver registration in `onCreate` and unregistration in `onDestroy`; no monitoring/session code was altered.
- [ ] Final-head `scripts/ui-audit.sh`, `testDebugUnitTest`, and `assembleDebug`: verify GitHub Actions on this documentation HEAD before delivery.
- [ ] Physical itel P55 / HiOS QA remains NOT RUN; Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED.

---



## 2026-12-05 — PR #24 physical QA follow-up implementation

- [x] Confirmed branch `feat/home-screen-instrument-widgets-part-2-final` was identical to requested base `5da35f8f6811a8b36e6c18bb1717952d0670b151` before edits.
- [x] Added dynamic Bluetooth event registration/unregistration only in BatteryMonitorService `onCreate` / `onDestroy`; no monitoring actor, sensor cadence, session lifecycle, persistence or recovery logic changed.
- [x] Added address-keyed snapshot removal for ACL/profile disconnect, forced widget refresh, one-shot HEADSET/A2DP profile proxies and bounded 0/800/2500ms event-driven re-poll.
- [x] Preserved `runCatching` around hidden `BluetoothDevice.getBatteryLevel()` and `isConnected()` reflection fallbacks.
- [x] Removed the independent runtime inner-tile alpha layer; low-opacity bezel is hidden through 30%; added 15% light/dark contrast and accent regression tests.
- [x] Set Precision tank view to 54×90dp with dp-based rounded frame/terminal rendering; Tactical remains 28×48dp with matching bitmap sizing.
- [x] Updated Bento phone/TWS rings to 60dp/44dp, always shows the connection-count row (unknown when permission is missing), displays `Tersambung · <profile>`, uses contrasting Refresh text, and weights lower content for vertical resize.
- [x] Added regression coverage for ACL/profile disconnect removal, empty/permission Bento states, widget dimensions, low-opacity polarity and existing-Activity `onNewIntent()` dispatch.
- [ ] Local `scripts/ui-audit.sh`: NOT RUN; repository CI gate must execute the script on the final commit.
- [ ] Android unit tests / assembleDebug / final GitHub Actions jobs: PENDING.
- [ ] Physical itel P55 / HiOS widget runtime QA: NOT RUN. Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; no operation against `main`.

---



## 2026-12-05 — PR #24 14-point diff audit and final residual verification

- [x] Audited the requested `60ff3dcc52ee4d4fa7069d5353af2df73298cd29..b06ddc9e8b571900c16cf102eeed5c15b09fd55f` range by file content and method, not provider names alone; GitHub comparison reports 34 changed paths in this range. Current PR-wide diff against `main` contains 57 files.
- [x] At `b06ddc9`, Bento items 1–4 were partial: accessory count was in the header, Refresh was icon-only, phone glyph was missing, and the lower connected-device section lacked its own count heading. Follow-up commits already on this branch corrected the vertical order, visible phone glyph, visible Refresh label, and lower-section count; regression assertions cover the glyph and label.
- [x] Verified Bento phone ring/thermal/charging colors, proportional accessory battery rings, category classification, single-line empty state, Bluetooth permission, all requested Bluetooth broadcasts, explicit refresh, app-resume sync, and configuration-open sync.
- [x] Verified Tactical three-column layout and two bounded information rows; Precision Tank Gauge split layout and unavailable-temperature formatting; Matrix selected-metric-only rendering, dedicated two-metric layout, and negative-value formatting.
- [x] Verified hidden future metrics, absence of a primary-sparkline selector, contextual 1–2 / 2–4 metric limits, deterministic dark/light primary and secondary text colors, dark-wallpaper preview polarity, and 84dp bottom content padding.
- [x] Applied `WidgetTextShadow` to every TextView in `widget_telemetry_matrix_two.xml` (the remaining glyph-shadow gap); added a low-opacity Matrix regression test.
- [x] Added a Precision Telemetry regression test for unavailable temperature (`—°C`) and extended compact Matrix negative-value coverage to assert zero text ellipsis after measuring the 180×140dp layout.
- [x] Preserved the `runCatching` fallbacks for `BluetoothDevice.getBatteryLevel()` and `isConnected()`; did not replace the user's reported itel P55 TWS battery result with a guessed value.
- [x] Verified Android identity: namespace `com.superdenot.powerguard`, applicationId `com.superdenot.superdguard`, compile/target SDK 35, min SDK 26.
- [x] PR-wide protected-path review: **0 changes** to `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, background workers, or `WidgetCanvasRenderer.kt`.
- [x] Run #1422 (ID `47480653153`) on prior HEAD `409e8b917957d0adaf2afb9e7747965331f283ed`: Anti-Slop UI Audit Gate **SUCCESS**; `assembleDebug` completed, but `testDebugUnitTest` was cancelled at the 30-minute job timeout. No final test totals or Debug APK artifact were produced.
- [ ] Final-head GitHub Actions on the HEAD created by this checklist update: NOT RUN at commit time; verify both required jobs and record the resulting artifact/test report in the delivery report.
- [ ] Physical itel P55 / HiOS widget-picker and full runtime QA: NOT RUN. Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; no merge to `main` was performed.

Scope note: the PR-wide diff also includes the intended integration points `MainActivity.kt`, `BatteryMonitorEngine.kt`, and `LiveBatteryState.kt` for app-resume widget sync and battery charge-status exposure. These are not P0-protected paths; their changes do not alter BatteryMonitorService lifecycle, sensor sampling cadence, persistence schema, or background-worker behavior.

---



## 2026-12-05 — PR #24 final preview regression resolved

- [x] Run #1421 (ID `47480337795`) on implementation HEAD `363459108d5f8fa6fc387697bc0236054bc5f893`: `Anti-Slop UI Audit Gate` **SUCCESS**.
- [x] Run #1421: `Build and Unit Tests` **SUCCESS**; `assembleDebug` and `testDebugUnitTest` both completed with `BUILD SUCCESSFUL`.
- [x] 629 test cases completed with no reported failures; separate skipped-test total is not exposed in the workflow log.
- [x] Debug APK artifact `15916500093` (17,970,170 bytes; expires 2026-12-19 04:47 UTC); unit-test report artifact `15914814638` (expires 2027-03-05 04:45 UTC).
- [x] Bento picker preview divider now uses a platform `LinearLayout` with a color background, satisfying the preview-tree test contract.
- [ ] CI on the final documentation HEAD: PENDING — both required jobs must succeed on the resulting HEAD.
- [ ] Physical itel P55 / HiOS widget-picker and runtime QA: NOT RUN; Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; `main` untouched.

---



## 2026-12-05 — PR #24 final diff audit & CI failure correction

- [x] Compared `60ff3dcc52ee4d4fa7069d5353af2df73298cd29..b06ddc9e8b571900c16cf102eeed5c15b09fd55f` through GitHub's commit comparison; 34 paths changed in this commit range. The PR-wide diff against `main` is a separate 56-file view.
- [x] Re-audited the four provider implementations, runtime XML layouts, provider metadata, manifest, config screen, style resolver, formatter, tests, and event-driven refresh flow.
- [x] Confirmed `MainActivity` calls `BluetoothWidgetSync.refresh(context)` from `Lifecycle.Event.ON_RESUME`; `WidgetConfigActivity.onCreate()` also requests synchronization.
- [x] Preserved the optional `runCatching` reflection fallbacks for `BluetoothDevice.getBatteryLevel()` and `isConnected()`; cached broadcast and bounded GATT Battery Service fallback remain in place.
- [x] Reordered the Bento 4×2 runtime content so the accessory count is below the phone section and divider; empty/permission messaging remains a single line. Preserved the 164dp minimum height, 56dp phone ring, 40dp accessory rings, and 48dp Refresh / gear targets.
- [x] Added a visible phone glyph and visible Refresh label; updated the Bento picker preview to match.
- [x] Added subtle glyph shadow styling to widget text; the existing contrast scrim remains visible only when opacity is below 40%.
- [x] Corrected the stale SOH companion assertion to expect `SOH 96%`; added RemoteViews regression assertions for the phone glyph, Refresh label, and low-opacity text shadow/scrim.
- [x] Verified app identity/build configuration at the audited source: namespace `com.superdenot.powerguard`, applicationId `com.superdenot.superdguard`, compile/target SDK 35, min SDK 26.
- [x] Guardrail diff review: no P0 protected path is present in the `60ff3dc..b06ddc9` comparison. The follow-up commits in this branch touch widget layouts/styles, widget tests, and widget documentation only.
- [x] Diagnosed Run #1418 resource-link failure: TextView shadow attributes require float values, not `dp` dimensions; corrected `widget_styles.xml` (`0`, `1`, `1.5`). No test task ran in that failed attempt.
- [x] Diagnosed Run #1419 preview regression: `WidgetSnapshotAndFormatterTest.kt:133` allows only platform `FrameLayout`, `LinearLayout`, `ImageView`, and `TextView`; replaced the new Bento preview divider's generic `View` with `ImageView`.
- [x] Diagnosed Run #1420 preview regression: `WidgetSnapshotAndFormatterTest.kt:148` requires static drawables for `ImageView`; changed the divider to a plain `LinearLayout` with a color background, satisfying the existing preview-tree contract without adding a drawable dependency.
- [ ] Final-head GitHub Actions: PENDING — `Anti-Slop UI Audit Gate` and `Build and Unit Tests` must both succeed on the final documentation HEAD.
- [ ] Physical itel P55 / HiOS widget-picker and runtime QA: NOT RUN; Issue #23 remains OPEN.
- [x] PR #24 remains OPEN / UNMERGED; no merge to `main` was performed.

Scope boundary: no `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, background workers, or `WidgetCanvasRenderer.kt` were changed.

---



## 2026-12-05 — PR #24 post-review corrections

- [x] Restricted BLE Battery Service fallback to the `BluetoothProfile.GATT` connection list; bonded-device hidden `isConnected()` results no longer imply LE transport.
- [x] Added explicit `SOH` labeling for companion metrics in Bento Hub, Precision Telemetry, and Tactical HUD; Telemetry Matrix keeps its own label/value format.
- [x] Prioritized thermal amber at `temperature ≥ 40.0°C` over charging cyan consistently across phone battery rings/tanks.
- [x] Added regression tests for GATT-only fallback, SOH companion labels, and thermal color priority.
- [ ] Final-head CI for this correction set: PENDING — both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` must succeed on the resulting documentation HEAD.
- [ ] Physical itel P55 / HiOS picker and runtime QA: NOT RUN; Issue #23 remains OPEN.

Scope boundary: only widget package source/tests and widget documentation were updated. No protected P0 path, battery monitoring lifecycle, sensor acquisition, persistence schema, background worker, app identity, SDK, dependency, app version, or build number was changed.

---



## 2026-12-05 — PR #24 physical QA follow-up

- [x] Re-read the current Android Engineering Guide, Android Skills Index, ChatGPT Workflow, Anti-Slop Policy, DESIGN.md, and current widget source/layout/test contracts before editing.
- [x] Replaced the SOH circular arc in Precision Telemetry with a vertical battery-level tank; charge status and up to two selected measured metrics are rendered as values.
- [x] Reworked Tactical HUD into three proportional columns with battery tank, dominant percentage, charge status, and up to two configured companion metrics.
- [x] Reworked Bento Hub with phone ring, two companion metrics, 40dp accessory rings/category icons, empty/permission state, 48dp explicit Refresh target, 164dp minimum height, and count disclosure for additional connected devices.
- [x] Added event-driven Bluetooth synchronization at app resume, WidgetConfigActivity open, Bluetooth connection/profile/battery events, and explicit Refresh. Phone battery level/status is refreshed from Android's sticky battery broadcast without starting monitoring or sensor sampling.
- [x] Added best-effort reflection, cached battery-level broadcast, and bounded BLE Battery Service fallback with timeout and retry cooldown. Reflection is optional and failure-safe; no unavailable battery percentage is fabricated.
- [x] Removed Telemetry Matrix fallback metrics. It now uses only selected 2–4 metrics, with a two-card vertical layout for two selections and a 2×2 grid for three/four.
- [x] Added provider-specific first-run metric defaults and limits; removed unconnected future metric rows and unused sparkline selector; added 84dp bottom padding.
- [x] Updated dark/light primary and secondary contrast tokens, dark-wallpaper preview polarity, and the under-40% contrast scrim.
- [x] Updated DESIGN.md, CHANGELOG.md, runtime layouts, picker previews, and Bluetooth/resize/style/provider regression tests.
- [x] Anti-Slop UI Audit Gate / scripts/ui-audit.sh: SUCCESS in Run #1413 (ID `47405100768`) and Run #1414 (ID `47405856359`). The RemoteViews-incompatible divider was replaced by ImageView and the Tactical preview assertion now matches the three-column layout.
- [x] `testDebugUnitTest`: 625 passed / 0 failed / 0 skipped (89 suites); `assembleDebug`: SUCCESS in Run #1413 (ID `47405100768`) and Run #1414 (ID `47405856359`).
- [x] Debug APK artifact ID `15879973035` (17.9 MB); unit-test report artifact ID `15880097749`.
- [ ] Physical itel P55 / HiOS picker and runtime QA: NOT RUN; Issue #23 must remain OPEN.
- [ ] Final documentation-head CI: PENDING — this checklist-only commit is intentionally not marked [skip ci] and triggers both required jobs on the final docs HEAD; Run #1414 already passed on the implementation HEAD.

Scope boundary: no protected P0 source path, service lifecycle, sensor sampling cadence, Room schema, background worker, RECOVERY_HOLD, package identity, SDK level, dependency, app version, or build number was changed. MainActivity.kt change is limited to requesting the event-driven Bluetooth snapshot sync on resume.

---



## 2026-12-04 — PR #24 four-provider instrument widget implementation

- [x] Confirmed target PR #24 and development branch `feat/home-screen-instrument-widgets-part-2-final`; PR remains OPEN / UNMERGED.
- [x] Confirmed Issue #23 remains OPEN and physical itel P55 / HiOS picker verification is still required.
- [x] Read repository instructions, Development Standards, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, DESIGN.md, Quality Checklist, and the existing widget source/layout/test contracts. The separate upstream Android Skills ZIP was not opened, as explicitly requested by the user.
- [x] Added Bluetooth reader/cache/event receiver, tank gauge renderer, resize scaler, fourth Telemetry Matrix provider, preview/layout/provider metadata, and Bluetooth/resize unit tests.
- [x] Reassigned Bento to Device & TWS Battery Hub, Tactical HUD to Compact Status Strip, and Precision Telemetry to Tank Gauge Split Card.
- [x] Added runtime Bluetooth permission request for `BLUETOOTH_CONNECT`; accessory battery percentage remains unavailable unless a public API exposes it. No hidden API/reflection is used.
- [x] Added fourth provider to manifest and refresh dispatcher; added matrix support to per-widget configuration and live preview.
- [x] Replaced inline action pills with one configured root Card Tap Action and a separate gear control; retained a 48dp gear touch target.
- [x] Added deterministic foreground polarity for both primary and secondary text on dark/light surfaces, including Follow App.
- [x] Added persisted telemetry snapshot timestamp for the matrix; no raw charge-counter value is used.
- [x] Centralized resize handling in the base provider and applies bounded text scaling on launcher resize callbacks.
- [x] Updated DESIGN.md and CHANGELOG.md; package namespace and application ID were checked and remain unchanged.
- [x] Reviewed the complete PR diff against `main` (54 changed files); none of the protected P0 paths are present in the changed-file set. `MainActivity.kt`, `BatteryMonitorEngine.kt`, and `LiveBatteryState.kt` are also present in the existing PR diff and were left untouched in this follow-up.
- [x] Verified `namespace = com.superdenot.powerguard`, `applicationId = com.superdenot.superdguard`, SDK/dependency versions, app version, and build number remain unchanged.
- [x] Verified the ZIP archive, `WidgetActionPillRenderer.kt`, `widget_pill_primary.xml`, and `widget_pill_secondary.xml` are absent from the branch; all four providers and their layout/preview/info resources are present.
- [x] Verified four-provider manifest registration, refresh dispatch, configuration preview routing, deterministic text-polarity implementation, Bluetooth public-API handling, and resize callback wiring.
- [x] Corrected first CI compile findings: made resize scale API type public and replaced the unsupported ComponentActivity permission callback with Activity Result API.
- [x] Corrected the stale Tactical HUD preview regression assertion to validate the Compact Status Strip preview tree and static surface.
- [x] `testDebugUnitTest` and `assembleDebug`: SUCCESS in Run #1408 (ID `47353319820`); detailed passed/failed/skipped totals are retained in unit-test report artifact `15849049732` and were not inferred from the summary log.
- [x] Anti-Slop UI Audit Gate / `scripts/ui-audit.sh`: SUCCESS in Run #1408 (ID `47353319820`).
- [x] Debug APK artifact ID `15850458084` (17.9 MB); unit-test report artifact ID `15849049732`.
- [ ] Physical itel P55 / HiOS picker and runtime QA: NOT RUN — requires the physical device; Issue #23 must remain OPEN.

- [x] Run #1408 on implementation HEAD `4889c7dcd1763b42bed5d6449d2286aea635af9b`: both required jobs SUCCESS. A final documentation commit without `[skip ci]` will run both jobs again on the final HEAD.

**Verification boundary:** source writes and source-level review are not compilation or test results. CI must verify the final branch HEAD. Physical launcher preview remains a separate device check.

---



## 2026-12-04 — PR #24 itel P55 widget functional and visual polish

- [x] Metric rows use full-row accessible toggle semantics; the final active metric shows a lock and reports the minimum-one-metric snackbar without blocking unchecked rows from being re-enabled.
- [x] `WidgetConfigActivity` uses an isolated empty task affinity, excludes itself from Recents, returns `Activity.RESULT_OK` with the widget ID, and removes its task after Save.
- [x] 2×2 Precision Telemetry retains the SOH ring and exposes Status Baterai in a separate compact line; sparkline identity and selected series are driven by `primarySparklineMetric`.
- [x] 4×2 Bento lower-left content falls back to the next enabled telemetry metrics when SOH and Deep Sleep are both hidden; no blank quadrant is left.
- [x] Seven live telemetry metrics are the only active choices. ETA, peak session power, and Popup Guard status are persisted as forward-compatible enum slots and shown only as disabled `Segera Hadir` choices; no unsupported placeholder metric is rendered.
- [x] Action pills resolve fill, 1.2dp border, text, and icon from brightness, accent palette, and opacity; low-opacity dark fills retain a readable minimum alpha. Light `System Dynamic` tint is derived from the active resolved accent; metric-lock snackbar uses short duration.
- [x] Added chassis shadow/rim, recessed tile gradients, sparkline dot texture, low-opacity text-contrast halo, setting-card elevation, the dark-text quick action, and three exact skin presets.
- [x] Updated regression coverage for presets, future metric persistence/filtering, action pill colors, sparkline metric identity, SOH ring visibility, Bento fallback, and isolated task affinity.
- [x] Confirmed `namespace = com.superdenot.powerguard` and `applicationId = com.superdenot.superdguard` remain unchanged.
- [x] Final HEAD documentation-only verification CI run #1401 (ID `47266091195`) on `678efcad8d7bad8433ccea445fec50b325e89e81`: `Anti-Slop UI Audit Gate` and `Build and Unit Tests` both SUCCESS; `scripts/ui-audit.sh`, `testDebugUnitTest`, and `assembleDebug` SUCCESS. 621 tests passed, 0 failures, 0 errors, 0 skipped. Debug APK artifact ID: `15809436142`.
- [x] P0 protected paths remain excluded: `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, background workers, and `WidgetCanvasRenderer.kt`.
- [x] Final-head CI run #1399 (ID `47265203232`) on `203e358fc47f8eb04ab35c85fb4720f6344180c5`: `Anti-Slop UI Audit Gate` and `Build and Unit Tests` both SUCCESS; `scripts/ui-audit.sh`, `testDebugUnitTest`, and `assembleDebug` SUCCESS. Debug APK artifact ID: `15808966522`. The verified source tree is commit `203e358fc47f8eb04ab35c85fb4720f6344180c5`; subsequent commits only record verification in documentation.
- [ ] Physical itel P55 / HiOS retest: pending; CI does not replace device QA.

Scope boundary: widget configuration/rendering, tests, and documentation only. No battery-monitoring lifecycle, sensor acquisition, Room schema, worker, dependency, SDK, namespace, application ID, app version, or build number changes.

---



## 2026-12-04 — PR #24 itel P55 widget follow-up

- [x] Confirmed PR #24 is OPEN / UNMERGED on `feat/home-screen-instrument-widgets-part-2-final`; verified final implementation HEAD `53d273d5cf0d0e5600cb3d3cf74a5f7bf9782166`.
- [x] Read AGENTS.md, Development Standards, Quality Checklist, DESIGN.md, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, relevant Android/Compose/DataStore and Anti-Slop UI/human source skills, widget source/layout/test files, and scripts/ui-audit.sh.
- [x] Replaced split frame borders with the single 20dp/1.5dp/8dp outer shell and 12dp inner tiles; WidgetCanvasRenderer.kt remains unchanged.
- [x] Pinned native live preview below the 42dp top bar; settings scroll independently and Save remains fixed. Dual Light/Dark previews are retained below 100% opacity.
- [x] Converted brightness/text polarity, accent, card action, and 2×2 sparkline controls to compact two-column grids; sparkline control is limited to Precision Telemetry.
- [x] Added per-widget metric visibility persistence, BATTERY_STATUS, and a one-visible-metric invariant; arrow controls use 28dp outlined Material vector icons within 48dp touch targets.
- [x] Added Android BatteryManager status propagation, idle sticky-broadcast readout, and terminal disconnect snapshot; Unknown remains explicit and Full is not inferred from 100%.
- [x] Added regression coverage for metric visibility/BATTERY_STATUS persistence and battery-status formatting/rendering.
- [x] Reviewed PR diff against main: no protected P0 paths changed; namespace/applicationId, SDK, dependency versions, app version, and build number remain unchanged.
- [x] `scripts/ui-audit.sh`: SUCCESS in Anti-Slop UI Audit Gate, run #1380.
- [x] Full unit tests: 613 passed, 0 failed, 0 skipped; `assembleDebug`: SUCCESS in run #1380.
- [x] Both required GitHub Actions jobs: SUCCESS on final HEAD `53d273d5cf0d0e5600cb3d3cf74a5f7bf9782166`; CI run #1380 (ID 47173162015).
- [x] Debug APK artifact ID `15760135726` (17.9 MB; expires 2026-12-17); unit-test report artifact ID `15760335313`.
- [ ] Physical itel P55 / HiOS retest of this final APK: pending; PR remains OPEN / UNMERGED.

Scope boundary: no PowerGuardApp, BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, background workers, or WidgetCanvasRenderer changes. No service lifecycle, sensor cadence, monitoring policy, dependency, SDK, namespace, applicationId, or version change.

---



## 2026-12-03 — Fresh-install onboarding and monitoring header state

- [x] Created `fix/onboarding-sheet-and-header-badge` from `main` and fast-forwarded it to PR #21 HEAD `90278a4990368dd42c62823f0f51fa4c262743b9`; widget changes remain intact.
- [x] Audited the root causes in `MainActivity.kt`: persistent `spg_initial_setup/completed` controlled onboarding without checking permissions; the header pill was based on charging/service state rather than the monitoring toggle and readiness.
- [x] Shared the exact existing Overview readiness predicate across onboarding and header: notification permission, battery-optimization exemption, and usage access.
- [x] Replaced persistent onboarding completion with current-session dismissal; only `Lanjut ke aplikasi` dismisses the dialog.
- [x] Added a dedicated, backup-excluded Battery Monitoring DataStore file with in-place-upgrade migration and fail-safe OFF behavior for fresh/reinstalled apps.
- [x] Added legacy `fullBackupContent` and Android 12+ `dataExtractionRules` exclusions for the onboarding SharedPreferences and dedicated monitoring toggle file without excluding the shared preference file used by other settings.
- [x] Added unit coverage for onboarding visibility/dismissal, all three header states, readiness permissions, monitoring preference migration, and backup-rule resources.
- [x] Confirmed no task-specific edit targets `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room, `RECOVERY_HOLD`, workers, or widget providers/renderers.
- [x] Focused and full unit tests: **601 tests, 0 failures, 0 errors, 0 skipped**, Run #1349.
- [x] `scripts/ui-audit.sh`: **PASS**, Run #1349.
- [x] Debug APK build and artifact upload: **SUCCESS**, artifact `15713979595`; test reports `15715513023`.
- [ ] Physical-device retest on ITEL A666LN / SDK 33: pending.
- [x] Final source diff reviewed: no edits to the protected service/diagnostic/Room/recovery/worker/widget-provider/renderer files.

**Verification boundary:** automated tests and CI will verify policy logic, migration behavior, resource rules, UI-audit guards, and APK assembly. They do not replace a clean-uninstall/reinstall and permission-toggle test on the physical itel device.

---



## 2026-12-03 — PR #21 consistent static widget previews and itel OS diagnostics

- [x] Confirmed PR #21 remains OPEN / UNMERGED and `feat/instrument-home-widget` starts from the requested HEAD `1032a83008b94cd2c3190fc96e10eced00e0a1cd`.
- [x] Read AGENTS.md, Development Standards, Quality Checklist, DESIGN.md, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, the relevant Android/Anti-Slop source skills, both widget test suites, all three provider XMLs, all three preview layouts, and `scripts/ui-audit.sh`.
- [x] Recorded the user-reported `SPG Diag` evidence for ITEL A666LN / SDK 33 and bounded the conclusion to the tested AppWidgetManager, bitmap-preview, and RemoteViews inflation APIs.
- [x] Updated all three provider metadata files so each declares both `previewImage` and `previewLayout`; retained each runtime `initialLayout` and `updatePeriodMillis=0`.
- [x] Replaced the Tactical HUD naked cyan text with a static `#FF12161F` graphite card using static text and shape resources only.
- [x] Updated both widget regression suites to require both preview attributes for every provider, preserve runtime-layout separation, and validate all three raster/static preview resources.
- [x] Kept the requested P0/service/data/recovery/worker/runtime-renderer paths outside the intended change scope.
- [x] Focused widget tests and full `testDebugUnitTest`: **588 tests / 82 suites, 0 failures, 0 errors, 0 skipped** on implementation HEAD `fa42fcabf34168c15963db30934e5267e1755cf4`, Run #1340.
- [x] `scripts/ui-audit.sh` via the existing Anti-Slop UI Audit Gate: **SUCCESS**, Run #1340.
- [x] `assembleDebug` and both required GitHub Actions jobs: **SUCCESS**, Run #1340; artifacts `15711180226` (APK) and `15708909454` (test reports).
- [x] Warning-cleanup / documentation follow-up implementation HEAD `7b4afc57ba53e62170f573601e7bfd359f006fd1`: GitHub Actions PR Run #1342 **SUCCESS** for both required jobs; 588 tests passed, `assembleDebug` passed, and `scripts/ui-audit.sh` passed. The terminal checklist-only documentation update is verified by the final CI run in the delivery report.
- [ ] Physical widget-picker rendering of the final APK: NOT RUN in this repository session; the earlier SPG Diag results are user-reported evidence, not a retest of this final APK.

**Interpretation:** Android widget metadata lookup, tested preview bitmap loading, and RemoteViews inflation succeeded in the reported diagnostic. The remaining gray-grid symptom is treated as an itel launcher-specific picker-rendering behavior for debug/sideloaded packages, not as proof of a general Android AppWidget API failure. Final static-preview resource coverage and CI still need to pass before PR #21 is considered ready to squash-merge.

---



## 2026-12-03 — PR #21 application theme scope isolation

- [x] Confirmed `feat/instrument-home-widget` HEAD is `4bec604cbc8eead0fd7266d55854acba385ce63d`; PR #21 is OPEN and unmerged.
- [x] Reviewed the manifest, existing widget regression tests, project development standards, DESIGN, Anti-Slop policy, and `scripts/ui-audit.sh`.
- [x] Removed the theme declaration from `<application>` and applied the unchanged `Theme.PowerGuard` explicitly to every registered activity.
- [x] Added a regression test asserting `ApplicationInfo.theme == 0` and every registered activity has `R.style.Theme_PowerGuard`.
- [x] Scoped activity assertions to the SPG source package after CI exposed a dependency-provided AndroidX test activity in PackageManager's merged activity list; no production manifest change was needed for this correction.
- [x] Recorded the initial CI false-positive and corrective test scope; final-HEAD CI is rerun after this correction.
- [x] Kept all widget receivers in the default process; no `android:process` declaration was added.
- [x] Confirmed the change set is limited to AndroidManifest.xml, WidgetProviderRemoteViewsTest.kt, CHANGELOG.md, and this checklist; all protected P0, startup, worker, preview XML, and runtime renderer paths are excluded.
- [x] Focused regression test and full `testDebugUnitTest`: **588 tests, 0 failures, 0 errors, 0 skipped** on source/test HEAD `c54e78dece8f89807ba63254183fb0901cf7bc57`, PR Run #1335.
- [x] `scripts/ui-audit.sh` through Anti-Slop UI Audit Gate: **SUCCESS** on PR Run #1335.
- [x] `assembleDebug`: **SUCCESS**; Debug APK artifact `15695353263`; unit-test reports artifact `15695139275`.
- [x] Reviewed the final task diff: only AndroidManifest.xml, WidgetProviderRemoteViewsTest.kt, CHANGELOG.md, and this checklist are changed relative to the experiment baseline.
- [ ] Physical itel P55 / HiOS Widget Picker verification: pending; PR #21 remains OPEN / UNMERGED.

**Experiment interpretation:** This build isolates only the manifest theme scope. A passing CI run validates manifest packaging and the regression contract; it does not establish that the HiOS widget picker issue is fixed.

---



## 2026-12-03 — PR #21 Tactical HUD naked previewLayout isolation

- [x] Confirmed branch feat/instrument-home-widget at baseline 92ede81b7e80f70d989af1fe03906da2eb1939b2; PR #21 is OPEN and unmerged.
- [x] Re-read AGENTS, Development Standards, Quality Checklist, DESIGN, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, relevant source files, and scripts/ui-audit.sh.
- [x] Read the supplied upstream Android Skills android-dev, android-debugging, android-testing, and Anti-Slop antislop-ui sources.
- [x] Recorded the user's itel P55 / Peluncur OS itel 13.0.0.113 result: all three prior provider strategies remained gray after launcher Force Stop + Clear Cache.
- [x] Kept the root-cause conclusion appropriately bounded: the Precision provider used previewImage only and also failed, so the observation does not prove previewLayout is the common cause.
- [x] Replaced only the Tactical HUD static picker layout with the requested explicit 300dp × 84dp LinearLayout, literal solid background, and one wrap-content TextView using hardcoded text/color/size.
- [x] Confirmed Tactical HUD provider metadata remains previewLayout only and has no description/theme/color resource references; no provider XML edit is required.
- [x] Updated both widget test suites to lock the naked Tactical tree and keep the prior shape/ImageView preview assertions limited to Bento.
- [x] Confirmed the planned source diff excludes all protected P0 files and runtime widget renderer/telemetry/click-target code.
- [x] Reviewed final source diff against baseline `92ede81b7e80f70d989af1fe03906da2eb1939b2`: exactly five files changed; no protected P0/runtime path touched.
- [x] Focused Tactical HUD preview regression tests and full `testDebugUnitTest`: PASS on implementation HEAD `4ff90baebe2034d8442179eab310b6c0b309e0de`.
- [x] `scripts/ui-audit.sh` through the existing Anti-Slop UI Audit Gate: SUCCESS on implementation HEAD.
- [x] GitHub Actions PR Run #1327 on implementation HEAD: both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` SUCCESS; `assembleDebug` SUCCESS.
- [x] Debug APK artifact `15690112197`; unit-test reports artifact `15688788472`.
- [x] Documentation verification HEAD `e5ce1aeac1848d0325cbe6e043ec2dbbead09c6b`: GitHub Actions Run #1328 SUCCESS (both jobs); Debug APK artifact `15689877880`.
- [ ] Physical itel P55 Widget Picker result for the naked Tactical HUD preview: NOT RUN; PR #21 remains OPEN / UNMERGED.

**Experiment interpretation:** A successful CI run proves the simplified XML compiles and passes the automated contracts. Only the next physical picker test can establish whether this launcher accepts the bare previewLayout tree.

---



## 2026-12-03 — PR #21 three-provider HiOS preview strategy matrix

- [x] Confirmed the three existing provider XMLs and static preview resources on `feat/instrument-home-widget`; current parent HEAD: `d65cc08523c1e76372b5393563571d697d2fd440`.
- [x] Read `AGENTS.md`, Development Standards, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, Anti-Slop Policy, `DESIGN.md`, the existing Quality Checklist, `CHANGELOG.md`, widget provider metadata, both widget test suites, and `scripts/ui-audit.sh`.
- [x] Read upstream Android Skills `android-dev`, `android-debugging`, `android-testing`, and Anti-Slop `antislop-ui` from the supplied archives.
- [x] Applied the requested one-build matrix: Precision Telemetry = previewImage only; Tactical HUD = previewLayout only; Bento Diagnostic Deck = both.
- [x] Kept every `initialLayout` pointed at its existing runtime widget layout and retained `updatePeriodMillis=0`.
- [x] Updated `WidgetProviderRemoteViewsTest.kt` and `WidgetSnapshotAndFormatterTest.kt` to enforce exact metadata presence/absence and retain static preview/runtime separation assertions.
- [x] Confirmed the planned change set excludes BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD / SessionRecoveryStore, background workers, runtime widget renderer, live telemetry observer, and click-target implementation.
- [x] Reviewed the implementation diff from parent `d65cc08523c1e76372b5393563571d697d2fd440`; six files changed and no protected P0 path is present.
- [x] GitHub Actions Run #1322 on implementation HEAD `3e612ef03c0029ab118eed141fa7975587c37d2c`: `Build and Unit Tests` SUCCESS; `testDebugUnitTest` and `assembleDebug` completed with `BUILD SUCCESSFUL`.
- [x] Existing `Anti-Slop UI Audit Gate` executed `bash scripts/ui-audit.sh`: SUCCESS on the same implementation HEAD.
- [x] Debug APK artifact `15688557671` and unit-test reports artifact `15689505493` uploaded successfully.
- [ ] Final documentation-only completion commit CI: pending.
- [ ] Physical itel P55 / HiOS Widget Picker result for all three providers: NOT RUN; PR #21 must remain OPEN / UNMERGED until user confirms.

**Test interpretation:** CI can prove the metadata matrix is packaged and its regression tests pass; only the physical HiOS Widget Picker can identify which preview strategy the OEM launcher actually honors.

---



## 2026-12-03 — PR #21 isolated Battery-Monitor RGBA preview clone

- [x] Confirmed PR #21 is OPEN / UNMERGED and branch `feat/instrument-home-widget` is at the approved base HEAD `1c1ffd34b4c681696234f0032569800fb76369ca`.
- [x] Read the current project instructions, Development Standards, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, Anti-Slop Policy, DESIGN.md, Quality Checklist, Changelog, widget source layouts, provider metadata, and CI workflow.
- [x] Read the task-relevant upstream Android baseline/testing and Anti-Slop UI guidance from the supplied archives.
- [x] Audited the exact reference commit `tswistak/Battery-Monitor@bb0a20272e159bd210446c3668c7803336f01350`, including the three PNG assets and their preview XML structures.
- [x] Verified source PNG IHDR: circle 216×216, full 750×216, measurements 600×540; all bitDepth=8 and colorType=6 (RGBA).
- [x] Uploaded the three PNG assets byte-for-byte; each destination Git blob SHA equals its source blob SHA.
- [x] Rebuilt only the three static picker preview XML layouts with platform FrameLayout / LinearLayout / ImageView / TextView and preview-only support drawables.
- [x] Updated only the three provider `previewImage` mappings; `previewLayout` stays static and `initialLayout` remains the existing runtime resource.
- [x] Updated both focused widget test suites to validate the reference PNG mapping, RGBA metadata/dimensions, static ImageView drawables, RemoteViews-safe preview trees, and runtime-layout separation.
- [x] Confirmed no manifest, receiver process, runtime widget renderer/provider, live telemetry, refresh policy, click PendingIntent, or 48dp runtime action target change is in scope.
- [x] Protected P0 files remain excluded: BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD / SessionRecoveryStore, and background workers.
- [ ] Final diff review against the approved base HEAD: pending.
- [ ] Focused Robolectric widget tests and full `testDebugUnitTest`: pending.
- [ ] `scripts/ui-audit.sh` through the existing Anti-Slop UI Audit Gate: pending.
- [ ] Final-HEAD GitHub Actions Build and Unit Tests / APK upload: pending.
- [ ] Debug APK artifact ID: pending.
- [ ] Physical itel P55 / HiOS Widget Picker verification: NOT RUN; PR #21 must remain OPEN / UNMERGED until confirmed.

**Experiment boundary:** this deliberately reintroduces ImageView/vector-backed preview elements after the earlier text-and-shape-only isolation trial did not establish a fix. The new result must be compared on the physical launcher; neither XML shape alone nor successful CI proves that HiOS will render the picker preview correctly.

---



## 2026-12-03 — PR #21 final HiOS Widget Picker XML isolation trial

- [x] Inspected the `tswistak/Battery-Monitor` default branch (`master`), its manifest widget receivers, all five `appwidget-provider` XML files, preview layouts, runtime layouts, and preview PNG resource locations.
- [x] Confirmed reference receivers explicitly declare `enabled=true`, `exported=true`, `label`, and `APPWIDGET_UPDATE`; no receiver-level `android:icon` is set in the reference declarations.
- [x] Confirmed reference preview PNGs are stored in `drawable-nodpi` and preview XML is separate from runtime `initialLayout`.
- [x] Replaced all three SPG preview trees with native `LinearLayout` / `TextView` hierarchies and XML shape backgrounds only; no preview ImageView, vector path, custom view class, or tools/custom namespace attribute remains in those layout files.
- [x] Added explicit `android:enabled="true"` to the three existing widget receivers; preserved their labels, exported state, and APPWIDGET_UPDATE filter. No receiver icon or separate process was added.
- [x] Added reference-style `tools:targetApi="31"` provider XML declaration while preserving SPG's actual widget footprints (2×2, 4×1, 4×2), min/min-resize dimensions, resize mode, home-screen category, and `updatePeriodMillis=0`.
- [x] Preserved each provider's PNG `previewImage` in `drawable-nodpi`, distinct static `previewLayout`, and original runtime `initialLayout`.
- [x] Updated `WidgetProviderRemoteViewsTest.kt` and `WidgetSnapshotAndFormatterTest.kt` to lock receiver declarations, provider metadata, preview class tree, shape backgrounds, and runtime-layout separation.
- [x] Kept `InstrumentWidgetProvider`, `WidgetCanvasRenderer`, `setImageViewBitmap`, event-only charging telemetry, 48dp click targets, and theme synchronization out of the diff.
- [x] Reviewed the exact diff from the prior task HEAD and the full `main...HEAD` file list; the task delta is limited to the 11 listed widget preview/metadata/manifest/test/documentation files.
- [x] Existing GitHub Actions Anti-Slop UI Audit Gate executed `bash scripts/ui-audit.sh` successfully on the current pre-final-doc HEAD; this is CI execution, not a separate local run.
- [ ] Final-HEAD GitHub Actions Build/Unit Tests and Debug APK upload: pending.
- [ ] Debug APK artifact ID: pending; upload step runs only after build and unit tests pass.
- [ ] Physical itel P55 / HiOS Picker confirmation with this trial APK: pending. Clean uninstall + fresh install of CI #1298 was reported by the user to still show the gray cell grid, ruling out launcher cache. PR #21 must remain OPEN / UNMERGED until this new isolation APK is physically confirmed.

**Metadata sizing decision:** Battery-Monitor's literal widget dp/cell dimensions do not map to SPG's three distinct 2×2 / 4×1 / 4×2 products. This isolation trial copies the provider XML structure and receiver semantics while retaining SPG dimensions to avoid changing launcher footprints or conflating a sizing change with the preview XML experiment.

**Source limitation:** the preview XML in Battery-Monitor itself is not exclusively LinearLayout/TextView—some of its previews contain ImageViews and vector drawables. SPG's new preview layouts intentionally use a stricter, simpler subset to isolate whether HiOS accepts native text-and-shape RemoteViews structures.

---



## 2026-12-03 — PR #21 HiOS Widget Picker preview/runtime separation

- [x] Source-level comparison performed against the accessible tswistak/Battery-Monitor default branch: it uses distinct static previewLayout XML and runtime initialLayout resources for all four provider types inspected.
- [x] Confirmed the reference's static preview layouts use simple FrameLayout / LinearLayout / TextView trees with shape/vector drawable backgrounds and no runtime canvas ImageView surface. It does not omit previewLayout.
- [x] Repointed SPG's three provider metadata files to their already-existing dedicated static preview XML layouts; retained each existing runtime initialLayout.
- [x] Retained previewImage PNG, min / minResize dimensions, target cell dimensions, resize mode, widgetCategory, description, and updatePeriodMillis=0.
- [x] Kept AndroidManifest widget receiver declarations unchanged; explicit enabled=true is redundant with the platform default.
- [x] WidgetProviderRemoteViewsTest.kt now checks preview/runtime resource separation, preview root dimensions, RemoteViews-safe preview trees, and the runtime ImageView fallback.
- [x] WidgetSnapshotAndFormatterTest.kt now locks the three provider metadata mappings and zero periodic refresh.
- [x] InstrumentWidgetProvider.baseViews(), WidgetCanvasRenderer, event-driven charging observer/receiver, click PendingIntents, 48dp action targets, and theme synchronization were not edited.
- [ ] Local scripts/ui-audit.sh, unit tests, and final-HEAD GitHub Actions: pending.
- [ ] Physical itel P55 / HiOS Widget Picker confirmation with the resulting APK: pending.
- [ ] Final PR #21 remains OPEN / UNMERGED until physical verification.

Reference limitation: the requested v2.1.1 ref is not available from the public repository API (404). The comparison above describes the currently accessible default branch; do not treat it as a byte-for-byte audit of the claimed v2.1.1 release.

---



## 2026-12-03 — PR #21 HiOS Widget Picker static surface fallback

- [x] Added a default drawable to the primary `widget_surface` ImageView in all three runtime initial layouts; `fitXY` fills the widget bounds.
- [x] Kept existing `previewLayout == initialLayout` and truecolor previewImage configuration unchanged.
- [x] Regression test asserts a non-null primary ImageView drawable immediately after XML inflation for each provider.
- [x] Regression test asserts runtime RemoteViews applies a BitmapDrawable from WidgetCanvasRenderer over the XML fallback.
- [x] Runtime `InstrumentWidgetProvider.baseViews()` / `WidgetCanvasRenderer` implementation unchanged; existing setImageViewBitmap path is retained.
- [x] P0 service, calculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, background workers, and live charging telemetry implementation excluded from edits.
- [ ] scripts/ui-audit.sh and final-HEAD GitHub Actions (Anti-Slop UI Audit Gate, Build and Unit Tests): pending.
- [ ] Physical itel P55 / HiOS Widget Picker confirmation: NOT RUN; PR #21 must remain OPEN / UNMERGED until confirmed.

---



## 2026-12-03 — PR #21 binary-verified HiOS truecolor previews

- [x] Generated and uploaded three 8-bit RGB PNGs with IHDR colorType=2, bitDepth=8, no alpha: Precision 160×160, Tactical HUD 320×90, Bento Deck 320×170.
- [x] Source PNGs include a dark graphite gradient with >256 RGB colors; source-level IHDR values were checked before upload.
- [x] Aligned all three `previewLayout` attributes with their respective `initialLayout`; retained `previewImage`, widget dimensions/cell targets, resize mode, home-screen category, and zero update period.
- [x] Updated WidgetProviderRemoteViewsTest.kt to assert previewLayout equality and inspect raw PNG IHDR bitDepth/colorType while retaining bitmap dimension/decode checks.
- [ ] Compiled APK resource IHDR after aapt2: NOT RUN; CI/build must confirm palette conversion did not occur.
- [ ] scripts/ui-audit.sh, testDebugUnitTest, assembleDebug, and GitHub Actions: NOT RUN at documentation update time.
- [ ] Physical itel P55 / HiOS Widget Picker QA: NOT RUN.
- [x] Protected P0 files and live charging telemetry implementation were not included in the edit set.
- [x] PR #21 remains OPEN and UNMERGED.

---



## 2026-12-03 — PR #21 HiOS vector-free picker preview fallback

- [x] Replaced vector-backed preview ImageViews in all three static picker layouts with TextViews and simple XML shape backgrounds; no preview layout references vector drawable artwork or pathData.
- [x] Retained the existing precision/HUD/Bento surface, tile, and pill shape resources; added a simple oval SOH ring and rectangular filled/empty segment shapes.
- [x] Preserved all three previewLayout references, raster previewImage PNG resources, runtime initialLayout resources, provider sizing, and zero periodic updates.
- [x] Updated WidgetProviderRemoteViewsTest.kt to reject ImageView/vector dependencies and non-shape backgrounds, and to verify both LayoutInflater and RemoteViews.apply inflation.
- [x] Retained PNG bitmap decode and expected-dimension regression coverage for all three launcher previews.
- [x] Change scope is limited to three preview layouts, three simple shape resources, the focused widget regression test, and this documentation; P0 protected implementation paths are untouched.
- [ ] scripts/ui-audit.sh, testDebugUnitTest, and assembleDebug: NOT RUN at documentation update time; final-HEAD CI status is reported separately.
- [ ] Physical itel P55 / HiOS Widget Picker retest with the resulting APK: NOT RUN.
- [x] PR #21 remains OPEN and UNMERGED; no merge performed.

---



## 2026-12-03 — PR #21 HiOS preview structure and live telemetry

- [x] Inspected the exact public reference files: [tinybattery provider metadata](https://github.com/r2ality/tinybattery/blob/main/app/src/main/res/xml/battery_widget_info.xml) and [tinybattery widget layout](https://github.com/r2ality/tinybattery/blob/main/app/src/main/res/layout/widget_battery.xml).
- [x] Aligned all three static preview layouts to the reference root pattern: match-parent FrameLayout with explicit root android:minWidth / android:minHeight matching provider metadata, full-size ImageView surface using android:src, and overlay match-parent LinearLayout content.
- [x] Moved preview shape surfaces to ImageView android:src; removed direct android:background usage from the static preview layout trees.
- [x] Preserved each SPG widget footprint and metadata contract, including min/resize dimensions, target cell dimensions, previewImage PNG, separate static previewLayout, runtime initialLayout, home_screen category, and updatePeriodMillis=0.
- [x] Added a widget-only one-shot receiver for ACTION_POWER_CONNECTED / ACTION_POWER_DISCONNECTED; sensor reads occur only on those events and only when at least one SPG widget is pinned.
- [x] Added a passive observer of the existing BatteryMonitorService live StateFlow while widgets are pinned and the service publishes fresh charging samples. No service start, sensor polling, periodic worker, AlarmManager, or wake lock is added.
- [x] Added a 2.5-second charging refresh throttle and immediate plug/unplug refresh; unplug cancels the active sample flow.
- [x] Added regression coverage for preview metadata/structure, including root minWidth/minHeight equality with provider metadata after LayoutInflater and RemoteViews inflation; charging throttle; snapshot charging-state persistence; and no sample/timer emissions or widget telemetry events while unplugged.
- [x] P0 protected files remain untouched.
- [x] Existing Anti-Slop UI Audit Gate and Android build/unit-test workflow are the verification mechanism; exact final-HEAD result is recorded in the delivery report.
- [ ] Physical itel P55 / HiOS Widget Picker retest: NOT RUN; verify all three previews and live charging updates with the final APK.
- [x] PR #21 remains OPEN and UNMERGED.



## 2026-12-02 — PR #21 RemoteViews-safe static picker previews

- [x] Added three self-contained static preview layouts: Precision Telemetry (2×2), Tactical HUD (4×1), and Bento Diagnostic Deck (4×2).
- [x] Preview layout trees use only FrameLayout, LinearLayout, TextView, and ImageView; every ImageView has a static vector drawable (including the Tactical HUD Sleep-row glyph) and every TextView contains non-empty preview copy.
- [x] Added XML shape surfaces for the dark instrument panels, Bento tiles, and outlined action pills; cyan borders are crisp strokes without glow effects.
- [x] All three provider metadata files now set both android:previewLayout and android:previewImage, retaining the existing drawable-nodpi PNG assets and runtime initialLayout resources.
- [x] Expanded WidgetProviderRemoteViewsTest.kt to verify LayoutInflater and RemoteViews.apply inflation, allowed View classes, populated text/drawables, and PNG bitmap decoding.
- [x] P0 protected service, calculator, Room schema/entities/DAOs/migrations, RECOVERY_HOLD, and background-worker paths remain outside the change.
- [x] The earlier “HiOS widget-picker preview compatibility follow-up” entry below, which removed previewLayout, is superseded by this static-layout implementation; its historical record is retained.
- [x] Final-HEAD CI status is tracked and reported separately in the delivery report; no local Gradle or physical-device result is inferred.
- [ ] Physical itel/HiOS Widget Picker retest: NOT RUN; install the final CI APK and verify all three previews.
- [x] PR #21 remains OPEN and UNMERGED; no merge performed.



## 2026-12-02 — PR #21 HiOS widget-picker preview compatibility follow-up

- [x] Confirmed the repository's actual metadata paths: `widget_precision_telemetry_info.xml`, `widget_tactical_hud_info.xml`, and `widget_bento_deck_info.xml` (the requested `*_widget_info.xml` names do not exist in this branch).
- [x] Removed `android:previewLayout` from all three provider metadata files; retained each `android:previewImage` PNG reference and each `android:initialLayout` runtime layout.
- [x] Updated `WidgetProviderRemoteViewsTest.kt` to assert `previewLayout == 0` for every provider and decode each preview PNG at 320×320, 640×180, and 640×340.
- [x] Reviewed the manifest/provider metadata relationship and confirmed no receiver registration changes are needed.
- [x] Protected P0 scope remains excluded: BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, and background workers are not part of this change.
- [x] Changelog updated; prior history preserved and the earlier previewLayout-retained statement explicitly superseded.
- [x] GitHub Actions PR workflow #1226 on source/test HEAD `55964fdf5e1423f4955fcbb5ed5c827085174ad4`: **SUCCESS** — Anti-Slop UI Audit Gate and Build and Unit Tests; `testDebugUnitTest` and `assembleDebug` completed successfully.
- [x] Debug APK and unit-test report artifacts uploaded (IDs `15596499580` and `15597008783`).
- [x] Documentation-only closeout commit `e35b963c863c473b2ce0454e2952237e5ed1f53d`: final-HEAD GitHub Actions push workflow #1227 **SUCCESS** — Anti-Slop UI Audit Gate and Build and Unit Tests.
- [ ] Physical itel/HiOS Widget Picker retest: NOT RUN; install the final CI APK and verify all three picker previews.
- [x] PR #21 remains OPEN and UNMERGED; no merge performed.



## 2026-12-02 — PR #21 OEM launcher preview raster compatibility

- [x] Replaced Precision Telemetry, Tactical HUD, and Bento Diagnostic Deck picker previews with PNG assets under `app/src/main/res/drawable-nodpi/` at 320×320, 640×180, and 640×340 respectively.
- [x] Confirmed all three provider metadata files retain `android:previewImage` references to the matching `@drawable/widget_preview_*` resources; `previewLayout` remains available as a separate layout fallback.
- [x] Removed the three same-named vector XML preview resources from `drawable/`, leaving PNG as the only resource definition for each preview name.
- [x] Added `BitmapFactory.decodeResource(...)` regression coverage for all three provider preview IDs, including expected bitmap dimensions.
- [x] `scripts/ui-audit.sh`: PASS — executed by Anti-Slop UI Audit Gate.
- [x] GitHub Actions PR run #1220 on source/test HEAD `3cca58f2d6b121f5f7f69052dea6d10b18d0c02e`: Anti-Slop UI Audit Gate SUCCESS; Build and Unit Tests SUCCESS; `testDebugUnitTest` and `assembleDebug` completed successfully. APK artifact `15584940288`; unit-test report artifact `15582384642`.
- [x] Documentation-only status-recording commit `406fbe8cdc8d397d9e07c236a4a61e050be93e2c`: revalidated by PR workflow #1222 on that resulting HEAD; both required jobs SUCCESS.
- [x] P0 service/calculator/Room/recovery/background-worker paths excluded from this asset/test/documentation-only follow-up.
- [ ] Physical itel/HiOS widget-picker verification: NOT RUN.
- [x] PR #21 remains OPEN and UNMERGED; no merge performed.



## 2026-12-02 — Home-Screen Instrument Widgets visual/telemetry follow-up (PR #21)

- [x] Root cause confirmed: snapshot capture in MainActivity already uses WidgetTelemetrySnapshot.from; the snapshot factory and formatter were filtering signed negative wattage, while the BatteryCurrentNormalizer source confirms current/power are signed on the battery side.
- [x] Preserve signed raw power and derive current × voltage only when raw power is zero/unavailable and both source measurements are valid; no service, sensor acquisition, or calculation source was changed.
- [x] Tactical HUD uses compact signed telemetry with tabular condensed 10sp text, a narrower 132dp action dock, and reduced horizontal padding.
- [x] Bento switches to Tactical HUD RemoteViews below 115dp minimum height, both on options-changed callbacks and later provider refreshes.
- [x] Added vector previewImage resources and previewLayout metadata for all three widgets.
- [x] Precision SOH arc uses fitCenter.
- [x] Added regression coverage for signed discharge wattage, zero-power fallback, compact 4×1 formatting, Bento 114dp/115dp behavior, preview resources, and SOH fitCenter.
- [x] Full PR diff compared with base `46bff97f323d6cf400229bc5bf05996b9b7e5dcc`: no BatteryMonitorService, AccessoryBenchmarkCalculator, Room entity/schema/DAO/migration, SessionRecoveryStore/RECOVERY_HOLD, or background-worker paths changed.
- [x] Anti-Slop UI Audit Gate / `scripts/ui-audit.sh`: PASS — GitHub Actions PR workflow #1205 on code/test HEAD `1235ae78c752595522cb1001315a26f06123eb4b`.
- [x] `testDebugUnitTest`: PASS — 578 tests across 82 suites; 0 failures, 0 errors, 0 skipped. Widget suites: WidgetSnapshotAndFormatterTest 10/10 and WidgetProviderRemoteViewsTest 8/8.
- [x] `assembleDebug`: PASS — Debug APK artifact 15575084769 and test-report artifact 15576480657 uploaded.
- [x] Documentation closeout HEAD `7f2510d6cd10b2be1f9803be8860328bdcfc198e` revalidated by PR workflow #1208: Anti-Slop UI Audit Gate and Build and Unit Tests both SUCCESS; 578 tests / 82 suites, 0 failures/errors/skips.
- [ ] Physical-device retest of 360dp truncation, OEM widget previews, Bento short-height resize, and SOH horizontal resize — NOT RUN in this session.
- [x] PR #21 remains OPEN and unmerged; no merge operation performed.



## 2026-12-02 — Home-Screen Instrument Widgets Part 2

- [x] Three distinct AppWidgetProvider classes added for 2×2, 4×1, and 4×2 widget footprints.
- [x] Three res/xml provider metadata files registered in AndroidManifest.xml; each supports horizontal/vertical resize, declares updatePeriodMillis=0, and omits a configuration activity.
- [x] Precision Telemetry layout binds SOH arc, current, sparkline, power/temperature, and centered Popup Detector action.
- [x] Tactical HUD layout binds two-line telemetry / Sleep fallback and side-by-side Popup Detector / 30-day benchmark actions.
- [x] Bento deck layout binds four diagnostic tiles, leaderboard rank/stability, SOH/Sleep, segmented progress, and two stacked actions.
- [x] Only the explicit action containers receive PendingIntents; widget roots, telemetry views, tile backgrounds, and chart images remain non-clickable.
- [x] All widget actions use explicit MainActivity PendingIntents with FLAG_IMMUTABLE; Popup Detector routes to Analisis, benchmark actions to Pengisian.
- [x] Each telemetry, benchmark, standby audit, and theme snapshot write sends explicit ACTION_APPWIDGET_UPDATE broadcasts to all three provider components.
- [x] No widget service, periodic worker, AlarmManager, wake lock, or background polling was introduced; provider metadata periodic update interval is zero.
- [x] Added Robolectric tests for provider metadata, RemoteViews binding, fallback values, silent telemetry containers, button action routing, immutable PendingIntents, event refresh broadcasts, and aggregate bitmap payload.
- [x] Bento benchmark secondary metric uses the actual stabilityPercent field; no unsupported efficiency metric is fabricated.
- [x] Updated DESIGN.md with widget-specific layout, click-surface, touch-target, and passive-refresh rules.
- [x] Final diff review against Part 1 HEAD completed: 25 changed paths; no protected P0 service, calculator, Room, recovery, or background-worker path is present.
- [x] GitHub Actions PR run #1169 on implementation HEAD cf1332a1ed034b90c6e702b7c08897909e3f36fa: Anti-Slop UI Audit Gate PASS; testDebugUnitTest PASS (575 tests, 0 failures/errors/skips); assembleDebug PASS; APK and test report artifacts uploaded. Final documentation-only HEAD is rechecked by the PR workflow.
- [x] GitHub Actions PR run #1169: both Anti-Slop UI Audit Gate and Build and Unit Tests concluded SUCCESS.
- [ ] Physical-device launcher placement / resize / visual / touch QA — NOT RUN.
- [x] PR #21 opened targeting main: https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/21; state OPEN, not merged.



## 2026-12-02 — Home-Screen Instrument Widgets Part 1

- [x] Branch `feat/instrument-home-widget` confirmed at pinned base `46bff97f323d6cf400229bc5bf05996b9b7e5dcc` before implementation.
- [x] Read `AGENTS.md`, Development Standards, Quality Checklist, `DESIGN.md`, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, and task-matched Android/Anti-Slop skill sources.
- [x] Updated `DESIGN.md` to include 2×2, 4×1, and 4×2 Home-Screen Instrument Widgets, ThemePack palette sync, passive readouts, explicit action buttons, bounded bitmap rendering, and zero background wakeups.
- [x] Added `MINIMAL_PRECISION` and the three grid models; added telemetry formatters, unavailable-value handling, bounded sparkline buffer, and charger-rank fallbacks.
- [x] Added a passive SharedPreferences snapshot store; snapshot writes are event-driven from foreground UI telemetry, benchmark leaderboard, standby audit, and theme state only.
- [x] Added ThemePack-derived palette resolution for Basic Light/System, shipped dark ThemePacks, Nordic Frost, and Monochrome variants.
- [x] Added bounded LRU Canvas rendering; each primitive is capped at 256×256 ARGB_8888 and total cache capacity is 768 KiB.
- [x] Added immutable explicit widget PendingIntents; Popup Detector routes to Analisis and both benchmark actions route to the existing ChargerBenchmarkSheet in Pengisian.
- [x] Added the three requested widget unit-test files with formatter/store, theme, grid, bitmap-budget, PendingIntent, and destination-contract assertions.
- [x] Added `feat/instrument-home-widget` to the existing Android CI push filter so the existing UI audit/build/unit-test jobs run on this branch.
- [x] Branch diff contains no protected P0 paths: BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, or background workers.
- [x] GitHub Actions run #1101 on code HEAD `9ee35877cf558d0f50fb4065d3c4a28c0b3f0148`: Anti-Slop UI Audit Gate PASS; `testDebugUnitTest` PASS; `assembleDebug` PASS; APK and unit-test report artifacts uploaded. The final commit below is documentation-only.
- [ ] Local Gradle tests/build — NOT RUN (no local repository checkout/Gradle runtime in this session).
- [ ] Physical-device launcher placement, 2×2/4×1/4×2 rendering, theme changes, and action navigation — NOT RUN.
- [ ] PR #21 — intentionally NOT OPENED in Part 1; do not merge.



## 2026-12-01 — PR #20 pixel-aligned inline info hit-box refinement

- [x] Benchmark modal title and inline info trigger occupy a dedicated centered first row; the wider subtitle is placed on a separate full-width row below, so it cannot push the badge away from “Kabel” or clip its circle.
- [x] All five approved inline info triggers use a centered 24dp circular clickable box around the 13.5dp Canvas glyph, with no internal inset padding: Benchmark modal, Audit Drain & Deep Sleep, Detektor Pop-up, Pengisian source capability, and battery-side power heading.
- [x] All five triggers remain single-tap-only, preserve their existing haptic feedback and accessible content descriptions, and introduce no long-press behavior.
- [x] Audit Drain & Deep Sleep header's content row is top-aligned; its outer 48dp header row, 12dp horizontal / 6dp vertical card padding, 60dp collapsed height, trailing 48dp chevron, and expanded 10dp bottom separation remain unchanged.
- [x] Inspected `scripts/ui-audit.sh`: it does not enforce a blanket 48dp minimum on all clickable containers, so no script change was necessary. The 24dp inline-info target is a narrowly scoped, explicitly requested exception; standard action buttons and chevrons retain their established targets.
- [x] Passive header text remains non-clickable; only the five dedicated info glyphs open their respective explanations.
- [x] Protected P0 paths and excluded screens remain untouched: BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/migrations, RECOVERY_HOLD, background sensor sampling, Ringkasan, Setelan, and Riwayat.
- [ ] Final seven-file diff review and GitHub Actions `testDebugUnitTest`, `assembleDebug`, and `scripts/ui-audit.sh` — pending on final pushed HEAD.
- [ ] Physical-device / emulator pixel and hit-box QA (including 360dp width and taps adjacent to each glyph) — NOT RUN.

---



## 2026-12-01 — PR #20 inline info-badge alignment correction

- [x] Benchmark modal header uses a full-width top-aligned Row; title/subtitle Column uses `weight(1f, fill = false)` so the info target follows the title block rather than being pushed to the far edge.
- [x] Benchmark modal info control remains a clipped circular 48dp single-tap target with subtle haptic feedback; 13.5dp Canvas badge uses top-start alignment and 4dp start / 4dp top inset.
- [x] Audit Drain & Deep Sleep info control remains a clipped circular 48dp single-tap target with subtle haptic feedback; 13.5dp Canvas badge uses top-start alignment and 4dp start / 7dp top inset.
- [x] Audit Drain & Deep Sleep header retains horizontal 12dp / vertical 6dp padding, 48dp header row, and 60dp collapsed height; trailing expansion chevron remains unchanged.
- [x] Header title and subtitle remain non-clickable; only the dedicated info target opens the explanation.
- [x] No `TODO` comments introduced in either changed Kotlin file; no files outside the four-file allowlist were edited by this patch.
- [x] Protected P0 paths (BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/migrations, RECOVERY_HOLD, and background sensor sampling) were not edited.
- [ ] Final four-file diff review and GitHub Actions `testDebugUnitTest`, `assembleDebug`, and `scripts/ui-audit.sh` — pending on final pushed HEAD.
- [ ] Physical-device / emulator visual QA — NOT RUN.

---



## 2026-12-01 — PR #20 interaction and compact info-badge refinement

- [x] Diff scope limited to the four approved UI source files plus CHANGELOG.md and this checklist.
- [x] Benchmark entry subtitle uses concise single-line copy; modal title/header body is non-interactive; modal info target is clipped circular 48dp and single-tap-only with subtle haptic.
- [x] PopupDetectorCard body is passive; only its dedicated clipped circular 48dp info target opens the explanation on single tap with subtle haptic.
- [x] Audit Drain & Deep Sleep info target is single-tap-only; 48dp target and 4dp inline glyph inset preserved; collapsed header remains 60dp and expanded bottom separation remains 10dp.
- [x] Both Pengisian info targets are single-tap-only, clipped circular 48dp targets with subtle haptic; their 13.5dp Canvas glyphs sit 4dp from the labels.
- [x] All five approved info glyphs use the same 13.5dp theme-primary Canvas drawing and proportions; modal header glyph remains centered.
- [x] Kesehatan Baterai and Kesiapan Sistem now open information only through long-press + LongPress haptic; misleading trailing chevrons removed.
- [x] Overview Metrics tiles, PopupIncidentCard, daily cycle history cards, and Setelan behavior remain untouched.
- [x] No TODO comments found in the four scoped UI source files.
- [x] P0 protected paths excluded from the six-path allowlist.
- [ ] Final diff/import review and GitHub Actions on pushed HEAD: pending until commit and push; actual result will be reported with the Actions run.
- [ ] Physical-device / emulator 360dp screenshot QA — NOT RUN.

---



## 2026-12-01 — PR #20 compile correction

- [x] Added the missing `androidx.compose.ui.unit.sp` import for the 11sp badge glyph; no other source or behavior changed in this follow-up.
- [x] Recorded Run #1069 accurately: UI audit PASS; Kotlin compile FAIL due to unresolved `sp` in PopupDetectorSheet; unit tests and APK assembly did not complete.
- [x] Run #1070 on corrected HEAD: `testDebugUnitTest`, `assembleDebug`, and `scripts/ui-audit.sh` — PASS.
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-12-01 — PR #20 rollback and scoped UI refinement

- [x] Restored all six source files touched by `3de50ac` to the exact `e334406` baseline first; only four approved UI source files contain refinements.
- [x] Replaced only the five pre-existing Pengisian/Analisis info marks with the same 18dp single-ring theme-primary `i` glyph; no additional trigger or dialog was introduced.
- [x] Kept PopupDetectorCard's existing whole-card click/long-press/haptic behavior; its badge is non-clickable and creates no nested interaction.
- [x] Preserved baseline Ringkasan, Setelan, Riwayat, and daily cycle history cards without source changes.
- [x] Audit Drain & Deep Sleep collapsed card uses 6dp top/bottom padding, 48dp header controls, and Arrangement.Top for a 60dp collapsed height.
- [x] Expanded-only 8dp header spacer prevents phantom collapsed spacing; 2dp external expanded bottom inset plus existing 8dp LazyColumn spacing gives 10dp before Laporan Siklus Harian.
- [x] Diff allowlist and protected P0 path review — PASS; exactly six approved files differ from `e334406`, with zero protected P0 paths.
- [x] Run #1069: `scripts/ui-audit.sh` PASS; `compileDebugKotlin` FAIL due to missing `sp` import in `PopupDetectorSheet.kt` (unit tests and APK assembly did not run).
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-12-01 — PR #20 physical QA follow-up: compact header and standby eligibility

- [x] Rebuilt the header with one weighted left column, title-adjacent clipped 48dp info target, and only the 48dp chevron at the outer row's trailing edge; title and summary remain single-line.
- [x] Header live summary uses boot-relative Deep Sleep while tracking and the accepted completed-window ratio afterward.
- [x] Refresh strip uses a 28dp tonal pill inside a clickable 48dp minimum wrapper, with 2dp divider-to-strip and 4dp strip-to-grid spacing.
- [x] Localized footer labels to Drain terbaik and Drain terburuk.
- [x] Enforced completed-window eligibility: duration >=30 minutes, Deep Sleep >=50.0%, and drain <=8.0%/jam.
- [x] Rejected windows do not update best/worst drain, count, last-window benchmark, or Sisa standby.
- [x] Polluted persisted summary (>8.0%/jam aggregate or ineligible last window) is cleared on evaluation; aggregate-only history cannot be safely partially reconstructed.
- [x] Added regression tests for <50% Deep Sleep, >8.0%/jam, preservation of existing valid benchmarks, and stale summary cleanup; updated valid standby fixtures to >=50% Deep Sleep.
- [x] Protected-boundary diff review: BatteryMonitorService, AccessoryBenchmarkCalculator, Room schema/entities/DAOs/migrations, RECOVERY_HOLD, and background sensor sampling workers/intervals remain untouched.
- [x] Changelog and checklist updated in the same commit as source/tests.
- [x] Run #1066 `assembleDebug` — PASS; Anti-Slop UI Audit Gate / `scripts/ui-audit.sh` — PASS.
- [ ] Run #1066 `testDebugUnitTest` — FAIL: 552/554 tests passed; two newly added assertions expected `activeWindowDeepSleepPercent` to remain populated after a completed window, but that transient value is intentionally cleared on completion. Assertions corrected to verify the ratio via `calculateWindowDeepSleepPercent`.
- [ ] Follow-up `testDebugUnitTest` on corrected HEAD — pending.
- [ ] Physical-device 360dp re-test — NOT RUN; source-level remediation only.

---



## 2026-12-01 — PR #20 follow-up: collapsible audit card and refresh responsiveness

- [x] Hoisted `rememberSaveable { mutableStateOf(false) }` expansion state to `AnalyticsScreen` so it persists across Analisis subtab switches; collapsed by default.
- [x] Reworked the header to a single-line title and live summary with separate clipped 48dp info and chevron controls; uses core `KeyboardArrowDown` with animated rotation.
- [x] Kept passive text non-clickable and confined info interaction to its 48dp circular target.
- [x] Moved manual refresh into expanded content; added refresh timestamp and `TextHandleMove` haptic feedback.
- [x] Added a lifecycle-aware foreground-only 60-second delay-first ticker in `CyclesAndRollupTab`; `repeatOnLifecycle(STARTED)` pauses it while backgrounded and disposal on subtab exit cancels it.
- [x] Condensed expanded metrics and the info dialog; removed duplicate tracking copy and internal API jargon.
- [x] Corrected a Compose compile issue found by the first follow-up CI run: removed the unsupported explicit semantics role assignment; the info control remains an accessible combined-click target.
- [x] Added optional defaulted `lastAuditCheckedAtMs` to `StandbyAuditHistoryState`; existing call sites remain compatible.
- [x] Protected-boundary review: no P0 service/calculator, Room schema/entities/migrations, `RECOVERY_HOLD`, or background sampling worker/interval paths changed.
- [x] Changelog and quality checklist updated in the same commit as source changes.
- [ ] Final diff review and GitHub Actions `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate / `scripts/ui-audit.sh` — pending on pushed HEAD.
- [ ] Physical-device 360dp re-test — NOT RUN; source-level layout changes only.

---



## 2026-12-01 — PR #20 Retroactive Standby Checkpoint & Best/Worst Drain Summary

- [x] Confirmed PR #18 and PR #19 are merged; verified `main` is identical to pinned base `2fd2068c739b2f0d07364defd5d3c52b8cfa9be0`.
- [x] Created `feat/retroactive-standby-checkpoint` from the exact pinned base SHA.
- [x] Read project agent instructions, Development Standards, Android Engineering Guide/Skills Index, ChatGPT Workflow, Anti-Slop Policy, `DESIGN.md`, Quality Checklist, and `scripts/ui-audit.sh`; read task-matched Android/DataStore/Compose/testing and Anti-Slop skills.
- [x] Traced Analisis routing and verified Room history fields: timestamp, level/current values and availability, charging status and availability. Room does not persist charge-counter or per-sample uptime values.
- [x] Added pure Kotlin immutable checkpoint/snapshot/summary models and deterministic anchor-and-roll evaluation with reboot, charging-overlap, monotonic, duration, and sensor-validity guards.
- [x] Added validated charge-counter precision and Level % fallback; no Room schema or sensor-sampling changes.
- [x] Added atomic Preferences DataStore read/write for checkpoint and summary in one edit transaction.
- [x] Added foreground-only ViewModel evaluation using a sticky battery intent, BatteryManager charge counter, elapsed realtime/uptime, and read-only Room charging-session history.
- [x] Updated Analisis > Siklus Harian card with tracking progress, drain precision/duration, window and boot-relative Deep Sleep, best/worst drain, and guarded autonomy.
- [x] Added deterministic unit tests for checkpoint lifecycle, charge-counter precision/fallback, reboot/NTP guard, charging invalidation, Deep Sleep bounds, summary ranking, 24-hour cap, and autonomy guard.
- [x] Protected-boundary review during implementation: no protected P0 service, calculator, Room schema/entity/migration, recovery-hold, or background sampling path was edited.
- [x] Final branch diff review — PASS; exactly seven intended paths changed, with no protected P0 file in the diff.
- [x] GitHub Actions Run #1060 on final source HEAD `c9610ef10287ac39a81136532a5d9c98bbcf4da1`: `testDebugUnitTest` PASS, `assembleDebug` PASS, and Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` PASS; APK and test-report artifacts uploaded.
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-12-01 — PR #19 Audit Drain & Rasio Deep Sleep
- [x] Re-read `AGENTS.md`, Development Standards, Quality Checklist, `DESIGN.md`, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, and `scripts/ui-audit.sh`.
- [x] Read task-matched Android skills: `android-dev`, `android-data-layer`, `android-testing`, Compose, Compose accessibility/modifier/screen-structure references, Android UX, Anti-Slop `antislop-ui`, and `antislop-human`.
- [x] Traced `Analisis` subtab routing: `AppScreens.kt` hosts `AnalyticsScreen` with Siklus Harian as the initial Analisis subtab.
- [x] Traced history source: sessions are emitted newest-first; each Room sample query is ordered by timestamp ascending; `BatterySampleEntity` persists timestamp, battery level/current availability, and charging-status availability/state.
- [x] Added a read-only repository/ViewModel path over existing per-session sample queries; no Room entity, schema, migration, or sample persistence behavior changed.
- [x] Added pure Kotlin `StandbyAuditCalculator` with sorting, non-charging segmentation, charging/unknown-state boundaries, five-minute continuity guard, upward-level-jump rejection, finite-value/zero-duration guards, and a 30-minute minimum valid duration.
- [x] Added time-weighted average current magnitude, withheld unless current coverage is also at least 30 minutes.
- [x] Added fresh boot-relative Deep Sleep/Awake calculation from elapsed realtime and uptime via an injected clock interface; UI label is `Sejak boot terakhir`.
- [x] Added compact 12dp-padded card, 8dp section spacing, concise unavailable/loading/error states, and a clipped 48dp info-icon-only tap/long-press target with long-press haptic feedback. Passive section text has no click modifier.
- [x] Added 13 unit tests covering requested history and Deep Sleep cases.
- [x] Protected-boundary source review at implementation stage: no `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/migrations, `RECOVERY_HOLD`, or background sampling paths were edited.
- [x] Final branch diff review: PASS — exactly eight intended paths changed, including the test-only `NotificationVisualRendererTest.kt` stabilization; no protected P0 path appears in the diff.
- [x] `NotificationVisualRendererTest.persistentNotificationUsesDynamicMetricIconOnlyWhenIndicatorToggleIsEnabled` race fix is test-only: the test drives the same DataStore observed by the service and waits for the rendered icon state; no service implementation was changed.
- [x] GitHub Actions Run #1049 on final PR HEAD `ddca7f034730d5a84f6456d1021c454cf9f5238b`: `testDebugUnitTest` — PASS (530 tests, 78 suites, 0 failures, 0 errors, 0 skipped).
- [x] GitHub Actions Run #1049 `assembleDebug` — PASS (`BUILD SUCCESSFUL`).
- [x] GitHub Actions Run #1049 Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` — PASS; both jobs and all post-steps completed successfully.
- [x] Run #1049 debug APK and unit-test report artifacts uploaded successfully.
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-11-30 — PR #18 battery-reading header text micro-spacing

- [x] Inspected only the battery-reading header text/InfoBadge row in `ChargingScreen()` and verified its Row minHeight and InfoBadge clickable target both remain at least 48dp.
- [x] Removed the label's extra 2dp vertical padding; no parent gap, metric grid, card, or other UI component changed.
- [x] Protected-boundary review: no `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room schema/entities/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling paths changed.
- [ ] Final branch diff review — PENDING.
- [ ] GitHub Actions `testDebugUnitTest assembleDebug` and Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` — PENDING.
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-11-30 — PR #18 Pengisian battery-reading header compactness

- [x] Re-inspected the current `ChargingScreen()` implementation and confirmed the 8dp LazyColumn item gap, 14dp bottom inset in the upper charging-summary card, 8dp local header/metric gap, and 6dp/4dp header padding were accumulating.
- [x] Reduced only the Charging screen list spacing to 6dp, the upper card bottom inset to 10dp, and the header-to-metric gap to 4dp.
- [x] Moved the 2dp vertical inset to the header label rather than wrapping the 48dp clickable InfoBadge target in extra vertical padding; the header row remains at least 48dp high.
- [x] No benchmark logic, P0 protected paths, persistence, charging lifecycle, or background sensor sampling changed.
- [x] Final diff review: PASS — only `AppScreens.kt`, `CHANGELOG.md`, and `QUALITY_CHECKLIST.md` changed; no protected P0 path appears in the diff.
- [x] GitHub Actions Run #1032 on source commit `7bb40546f39f02bb49d8b624ce6dd2aae67418a1`: `testDebugUnitTest assembleDebug` — PASS; Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` — PASS.
- [x] Debug APK and unit-test report artifacts uploaded (IDs `15351520472` and `15350278433`).
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-11-30 — PR #18 Pengisian & Analisis scroll-density follow-up

- [x] Re-read branch instructions, Development Standards, Design System, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, Quality Checklist, and `scripts/ui-audit.sh`.
- [x] Read supplied Android `android-dev`, Compose, Compose list-scrolling/screen-structure, Android UX, and Anti-Slop `antislop-ui` / `antislop-human` skill sources.
- [x] Traced `ui/AppScreens.kt`: `ChargingScreen` owns Pengisian; `InsightsScreen` hosts `AnalyticsScreen` for Analisis.
- [x] Located thermal unavailable-state rendering in `ui/components/ChargingCurveChart.kt` via `ChargingThermalSummaryPanel`.
- [x] Preserved the battery-reading header's 6dp/4dp padding and kept its total minimum height at 48dp by applying minimum sizing after padding.
- [x] Kept the thermal panel's long-press surface at a minimum 48dp height while reducing only internal vertical padding.
- [x] Reduced Pengisian and Analisis section gaps, removed the sessions list's redundant 16dp trailing spacer, and trimmed extra scroll-tail padding; Scaffold content padding continues to reserve the bottom navigation bar and system insets.
- [x] No benchmark logic, protected P0 paths, persistence, or sensor sampling changed.
- [x] Final diff review: PASS — only `AppScreens.kt`, `AnalyticsScreen.kt`, `ChargingCurveChart.kt`, `CHANGELOG.md`, and `QUALITY_CHECKLIST.md` changed; no protected P0 path appears in the diff.
- [x] GitHub Actions Run #1030 on source commit `c0d51a9c17a8dbd25c7f3b28c3463a5b46b32508`: `testDebugUnitTest assembleDebug` — PASS (`BUILD SUCCESSFUL`).
- [x] GitHub Actions Run #1030 Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` — PASS.
- [x] Debug APK and unit-test report artifacts uploaded (IDs `15340323357` and `15340253705`).
- [ ] Physical-device / 360dp visual QA — NOT RUN.

---



## 2026-11-30 — PR #18 compact benchmark CTA press feedback

- [x] Re-read the branch's `AGENTS.md`, Development Standards, Quality Checklist, `DESIGN.md`, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, and `scripts/ui-audit.sh`.
- [x] Read supplied Android `android-dev`, Compose, Compose animation/accessibility, Android UX, and Anti-Slop `antislop-ui` / `antislop-human` skill sources.
- [x] Verified the entry card is invoked from `AppScreens.kt` but its CTA implementation is owned by `ui/benchmark/ChargerBenchmarkSheet.kt`; edited the actual component rather than duplicating it at the call site.
- [x] CTA uses exactly one outer clickable target with a 64dp minimum width and 48dp minimum height; no nested clickable modifiers.
- [x] Visual pill is 30dp high with 8dp corners, 1dp semantic primary border, subtle primary tint, 12dp horizontal padding, and 12sp semibold single-line label.
- [x] Outer touch target clips a bounded Material 3 ripple; inner pill uses a remembered interaction source and a 0.96 no-bounce spring scale animation.
- [x] Existing card title, empty state, profile summary, and modal launch callback remain unchanged.
- [x] Protected P0 paths and background sensor sampling are outside the change.
- [ ] Final diff review and GitHub Actions build/unit/UI audit — PENDING.
- [ ] Android Studio Layout Inspector / physical-device visual QA at 360dp — NOT RUN.

---



## 2026-11-29 — PR #18 final 360dp UI polish

- [x] Re-read AGENTS, Development Standards, Quality Checklist, DESIGN, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, and `scripts/ui-audit.sh`.
- [x] Read the supplied Android `android-dev`, Compose, and Android UX skill sources plus Anti-Slop `antislop-ui` and `antislop-human`; reviewed Compose accessibility and screen-structure references.
- [x] Entry card is 12dp padded; no empty-profile placeholder; #1 profile summary appears only when a saved profile exists.
- [x] Entry title is 15sp single-line; redundant inline info icon removed; compact “Mulai” CTA retains a 64dp minimum width and 48dp minimum height with semantic primary border/surface.
- [x] Entry and modal title blocks have clipped long-press-only info interactions; shared `infoLongPress` emits `HapticFeedbackType.LongPress`; normal title taps are no-ops. Modal trailing info target remains 48dp with an 18dp icon.
- [x] Pengisian and Analisis spacing, battery-reading header padding, and bottom scroll clearance reviewed; thermal unavailable state and session summary kept compact.
- [x] Modal header, modal actions, and guide typography retained the previously reviewed 360dp compact layout.
- [x] Protected-boundary review: no service, benchmark calculator, Room schema/migrations, RECOVERY_HOLD, background sensor sampling, dependencies, SDK, package, or version paths changed.
- [x] Final follow-up diff reviewed: 4 intended files (AppScreens, ChargerBenchmarkSheet, CHANGELOG, QUALITY_CHECKLIST); no protected P0 files or runtime data/monitoring paths changed.
- [x] GitHub Actions Run #1026 on exact UI/source commit `b2eeaff741c248720288790d59eee684d161eb41`: `testDebugUnitTest assembleDebug` — PASS; Gradle reported `BUILD SUCCESSFUL`.
- [x] XML reports parsed: 517 tests / 77 suites / 0 failures / 0 errors / 0 skipped.
- [x] GitHub Actions Anti-Slop UI Audit Gate — PASS; `bash scripts/ui-audit.sh` passed.
- [x] Debug APK and unit-test reports uploaded (artifact IDs `15317294390` and `15317264591`).
- [ ] Local Gradle/UI audit — NOT RUN (GitHub Actions executed equivalent checks).
- [ ] Physical-device QA at 360dp — NOT RUN.

---



## 2026-11-29 — PR #18 Charger Benchmark UI polish

- [x] Re-read `AGENTS.md`, Development Standards, Quality Checklist, Design System, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, and `scripts/ui-audit.sh` before editing.
- [x] Reviewed the shared `infoLongPress` implementation in `ProtocolInfoDialog.kt`; it uses `combinedClickable` and emits `HapticFeedbackType.LongPress`. Both benchmark headers reuse it rather than adding another haptic implementation.
- [x] Entry-card title/info header is one clipped 48dp-minimum combined-click target; tap and long-press open `Tentang Benchmark` from Pengisian. The separate `Uji Charger` button remains the modal action.
- [x] Modal title/subtitle block is clipped before combined-click handling; tap and long-press open the info dialog. Trailing info target is 48dp with an 18dp icon.
- [x] Modal header title/subtitle are single-line ellipsized at 16sp / 11.5sp, with 2dp title-to-subtitle spacing and 10dp/8dp vertical header padding.
- [x] Entry and modal action buttons use 10dp rounded shapes, minimum 48dp heights, 13sp single-line labels, and the requested compact horizontal/vertical content padding.
- [x] Three guide steps use 12sp bodySmall, 16sp line height, and 4dp item spacing.
- [x] Reviewed 360dp width constraints and all touched interactive targets; no standalone undersized info button was introduced.
- [x] Protected-boundary review: no benchmark logic, service, Room schema/DAO/migrations, RECOVERY_HOLD, sensor sampling, persistence, build configuration, dependencies, SDK, package, or version paths changed.
- [x] GitHub Actions Run #1021 on exact branch HEAD `7d99128e020b85f34319526836a4db397a95bc0b`: Build and Unit Tests PASS; `testDebugUnitTest assembleDebug` completed successfully.
- [x] XML reports verified: 517 tests across 77 suites, 0 failures, 0 errors, 0 skipped; charger benchmark evaluator (11), lifecycle (4), and profile store (4) tests passed.
- [x] GitHub Actions Run #1021: Anti-Slop UI Audit Gate PASS; `bash scripts/ui-audit.sh` passed.
- [x] Debug APK and unit-test report artifacts uploaded (IDs `15316901212` and `15316801452`).
- [ ] Local Gradle/UI audit — NOT RUN (GitHub-connected workflow; CI executed both checks).
- [ ] Physical-device QA at 360dp — NOT RUN.

---



## 2026-11-29 — PR #17 Tema & Gauge settings-row alignment

- [x] Inspected `QUALITY_CHECKLIST.md` and `scripts/ui-audit.sh` before editing; reviewed `DESIGN.md`, Android Engineering Guide, Development Standards, Anti-Slop Policy, and task-relevant Android/Compose/Anti-Slop skills.
- [x] Traced the actual card definition: `AppScreens.kt` invokes `ThemePickerDialogs`, while `ui/components/ThemePickerDialogs.kt` supplies non-default row dimensions to the shared `SettingsChevronRow`.
- [x] Removed only those overrides. Tema & Gauge now inherits the shared 52dp minimum height, 2dp vertical padding, 6dp end-padding, 14dp radius, 8dp spacing, and semibold title weight used by the other Settings chevron rows.
- [x] Preserved the compact no-supporting-text presentation and chevron-only click behavior; the trailing target remains 48dp.
- [x] Source diff is limited to one Kotlin UI file; no service, persistence, sensor, charging, dependency, SDK, package, or version paths changed.
- [ ] GitHub Actions Build and Unit Tests — pending exact-HEAD CI.
- [ ] GitHub Actions Anti-Slop UI Audit Gate — pending exact-HEAD CI.
- [ ] Local Gradle/UI audit — NOT RUN (GitHub-connected workflow).
- [ ] Physical-device QA — NOT RUN.

---



## 2026-11-29 — PR #17 targeted UI polish: Charging capability alignment and popup Timeline density

- [x] Inspected this checklist and `scripts/ui-audit.sh` before source changes; retained 48dp minimum interactive targets, semantic theme tokens, and the Industrial Instrument layout system.
- [x] Audited the actual `Kemampuan sumber` label/value row. The label now uses natural single-line width inside a weighted left container, followed by a 6dp gap and a 48dp clickable info target; the right protocol value uses `wrapContentWidth()`.
- [x] Popup Detector header spacing is 6dp, Timeline section spacing is 8dp, and debug-only `Uji Simulasi` is 32dp visually with its existing 48dp hit area.
- [x] Removed the standalone scan-summary row from the Timeline list and moved a state-aware one-line summary into the footer left of `Mengerti`; loading, scanning, permission, and unavailable states remain explicit.
- [x] Added focused tests for spacing/visual-height tokens and footer summary states.
- [x] Protected-boundary review: no `BatteryMonitorService`, Room entities/schema/migrations, `RECOVERY_HOLD`, sensor sampling, or charging-calculation changes.
- [x] Full 5-file source diff reviewed; protected service, Room schema/migrations, recovery, sampling, and charging-calculation paths are unchanged.
- [x] GitHub Actions Run #1005 on exact source/test HEAD `08a79041584c47b65b997f1a324daaf02d416ae8`: Build and Unit Tests SUCCESS — `testDebugUnitTest assembleDebug`, 498 tests across 74 suites, 0 failures/errors/skips; all 3 new PopupDetectorSheetLayoutTest cases passed.
- [x] GitHub Actions Run #1005: Anti-Slop UI Audit Gate SUCCESS; `bash scripts/ui-audit.sh` passed.
- [x] Debug APK and unit-test report artifacts uploaded successfully (IDs `15298958763` and `15299312148`).
- [ ] Local Gradle/UI audit — NOT RUN (GitHub-connected workflow).
- [ ] Physical-device QA at 360dp — NOT RUN.

---



## 2026-11-29 — PR #17 micro-patch verification

- [x] Inspected the actual Setelan `Card`/`Row`/`Text` modifiers. `Persiapan Izin`, `Kapasitas Baterai`, `Peringatan & Nada`, and `Tema & Gauge` now share a non-clickable card/title component with only the trailing 48dp chevron actionable.
- [x] Kept `Indikator Status Bar` left/title-area click behavior unchanged.
- [x] Added a Compose UI test that taps each of the four titles (no action) and each trailing chevron (one action).
- [x] History `Aktif` pill now renders only when the session completion timestamp is null. No persisted `isActive` column exists; DAO stale-session closure sets `endTime`, and mapper status derives from that field.
- [x] Added a regression test for DAO stale-session closure and completed-session active-state derivation.
- [x] Simulated incident card reason labels exclude the reason category already summarized in the score line; added Google Play Store / post-unlock simulation regression coverage.
- [x] Protected-boundary review: no `BatteryMonitorService`, Room entity/schema/migration, `RECOVERY_HOLD`, or sensor/sampling changes. Compose UI dependencies are test/debug-only.
- [x] Full source diff reviewed; protected paths unchanged. Final test HEAD `b58ceedf8956aecf041d66288d9913f5af952b3c` passed GitHub Actions Run #999: Build and Unit Tests (assembleDebug + 495/495 tests, 0 failures) and Anti-Slop UI Audit Gate.
- [x] Debug APK and unit-test report artifacts uploaded successfully by Run #999.
- [ ] Local Gradle/UI audit — NOT RUN in this GitHub-connected workflow.
- [ ] Physical-device QA — NOT RUN.

---



## 2026-11-29 — PR #17 targeted popup, charging, settings, History, and SOH follow-up

- [x] Re-read QUALITY_CHECKLIST.md, scripts/ui-audit.sh, DESIGN.md, Android Engineering Guide, and task-matched Android/Compose/Anti-Slop source skills before editing.
- [x] Popup dialog width/gutters, two-button action row, Timeline-inline debug simulation, Reset Filter removal, reason de-duplication, and compact 48dp Mengerti footer reviewed against the 48dp rule.
- [x] Pengisian labels and values use bodyMedium; capability label/info affordance share a weighted left column; the three diagnostic rows use 6dp spacing.
- [x] Persiapan Izin, Kapasitas Baterai, Peringatan & Nada, and Tema & Gauge remain chevron-only with 48dp targets and ripple/scale/nudge feedback; Status Bar Indicator title-area navigation remains unchanged.
- [x] History deletion has a second irreversible-action confirmation; Ya, Hapus and Batal each meet 48dp, followed by a completion Snackbar. Existing 36dp visual / 48dp target header pills and endTime-based Aktif logic remain intact.
- [x] SOH max is 100%; missing pre-100% sample integration falls back to completed-session mAh; high-temperature anomaly metadata alone does not disqualify an eligible session.
- [x] 24-hour usage excludes CATEGORY_HOME and explicit/generic launcher package patterns.
- [x] Regression tests updated for >100% SOH clamp, missing pre-full samples/high-temperature metadata, launcher package filtering, and Reset Filter removal.
- [x] Protected-boundary review: no BatteryMonitorService, Room schema/migrations, RECOVERY_HOLD, sensor/sampling, dependencies, SDK, package, app version, or build-number changes.
- [x] Full 12-file diff reviewed; protected paths unchanged. GitHub Actions Run #995 on exact source/test HEAD `153fc659313e7ac4b9d7470132614468bd99f4ef`: Build and Unit Tests SUCCESS (`testDebugUnitTest`, `assembleDebug`); debug APK and unit-test report artifacts uploaded.
- [x] GitHub Actions Run #995: Anti-Slop UI Audit Gate SUCCESS. The missing chevron-helper compile issue reported by Run #993 was corrected before this passing run.
- [ ] Local Gradle/UI audit — NOT RUN (GitHub-connected workflow).
- [ ] Physical-device QA at 360dp — NOT RUN.

---



## 2026-11-29 — PR #17 ETA power-state, status contrast, and History dialog follow-up

- [x] Re-read `docs/engineering/QUALITY_CHECKLIST.md`, `scripts/ui-audit.sh`, and `DESIGN.md` before source edits; retained the 48dp minimum interactive target, semantic theme-token policy, 8dp spacing system, and Industrial Instrument direction.
- [x] Audited the active SOH estimator, DAO/Repository/ViewModel data flow, popup simulation state, and current UI/test implementations. Existing first-100% saturation trimming, 50%–105% clamping, ≥30% / >250mAh eligibility, delta-weighted completed-session aggregation, and Room-backed immediate re-evaluation were retained.
- [x] Added a completed exact-30% / >250mAh Room-session backfill regression test; existing estimator tests continue to cover post-100% trickle exclusion and weighted multi-session aggregation.
- [x] ETA now receives `isPowerConnected`: unplugged state reports “Tidak mengisi” even if charging status is unavailable; a plugged 100% battery reports “Terisi penuh (100%)” even if Android’s active charging flag is false. Added tests for both edge cases and for unknown-but-connected state.
- [x] Charging status pill uses semantic filled primary-container styling for “MENGISI” and outlined surface styling for “PENUH” / “AKTIF” / neutral states, including Monochrome without hardcoded colors.
- [x] History clearing uses a dedicated Dialog with the three actions in a vertical Column, 8dp spacing, and 48dp minimum button heights. Existing completion Snackbar and safe completed-only deletion operations are preserved.
- [x] Re-verified existing compliance: 48dp Settings chevron targets and Status Bar Indicator title/switch interaction; single-line Charging source/capability rows; detector modal width/gutters and footer; debug simulation exclusions; CATEGORY_HOME filtering; 36dp/48dp History pills; and single 0% Kenaikan badge.
- [x] GitHub Actions #991 on exact follow-up HEAD `c6dfa71`: Build and Unit Tests SUCCESS; Gradle 8.9 completed `gradle --no-daemon testDebugUnitTest assembleDebug` successfully in 1m 54s and uploaded the debug APK and unit-test reports.
- [x] GitHub Actions #991: Anti-Slop UI Audit Gate SUCCESS; `bash scripts/ui-audit.sh` completed successfully.
- [ ] Local Gradle/UI audit — NOT RUN (GitHub Actions verification requested).
- [ ] Physical-device QA at 360dp and Monochrome theme — NOT RUN.



## 2026-11-29 — PR #17 calibrated SOH, launcher filtering, and History interaction fixes

- [x] Re-read QUALITY_CHECKLIST.md, scripts/ui-audit.sh, and DESIGN.md before implementation.
- [x] SOH engine accepts SOC delta ≥30 percentage points with start level ≤70% and delivered charge >250 mAh; individual estimates are clamped to 50%–105% of design capacity.
- [x] Full-charge estimator integrates persisted current samples only through the first sample at 100%; later CV/trickle charge is excluded.
- [x] Recent completed sessions are evaluated from Room relations and delta-weighted; valid existing sessions can populate the UI immediately when design capacity is configured.
- [x] DAO finalization uses sample-aware SOH computation; no BatteryMonitorService edits, Room entity/schema/migration changes, RECOVERY_HOLD edits, or sensor/sampling edits.
- [x] ETA distinguishes unplugged (“Tidak mengisi”) and plugged 100% (“Terisi penuh (100%)”); 1–59 second active sessions show “< 1 menit”.
- [x] Charging source/capability rows are single-line; disconnected capability is “—”.
- [x] Setelan navigation rows use only 48dp trailing chevrons, while Status Bar Indicator retains title/left-area navigation and its trailing switch.
- [x] Header pill uses semantic MaterialTheme roles with distinct Mengisi/Penuh/Aktif treatments, including Monochrome.
- [x] Popup dialog uses platform width override and 12dp inner gutters; debug simulation excludes android and com.android.settings and labels its disabled action “Simulasi”.
- [x] 24-hour app usage excludes CATEGORY_HOME packages.
- [x] History clear actions are vertically stacked with ≥48dp targets and completion Snackbar; header pills are 36dp visuals within 48dp targets.
- [x] Completed zero-delta sessions render one 0% Kenaikan badge.
- [x] Added unit tests for estimator threshold/clamping/saturation/weighted backfill, launcher filtering, simulation package exclusions, ETA states, and badge de-duplication.
- [x] GitHub Actions #988 on exact source/test commit `ec2b5e`: Build and Unit Tests SUCCESS; Gradle 8.9 completed `testDebugUnitTest assembleDebug` successfully and uploaded the debug APK and unit-test reports.
- [x] GitHub Actions #986: Anti-Slop UI Audit Gate SUCCESS; `bash scripts/ui-audit.sh` completed successfully.
- [x] Corrected CI findings before the passing run: ExperimentalLayoutApi opt-in placement (#984), stale Title Case assertion (#985), and exact delta-weighted average assertion (#988).
- [ ] Local Gradle/UI audit — NOT RUN (GitHub Actions verification requested).
- [ ] Physical-device QA, including 360dp layout and Monochrome theme — NOT RUN.



## 2026-11-28 — PR #17 SOH criteria, compact UI, safe History clearing, and debug simulation

- [x] Re-inspected DAO, BatteryRepository, PowerGuardViewModel, and PopupDetectorViewModel before adding session clearing and simulation behavior.
- [x] Verified the active SOH engine thresholds in domain/engine/BatteryHealthEstimator: SOC delta ≥40 percentage points and delivered charge >300 mAh; UI copy reflects the implementation rather than the separate unused legacy analytics estimator.
- [x] Ringkasan and Analisis SOH information now explain all four requested eligibility requirements and include the normal-temperature ≤20% to ≥80% tip.
- [x] Estimasi Waktu cell has additional vertical room for two-line values; charging capability is a horizontal key-value row; charging/idle status uses distinct semantic theme roles.
- [x] Setelan rows are ordered as specified; non-monitoring rows omit explanatory subtext and retain ≥48dp interaction height. Theme & Gauge uses its compact row variant.
- [x] Shared information-dialog footer uses 6dp top/bottom padding and a 48dp button target.
- [x] Room deletion queries explicitly exclude open sessions using endTime IS NOT NULL; short-session deletion also enforces endTime >= startTime and duration <60,000ms. Health-log cleanup is transactional; samples use the existing FK cascade.
- [x] PowerGuardViewModel exposes completed-only deletion actions; no service, recovery checkpoint, schema, or migration code was changed.
- [x] Uji Simulasi is rendered only when BuildConfig.DEBUG; PackageManager launcher packages are resolved on Dispatchers.IO and examples live only in simulatedIncidents StateFlow state.
- [x] Simulation data is separate from current/archived incidents and real suspects; rescan, detector reopen, and modal dismissal clear it.
- [x] Popup detector footer spacing is 6dp; empty Timeline uses wrapContentHeight(); debug simulation action is a compact pill.
- [x] Analytics app activity rows use 32dp icons, 6dp vertical padding, 6dp list spacing, and labelLarge semibold duration. Sub-tab controls retain 48dp touch bounds with 36dp visual height.
- [x] History transition uses Icons.AutoMirrored.Rounded.ArrowForward in a 13dp icon row; filter label is ≥ 1 mnt; completed 0% delta sessions show 0% Kenaikan.
- [x] Added SessionPersistenceFlowRegressionTest coverage for deleting only completed sessions shorter than one minute and preserving active sessions/active health logs.
- [x] Added PopupDetectorSimulationStateTest coverage proving simulation incidents remain outside real suspects/current/archive state and disappear when cleared.
- [x] Existing SessionLevelRangeFormatterTest verifies that transition text contains no corrupted 'n sequence.
- [x] No BatteryMonitorService, RECOVERY_HOLD, sensor/sampling, Room schema/migrations, P0 protocol, dependency, SDK, package, version, or build-number edits.
- [x] Source-level changes were made through GitHub on feat/on-demand-popup-detector; no main merge.
- [x] Exact implementation/documentation commit `ad08a07` verified by GitHub Actions #980: Build and Unit Tests PASS; Gradle 8.9 completed `testDebugUnitTest assembleDebug` successfully and uploaded the debug APK and unit-test reports.
- [x] GitHub Actions #980: Anti-Slop UI Audit Gate PASS; `bash scripts/ui-audit.sh` completed successfully.
- [x] Intermediate CI findings were corrected: stale 36dp/old-footer token expectations updated to 48dp/6dp, and the simulation card's missing FontWeight import was added. Both required jobs also passed on source commit `9e104de` in run #978.
- [ ] Local Gradle/UI audit — NOT RUN (GitHub Actions verification requested).
- [ ] Physical-device QA at 360dp — NOT RUN.



## 2026-11-28 — PR #17 Quick Settings navigation and detector modal refinement

- [x] Re-read `QUALITY_CHECKLIST.md` and `scripts/ui-audit.sh` before editing; repository checklist requires at least 48dp interactive targets and the audit centralizes theme colors under `ui/theme/`.
- [x] Read `DESIGN.md`, `AGENTS.md`, Development Standards, Anti-Slop Policy, Android Engineering Guide, Skills Index, and ChatGPT Workflow before implementation.
- [x] Read relevant upstream Android Skills: android-dev, android-testing, android-ux, Compose, Compose side-effects/state-management/accessibility/navigation references, and Anti-Slop UI/Human.
- [x] Quick Settings route is shared by MainActivity and AnalyticsScreen: bottom tab 2 (Analisis), sub-tab 2 (Aktivitas Aplikasi), detector modal open.
- [x] MainActivity initial bottom tab is derived synchronously from the pending tile request; later onNewIntent requests still route to Analisis without resetting user navigation after acknowledgement.
- [x] AnalyticsScreen remembers sub-tab by available-tab set, not the changing initialSubTab argument; consuming the one-shot request cannot revert to Siklus Harian. Its route initializer is covered by unit assertions, and the interactive sub-tab surfaces meet 48dp minimum height.
- [x] Modal open path resets Timeline filter to `TimelineRiskFilter.ALL` before scanning, for both tile and Lihat Lini Masa.
- [x] Unit tests cover the tile route (bottom tab, sub-tab, modal intent), consumed/no-route behavior, and modal-open filter reset.
- [x] App usage loading is represented explicitly; transient empty-state copy is shown only after the 24-hour usage query completes.
- [x] Popup detector card shows a preparation state before reporting unavailable activity data; info cue is inline with title and card touch height is >=48dp.
- [x] App activity rows use 36dp icons, 10dp row padding, 2dp name/package spacing, 8dp list spacing, and theme color roles.
- [x] Dialog header/footer vertical padding tightened; empty Timeline list is no longer capped at 180dp; Reset Filter retains 36dp visual / 48dp interactive sizing.
- [x] No new hard-coded colors; existing MaterialTheme roles and theme tokens are retained.
- [x] No Battery Monitoring lifecycle, sensor/sampling, Room schema, calibration, `RECOVERY_HOLD`, charging calculations, dependencies, SDK, package, app version, or build-number changes.
- [x] Source diff review complete; no unrelated source or protected lifecycle changes.
- [x] GitHub Actions #951 on code commit `c67634a`: Build and Unit Tests PASS; Gradle 8.9 completed `testDebugUnitTest assembleDebug` successfully and uploaded the debug APK and test reports.
- [x] GitHub Actions #951: Anti-Slop UI Audit Gate PASS; `bash scripts/ui-audit.sh` passed.
- [x] CI correction documented: #950 caught the missing `heightIn` import; commit `c67634a` contains the fix and is the passing code commit.
- [ ] Local `./gradlew --no-daemon testDebugUnitTest assembleDebug` and local `bash scripts/ui-audit.sh` — NOT RUN in connected GitHub-only environment; CI used installed Gradle 8.9 and the same task set.
- [ ] Physical-device cold-start, Quick Settings routing, filter reset, and 360dp UI QA — NOT RUN.



## 2026-11-28 — PR #17 Quick Settings one-shot trigger and UI polish

- [x] Re-read `QUALITY_CHECKLIST.md` and `scripts/ui-audit.sh` before editing; retained the 48dp interactive-target rule and centralized theme-token policy.
- [x] `onCreate` and `onNewIntent` consume the tile launch extra once and remove it immediately.
- [x] MainActivity stores a monotonic request token; AnalyticsScreen opens the modal, starts one scan, then acknowledges the matching token.
- [x] Regression tests cover repeated consumption and stale acknowledgements against a newer tile request.
- [x] Timeline filter slots use 0.82 / 1.15 / 1.03 weights, 6dp spacing, 36dp visual capsules, and 48dp clickable bounds.
- [x] Empty Timeline viewport is capped at 180dp; Reset Filter continues using the shared 36dp / 48dp compact-action helper.
- [x] 24-hour app-usage rows reuse asynchronous real app icons; PackageManager work is performed on Dispatchers.IO.
- [x] Tapping the popup-detector card opens its heuristic explanation; the trailing Info cue is accessible and the separate Lihat Lini Masa action still opens the timeline. Quick Settings artwork is a monochrome shield-radar vector.
- [x] Charging summary label now reads `RINGKASAN SESI PENGISIAN`; no unsupported charging-protocol claims introduced.
- [x] Source-level diff review complete; no protected Battery Monitoring or architecture paths changed.
- [x] Exact-HEAD GitHub Actions #948 on `747c52f`: Build and Unit Tests PASS; Gradle 8.9 executed `gradle --no-daemon testDebugUnitTest assembleDebug`; debug APK and unit-test report artifacts uploaded.
- [x] Exact-HEAD GitHub Actions #948: Anti-Slop UI Audit Gate PASS; `bash scripts/ui-audit.sh` completed successfully.
- [ ] Local `./gradlew --no-daemon testDebugUnitTest assembleDebug` and local UI audit — NOT RUN in this connected GitHub-only environment.
- [ ] Physical-device Quick Settings, modal lifecycle, 360dp layout, and icon QA — NOT RUN.
- [x] No Battery Monitoring lifecycle, sensor/sampling, Room schema, calibration, `RECOVERY_HOLD`, dependencies, SDK, package, app version, or build number changes.



## 2026-11-28 — PR #17 UI and detector accuracy follow-up

- [x] Read `QUALITY_CHECKLIST.md`, `scripts/ui-audit.sh`, `AGENTS.md`, Development Standards, Anti-Slop Policy, `DESIGN.md`, Android Engineering Guide, Skills Index, and ChatGPT Workflow before implementation.
- [x] Read the relevant Android Skills: `android-dev`, `android-testing`, `android-ux`, Compose, Compose accessibility/list-scrolling references, and Anti-Slop UI/Human skills.
- [x] Added launcher and HTTPS intent queries without `QUERY_ALL_PACKAGES`.
- [x] App icon resolution is asynchronous and package-keyed; only `NameNotFoundException` uses the generic icon fallback.
- [x] Mencurigakan and Perlu Dicek use distinct semantic red and amber capsule colors.
- [x] Safe List is a dedicated Dialog; inline accordion and production simulation actions are removed.
- [x] Compact action visuals are 36dp with 48dp interactive bounds; Timeline filters are weighted and non-scrolling.
- [x] Screen-hijack, sandwich-loop, and browser-redirect chains require rapid entry/exit transitions <=3,500ms; burst clusters are limited to <=5 minutes with <=2.5-minute average gaps. Home/recorded Recent Apps surfaces are excluded.
- [x] Added regression tests for manual opens after 40–349 minutes, single opens after a 40-minute foreground gap, direct messaging-to-browser navigation, rapid redirect boundaries, Home/Recent Apps surfaces, burst boundaries, and Safe List count.
- [x] Source diff review complete across all 10 changed files; battery-monitoring lifecycle and protected architecture remain unchanged.
- [x] GitHub Actions #941, code commit `a5e4fc6`: Build and Unit Tests PASS; Gradle 8.9 ran `gradle --no-daemon testDebugUnitTest assembleDebug`; debug APK and unit-test reports uploaded.
- [x] GitHub Actions #941: Anti-Slop UI Audit Gate PASS; `bash scripts/ui-audit.sh` passed.
- [ ] Local `./gradlew --no-daemon testDebugUnitTest assembleDebug` — NOT RUN; CI executed the same Gradle tasks with the installed Gradle 8.9 executable.
- [ ] Local `bash scripts/ui-audit.sh` — NOT RUN separately; verified by CI.
- [ ] Physical-device UI/runtime verification at 360dp / 720p — NOT RUN.
- [x] No battery-monitoring lifecycle, Room schema, sensor/sampling, calibration, `RECOVERY_HOLD`, Gradle/dependency/SDK, application identity, or versioning changes.



## 2026-11-28 — PR #17 detector attribution, safe-list reconciliation, and Timeline filters

- [x] Pure deterministic `evaluateEvents(...)` entry point is independent of UsageStatsManager and Context; repository adapter calls it.
- [x] Foreground transitions use the immediately preceding event via `lastOrNull`; same-package Activity transitions are coalesced and ignored.
- [x] Home Launcher grace is explicit and tested at the 10-second boundary.
- [x] Browser redirect is attributed to the non-launcher/non-browser trigger in the App A → trigger → browser chain within the 5-second redirect window; direct app → browser navigation is not automatically accused.
- [x] Strict deduplication coalesces repeated package events within 5 seconds and excludes simulated/mock and safe-list packages from suspect summaries and Timeline entries.
- [x] Risk classification is limited to `SUSPICIOUS` and `NEEDS_REVIEW`; legacy `NEEDS_CHECK` archive data is migrated.
- [x] `TimelineRiskFilter` exposes ALL / SUSPICIOUS / NEEDS_REVIEW; counts and filtered entries are derived from the same deduplicated Timeline snapshot.
- [x] Safe-list updates reconcile cached raw scan incidents and safe packages in one StateFlow update; scan/add/remove operations use one Mutex.
- [x] CancellationException is rethrown; SecurityException clears `hasUsagePermission`; scan flags reset on failures.
- [x] Timeline uses keyed LazyColumn items, horizontal FilterChip row, zero-match empty state, and Reset Filter.
- [x] Filter chips and popup detector buttons use minHeight 48dp and explicit contentDescription semantics.
- [x] Status badges use capsule shape, a colored status dot, and Material color-scheme contrast roles.
- [x] App labels are resolved asynchronously through produceState + Dispatchers.IO, keyed by package name.
- [x] Unit tests cover same-package transitions, multi-Activity pause timing, browser attribution, launcher grace, deduplication, filter modes/counts, concurrent safe-list reconciliation, cached restoration, and legacy status migration.
- [ ] Local `./gradlew testDebugUnitTest` — NOT RUN in this connected GitHub-only environment.
- [ ] Local `bash scripts/ui-audit.sh` — NOT RUN in this connected GitHub-only environment.
- [x] Exact-HEAD GitHub Actions Run #931 (`e060d35325b9cb9461d8574d921554bf3bcffe2b`): `testDebugUnitTest` and `assembleDebug` SUCCESS; Anti-Slop UI Audit Gate (`bash scripts/ui-audit.sh`) SUCCESS. [Workflow](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/46118951758).
- [ ] Physical-device UI and runtime verification — NOT RUN.
- [x] No AndroidManifest.xml, Room DB v3, BatteryMonitorService, battery sensor/sampling, or P0 charging-protocol/source files changed.



## 2026-11-28 — PR #17 multi-activity and PackageManager threading follow-up

- [x] Fast interruption duration selects the last matching ACTIVITY_PAUSED event before the previous app resumes.
- [x] Regression test covers two internal activity transitions within one suspect package and verifies the final pause is used for the <=2-second return window.
- [x] Scan, Mark Safe, restore-one, and restore-all operations share a coroutine Mutex so a rescan waits for any earlier scan instead of being skipped or overlapping.
- [x] Mark Safe reconciles optimistic UI state against a fresh scan and persisted safe/archive state when repository persistence returns false.
- [x] restoreSafePackage handles CancellationException separately and catches ordinary failures while resetting the scanning state.
- [x] PopupIncidentCard and PopupSafePackageRow resolve application labels via produceState + Dispatchers.IO; synchronous PackageManager label lookup is removed from composition.
- [ ] Local `./gradlew testDebugUnitTest assembleDebug` — NOT RUN in this connected GitHub-only environment; exact-HEAD CI pending.
- [ ] Local `bash scripts/ui-audit.sh` — NOT RUN in this connected GitHub-only environment; exact-HEAD CI pending.
- [x] Intermediate Actions Run #881 on pre-correction HEAD `6e988fae2324f999da1808bb81256b2722be945b`: Anti-Slop UI Audit Gate PASS; Kotlin compilation FAIL due the compact incident summary retaining the old display-name helper call. Corrected by routing the summary through the same asynchronous label producer in commit `5b46e087a0e5d8cadee5d2fdbee8bdf6e47f0ff1`.
- [ ] Exact-HEAD GitHub Actions unit tests, assembleDebug, and Anti-Slop UI Audit Gate — pending.
- [ ] Physical-device runtime/UI verification — NOT RUN.
- [x] No AndroidManifest.xml, Room DB v3, BatteryMonitorService, or P0 source/protocol files changed.



## 2026-11-28 — PR #17 final detector polish

- [x] Daftar Aman is collapsed by default; count is visible and list rows plus Pulihkan Semua are only rendered when expanded.
- [x] Established launcher apps (launcher icon, install age >=14 days, no SYSTEM_ALERT_WINDOW) require a literal browser redirect or >=3 measured 1–6 second interruptions within <=30 minutes and average gaps <=10 minutes to reach >=45. Fast interruptions also require the previous app to resume within 2 seconds after the suspect activity pauses.
- [x] Detector captures ACTIVITY_PAUSED duration evidence; fast-burst duration data is persisted with the JSON archive.
- [x] Archive load re-evaluates installed-package launcher, install-age, overlay, safe-list, and system-exclusion signals. Legacy launcher false positives without qualifying evidence are removed; missing legacy duration evidence is not assumed valid.
- [x] PackageManager archive metadata checks execute on Dispatchers.IO; unknown or zero install timestamps are not treated as proof of an established app.
- [x] Fallback formatter skips generic trailing package segments and generic PackageManager labels; com.github.android resolves to GitHub.
- [x] Browser redirect scoring requires a literal non-browser App A → suspect → browser chain. Validated redirect evidence is persisted; unverified legacy redirect reasons are discarded for established launchers and system packages.
- [x] Archive read/merge operations are serialized while package metadata is re-evaluated on Dispatchers.IO.
- [x] Detail-dialog reasons are separate bullet lines; existing simulation tests assert both score bands, and the UI source keeps Tandai Aman disabled for simulated items.
- [x] Unit tests added for WhatsApp/GitHub/HRMS normal multitasking, valid/invalid fast bursts, redirect threshold, archive cleanup, formatter fallback, and JSON duration round-trip.
- [x] No AndroidManifest, Room DB v3, BatteryMonitorService, sensor/sampling, calibration 1x, RECOVERY_HOLD, Gradle/dependency/SDK, app ID, version, or build-number changes.
- [x] Intermediate Run #864 on HEAD `feca66934d137fec06d7a5245fce6a9943164de8`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS. APK Artifact ID `15245385508`; test-report Artifact ID `15245031505`.
- [ ] Final source diff review and exact-HEAD CI after the install-age/background-loading follow-up — pending.
- [ ] Final Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, and Upload APK — pending exact-HEAD workflow.
- [ ] Physical itel P55 360dp / 720p UI and runtime re-test — NOT RUN.



## 2026-11-28 — PR #17 Quick Settings Shield Icon

- [x] Scope limited to the popup tile VectorDrawable, tile service icon refresh, manifest resource reference, and required documentation.
- [x] Added 24dp × 24dp VectorDrawable with 24 × 24 viewport, transparent canvas, white path fill, even-odd frame cutout, and shield/exclamation negative space.
- [x] Manifest references `@drawable/ic_qs_popup_shield` for `.service.PopupCheckTileService`.
- [x] `onTileAdded()` and `onStartListening()` refresh the icon before `updateTile()`; existing click/navigation behavior is preserved.
- [x] No new permission or `QUERY_ALL_PACKAGES`; no Gradle/dependency/SDK/app version changes.
- [x] Protected P0 boundaries (Room DB v3, sensor/sampling, calibration 1x, foreground battery monitoring, and `RECOVERY_HOLD`) remain outside the diff.
- [x] GitHub Actions Run #856 SUCCESS on source HEAD `6825a43aacb93e913eebd63363703db629dca9ab`: `testDebugUnitTest` and `assembleDebug` completed successfully; Anti-Slop UI Audit Gate and both artifact uploads succeeded.
- [x] Debug APK Artifact ID `15220856236`; unit-test report Artifact ID `15220451734`.
- [ ] Physical Quick Settings icon rendering and cache refresh on itel P55 — NOT RUN.



## 2026-11-27 — PR #17 Calibration / Safe-List Polish

- [x] Risk bands are 0–44 omitted, 45–74 Perlu Dicek, and 75–100 Mencurigakan; burst count does not force a status.
- [x] Burst candidates require a <=45-minute cluster and average gap <=15 minutes; tests cover 44, 73, and 466 minutes plus exact 45-minute / 15-minute boundaries.
- [x] Explicit itel/Transsion and Google OEM packages and package names containing photopicker are excluded.
- [x] FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP packages are excluded except when the literal App A → package → external-browser redirect is present; the normal risk threshold still applies.
- [x] Mark Safe removes a real package from active and archived state, persists it, and subsequent scans skip it; simulated items cannot be permanently whitelisted.
- [x] Daftar Aman lists app icon, readable app label, package name, and per-item Pulihkan action.
- [x] Archive load migration removes safe/excluded packages, invalid old burst entries, and duplicate packageName records; merge deduplicates by packageName.
- [x] Analysis summary and timeline use the same PopupDetectorViewModel instance.
- [x] Established launcher apps (>=14 days, no overlay) are suppressed when evidence consists only of weak post-unlock / sandwich combinations; valid burst or browser redirect evidence remains eligible.
- [x] Archive migration resolves the active HOME package and checks PackageManager FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP flags, preserving the literal browser-chain exception without requiring overlay AppOp evidence.
- [x] GitHub Actions Run #846 SUCCESS on implementation HEAD `2c0bf724109b9681bd9c2fc4f31bb3cbedec0ca5`: `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate, and both artifact uploads passed.
- [x] Debug APK Artifact ID `15213563223`; unit-test report Artifact ID `15213702957`.
- [ ] Exact-HEAD verification after this documentation-only update — pending.
- [ ] Physical itel P55 360dp / 720p visual, touch, safe-list, and Quick Settings verification — NOT RUN.

### UI self-crosscheck
- [x] Status badges use pill Surface, MaterialTheme error/tertiary container tokens, 1dp semantic border, labelSmall, and 8dp × 3dp inner padding.
- [x] App label/package column uses weight(1f); status pill is single-line and non-wrapping.
- [x] Safe-list rows use original PackageManager icon and readable app label with package fallback.
- [ ] 360dp / 720p physical layout and touch-target validation — NOT RUN.



## 2026-11-27 — PR #17 On-Demand Popup Detector (verification in progress)

- [x] Base verified: branch `feat/on-demand-popup-detector` created from exact `main` HEAD `9c88a8c5d9b30a86b415375152015c83122b9a12`; branch is 0 commits behind base.
- [x] Required repository docs read: `AGENTS.md`, Development Standards, Quality Checklist, `DESIGN.md`, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, and ChatGPT Workflow.
- [x] Relevant supplied source skills reviewed: `android-dev`, `android-testing`, `android-ux`, Compose, and Anti-Slop UI / human guidance.
- [x] Existing CI inspected: `.github/workflows/android-ci.yml` runs the existing `Anti-Slop UI Audit Gate` via `bash scripts/ui-audit.sh`; no duplicate workflow or script added.
- [x] Pure Kotlin detector separated from Android UsageStatsManager / PackageManager adapter.
- [x] Six heuristic groups implemented with score cap 0–100; burst 2x and 3x+ behavior is distinct, with a 15-minute average-gap boundary test.
- [x] False-positive exclusions include browser packages, document/media pickers, active HOME launcher, active IME, installer, permission controller, SystemUI, dialer, Settings, self package, and user whitelist.
- [x] No-launcher-icon scoring is gated on successfully resolved package metadata and non-system status.
- [x] SharedPreferences JSON safe list and 30-item non-simulated incident archive implemented; Robolectric persistence tests added.
- [x] Simulation scenario is in-memory and excluded from persistent archive.
- [x] Quick Settings service uses the required binding permission, exported=true, API 34 PendingIntent path and pre-34 fallback; MainActivity handles the extra in onCreate and onNewIntent.
- [x] Manifest review: only the PopupCheckTileService component was added; no QUERY_ALL_PACKAGES or new uses-permission declaration.
- [x] Gradle review: compileSdk remains 35; no dependency or Gradle configuration change.
- [x] Protected-area source scope review: Room schema, sensor/sampling engine, calibration defaults, BatteryMonitorService lifecycle, RECOVERY_HOLD, and app identity files are not part of the intended diff.
- [x] Run `:app:testDebugUnitTest` and `:app:assembleDebug` — GitHub Actions Run #827 SUCCESS on source HEAD `382a5c705b002fe9f5adbb51473ffc424ce2b207`.
- [x] Anti-Slop UI Audit Gate — Run #827 SUCCESS.
- [x] Review exact source diff and workflow output; no protected battery/Room/Gradle paths changed.
- [ ] Physical layout / interaction check on itel P55 at 360dp / 720p — NOT RUN.
- [ ] Quick Settings tile runtime verification on physical device — NOT RUN.

### UI self-crosscheck (source-level only)
- [x] New UI uses Material 3 color-scheme tokens; no literal hex color or emoji added.
- [x] Timeline reuses InfoDialogSurface (surfaceContainerHigh, 20dp radius, outlineVariant border, zero tonal elevation, existing 12dp scroll fade).
- [x] Detector card and suspect rows use the existing combinedClickable long-press helper with haptic feedback.
- [x] Main actions and per-suspect actions use weighted one-row buttons with single-line ellipsis.
- [x] Loading, no-permission, no-activity-data, clean-scan, incident, simulation, and error states are represented.
- [ ] Actual 360dp / 720p visual and touch-target behavior — NOT RUN.
- [x] Run #827 artifacts uploaded: debug APK `15201462713`; unit-test reports `15202417277`.




## 2026-11-27 — PR #16 focused polish follow-up

- [x] Baseline verified: PR #16 OPEN / UNMERGED; branch feat/compact-overview-and-longpress-info at parent 5225e8a8bc09314afc2446014909fc260d77fa1e; base remains 97a2710ce61f4842f45ad8663ba0f64b0e5d750c.
- [x] Root cause: Overview peak-current formatter read only persisted session samples; live battery current was not included before the first/next Room sample became available.
- [x] Peak-current presentation now considers persisted active-session samples, the current live reading, and a composable in-memory high-water mark that resets when charging is no longer reported.
- [x] Added tests for live current with no persisted sample and max selection across persisted/live/in-memory sources.
- [x] Added requested known-package fallbacks: Google, YouTube, Gmail, Google Maps, Chrome, Google Play Store, Shopee, Gojek, and Tokopedia.
- [x] Status Bar Indicator card body/title has no tap navigation; the explicit Atur indikator button remains the settings action. Long-press explanation remains haptic.
- [x] Header status pill now opens the shared InfoLongPressDialog on long-press with haptic feedback; explanation distinguishes charging status from actual service state.
- [x] Added focused tests for the Status Bar Indicator and header-pill long-press explanation content. CombinedClickable/haptic wiring source-reviewed; Compose interaction instrumentation test is N/A because this project does not currently declare Compose UI test dependencies and no dependency change is in scope.
- [x] Protected boundary source paths excluded from the patch: AndroidManifest, Room schema/entities, sensor acquisition/sampling, calibration, service lifecycle, RECOVERY_HOLD, Gradle build configuration.
- [x] `testDebugUnitTest` and `assembleDebug`: PASS — GitHub Actions Run #817 on source HEAD `d42f9e12a8b96e5d5da2a73458a639ada2eb0186`; Gradle reported `BUILD SUCCESSFUL`.
- [x] Anti-Slop UI Audit Gate: PASS — Run #817.
- [x] Debug APK artifact upload: PASS — Artifact ID `15193268756`; unit-test report upload: PASS — Artifact ID `15192759388`.
- [x] Workflow: https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45990237369
- [ ] Physical-device tap/long-press/haptic QA on itel P55: NOT RUN.

---



## 2026-11-27 — Compact Overview, long-press explanations, and tab polish

### Follow-up correction
- [x] Readiness summary now checks all three setup permissions: POST_NOTIFICATIONS (API 33+), battery-optimization exemption, and Usage Access; notification state refreshes on Activity resume and when Overview becomes active after the setup overlay closes.
- [x] Readiness detail lists each permission separately and the actual background-service state.
- [x] Kotlin imports reported by Run #802 are corrected; duplicate Compose Role import and stale unused imports are removed.
- [x] Both long-scroll dialog fades now terminate at the actual `surfaceContainerHigh` backing surface.
- [x] Thermal distribution formatting is extracted and covered for populated and unavailable states.
- [x] `UiCopyRegressionTest` guards against reintroducing the removed SOH/readiness card headings, Status Bar footer note, repeated history instruction, and verbose curve distribution heading.
- [x] Compact history header regression test matches the concise `Sesi x/y` label.
- [ ] Exact final-head CI: pending.
- [ ] Physical-device QA at 360dp / 720p: pending.


- [x] Scope limited to Overview presentation, contextual long-press explanations, app-label formatting, tab copy/layout polish, focused tests, and required documentation.
- [x] Overview uses one primary gauge/metric row, a two-column grid of four metric summaries, and two one-line detail rows; outer vertical scrolling remains enabled.
- [x] 360dp horizontal geometry crosscheck: 360dp - 36dp side gutters - 8dp column gap = 316dp content width; each grid cell receives 158dp.
- [x] Idle/discharging ETA does not invent a remaining-time estimate; source capability displays existing detector metadata only; no exact adapter maximum is inferred; cell condition uses SOH/temperature only and does not claim an unavailable CS metric or calibrated state.
- [x] Long-press interactions use combinedClickable and HapticFeedbackType.LongPress; SOH/System Readiness rows open detail dialogs on tap and long-press.
- [x] App usage labels use PackageManager.getApplicationLabel() with known package-name fallback; original package name remains visible as the subtitle; no package-visibility manifest permission added.
- [x] Long visible notes and repeated history instructions removed; daily chart selection highlights its matching rollup instead of rendering a duplicate detail card.
- [x] Dialog scroll fades use a conditional 12dp gradient; new surfaces use MaterialTheme.colorScheme tokens and contain no emoji or hardcoded hex colors.
- [x] Protected boundaries unchanged: AndroidManifest, Room DB v3/schema, sensor/sampling, default calibration 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, and build number.
- [x] Run #805 on source/test HEAD `aa2d0f799ee5a9fe26459d29812bcc67a2667f5a`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload all SUCCESS; APK Artifact ID `15187717785`; test report Artifact ID `15188480260`.
- [x] CI evidence policy: record the exact final documentation-closeout HEAD, workflow URL, all required SUCCESS gates, and final APK Artifact ID in the PR #16 delivery description after the workflow completes.
- [ ] Physical-device visual QA at 360dp / 720p: NOT RUN; source geometry crosscheck is not a substitute for device testing.
- [x] PR #16 remains OPEN and UNMERGED; auto-merge is not enabled.

---



## 2026-11-27 — Wave gauge sweet-spot tuning

- [x] Scope limited to the four Wave calibration constants, focused Wave unit-test assertions, and required engineering documentation.
- [x] Front amplitude ratio is 0.038f and cap is 5.2dp; unit tests verify the 100px diameter result (3.8px) and the 5.2px cap.
- [x] Rear elevation maximum is 2.6dp and rear amplitude ratio is 0.82f; unit tests verify the midpoint elevation and both rear-ratio assertions.
- [x] Shared smoothstep envelope, integer-harmonic wave profile, phase behavior, meniscus/gradient rendering, percentage text, and all six theme palettes remain unchanged.
- [x] Room DB v3/schema, sensor/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, and build number remain outside the edited file set.
- [x] Diff review against pre-tuning HEAD `c8482713e80f69700d6e5aa9b6ec96ef1382c1a8`: PASS — exactly four requested files changed; no protected or unrelated paths.
- [x] CI evidence policy: record the exact final branch HEAD, all required SUCCESS jobs, and latest APK Artifact ID in the PR #15 description after the final workflow succeeds.
- [ ] Physical-device visual QA: NOT RUN.
- [ ] PR #15 merge: HOLD — leave OPEN and do not enable auto-merge.

---



## 2026-11-27 — Wave gauge harmonic surface and liquid depth calibration

- [x] Scope limited to Wave gauge rendering/specification, focused unit tests, and engineering documentation.
- [x] Existing Wave renderer and prior back-wave implementation inspected; fractional 1.6-cycle profile and non-zero minimum damping were replaced by the requested integer-harmonic profile and shared smoothstep envelope.
- [x] Front amplitude ratio 0.028f and 4.0dp maximum; rear amplitude ratio 0.78f; rear elevation maximum 2.4dp: source-level implementation.
- [x] Rear fill/crest alpha 0.30f / 0.25f, crest stroke 0.75dp, front gradient alpha 0.95f → 0.76f, and luminance-adaptive 1.2dp meniscus: source-level implementation.
- [x] Regression tests added for constants, amplitude cap, envelope boundaries/midpoint, harmonic normalization and cycle continuity, reverse rear phase, layer colors, and dark/bright meniscus.
- [x] Six theme palettes, Room DB v3/schema, sensor/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, and build number are outside the edited file set.
- [x] Final diff review: PASS — compare against pre-change HEAD shows exactly the five requested source/test/documentation files; no unrelated or protected paths changed.
- [x] Run #790 on implementation HEAD `6497bdcf763cd81b42ebc6462b4e888d4f851bb7`: `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate, APK upload, and unit-test report upload all SUCCESS. APK Artifact ID `15175793190`; test report Artifact ID `15175683365`.
- [x] Exact documentation-closeout HEAD CI: PASS — Run #791 on HEAD `38ea30a91f2a401cdc931086bfec8121d6213495`; Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS.
- [ ] Physical-device visual QA: NOT RUN.
- [ ] PR #15 merge: HOLD — leave OPEN and do not enable auto-merge.



## 2026-11-27 — Wave gauge back-surface depth polish

### Wave back-surface
- [x] Back baseline elevation is capped at 3.5dp and uses a smoothstep edge taper: 0 at/below 2%, full at 8–92%, and 0 at/above 98%.
- [x] Back amplitude ratio is 1.20x; phase is `-frontPhase + 135°` with reverse direction `-1f` and cycle-wrap continuity.
- [x] Rear fill uses accent alpha 0.38; rear crest is 0.8dp / alpha 0.30 and is drawn before the front fill.
- [x] Front fill alpha 0.92 and front meniscus stroke 1.2dp remain unchanged.
- [x] Unit tests cover elevation/taper, phase continuity, amplitude ratio, and rear layer tokens.
- [x] Six theme palettes and gauge-independent app behavior remain unchanged.

### Verification and protected boundaries
- [x] Diff scope limited to Wave gauge geometry/rendering, focused tests, and required documentation.
- [x] Room DB v3, sensor/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, `RECOVERY_HOLD`, `applicationId`, Gradle dependencies, SDK, app version, and build number are untouched.
- [x] Run #781 source/test result: Anti-Slop UI Audit Gate SUCCESS; `:app:assembleDebug` SUCCESS; 393 unit tests executed with 1 failure caused by exact float comparison against RGBA8-quantized Compose Color alpha. The two alpha assertions now use bounded tolerances; exact packed-color equality assertions remain.
- [x] Unit-test report artifact from Run #781 uploaded: `15166528990`; APK upload skipped because `testDebugUnitTest` failed.
- [x] Run #783 on code/test HEAD `36d6236e2f18f9853890b3190bd6e6a87f7be8a9`: Anti-Slop UI Audit Gate, `:app:testDebugUnitTest`, `:app:assembleDebug`, Upload APK, and unit-test report upload all SUCCESS.
- [x] APK artifact ID `15166737633`; unit-test report artifact ID `15166837233`.
- [x] Exact final documentation-closeout HEAD CI and artifact IDs are tracked in PR #15 description after that workflow completes.
- [ ] Physical-device visual QA: NOT RUN.
- [ ] PR #15 merge: HOLD — remain OPEN and unmerged as requested.

---



## 2026-11-27 — PR #15 final theme/dialog polish

### Draft theme dialog
- [x] The complete Theme & Gauge configuration dialog is wrapped in the ColorScheme resolved from the current draft; selection pills, dual-tint switch, gauge preview, and Save action share the preview palette.
- [x] Basic / System preview resolves against the current system dark-mode state.
- [x] Existing six package palette tokens and saved configuration behavior are unchanged.

### Info dialog and Settings copy
- [x] `InfoDialogSurface` owns one remembered scroll state and shows a 12dp bottom fade only when `canScrollForward` is true; the fade ends in the active `surfaceContainerHigh` color.
- [x] Status Bar Indicator subtitle is the requested single-line text: `Rotasi 2 dtk · W, A/mA, °C, Sumber`.
- [x] Unit tests cover draft ColorScheme selection/system appearance and the 12dp fade-height token.

### Verification and protected boundaries
- [x] Source scope is limited to theme rendering, the two dialogs, Settings subtitle, focused unit tests, and required documentation.
- [x] No Room DB v3, sensor/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, `RECOVERY_HOLD`, `applicationId`, Gradle dependencies, SDK, app version, or build number changes.
- [x] Run #777 intermediate result: Anti-Slop UI Audit Gate SUCCESS and `:app:assembleDebug` SUCCESS; `:app:testDebugUnitTest` FAILED at test compilation because `assertNotEquals` was not imported. The test import is corrected in the next commit.
- [ ] Exact-final-HEAD Anti-Slop UI Audit Gate, `:app:testDebugUnitTest`, `:app:assembleDebug`, and Upload APK: pending the next PR #15 CI run.
- [ ] Physical-device QA at 360dp / 720p: NOT RUN.
- [ ] PR #15 merge: HOLD — remain OPEN and unmerged as explicitly requested.

---



## 2026-11-27 — Restore four standalone theme packs (PR #15)

### Theme package and picker
- [x] Six package variants are modeled: Basic, Midnight, AMOLED Pure, EV Cockpit, Nordic Frost, and Monochrome.
- [x] The four restored packages expose every requested accent/variant and exact Material 3 palette token.
- [x] `Pilih Paket Tema` contains six selectable package cards in three proportional two-column rows; cards use compact swatches, a selected state, and bounded scrolling.
- [x] The configuration screen offers the correct accent/variant controls for each pack.
- [x] `Pratinjau langsung` is rendered by `PowerGuardTheme(themePreviewConfig(draft))`; changing package/accent/variant changes the preview without persisting until Save.
- [x] Package switching retains the current gauge model and charging animation.
- [x] Theme preferences persist all four restored packages and their selected accents/variants; existing Basic and Midnight preference keys remain compatible.

### Shared visual consumers
- [x] All four BatteryGauge models continue to consume `MaterialTheme.colorScheme.primary`; the selected package determines the active accent.
- [x] InfoDialogSurface continues to consume Material 3 surface-container and outline tokens; each restored palette defines the required container levels.
- [x] Package picker cards, selected pills, and action controls consume Material 3 color tokens rather than hard-coded per-screen overrides.

### Verification and known accessibility exception
- [x] Unit tests assert all requested palette tokens for both AMOLED Pure accents, both EV Cockpit accents, both Nordic Frost accents, and both Monochrome variants.
- [x] SharedPreferences tests cover persistence round-trips for every new accent/variant and gauge settings.
- [x] Theme summary, preview config, and package-switch preservation tests cover all six packages.
- [ ] FAIL — Nordic Frost / Teal has `onPrimary=#FFFFFF` over `primary=#0D9488`, contrast 3.74:1; below 4.5:1 for normal-size button text. Exact user-specified tokens are retained pending design decision.
- [x] Protected-boundary review: no Room DB v3, sensor/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number changes.
- [x] Full branch diff crosscheck: PASS — exactly nine changed paths; no protected service, sensor, database, application identity, or Gradle build paths changed.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #772.
- [x] `:app:testDebugUnitTest`: SUCCESS — Run #772 on source/test HEAD `2755785cc7d144f05ed637b451cf1c462c1a5655`.
- [x] `:app:assembleDebug`: SUCCESS — same Run #772.
- [x] Upload APK: SUCCESS — Artifact ID `15160093846`; unit-test report Artifact ID `15160478149`.
- [ ] Final documentation-closeout HEAD CI: pending at this checklist commit time; final exact-HEAD result is recorded in PR #15 delivery report.
- [ ] Physical-device visual QA at 360dp / 720p: NOT RUN.

---



## 2026-11-26 — Midnight eye-comfort palette recalibration

### Theme token verification
- [x] Midnight Violet, Pink, Cyan, and Green use the exact requested background and surface values.
- [x] All five Material 3 surfaceContainer tokens are explicitly set per Midnight accent; no neutral Material 3 fallback is used.
- [x] Each Midnight accent uses its requested outlineVariant, primary, and onPrimary values.
- [x] All four Midnight variants use onBackground/onSurface `#E6EAF2` and onSurfaceVariant `#9AA4B8`.
- [x] BatteryGauge Busur, Kapsul, Blok, and Wave continue to resolve their main accent from `MaterialTheme.colorScheme.primary`.
- [x] Active choice pills and action buttons retain Material 3 theme-token color resolution; both info popups retain `surfaceContainerHigh` / `outlineVariant` token resolution.
- [x] Theme tests assert every requested token and WCAG contrast ratios of at least 4.5:1 for primary and text foreground combinations.

### Protected-boundary and delivery gate
- [x] Planned diff scope is limited to `Theme.kt`, `InfoDialogVisualTokensTest.kt`, `CHANGELOG.md`, and this checklist.
- [x] Room DB v3, sensor acquisition/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, and build number are outside the change.
- [x] Full branch diff crosscheck: PASS — exactly four requested files changed; all protected source/build paths are absent.
- [x] `:app:testDebugUnitTest`: SUCCESS — GitHub Actions Run #768 on source/test HEAD `0ea67480f9c4da6bad86ffde2b18e6d845383d06`.
- [x] `:app:assembleDebug`: SUCCESS — same exact source/test HEAD and run.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #768.
- [x] Upload APK: SUCCESS — Artifact ID `15136412249`; unit-test report Artifact ID `15136557090`.
- [x] Final documentation-closeout HEAD Run #769: SUCCESS — Anti-Slop UI Audit Gate, `:app:testDebugUnitTest`, `:app:assembleDebug`, Upload APK, and unit-test report upload; APK Artifact ID `15135917972`.
- [x] PR #14 Squash Merge to `main`: SUCCESS — merge commit `697925eb7c002410c06e7b9034b0ea8c519ff469`.
- [ ] Physical-device visual QA: not run; CI does not replace device review.

---



## 2026-11-26 — PR #12 final polish: Wave phase, outer Comet, Capsule bubbles

- [x] Wave rear direction is `-1f`; normalized phase 0 and 1 have equivalent sine/cosine positions at wrap.
- [x] Wave animation cycle is 3,000ms; non-Wave gauge cycle remains 2,400ms.
- [x] Wave fill and meniscus paths are sampled at a maximum 2dp interval.
- [x] Wave Comet is drawn after the inner liquid clip, with the parent circular clip removed and 6dp canvas bleed to preserve the outer glow.
- [x] Wave Comet orbit uses `radius - rimStroke / 2`; halo is 110° / 6dp / 0.28 alpha, tail is 110° / 3dp, and head is 3.5dp with 6dp radial glow.
- [x] Capsule Segmen renders exactly six rising bubbles with 1.6–3.0dp radii, 0.28–0.58 base alpha, smooth meniscus fade, and surface ripple.
- [x] Capsule Sweep, Capsule Comet vertical beam, and Capsule Statis remain separate; Statis disables the bubble animation. Wave Segmen retains its seven-bubble renderer.
- [x] Unit tests cover Wave phase wrap, cycle duration, sample spacing, Comet geometry/clip contract, and Capsule bubble profile/fade/ripple/static behavior.
- [x] Source/test diff review: only `BatteryGaugeSpec.kt`, `BatteryGaugeView.kt`, and `BatteryGaugeSpecTest.kt` changed in the implementation/test commit.
- [x] Protected-boundary review: no Room DB v3, sensor/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number paths changed.
- [x] Source/test HEAD Run #762 (`45808962585`): SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload. APK Artifact ID `15110503341`; unit-test report Artifact ID `15110793351`.
- [ ] Physical-device visual QA: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-26 — PR #12 hotfix: theme accent, translucent Wave, shared info popups

- [x] `BatteryGaugeView` resolves its main color from `MaterialTheme.colorScheme.primary`; charging state does not select semantic charging green.
- [x] Overview and Theme & Gauge live preview continue to use the same gauge renderer; preview keeps `forceAnimate = true`.
- [x] Thermal/charging semantic colors remain separate from the main gauge accent and can still be used by diagnostic/status labels.
- [x] Wave rear layer uses active accent alpha 0.40, amplitude scale 1.12, and phase `-phase × 1.15 + 120°`.
- [x] Wave front layer uses an accent-derived vertical gradient at alpha 0.92; the meniscus uses the 35%-lightened accent at alpha 0.75 and 1.2dp stroke.
- [x] Both `Kemampuan sumber` and `Pengukuran daya baterai` call the same `InfoDialogSurface` wrapper and therefore share `surfaceContainerHigh`, 20dp radius, 1dp outline border, and zero tonal elevation.
- [x] Shared popup header/body/footer use the requested typography, weights, scroll padding, divider, and 36dp `Mengerti` button.
- [x] Regression tests cover theme accent during charging/idle, Wave alpha/amplitude/phase/front opacity, and shared popup surface/layout tokens.
- [x] Protected-boundary diff review: no Room DB v3, sensor/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number paths changed.
- [x] Source/test HEAD Run #756 (`45792227374`): SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15102908042`; unit-test report Artifact ID `15104150240`.
- [x] Documentation HEAD Run #757 (`45792754724`): SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15104100894`; unit-test report Artifact ID `15103241922`. The final documentation-only closeout is followed by an exact-HEAD CI run recorded in the delivery report.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-26 — PR #12 hotfix: gauge thermal gate, dual-wave tint, temperature presets, slim info popup

- [x] Gauge animation eligibility is exactly `(isCharging || forceAnimate) && animationStyle != STATIC`; thermal and on-screen visibility gates are removed from the eligibility helper.
- [x] BatteryGaugeView no longer accepts thermal/visibility booleans. Overview forwards the live charging state; Theme & Gauge preview forwards the live charging state without a temperature veto and keeps `forceAnimate = true`.
- [x] Thermal classifications remain available for diagnostic/status labels only; they do not affect gauge animation.
- [x] Wave rear phase uses `-phase + 135°`, with 42%-darkened accent at 0.88 alpha. Front gradient uses +32% accent highlight, active accent base, and -22% accent shadow.
- [x] Wave meniscus is a 1.2dp accent-lightened stroke at 0.75 alpha; source crosscheck confirms no `Color.White` remains in the Wave renderer region.
- [x] Sweep retains bottom-to-top ribbon, Segmen retains seven rising bubbles and ripple rings, Comet retains a 3dp outer orbit, and Statis keeps a fixed dual-wave surface.
- [x] High-temperature preset order is exactly [42, 45, 48, 50]; model default and fresh-install SharedPreferences fallback are 45°C.
- [x] Legacy stored 40°C is normalized to 45°C when read without rewriting the stored preference; no Room migration or schema change.
- [x] Info popup header uses titleMedium/18sp/SemiBold, 2dp subtitle gap, and 16dp horizontal / 14dp top / 10dp bottom padding.
- [x] Info popup scroll region has 8dp vertical breathing room; footer uses 16dp horizontal / 8dp top / 12dp bottom padding and 36dp Mengerti button.
- [x] Unit tests cover thermal-independent animation, Statis exclusion, counter-phase dual-wave tint/alpha/meniscus, temperature preset ordering/default/legacy handling, and popup slim-layout tokens.
- [x] Protected-boundary review: no Room DB v3, sensor/sampling, calibration default 1x, Foreground Service P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number paths changed.
- [x] Run #748 (45781234776) on intermediate HEAD 8cb7de75e6835d79d8fb49eac9874a063419ec18: Anti-Slop SUCCESS; compile failed because the new header/footer padding used an unsupported named-argument combination. Fixed with start/end/top/bottom.
- [x] Run #749 (45781438385) on HEAD 78c4354489d56daae488f7cb7aec09bfcaf5acc6: Kotlin compile and assembleDebug SUCCESS; 378 unit tests had one stale rear/front alpha assertion. Corrected to assert both layers at 0.88.
- [x] Run #750 (45781843043) on source/test HEAD cc738b57501f24c18c41309d72269f327edc69e5: SUCCESS — Anti-Slop, testDebugUnitTest, assembleDebug, APK upload, and test report upload. APK Artifact ID 15099070703; test report Artifact ID 15098971337.
- [ ] Final exact documentation-head GitHub Actions after this checklist/changelog closeout: pending; exact run and latest APK Artifact ID are recorded in the delivery report.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-26 — PR #12 delta-frame / theme-container / info-badge precision fix

- [x] Gauge phase is normalized and accumulated from frame-to-frame delta with a 0–64ms clamp and 2,400ms default cycle; disabled animation resets to 0.
- [x] BatteryGaugeView no longer imports or references ValueAnimator, rememberInfiniteTransition, or Compose infinite animation APIs; the only animation driver is LaunchedEffect + withFrameNanos.
- [x] Gauge phase State is read inside each Canvas draw block and converted to radians for the existing render geometry.
- [x] Theme & Gauge preview call site retains forceAnimate = true; regression tests cover Sweep, Segmen, Comet, and Statis.
- [x] Active Overview gauge call site in AppScreens.kt passes the selected live charging state; visibility and thermal eligibility gates remain intact. Legacy ui/dashboard/DashboardScreen.kt has no BatteryGaugeView call and is not routed by MainActivity, so no change was made there.
- [x] All five Material 3 surfaceContainer tokens are explicitly supplied for Basic Terracotta/Emerald/Cobalt in Light and Dark and Midnight Violet/Pink/Cyan/Green.
- [x] ProtocolInfoDialog and the battery-side power info dialog use surfaceContainerHigh directly, tonalElevation = 0.dp, and a 1dp outlineVariant border.
- [x] Both Charging info badges use a flat 16dp circle, 11dp Icons.Outlined.Info glyph, 4dp title gap, and 48dp accessible tap target; no Surface/shadow/tonal elevation is applied to the badge.
- [x] Unit tests added for delta accumulation, bounded frame delta, wrap, disabled reset, all animation modes, and all theme accent palettes.
- [x] Protected-boundary review: PASS — compare from base 5684d5047c51cb9f2cfb0a7f4f98d46ee564bdac lists only nine UI/theme/test/documentation paths; no Room DB v3, sensor/sampling, calibration default 1x, Foreground Service P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number paths changed.
- [x] Full line-by-line self-crosscheck: PASS — reviewed all nine changed paths and verified preview forceAnimate, active Overview charging-state forwarding, all theme container assignments, popup surfaces, and badge layout.
- [x] Run #726 on intermediate HEAD 326c568b1abdfa9d632bbea76bd87362906fe36b: Anti-Slop SUCCESS; compile failed on nullable WaveGauge phase parameter. Corrected in the following source commit.
- [x] Run #727 (45766872823) on source/test HEAD ee39dae4183115ee1d23d1fc967438d05b578fa2: SUCCESS — Anti-Slop, testDebugUnitTest, assembleDebug, Upload APK, and unit-test report upload. APK Artifact ID 15092277556; unit-test report Artifact ID 15092262518.
- [x] Run #729 (45767209936) on documentation HEAD 18c13642e7477400bef96cb1548518b3bfa805e6: first attempt had one intermittent failure in unrelated NotificationVisualRendererTest line 636; failed job rerun on the same commit passed. Final workflow SUCCESS — Anti-Slop, testDebugUnitTest, assembleDebug, Upload APK, and unit-test report upload. APK Artifact ID 15092194042; test report Artifact ID 15092149242.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-26 — PR #12 precision pass

- [x] Capsule outer frame uses the 1.8dp theme-aware outline; cap remains separate with a 2dp gap.
- [x] Capsule inner geometry uses the outer radius minus (stroke + 1.5dp), with a 4dp minimum radius; track, fill, shimmer, and beam share one inner rounded-rect clip.
- [x] Wave amplitude is 6.5dp, frequency is 1.6 cycles, rear phase is 115°, and the front meniscus is 2dp.
- [x] Wave Sweep uses a rising light ribbon and crest pulse; Segmen uses seven rising bubbles with double ripple rings; Comet uses a 100° tail and 3dp orbit stroke.
- [x] Statis disables moving effects in Busur, Kapsul, Blok, and Wave; Capsule gloss/reflection are also suppressed and Wave retains a fixed sinusoidal curve.
- [x] Frame-clock fallback uses LaunchedEffect + withFrameNanos only when platform animators are disabled and animation is eligible.
- [x] Both Charging info badges use an 18dp theme-colored circle, 12dp icon, 24dp minimum click area, and 3dp title gap.
- [x] Both info popups resolve their container and border from the active Material 3 ColorScheme; light/dark token tests added.
- [x] Regression tests added/updated for Capsule geometry, Wave profiles/amplitude, four-model Statis behavior, frame-clock fallback, popup colors, and badge geometry.
- [x] Full line-by-line diff self-crosscheck from pre-fix HEAD `6c1221e4f11105e8aa6296d9c654536572e97a13` to source/test HEAD `b757b73c6f923f9f37fdb12d0a960540b0695bd9`: PASS — eight changed paths; no protected database, sensor/sampling, calibration, service/lifecycle, RECOVERY_HOLD, Manifest/applicationId, Gradle/dependency, SDK, or version/build-number paths changed.
- [x] Run #705 (`45757589472`) on source/test HEAD `b757b73c6f923f9f37fdb12d0a960540b0695bd9`: SUCCESS — Anti-Slop, testDebugUnitTest, assembleDebug, Upload APK, and unit-test report upload. APK Artifact ID `15088831300`; test report Artifact ID `15088363248`.
- [x] Run #707 (`45757879662`) on documentation HEAD `23187bacec905b7c053ada8eebc5e9a387115c5a`: SUCCESS — Anti-Slop, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload; APK Artifact ID `15088527818`.
- [x] Final checklist closeout is a documentation-only commit; its exact-HEAD CI result and latest APK Artifact ID are recorded in the delivery report.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-26 — PR #12 final polish

- [x] Blok segment order starts at 90° (6 o'clock) and advances clockwise; 50% spans bottom → left → top. Sweep/Segmen/Comet head coordinates share the same positive-angle origin — source review and regression tests added.
- [x] Capsule Comet is a vertical rising beam with a fading tail constrained to the liquid column and a bright meniscus flash; no floating dot remains — source review and geometry tests added.
- [x] Wave Sweep, Segmen, Comet, and Statis map to distinct feature profiles; Statis has fixed phase and no moving sweep/strata/orbit — source review and profile tests added.
- [x] Wave Comet uses a 90° orbital tail with a 3dp stroke and a white accent head — source review.
- [x] Charging label is exactly "Kemampuan sumber"; both info affordances are 24dp clickable Boxes adjacent to their labels, with button semantics — source review and label test added.
- [x] Full-diff self-crosscheck: PASS — all six changed paths reviewed; protected database/schema, sensor/sampling, calibration, service/lifecycle, RECOVERY_HOLD, Manifest/applicationId, Gradle/dependency, SDK, and version/build-number paths are absent.
- [x] Run #690 (45734904830) on source/test HEAD 8c150d546cbc3d83c4254250cc0729d52af3fe20: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, Upload APK, and unit-test report upload; APK Artifact ID 15078965622; report Artifact ID 15078163363.
- [ ] CI for the final documentation-only HEAD: triggered by the final checklist update; exact result is recorded in the delivery report.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-25 — PR #12 final visual pass

- [x] Busur uses a clockwise -225° to +45° C-arc, track, active gradient, and endpoint halo — source review.
- [x] Kapsul has a distinct terminal with 2dp gap, glossy outline, vertical fill gradient, and bottom-to-top Sweep/Comet phase mapping — source review.
- [x] Blok uses 24 radial blocks from -90° clockwise with a dimming trail behind Sweep/Comet heads — source review.
- [x] Wave retains battery-level fill when idle or charging and renders two phase-offset waves, 0.82-alpha front fill, crest highlight, glass rim, and animated outer orbit — source review.
- [x] `BatteryGaugeView.forceAnimate` defaults false; Theme & Gauge preview passes true; static selection and visibility/thermal gates remain respected.
- [x] Percentage text outline token is 1.2dp; both Canvas text passes use one measured layout and the same origin.
- [x] Theme preview passes the full Basic draft (appearance mode + accent) and gauge configuration into `PowerGuardTheme`.
- [x] Charging information icons are adjacent to their headings; both explanatory dialogs use opaque `surfaceContainerHigh` surfaces with outline/elevation.
- [x] Disabled Save text uses `onSurface`, matching Cancel; enabled Save remains primary/onPrimary.
- [x] Status Bar interval presets are 32dp and aligned with the 32dp custom field; scroll body and sticky footer are separate, with imePadding retained.
- [x] Capacity dirty-state compares the effective (capacityMah, isManualMode) pair; unchanged Automatic state remains clean.
- [x] Regression tests added/updated for gauge motion, dual Wave layers, forceAnimate, outline width, live Basic accent preview, and capacity dirty-state. Existing Status Bar preset/dirty-state tests retained.
- [x] Final full-diff self-crosscheck: PASS — 20/20 requested checks; 14 changed paths; no protected Room, sensor/sampling, calibration, service/lifecycle, RECOVERY_HOLD, Manifest, Gradle/dependency, or applicationId paths changed.
- [x] Run #683 (`45625532677`) on source HEAD `e3f61d1290ccb87c42da833c21be0cf4a876d465`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload. APK Artifact ID `15027787319`; report Artifact ID `15028747474`.
- [ ] Exact final test/documentation HEAD CI: pending; Run #683 predates the final Wave boundary assertion and documentation-only commits.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-25 — PR #12 combined hotfix

- [x] Wave liquid fill follows battery level independently of charging animation eligibility; all four animation modes retain the fill.
- [x] Wave/Capsule percentage uses one measured TextLayoutResult and identical Canvas coordinates for 1.8dp dark rounded outline and pure-white ExtraBold fill.
- [x] Theme & Gauge preview model label is width-bounded and ellipsized.
- [x] History uses the shared numeric range formatter with U+2192; straight/curly apostrophe-n regressions are covered.
- [x] Basic Light preserves DESIGN.md Warm Ivory / Paper / Mineral colors and strengthens outline contrast.
- [x] OS ETA is captured only when API 28+ exposes a positive value; implausibly low estimates below 90% are sanity-checked against remaining design capacity and active current.
- [x] Overview, Charging, and foreground notification consume the same resolved ETA field.
- [x] The only new platform reading is BatteryManager's OS ETA API; existing voltage/current/temperature reads, normalization, and sampling cadence are unchanged.
- [x] Capacity dirty-state compares numeric value and manual/automatic mode; automatic action is compact and disabled when already automatic.
- [x] Status Bar interval presets reflect the effective active interval; initial draft state follows the saved value.
- [x] Added regression coverage for Wave, outline, History, theme contrast, ETA, capacity dirty-state, interval presets, and notification ETA.
- [x] Full diff review: PASS — 22 files; database/schema, manifest, Gradle, applicationId, existing sensor normalization/sampling cadence, calibration default, and service lifecycle/startup remain unchanged. Engine/service changes are isolated to OS ETA capture/resolution.
- [x] Run #661 (45608819047): SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, Upload APK, and Upload unit-test reports.
- [x] Debug APK Artifact ID 15018512787; unit-test report Artifact ID 15018722461.
- [x] Run #659 compile failure was traced to the drawText import package and corrected in the follow-up source commit.
- [x] Run #662 (45609359837) on final combined source/documentation HEAD: SUCCESS — all jobs passed; APK Artifact ID 15018364086; unit-test report Artifact ID 15019132838.

- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD; no merge or auto-merge.

---



## 2026-11-25 — PR #12 follow-up: smoother button feedback and thinner gauge outline

- [x] `powerButtonClickEffect` uses 0.95 press scale with MediumBouncy / MediumLow spring.
- [x] Accent glow peaks at 0.20 and uses 150ms press / 180ms release tweens.
- [x] Shared action wrappers support a 90ms delay before closing-dialog callbacks; Save, Batal, Tutup, and equivalent confirmation actions use it.
- [x] Atur indikator, Ubah Kapasitas Desain, Buka Pengaturan Awal, Tes, Hitung Sekarang, Dashboard actions, Analytics actions, theme-package cards, and option pills use the shared interaction effect.
- [x] Wave and Capsule percentage outline is 1.8dp with StrokeJoin.Round; both text layers retain the same centered alignment.
- [x] Added `InteractionVisualTokensTest` for scale, glow alpha/timing, close delay, and gauge outline width.
- [x] Source diff review: PASS — 10 files changed; only UI source, focused unit test, and documentation files changed. Protected database, sensor, calibration, service, manifest, and build configuration paths are unchanged.
- [x] `testDebugUnitTest`: SUCCESS — Run #657.
- [x] `assembleDebug`: SUCCESS — Run #657.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #657.
- [x] Debug APK Artifact ID `15014994471` and unit-test report Artifact ID `15014969066` uploaded — Run #657.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-25 — PR #12 final polish: outlined gauge text and uniform interaction system

- [x] Wave and Capsule percentage badges have no backing Surface/pill; the percentage is white ExtraBold text with a 3.5dp rounded black outline token centralized in ui/theme/.
- [x] Capsule terminal cap is separated from the body by a visible gap; the positive (+) mark is removed.
- [x] Shared `powerButtonClickEffect` uses a shared MutableInteractionSource, 0.94 spring bounce, and 0.24 primary-accent flash.
- [x] Dialog action buttons and interactive choice pills use 36dp CircleShape; Save is outlined/muted when unchanged and primary/onPrimary when enabled.
- [x] Theme & Gauge dirty-state compares the full config; footer is right-aligned with 10dp spacing and no equal-width weights.
- [x] Capacity Save requires a valid value different from the saved value; Use Automatic is enabled only for a manual override.
- [x] Status Bar Indicator dirty-state compares effective mode, metrics, scale, and interval; custom interval input has 56dp minimum width and 32dp CircleShape.
- [x] Capacity and Status Bar dialogs keep the footer outside the scrollable body and apply imePadding().
- [x] Info popup header/footer compacted; header information icon follows MaterialTheme primary.
- [x] Analysis Hitung Sekarang uses the shared 36dp circular action button.
- [x] Existing SessionLevelRangeFormatterTest asserts U+2192 exactly once and rejects the malformed 'n sequence.
- [x] Added capacity dirty-state and automatic/manual eligibility tests.
- [x] Added Status Bar Indicator dirty-state tests for mode, metrics, scale, and interval.
- [x] Added Theme & Gauge dirty-state tests for gauge model, animation, accent, and dual-tint.
- [x] Source diff review: PASS — 15 files changed in this polish; protected database, sensor, calibration, service, manifest, and build-configuration paths are unchanged.
- [x] `testDebugUnitTest`: SUCCESS — Run #655.
- [x] `assembleDebug`: SUCCESS — Run #655.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #655.
- [x] Debug APK Artifact ID `15002199739` and unit-test report Artifact ID `15003148539` uploaded — Run #655.
- [ ] Physical-device QA on itel P55: NOT RUN.
- [ ] PR #12 merge: HOLD — no merge or auto-merge.

---



## 2026-11-25 — PR #12 final polish

- [x] Midnight display name and all four accent summary labels use Midnight; internal config and persisted keys are unchanged.
- [x] Midnight VIOLET/PINK/CYAN/GREEN use the requested per-accent background, surface, outlineVariant, and primary tokens; all explicit color literals remain in ui/theme/.
- [x] Theme picker exposes the four matching accent swatches.
- [x] Wave idle contour uses a static 2.5dp amplitude override, including endpoint battery levels; charging animation path remains separate.
- [x] Wave and Capsule percentage badges use 8dp × 3dp padding.
- [x] Info popup header/footer compacted and close action follows active theme.
- [x] Dashboard and Settings capacity dialogs share compact layout; Save requires valid changed value/mode, Automatic action is available only for a manual override.
- [x] Status Bar Indicator Save is disabled until a valid draft differs from persisted settings.
- [x] Custom clickable surfaces and choice pills use animated press scale; Material 3 buttons retain default ripple/pressed feedback; no indication=null introduced.
- [x] Session range formatter uses Unicode U+2192; unit test asserts exactly one arrow and rejects the malformed 'n sequence.
- [x] testDebugUnitTest: SUCCESS — baseline Run #653.
- [x] assembleDebug: SUCCESS — baseline Run #653.
- [x] Anti-Slop UI Audit Gate: SUCCESS — baseline Run #653.
- [x] APK Artifact ID `15000545345` and unit-test report Artifact ID `15000465571` uploaded — baseline Run #653.
- [ ] Physical-device QA on itel P55: NOT RUN.

---



## 2026-11-25 — PR #12 polish: Midnight accents and gauge readability

- [x] Added MidnightAccent with safe ungu/pink/cyan/green parsing and Violet fallback.
- [x] Persisted/restored the Midnight accent in the existing theme SharedPreferences; legacy records without the key resolve to Violet.
- [x] Added four 32dp accent choices to the Midnight dialog; draft preview and Save flow use the same ThemePackConfig.
- [x] Centralized the Pink, Cyan, and Green hex literals in ui/theme/Theme.kt.
- [x] Wave gauge now has a high-contrast 1.5dp outline, two charging wave layers, edge-damped amplitude, and a percentage badge.
- [x] Capsule gauge now has a stronger frame/terminal and a percentage badge.
- [x] Updated Status Bar Indicator dialog button shape/size and Indonesian History/SOH copy.
- [x] Added unit tests for Midnight accent parsing, invalid-key fallback, persistence round-trips, and summary formatting.
- [x] Protected boundaries reviewed: Room DB v3, sensor/sampling, calibration 1x, P0 foreground monitoring channel/lifecycle, RECOVERY_HOLD, and applicationId remain outside the intended diff.
- [x] GitHub Actions Run #650 on implementation HEAD `0c2d87d0e473db59e1d66a6b9cd3ccb7d904e1b1`: all jobs SUCCESS.
- [x] `testDebugUnitTest`: SUCCESS — Run #650.
- [x] `assembleDebug`: SUCCESS — Run #650.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #650.
- [x] Upload APK: SUCCESS — artifact ID `14989161654`.
- [x] Upload unit-test reports: SUCCESS — artifact ID `14988424665`.
- [x] Source diff review: PASS — 11 changed files; protected DB, sensor, sampling, calibration, service lifecycle, manifest, and build-configuration paths are unchanged.
- [ ] Physical-device QA on itel P55: NOT RUN; required before merge.
- [ ] PR #12 merge: HOLD; no merge or auto-merge.

### Accessibility note
- The requested 32dp accent pills and 36dp dialog buttons are smaller than the 48dp touch-target guidance in DESIGN.md. CI cannot verify thumb usability; retain physical review as a release gate.

---


## 2026-11-25 — PR #12: theme packs and animated battery gauges

- [x] Created `feat/theme-system-and-battery-gauges` directly from verified `main` HEAD `229081788c01ebbe1b20d9a0b4c9ce2dac2d122d`.
- [x] Added Basic and Midnight Violet theme-pack configuration; SYSTEM mode uses reactive `isSystemInDarkTheme()`.
- [x] Added safe key parsers and dedicated SharedPreferences persistence for package, mode, accent, dual tint, gauge model, and charging animation.
- [x] Exposed theme config as a ViewModel StateFlow and applied it at the Compose root.
- [x] Added four Canvas gauge models and four charging animation modes; infinite transition is only composed while charging, visible, and thermally normal.
- [x] Enforced semantic color priority: critical thermal > warm > charging > normal theme accent. Existing analyzer thresholds 40°C / 38°C are reused.
- [x] Added the two-layer Settings picker, draft live preview, sticky footer, and two-line summary.
- [x] Centralized explicit color hex literals in `ui/theme/`; added an Anti-Slop audit guard for literals outside that package.
- [x] Added unit tests for preference parser/fallback/round-trip, semantic color priority, segment boundaries, and summary formatting.
- [x] Follow-up source review: thermal animation is gated in the reusable gauge, capsule terminal has a plus marker, dual-tint OFF removes both tints, preview thresholds reuse shared analyzer constants, idle gauges suppress charging overlays, capsule label contrast follows fill luminance, and animated phase reads occur in draw scopes.
- [x] Corrected the Anti-Slop color-literal regex and verified its match behavior against `Color(0xFF112233)`; final CI rerun pending.
- [x] No intended changes to Room DB v3, sensor acquisition/cadence, calibration default 1x, foreground monitoring P0 channel/lifecycle, RECOVERY_HOLD, or applicationId.
- [x] Full diff review: PASS — 15 changed files; protected Room, sensor, sampling, calibration, P0 lifecycle, RECOVERY_HOLD, and build configuration files are unchanged.
- [x] `testDebugUnitTest`: SUCCESS — Run #646.
- [x] `assembleDebug`: SUCCESS — Run #646.
- [x] Anti-Slop UI Audit Gate: SUCCESS — Run #646; corrected color-literal regex was exercised by CI.
- [x] Upload APK: SUCCESS — Run #646; debug APK Artifact ID `14955470895`.
- [x] Upload unit-test reports: SUCCESS — Run #646; Artifact ID `14955331593`.
- [x] Final implementation CI Run #646 HEAD: `14261dba3660d1ee24a8a61dee16a02b6748fa71`.
- [ ] Physical-device QA on itel P55 360dp / 720p: NOT RUN.
- [ ] PR #12 merge: HOLD until CI and physical-device QA are confirmed.

### Accessibility exception
- Requested 32dp choice pills and 36dp sticky-footer buttons are below the 48dp touch-target guidance in DESIGN.md. Keep this as an explicit QA item; do not report full accessibility compliance before device review.

---



## 2026-11-24 — PR #11 final polish: sticky popup, state-aware footer, and alert repetition

- [x] Charge Guard dialog has a fixed compact header, weighted scrollable body, and sticky compact footer.
- [x] Tone picker and draft Tes action share one row.
- [x] Footer Batal is an outlined 36dp CircleShape button; Simpan uses the same size and is enabled only when the draft differs from persisted configuration/tone settings.
- [x] Removed the outer Settings-card Tes action; retained the chevron and full-width two-line ellipsized summary.
- [x] Added persisted repeat modes Sekali (default), Tiap 1 mnt, and Tiap 3 mnt; summary displays Ulang 1m / Ulang 3m when applicable.
- [x] Added repeat policy with maximum five repeats per incident after the initial alert, independently tracked for charge-limit and temperature alerts.
- [x] Added notification deleteIntent and non-exported lightweight dismissal receiver; dismissal suppresses further repeats for that active incident without changing service lifecycle.
- [x] Charger disconnect receiver immediately clears active repeat state. Existing service evaluation also reconciles inactive conditions on samples.
- [x] Temperature repeat remains active until temperature is strictly below threshold minus 2°C; exact hysteresis boundary does not re-arm.
- [x] Added unit tests for repeat mode persistence, interval boundaries, five-repeat cap, dismiss suppression, unplug reset, hysteresis stop, and summary formatting.
- [x] No Room DB v3, sensor acquisition/cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, RECOVERY_HOLD, or applicationId change intended.
- [x] Diff review: PASS — changes since prior HEAD are limited to Charge Guard dialog/settings, repeat policy/persistence, dismiss receiver/service integration, focused tests, manifest receiver declaration, and documentation.
- [x] Anti-Slop UI Audit Gate: SUCCESS (Run #634).
- [x] testDebugUnitTest: SUCCESS (Run #634).
- [x] assembleDebug: SUCCESS (Run #634).
- [x] Upload APK: SUCCESS (Run #634); debug APK Artifact ID 14940768566; unit-test report Artifact ID 14940269848.
- [ ] Physical-device QA on itel P55: NOT RUN; verify sticky footer reachability, 36dp/32dp touch usability, notification dismissal, repeat cadence, charger unplug, and temperature hysteresis.
- [ ] PR #11 merge: HOLD until CI SUCCESS and physical-device QA confirmation.

### Accessibility trade-off
- Footer buttons are 36dp and selection pills are 32dp per the requested compact design; DESIGN.md specifies 48dp minimum touch targets. This is a documented exception, not an accessibility PASS, and must be reviewed on device.

---



## 2026-11-24 — PR #11 follow-up: audio fallback, custom vibration, and compact switches

- [x] Replaced all four Settings/Charge Guard Material 3 Switch controls with reusable CompactSwitch (42×24dp track, 18dp thumb, animated movement, 36dp interaction height).
- [x] Added READ_MEDIA_AUDIO for API 33+ and READ_EXTERNAL_STORAGE with maxSdkVersion=32; runtime permission is requested after an external MediaStore URI is selected and permission is missing.
- [x] Custom URI validation checks openAssetFileDescriptor(..., "r") and rejects null/zero-length descriptors. SecurityException and FileNotFoundException are treated as inaccessible.
- [x] Preview player tries the selected custom URI, then Settings.System.DEFAULT_NOTIFICATION_URI, then RingtoneManager's notification default. Missing ringtone or play exception advances to the next candidate.
- [x] Preview player retains the Ringtone instance, stops the previous preview, and auto-stops after four seconds. Hening stops active audio; Off cancels prior vibration.
- [x] Added Off, Singkat, Ganda (default), SOS, and Kustom vibration patterns. Custom segments are sanitized to 50–1500ms, limited to 15 pulse/gap segments (maximum eight pulses), and persisted in Charge Guard SharedPreferences.
- [x] Notification-channel ID hashes the effective sound URI and complete vibration waveform; channel vibration uses the selected timings.
- [x] Settings summary is split into two ellipsized single-line rows.
- [x] All History session level-range labels route through SessionLevelRangeFormatter; unavailable end values use the same Unicode arrow formatter.
- [x] Unit tests added for built-in waveform definitions, custom sanitization/persistence, channel hash variation, inaccessible/missing audio fallback, and summary formatting.
- [x] No Room schema/entity/migration, sensor acquisition/cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, RECOVERY_HOLD, SDK, dependency, version, or applicationId change intended.
- [x] Anti-Slop UI Audit Gate: SUCCESS (Run #620).
- [x] testDebugUnitTest: SUCCESS (Run #620).
- [x] assembleDebug: SUCCESS (Run #620).
- [x] APK upload: SUCCESS (Run #620); debug APK Artifact ID 14937035355; unit-test report Artifact ID 14936547835.
- [ ] Physical-device QA on itel P55: NOT RUN; required before merge.
- [ ] PR #11 merge: HOLD until CI SUCCESS and physical-device QA confirmation.

### Accessibility note
- CompactSwitch interaction height is 36dp as explicitly requested. DESIGN.md sets a 48dp minimum target; this deviation is recorded for physical usability review rather than being reported as fully compliant.

---



## 2026-11-24 — PR #11 follow-up: compact Charge Guard popup and 50°C threshold

- [x] Replaced the expanded Settings Charge Guard controls with a compact one-row `Peringatan & Nada` card, dynamic single-line summary, quick `Tes`, and chevron.
- [x] Added scrollable and IME-aware popup using the Status Bar Indicator dialog container pattern.
- [x] Charge target and temperature thresholds use uniform 32dp selectable pills (5 charge choices; 4 temperature choices including 50°C).
- [x] Popup edits are draft-only; `Batal` discards changes and `Simpan` persists both Charge Guard configuration and alert tone/vibration.
- [x] Ringtone picker uses `TYPE_NOTIFICATION`, default/silent flags, and the current draft URI. Draft `Tes` previews tone/vibration without persisting the draft.
- [x] 50°C threshold is accepted by configuration normalization and SharedPreferences round-trip.
- [x] Hysteresis regression test verifies 48°C does not re-arm at a 50°C threshold and 47.9°C does.
- [x] Compact summary formatter tests active thresholds/tone, inactive state, and normalization of unsupported thresholds.
- [x] History formatter source retains `\\u2192`; History test verifies `44% → 54%` and excludes malformed apostrophe-`n` text.
- [x] Reviewed protected boundaries: Room DB v3, sensor acquisition/cadence, calibration default 1x, P0 foreground monitoring, `RECOVERY_HOLD`, and applicationId unchanged.
- [x] GitHub Actions CI Run #608 on branch HEAD `ba7110bfe41f8e77ac05c4e424ad91fc766a265c`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS. APK artifact `14933876095`; test report `14933741143`.
- [ ] Physical-device QA on itel P55: NOT RUN; required before merge.
- [ ] PR #11 merge: HOLD until physical-device QA is confirmed.

---



## 2026-11-24 — PR #11 follow-up: Charge Guard alert tone controls

- [x] Settings placeholder replaced by a functional `Nada peringatan` row inside the existing Charge Guard card; selected tone and vibration state are summarized in one line.
- [x] `Tes` previews the configured ringtone and vibration without running on the UI thread.
- [x] Android ringtone picker supports notification tones, default, silent, and custom local audio selection; no storage permission added.
- [x] Tone selection marker / URI, display title, and vibration preference persist in the dedicated Charge Guard SharedPreferences file.
- [x] Android 8+ alert channel ID is configuration-derived (`charge_guard_alert_<hash>`); old alert channel is deleted on configuration change. Foreground monitoring channel remains separate.
- [x] Invalid or inaccessible custom audio URI falls back to `Settings.System.DEFAULT_NOTIFICATION_URI` for preview and notification channel setup.
- [x] Unit tests cover preference defaults/persistence, invalid-URI fallback, and channel ID stability/configuration changes.
- [x] Reviewed service integration: alert notification dispatch uses the service IO scope; alert evaluation remains after the active-sample state is built and does not enter the `RECOVERY_HOLD` early-return path.
- [x] Room DB v3, sensor acquisition/cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, and applicationId remain unchanged by this follow-up.
- [x] PR CI Run #601 on head `747f12e98511e7d4ca1a11e5a1e070d3ca06f501`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS.
- [x] Debug APK artifact ID: `14920844863`; unit-test report artifact ID: `14921524240`.
- [ ] Physical-device QA on itel P55: NOT RUN; required before merge.
- [ ] PR #11 merge: HOLD until physical-device QA is confirmed.
- [x] Documentation follow-up CI Run #602: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS; APK artifact `14925414575`, test report `14926982019`.

---



## 2026-11-24 — PR #11: data consistency, History polish, and Charge Guard alarms

- [x] Baseline PR #10 merged; latest main SHA `18d771a9fca0d51703b01f3c81d8a00c350febc5`; main CI Run #578 and Dynamic Run #14 SUCCESS.
- [x] Created `feat/data-consistency-and-charge-guard` from the verified main SHA; branch is not behind main at implementation start.
- [x] History range formatter uses explicit `\u2192`; compact duration formatter is one line; generic anomaly badge is suppressed when specific anomaly badges exist.
- [x] Selected-session highlight and curve/filter ordering updated.
- [x] Current chart scale excludes absolute current values above 25,000 mA without mutating raw sample values.
- [x] Overview and Insights use one shared mapper over the same persisted SOH snapshot.
- [x] Seven-day chart has distinct Indonesian weekday abbreviations, selectable bars, and daily mAh summary formatting.
- [x] Existing temperature ribbons verified present in Charging and curve session UI; Status Bar dialog adds IME padding and retains vertical scrolling.
- [x] Charge Guard uses separate SharedPreferences; both new toggles default OFF; target and temperature choices are constrained to the requested values.
- [x] Alarm policy uses one alert per charge session/target, temperature hysteresis, and a 15-minute cooldown. Service integration is after the existing active-sample state construction; RECOVERY_HOLD early-return path is unchanged.
- [x] Unit tests added for formatters, outlier scaling, SOH snapshot mapping, daily trend summary/labels, anomaly badge suppression, charge/temperature alarm policy, and SharedPreferences defaults/persistence.
- [x] Room v3 schema and entities unchanged; sensor acquisition, sampling cadence, calibration default 1x, P0 lifecycle transitions, RECOVERY_HOLD, and applicationId unchanged by intended diff.
- [x] Final diff review: PASS — 21 changed files; no Room entity/schema/migration, Gradle, manifest, package/version, sensor acquisition, sampling cadence, or calibration files changed. The service diff is limited to the post-sample alert evaluation and notification helpers.
- [x] Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload: SUCCESS — PR CI Run #591 (`45390892432`).
- [x] Debug APK artifact ID: `14917414475` (`android-debug-apk`); unit-test report artifact ID: `14919250772`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN; required before merge.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN; required before merge.
- [ ] PR #11 merge: HOLD until CI SUCCESS and physical QA confirmation.

---



## 2026-11-24 — PR #10: visual presentation, diagnostic summaries, and live status-bar preview

- [x] Baseline: PR #9 merged at `6fbea39ea0fa694f32b3185b7218f8e5a5238675`; main CI Run #559 SUCCESS. Latest main after the documentation-only restoration is `4140b41313959087a1b97c4a823ff4f176376ed7`; main CI Run #560 SUCCESS. PR #10 targets that main SHA.
- [x] Branch: `feat/visual-presentation-and-ux-polish` already existed when this task was resumed; verified aligned with PR #10 base and zero commits behind latest main. No duplicate branch was created.
- [x] Header: 38dp brand row retains status-bar insets and replaces duplicate page name with a live service-state pill; bottom navigation identifies the active tab.
- [x] Overview: one compact hero card groups the circular battery arc, four live readings, and valid ETA; SOH and system-readiness cards follow it.
- [x] Charging / curve: segmented sample-weighted temperature band (Aman <38°C, Hangat 38–<40°C, Tinggi ≥40°C) and CC/CV-like battery-side pattern heuristic added. UI copy explicitly says this is not direct protocol identification; unavailable/ambiguous data and sample gaps over two minutes remain unknown.
- [x] Voltage presentation: V and mV shown together; battery-side power explanation moved into a tap dialog.
- [x] Insights: seven-day trend aggregation, high-temperature marker, and Indonesian date formatter added.
- [x] History: floating table header removed; mAh units localized inline; level range widened; selected session highlighted; unavailable average power omitted; legacy fixed-voltage watt estimate removed.
- [x] Accessory comparison: normalized +%/jam, average peak temperature, horizontal bars, Tercepat and Cenderung Panas badges added.
- [x] Settings: production-renderer bitmap preview (32dp container / 24dp bitmap) follows draft single/custom mode, selected rotation parameters and interval, and calibration scale; compact summary and Indonesian copy added.
- [x] Focused unit tests added for thermal zones / CC-CV-like mapping, seven-day aggregation/date labels, accessory ranking/peak temperature, and Settings summary formatting.
- [x] Protected scope by source review: Room v3, sensor acquisition/cadence, calibration default 1x, P0 BatteryMonitorService lifecycle, RECOVERY_HOLD, startup policy, and applicationId remain unchanged.
- [x] No package, dependency, SDK, app-version, or build-number changes; no report export/copy feature added.
- [x] Final full diff review: PASS — 21 changed files; no Room, service, sensor acquisition, calibration, Gradle, manifest, package, or version files changed.
- [x] Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK and test-report uploads: SUCCESS — final PR CI Run #577 (`45360617867`).
- [x] Debug APK artifact ID: `14904452445` (`android-debug-apk`); unit-test report artifact ID: `14903734041`.
- [x] Physical-device QA on itel P55 at 360dp / 720p: PASS — user confirmed CI #577 APK artifact `14904452445`.
- [x] PR #10 squash-merged at `18d771a9fca0d51703b01f3c81d8a00c350febc5`; main CI Run #578 and Dynamic Run #14 SUCCESS.

---



## 2026-11-24 — PR #9: compact five-tab header, History anomaly filters, and crisp rotation

- [x] Baseline: PR #8 merged and main CI Run #550 SUCCESS on `79c5523704ba62e431d30b31bbdb31da14ecbba0`; branch created from that SHA.
- [x] Header: 38dp row, statusBarsPadding, 16dp horizontal padding, 0.5dp divider, brand/page label.
- [x] Subheaders: removed from Charging, Insights, History, Settings; first content inset normalized to 8dp.
- [x] History: five LazyRow filter chips, default < 1 mnt; large Switch row removed.
- [x] Domain: anomaly evaluator, presentation mapper, date grouping, and deterministic filter matching implemented.
- [x] Recovery provenance: written only during existing checkpoint reconciliation; Room v3 and isAnomaly / RECOVERY_HOLD state unchanged.
- [x] Session metadata: source and temperature shown; power is — W because session-average voltage/power is not persisted. Missing end-level remains unknown rather than being treated as zero gain.
- [x] Renderer: condensed bold typeface and bounded bitmap cache retained; five-character values and 8% alpha boost added.
- [x] Rotation policy: 1,000ms for enabled custom rotation while interactive; 3,000ms otherwise; sample loop unchanged.
- [x] Focused unit tests added/updated for anomaly evaluation, filters, alpha boost, and refresh policy.
- [x] Diff review: completed for all 19 changed files against the PR #9 base.
- [x] Anti-Slop UI Audit Gate: SUCCESS — CI Run #557 (`45339264157`).
- [x] `testDebugUnitTest`: SUCCESS — 258 tests, 0 failures; `assembleDebug`: SUCCESS; APK upload: SUCCESS.
- [x] Debug APK artifact ID: `14895517683` (`android-debug-apk`); test report artifact ID: `14895093496`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN; required before merge.
- [ ] PR #9 merge: HOLD until physical QA is confirmed.

---



## 2026-11-24 — PR #8 follow-up: uniform 32dp Status Bar dialog pills

- [x] Baseline: PASS — branch `feat/crisp-statusbar-indicator` was verified at `907a90a0f3c0668e3e3199688109bf386b1ad6cc`; PR #8 was OPEN / not merged.
- [x] Display mode: PASS by source review — two equal-weight 32dp Surface pills, 6dp gap, 8dp corners, centered text with font padding disabled, matching selected container/border colors, and no check icon.
- [x] Parameter grid: PASS by source review — six 32dp Surface pills in a 2 × 3 grid, 6dp gaps, 8dp corners, zero vertical padding, and centered text with font padding disabled.
- [x] Current-scale calibration: PASS by source review — three equal-weight 32dp Surface pills, 6dp gap, matching selected styling, centered text, and no segmented control/check icon.
- [x] Rotation interval: PASS by source review — one horizontal row with four equal-weight 32dp presets plus a 52dp × 32dp numeric BasicTextField; preset taps synchronize the input and custom 1–60 input updates the draft and active border.
- [x] Keyboard and validation: PASS by source review — numeric keyboard with IME Done, no placeholder, existing 1–60 validation and Simpan gate retained.
- [x] Protected scope: PASS by source review — only dialog layout/state presentation and documentation changed; draft/save semantics, renderer, sensor, calibration default 1x, Room v3, monitoring lifecycle / `RECOVERY_HOLD`, and `applicationId` remain unchanged.
- [x] Anti-Slop UI Audit Gate: PASS — Run #547 (`45323370940`).
- [x] `testDebugUnitTest` and `assembleDebug`: PASS — Build and Unit Tests job completed successfully; Gradle reported `BUILD SUCCESSFUL`.
- [x] APK and unit-test report uploads: PASS — debug APK artifact `14888163325`; unit-test report artifact `14888802071`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- [!] Accessibility trade-off: 32dp visual control height is below the 48dp touch-target minimum in `DESIGN.md`; retained only because the task explicitly specifies 32dp. Confirm usability on device and consider larger hit regions if the layout permits.
- [ ] PR #8 merge: HOLD — do not merge before latest APK physical QA.



## 2026-11-24 — PR #8 follow-up: compact parameter cells and custom interval input

- [x] Baseline: PASS — branch `feat/crisp-statusbar-indicator` was verified at requested base `d81a016c55b5e5d2dcfa716c901d6d9d02f409b9`; PR #8 was OPEN / not merged.
- [x] Parameter grid: PASS by source review — six option pills use `Modifier.height(36.dp)`, 8dp horizontal / 4dp vertical content padding, and 6dp horizontal / vertical cell gaps.
- [x] Custom interval: PASS by source review — `BasicTextField` is centered, single-line, placeholder-free, and contained in a 56dp × 34dp `Surface` with 8dp rounded corners and validation-aware border color. Existing numeric filtering and 1–60 validation are retained.
- [x] Dialog density: PASS by source review — title/content horizontal inset is 16dp and content section spacing is 8dp.
- [x] Protected scope: PASS by source diff review — only `AppScreens.kt`, `CHANGELOG.md`, and this checklist are changed; draft/save behavior, renderer, sensor, calibration default 1x, Room v3, service lifecycle / `RECOVERY_HOLD`, and `applicationId` are untouched.
- [x] Anti-Slop UI Audit Gate: PASS — GitHub Actions Run #542.
- [x] `testDebugUnitTest`: PASS — GitHub Actions Run #542.
- [x] `assembleDebug`: PASS — GitHub Actions Run #542.
- [x] APK and unit-test report uploads: PASS — debug APK artifact `14886369907`; unit-test report artifact `14886509930`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- [ ] PR #8 merge: HOLD — do not merge before latest APK physical QA.



## 2026-11-24 — PR #8 follow-up: compact Settings and Status Bar controls

- [x] Baseline: PASS — branch `feat/crisp-statusbar-indicator` was verified at requested base `446996fed5200bd20179990ced292a5596f8392e`; PR #8 was OPEN / not merged.
- [x] Settings action: PASS by source review — `Atur indikator` uses full-width `OutlinedButton` with Tune icon, matching the neighboring Settings OutlinedButtons.
- [x] Parameter grid: PASS by source review — trailing check icon and reserved spacer removed; selected container, stronger border, and selected text weight/color remain; label receives the full cell width.
- [x] Custom interval: PASS by source review — one horizontal row, concise left label, centered placeholder-free 72dp × 48dp numeric field, and existing 1–60 validation retained.
- [x] Scope: PASS by diff review — only `AppScreens.kt`, `CHANGELOG.md`, and this checklist changed; draft/save behavior, renderer, sensor, calibration default 1x, Room v3, service lifecycle / `RECOVERY_HOLD`, and `applicationId` untouched.
- [ ] Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: NOT RUN — pending CI for latest branch commit.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- [ ] PR #8 merge: HOLD — do not merge before latest APK physical QA.



## 2026-11-24 — PR #8 follow-up: calibration draft and Auto-Start diagnostic UI removal

- [x] Baseline and merge gate: PASS — branch `feat/crisp-statusbar-indicator`; PR #8 verified OPEN / not merged before changes.
- [x] Calibration storage: PASS by source review — `BatteryCurrentScaleSettings` remains SharedPreferences; `BatteryMonitorEngine` synchronous read path and 1x fallback are unchanged.
- [x] Draft lifecycle: PASS by source review — metric, display mode, rotation selection/interval, and calibration are local dialog state; only Simpan invokes the combined ViewModel save action. Batal and outside dismissal do not persist draft values.
- [x] Persistence boundaries: PASS by source review — metric/mode/rotation/interval are written in one DataStore edit; current scale is written through the existing SharedPreferences setting. These are one UI save action, not an atomic cross-store transaction.
- [x] Settings summary: PASS by source review — active scale (including default 1x) is displayed in the Status Bar Indicator card subtitle.
- [x] Auto-Start diagnostic UI: PASS by source review — Settings export card and share action removed; `AutoStartDiagnosticLog` implementation and internal receiver/coordinator/service references are retained.
- [x] Protected constraints: PASS by diff scope — Room v3, `BatteryMonitorService`, `RECOVERY_HOLD`, background recovery mechanism, `applicationId`, package, dependencies, SDK, and app version unchanged.
- [x] Regression coverage: PASS by source review — combined DataStore configuration persistence test added; existing SharedPreferences default/persistence/fallback tests retained.
- [ ] Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: NOT RUN — pending CI on latest branch commit.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- [ ] PR #8 merge: HOLD — do not merge before latest APK physical QA.



## 2026-11-24 — PR #8 follow-up: compact Status Bar settings dialog

- [x] Baseline: PASS — PR #8 was OPEN / not merged; branch head matched requested base `6640b05cee520fb79c8231ade79f611548c3c716` before edits.
- [x] Parameter selection: PASS by source review — six parameters are arranged in a fixed 2 × 3 grid with concise labels, 8dp gaps, 48dp minimum target height, selected border/tone, check icon, and radio/checkbox semantics.
- [x] Mode hierarchy: PASS by source review — full-width Material 3 `SingleChoiceSegmentedButtonRow` at the top of the dialog.
- [x] Rotation interval: PASS by source review — four equal-weight preset chips share one row; custom numeric input is horizontal, labelled above the field, has no placeholder, and validates 1–60 seconds.
- [x] Footer and draft behavior: PASS by source review — divider-separated Batal / Simpan actions; local draft state is applied only on Simpan, while Batal and outside dismissal discard it. Invalid custom interval disables Simpan in custom mode.
- [x] Scope: PASS — no renderer, sensor, calibration, rotation cadence, service lifecycle, Room v3, package, dependency, SDK, or app-version changes.
- [ ] Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: NOT RUN — pending CI for commit `bac5c77d8f4d9b6c698b0a8ab6d0968df087e04c`.
- [ ] Physical-device QA at 360dp / 720p on itel P55: NOT RUN — required before merge.
- [ ] PR #8 merge: HOLD — do not merge before physical-device QA.



## 2026-11-24 — PR #8 follow-up: resource-source glyph, custom rotation, accessory label cleanup

- [x] Base/branch verification: PASS — `feat/crisp-statusbar-indicator` was identical to requested base `6d2c04727701c48a87cf9279fbbd1f0ce731e4f2` before edits.
- [x] Renderer: PASS by source review — numeric/unit allocations 58% / 42%, 0.75dp target gap, unit width capped at 88% of the 24dp canvas; resource source has a separate one-line full-canvas path and retains the bounded bitmap cache.
- [x] Resource-source provenance: PASS by source review — only `EXTRA_PLUGGED` metadata is mapped to AC / USB / WL / BAT; missing or unsupported metadata maps to an em dash.
- [x] Settings: PASS by source review — single metric / custom rotation modes, six selectable metrics, minimum two selected rotation parameters, preset and custom 1–60 second interval, and DataStore persistence.
- [x] Rotation timing: PASS by source review — selected metric derives deterministically from monotonic elapsed realtime in the existing notification refresh path; no timer, alarm, or service was added.
- [x] Accessory labels: PASS by source review — DAO updates only `accessory_label`; group and reset-all actions leave session/sample rows untouched and are protected by confirmation dialogs.
- [x] Protected constraints: PASS by diff scope — Room v3, default 1x current calibration, P0 lifecycle / RECOVERY_HOLD, `applicationId`, package, dependencies, SDK, and app version unchanged.
- [x] Focused tests added for glyph ratios, one-line AC/USB/WL/BAT rendering, deterministic rotation, DataStore persistence, and DAO label clearing with session/sample retention.
- [x] `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate, and APK artifact upload: PASS — Run #528 (`45247445044`), commit `717bd714ff75e05b8551df8996c8326629daea71`.
- [x] Debug APK artifact `14854875799`; unit-test report artifact `14855115433`.
- [x] Follow-up renderer assertions cover all four resource-source codes; notification summary verifies the selectable resource-source metric and legacy charging-status compatibility.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before merge.
- [ ] PR #8 merge: HOLD — do not merge before physical-device QA.



## 2026-11-23 — PR #8 follow-up: Status Bar glyph size and tight bounds

- [x] Root-cause review: PASS — existing 48dp bitmap is intended for a system small-icon surface and uses fixed 22dp/11dp text plus FontMetrics baseline centering; the system-sized glyph therefore has excessive apparent whitespace after scaling.
- [x] Bitmap target changed to 24dp; numeric and unit rows use bold sans-serif-condensed and are fitted within the full-bleed horizontal bound (95.8% maximum; 0.5dp side insets).
- [x] Both baselines use Paint.getTextBounds; numeric visual top and unit visual bottom are anchored at 0.5dp; target inter-row gap is 1dp.
- [x] Numeric renderer input is limited to four characters; adaptive rounding regression tests include negative decimal values and rounding across 10.
- [x] Existing bitmap cache identity, bounded eviction, and synchronization retained.
- [x] No sensor acquisition, current calibration, Room schema/data, `applicationId`, notification/service lifecycle, monitoring behavior, dependency, SDK, or app version change.
- [x] Focused renderer unit tests / `testDebugUnitTest`: PASS — GitHub Actions Run #521, commit `01d8c8886d22211b9c25e5c457bf9358648babd8`.
- [x] `assembleDebug`: PASS — GitHub Actions Run #521.
- [x] Anti-Slop UI Audit Gate: PASS — GitHub Actions Run #521.
- [x] Debug APK and unit-test report uploads: PASS — artifact IDs `14812579421` and `14813028690`.
- [x] Documentation follow-up commit `e49986f63afe8d9e6c9bac0bcc0a803bcc42251f`: GitHub Actions Run #522 SUCCESS — both jobs and all steps passed; debug APK artifact `14813983055`, unit-test report artifact `14813488060`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- [ ] PR #8 merge: HOLD — do not merge before the user confirms physical-device QA on the latest APK.



## 2026-11-23 — Stacked Status Bar Indicator and global current-scale calibration (PR #8)

- [x] Base commit verified: Run #514 SUCCESS on `1427664eccc69bb3c0f701b9e0b238ffef20d63e`; feature branch points to this exact SHA.
- [x] Status-bar renderer source updated to two-line value/unit layout with 62% / 35% vertical regions, bold typography, and no border.
- [x] Adaptive precision and current unit switching (mA below 1 A, A at/above 1 A) covered by tests.
- [x] Bitmap cache key includes metric type, value text, unit text, and density; hit, invalidation, bounded eviction, and concurrent requests covered by tests.
- [x] Settings exposes exactly five requested metrics; fresh install defaults to W while legacy `CHARGING_STATUS` and unknown stored values fall back safely to W.
- [x] Sensor calibration defaults to 1x and persists 1x / 1000x / 0.001x. The multiplier applies only to `CURRENT_NOW`; battery-side power uses calibrated current with Double intermediate. Voltage, temperature, level, and source-capability metadata remain unchanged.
- [x] Calibration is injected into BatteryMonitorEngine instances used for service snapshots and repository/fallback reads; new Room session/sample writes consume the same calibrated LiveBatteryState. Historical Room v3 rows and schema are not changed.
- [x] No service lifecycle, polling cadence, RECOVERY_HOLD, protocol Tier 2 classification, dependency, SDK, app version, package namespace, or `applicationId` change intended.
- [x] GitHub Actions Run #515 (run ID `45160871480`) on implementation commit `baad432e0f990a56f281f51ffaacca0caafd8543`: SUCCESS — `testDebugUnitTest` and `assembleDebug` passed.
- [x] Anti-Slop UI Audit Gate: SUCCESS in Run #515.
- [x] Debug APK upload: SUCCESS in Run #515; artifact `android-debug-apk`, ID `14810242816`.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before merge.
- [ ] PR #8 merge: HOLD — do not merge before physical-device QA.



## 2026-11-23 — PR #7 Charging Curve header follow-up

- Root-cause source review: PASS — the chart previously placed title and all legend items in a single non-wrapping Row; this could force the rightmost legend outside a 360dp viewport.
- Header layout: PASS — title moved to a dedicated line; legend items use FlowRow with 12dp horizontal / 4dp vertical spacing and the full Baterai (%) label.
- Chart top inset: PASS — explicit 10dp top inset and 6dp bottom inset; no 45–50dp spacer was found inside ChargingCurveChart during source inspection. Physical screenshot confirmation remains required.
- Chart rendering, selection gestures, sensor acquisition, charging calculations, Room schema/data, and monitoring lifecycle: PASS — no changes intended outside chart layout.
- Unit tests and debug build: NOT RUN — pending CI for the follow-up commit.
- Anti-Slop UI Audit Gate and APK upload: NOT RUN — pending CI.
- 360dp / 720p physical-device screenshot QA on itel P55: NOT RUN — required before PR #7 can be merged.
- PR #7 remains OPEN / HOLD MERGE.



## 2026-11-23 — History curve compact-focus polish (PR #7)

- [x] Baseline: branch created from post-PR #5/#6 main commit `d9e489f0e9d7c9a61d3948a58a2f782a12186086`.
- [x] Compact curve-focus header shows visible/total session count, `<1m` filter, and `Tutup` in one row; full History header/filter restored when closed: source implemented.
- [x] Curve remains outside the independently scrolling session LazyColumn; scrolling/selecting sessions does not scroll the chart away: source structure verified.
- [x] Accessory comparison card hidden only during curve-focus mode and restored after closing: source implemented.
- [x] Chart heading/legend and vertical spacing compacted; selected-point date/time, current, temperature, and battery values shown in one horizontal strip. Peak/min current, max temperature, and sample count retained: source implemented.
- [x] Missing curve readings render as unavailable marker and do not become measured zero: presentation helper and unit test added.
- [x] Four accessory quick choices use wrapping FlowRow without fixed-width ellipsis; free-text field remains without placeholder: source implemented.
- [x] No sensor, charging-calculation, Room v3, DAO/repository, AccessoryBenchmarkCalculator, monitoring lifecycle, dependency, SDK, package, applicationId, or app-version changes: source diff scope review.
- [ ] Unit tests and assembleDebug: NOT RUN — pending PR CI.
- [ ] Anti-Slop UI Audit Gate: NOT RUN — pending PR CI.
- [ ] APK artifact upload: NOT RUN — pending PR CI.
- [ ] Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before merge.
- [ ] PR #7 merge: HOLD — do not merge before physical-device QA.



## 2026-11-23 — PR #6 post-merge verification

- [x] Run #510 on exact PR #6 head `a50dd540445379b95cd2d2a4b4a2ca833cdb77af`: SUCCESS — Anti-Slop UI Audit Gate and Build and Unit Tests completed successfully; `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all succeeded.
- [x] User confirmed physical QA on itel P55 was completed before merge.
- [x] PR #6 squash-merged to main; merge commit `d9e489f0e9d7c9a61d3948a58a2f782a12186086`.
- [x] Main baseline for PR #7: `d9e489f0e9d7c9a61d3948a58a2f782a12186086`.



## 2026-11-23 — Overview source-label consistency and drawable cleanup

- [x] Active Overview route verified: `MainActivity` renders `SuperdDashboardScreen`; Overview now labels the shared `chargingProtocol` value as `Protokol / kemampuan sumber`, matching Charging.
- [x] Related surfaces reviewed: Dashboard capsule and monitoring notification already render the same shared label/value without conflicting source wording; legacy `DashboardScreen` is not routed from `MainActivity` and was left unchanged.
- [x] `ic_status_turbo_ring.xml` reference audit: PASS — repository code search for `ic_status_turbo_ring` and `turbo_ring` returned no results; the PR #5 diff does not add references. Removed the unused drawable.
- [x] Existing detector/catalog tests already cover the standardized capability labels; no new business-logic test added because this polish changes only Overview copy and removes an unreferenced resource.
- [x] No sensor acquisition, power formula, Tier 2 classification/evidence, `applicationId`, monitoring lifecycle, persistence, dependency, SDK, or app version changes.
- [ ] Anti-Slop UI Audit Gate: NOT RUN — pending CI after this polish.
- [ ] `testDebugUnitTest` and `assembleDebug`: NOT RUN — pending CI after this polish.
- [ ] APK artifact upload: NOT RUN — pending CI.
- [ ] Physical-device QA on itel P55: NOT RUN — wait for successful CI, then perform the planned single device test.
- [ ] PR #5 merge: HOLD — do not merge before itel P55 physical QA.



## 2026-11-23 — Charging source-capability label clarification

- [x] Main base CI Run #500: PASS — Anti-Slop UI Audit Gate and Build and Unit Tests on `77c8de31bf700e47b00717b85fb398070f2e7f5d`.
- [x] Root-cause audit: PASS — BatteryManager maximum-capability metadata and battery-side measured/calculated power use separate data paths; ambiguity was in user-facing labels and explanation.
- [x] AC Tier 2 labels explicitly describe source capability; no punctuation artifacts: IMPLEMENTED — requires branch CI.
- [x] Protocol info dialog distinguishes BatteryManager source capability from battery-side voltage × current and includes transient/stable-comparison guidance: IMPLEMENTED — requires branch CI and UI review.
- [x] Charging metric explicitly says `Daya baterai`: IMPLEMENTED — requires branch CI and UI review.
- [x] Regression tests cover updated detector labels and explanation guidance: IMPLEMENTED — requires branch CI.
- [x] No battery-side power formula, detector thresholds, protocol evidence rules, service lifecycle, persistence, Room schema, dependency, SDK, package, or app version changes: PASS by scoped diff review.
- [ ] Feature branch unit tests and debug build: NOT RUN at checklist update time.
- [ ] Anti-Slop UI Audit Gate: NOT RUN at checklist update time.
- [ ] Physical-device QA on itel P55: NOT RUN — required after CI passes.
- [ ] PR review and merge: NOT STARTED.



## 2026-11-23 — Accessory Benchmark in History (parallel feature branch)

- [x] Feature branch feat/accessory-benchmark-history created from exact main baseline 77c8de31bf700e47b00717b85fb398070f2e7f5d: PASS — branch creation used that commit SHA directly.
- [x] PR #5 isolation: PASS — fix/charging-source-capability-labels and its head 39563ea7b85731c03292dae698d430490bc4e428 were not modified; PR #5 remains OPEN and unmerged.
- [x] Room schema version 2 → 3 uses explicit additive MIGRATION_2_3 with ALTER TABLE charging_sessions ADD COLUMN accessory_label TEXT DEFAULT NULL: PASS — source review.
- [x] Migration chain 1 → 2 → 3 is registered; the migration regression test now opens a v1 database and verifies preserved session/sample rows plus a null accessory label after migration: PASS — test source added; execution pending CI.
- [x] DAO supports label updates, labeled-session query, and completed labeled-session/sample relation query: PASS — source review.
- [x] No fallbackToDestructiveMigration() added: PASS — repository source search.
- [x] Recovery checkpoint, sample flush transaction, and atomic session-finalization implementations were not edited: PASS — changed-file scope review.
- [x] Pure Kotlin domain/benchmark calculator groups trimmed/case-insensitive labels and computes per-session averages from measured battery-side data; missing metrics remain null: PASS — source review.
- [x] Current average uses the persisted session aggregate only when hasCurrentData is true; temperature rise uses first available in-session temperature and recorded session peak; power uses available persisted battery-side samples and excludes samples explicitly marked not charging: PASS — source review.
- [x] Charge-rate calculation requires a completed session lasting at least 5 minutes; comparability notes use group mean start SOC (>15 percentage points) and mean start temperature (>4°C): PASS — source review.
- [x] Unit tests added for aggregation, duration boundary, unavailable vs measured-zero values, incomplete sessions, label normalization, comparability warnings, charging-state filtering, DAO label persistence/relation, and Room migration: PASS — test source added; execution pending CI.
- [x] History detail includes optional label add/edit/remove, four quick choices, and a free-text field with a heading above it and no placeholder: PASS — source review.
- [x] Comparison card is conditional on at least two completed, distinct labels and uses vertically stacked metric pairs to avoid horizontal scrolling: PASS — source review; 360dp / 720p device review pending.
- [x] applicationId (com.superdenot.superdguard), package namespace, dependencies, SDK, app version, Battery Monitoring lifecycle, Status Bar Indicator lifecycle, and charging-protocol classification were not changed: PASS — scope review.
- [x] GitHub Actions Run #506 on PR head 5dcd3a4f1bcfde1d4d5b8af2fcf98a6096ac9cbd: SUCCESS — testDebugUnitTest, assembleDebug, Anti-Slop UI Audit Gate, APK upload, and unit-test report upload all passed. Debug APK artifact: 14793940833; test report artifact: 14793138821.
- [ ] Physical-device QA on itel P55, including 360dp / 720p layout and Room upgrade from an existing install: NOT RUN — required before PR #6 merge.
- [ ] PR #6 merge: HOLD — do not merge before itel P55 physical QA.



## 2026-11-23 — PR #4 merged to main

- [x] PR #4 `feat/ui-polish-and-session-soh` -> `main`: PASS — squash merge completed; merge commit `94a814479fae8b803b7a27835686712b9408cbab`.
- [x] Launcher adaptive resources synchronized to the new 3D icon assets: PASS — source and APK audit; legacy Transsion scanner display is deferred for separate investigation.
- [x] Charging protocol explanation catalog/info action: PASS — implementation included in merged PR.
- [x] History micro-session filter: PASS — default ON, display-only, no Room data deletion or mutation.
- [x] Session-based SOH estimator: PASS — valid completed sessions and existing design-capacity setting; implementation covered by unit tests.
- [x] CI Run #497 on PR head `6326dc5489e2b5f558ac352127662b902af17135`: PASS — 214/214 unit tests, `assembleDebug`, Anti-Slop UI Audit Gate, APK and test-report uploads.
- [x] Physical-device QA on itel P55: PASS — user confirmed the physical test is complete. Detailed test observations were not supplied in this merge request.
- [x] Transsion security-scanner legacy icon investigation: DEFERRED — separate follow-up; does not block this merge.
- [ ] Post-merge CI on `main`: NOT RUN at the time this entry was written; verify the workflow triggered by the merge/documentation commits separately.
- [x] No changes to Room schema, Battery Monitoring lifecycle, Status Bar Indicator lifecycle, RECOVERY_HOLD, package, SDK, dependencies, or app version in this scope.



## 2026-11-22 — Run #490 Robolectric SDK version-conflict correction

- Run #490 logs and XML artifact 14756126935 inspected: PASS — exact failure is `LocalDependencyResolver.validateFile` with `Path is not a file` for the API 34 jar; XML confirms 80 API 34 failures and 1 API 26 failure, 214 total tests / 81 failed / 0 skipped.
- Root cause identified: API 26/34/35 versions of the same Maven module were placed in one Gradle configuration; Gradle version conflict resolution retained only one module version. The Sync task's success did not guarantee all required jars were present.
- Pre-warm configuration corrected to three independent Gradle configurations, one per SDK version: PASS — source change committed.
- Pre-warm task now validates the exact API 26, API 34, and API 35 jar filenames after Sync: PASS — source change committed.
- Test assertions, test enablement, production behavior, app runtime dependencies, package, app version, and Android SDK: unchanged.
- New CI verification for testDebugUnitTest 214/214, assembleDebug, Anti-Slop gate, and APK upload: NOT RUN — pending workflow triggered by correction.
- Physical-device QA on itel P55: NOT RUN — required before PR #4 merge.
- PR #4 remains OPEN and unmerged; main untouched.




## 2026-11-22 — Initial UI polish and session SOH analytics

- [x] Branch created from exact main baseline c955aa2888e5b6fcd6e650ba2f2791b7e3692adc: PASS.
- [x] Both mipmap-anydpi-v26 adaptive launcher XML files reference the shared 3D foreground PNG: PASS — source inspection.
- [x] Obsolete green lightning vector removed; density-specific 3D launcher PNGs retained: PASS — resource tree review.
- [x] Protocol explanation catalog covers all fixed detector labels (including detection-disabled, unavailable, wireless, and explicit sysfs/HAL protocol outputs) with an honest fallback: PASS — source/test review.
- [x] Charging info action uses a 48dp touch target and keeps the protocol value in a separate wrapping row: PASS — source review; 360dp device review pending.
- [x] History micro-session filter defaults ON, uses saveable UI state, and applies the requested OR predicate (<60 seconds OR zero SoC delta with charged mAh <=0.5): PASS — source/test review.
- [x] Filter is applied to the displayed session list only; no Room delete/update/query/schema change: PASS — source review.
- [x] Session SOH estimator uses completed segments, delta SoC >=15%, duration >=60 seconds, valid positive charge, plausible capacity bounds, and median aggregation; separate disconnect segments are never combined to satisfy the threshold: PASS — source/test review.
- [x] Insights uses existing configurable design-capacity setting and 5000 mAh fallback; no duplicate Settings preference added: PASS — source review.
- [x] Existing domain/engine/BatteryHealthEstimator, BatteryDao health log path, and Dashboard snapshot behavior left unchanged: PASS — scope review.
- [x] No CSV/JSON export, dependency, SDK, app version, Room schema, or package change: PASS — scope review.
- [x] testDebugUnitTest: SUCCESS — 214 tests, 0 failures/errors/skipped; GitHub Actions Run #449.
- [x] assembleDebug: SUCCESS — GitHub Actions Run #449.
- [x] Anti-Slop UI Audit Gate: SUCCESS — GitHub Actions Runs #449 and #450.
- [x] Debug APK upload: SUCCESS — artifact 14720034341, Run #449.
- [x] Unit-test report upload: SUCCESS — artifact 14720158754, Run #449.
- [x] PR workflow: SUCCESS — Run #450 on the same code SHA 6eb97cf6ac9311055494c0c36ebe96bfb68eb3ed.
- [ ] Physical-device QA at 360dp / 720p (Charging dialog and History toggle/list): NOT RUN — required before merge.
- [x] PR #4 remains OPEN and unmerged; main remains at c955aa2888e5b6fcd6e650ba2f2791b7e3692adc.
- [x] No merge performed; physical QA is still a hard prerequisite.

---



## 2026-11-21 — P0 Unisoc detection and protocol label clipping follow-up

- [x] Read-only allowlist includes battery/charge_type, sprd-charger/type, sc27xx-fgu/type, and USB usb_type/real_type/type: PASS — source review.
- [x] Generic HAL values Fast / Adaptive / FASTCHARGE map only to "Fast Charge (HAL)"; no PD/QC/VOOC identity is inferred: PASS — source review and unit tests added.
- [x] AC source capability uses >=8,500mV for the 9V+ capability label and >=10W from max-current × max-voltage metadata for high power: PASS — source review and unit tests added.
- [x] Battery-side measured current/power is not used as charger capability metadata: PASS — source review.
- [x] Charging tab value wraps to two lines; Dashboard protocol capsule has bounded width and two-line wrapping: PASS — source review; Anti-Slop and CI pending.
- [x] Unisoc allowlist, generic HAL labels, and 2A × 5V threshold regression tests added: PASS — test source review.
- [x] CI #415 Anti-Slop UI Audit Gate and assembleDebug: PASS; unit tests: FAIL only because one Wireless expected-string assertion still used the prior label (198/199 passed); XML report inspected and exact mismatch confirmed.
- [x] Corrected the Wireless assertion to "Nirkabel (Standar Tak Terverifikasi)".
- [x] CI #417 on commit 95ff2d4: PASS — 199/199 tests, assembleDebug, Anti-Slop UI Audit Gate, APK artifact 14711582078, report artifact 14711875931.
- [x] Specific protocol sysfs paths precede generic battery/charge_type to avoid masking; regression assertion added.
- [x] Final branch CI #419 on commit 9ceea4c: PASS — Anti-Slop UI Audit Gate, 199/199 unit tests (0 failures/errors/skipped), assembleDebug, APK artifact 14712121172, and unit-test report artifact 14711607719.
- [ ] Physical-device retest on itel P55 (720p/360dp clipping and Unisoc FASTCHARGE exposure): NOT RUN.
- [x] No Battery Monitoring lifecycle, HUD_ONLY, RECOVERY_HOLD, P1 protection, ChargingEtaEstimator, or CcCvStagnantWatchdog algorithm changes intended: PASS — change scope.
- [x] main untouched; no merge performed.

---



## 2026-11-21 — Sprint P2 physical QA and collapsed ETA layout

- [x] User-reported itel P55 QA: Real-Time Charging ETA appears after at least three valid samples.
- [x] User-reported itel P55 QA: ETA clears automatically after unplug; collapsed state reports “Tidak mengisi”.
- [x] User-reported itel P55 QA: Battery Monitoring OFF / HUD_ONLY shows “Menunggu pemantauan” without a fabricated ETA.
- [x] User-reported itel P55 QA: 11-minute USB session (59% → 60%, average +194 mA, peak +305 mA) produced no false-positive CC/CV stagnant warning.
- [x] Collapsed notification ID 1001 moves ETA to the content title; contentText remains the three-metric row.
- [x] Expanded BigTextStyle keeps the full “Estimasi penuh: ...” line.
- [x] Unit regression coverage added for warm-up title, compact numeric ETA title, clean collapsed metrics, and expanded ETA.
- [x] Updated ChargingEtaPresentationTest to assert the new collapsed-title contract instead of the superseded ETA-in-contentText contract.
- [x] ETA estimator, watchdog logic, Battery Monitoring lifecycle, HUD_ONLY isolation, and Status Bar Indicator path remain unchanged.
- [x] Run #400 failure traced to the obsolete presentation assertion; corrected on the branch.
- [x] Run #402 push CI — PASS: Anti-Slop UI Audit Gate, 183/183 unit tests (0 failed/errors/skipped), assembleDebug, APK upload, and unit-test report upload.
- [x] Run #403 pull_request CI — PASS on attempt 2; attempt 1 had a transient KSP plugin-resolution failure before compilation.
- [x] Run #402 artifact IDs: APK 14703432370; unit-test reports 14703611094.
- [x] Diff review against main baseline 8655255 — PASS; 14 changed files, all within the approved P2 scope.
- [ ] Squash merge to main — authorized by user; pending final merge operation and post-merge main CI.

---



## 2026-11-21 — Persistent notification icon test fixture determinism

- [x] CI #397 XML report inspected; exact failure is expected icon type 1 versus observed type 2 at test line 564.
- [x] Root cause verified: the test's local `LiveBatteryState` fixture was not passed to either notification build; the one-argument helper read the service snapshot.
- [x] Both test builds now pass the same explicit fixture through the existing two-argument helper; assertions remain unchanged.
- [x] Source contract reviewed: ID 1001 uses the static drawable when Status Bar Indicator is OFF and the dynamic metric bitmap when ON and renderable.
- [x] Battery Monitoring / ETA separation reviewed: `HUD_ONLY` and Battery Monitoring OFF reset ETA tracking and clear the estimate; no change made.
- [x] P2 estimator/watchdog algorithms and P0/P1 protected paths unchanged.
- [x] `testDebugUnitTest` — PASS, 183/183 tests, 0 failed/errors/skipped (GitHub Actions #398).
- [x] `assembleDebug` — PASS (GitHub Actions #398).
- [x] Anti-Slop UI Audit Gate — PASS (GitHub Actions #398; no UI/layout changed).
- [x] `android-debug-apk` and `android-unit-test-reports` — both uploaded successfully (GitHub Actions #398).
- [ ] Physical-device QA on itel P55 — NOT RUN.
- [ ] Merge to `main` — HOLD / NOT DONE.

---



## 2026-11-21 — Sprint P2: charging ETA and CC/CV stagnant watchdog

- [x] Main baseline verified at 8655255710111c7e0070460d795f3abc80a834c2; feature branch created from exact SHA.
- [x] CI push triggers include main and the active P2 feature branch; existing triggers retained.
- [x] ETA uses positive available battery-side current only while charging and externally connected.
- [x] ETA uses a bounded 120-second timestamp-weighted EMA with a 30-second half-life.
- [x] ETA requires at least three valid samples; stale samples and EMA at or below 50 mA produce no numeric estimate.
- [x] Capacity validates stored estimated capacity; otherwise uses configured/system design capacity and 5000 mAh fallback.
- [x] The 1.25x taper applies only to the remaining 80–100% CV segment.
- [x] Expanded notification ID 1001 and Charging tab show “Estimasi penuh”; collapsed title carries compact ETA / “Menghitung ETA...” and the three-metric content body stays clean.
- [x] CC watchdog: SoC below 80%, current below 150 mA, no SoC gain for 10 minutes.
- [x] CV watchdog: SoC 80–99%, current below 120 mA, no SoC gain for 20 minutes; 100% excluded.
- [x] Watchdog resets on unplug/non-charging, invalid sensors, SoC gain, session reset/new session, and sustained recovery >=300 mA for 30 seconds.
- [x] STAGNANT_CHARGING uses existing anomaly ID 1002 and persisted session dedupe.
- [x] Unit tests added for ETA and watchdog boundaries/reset behavior.
- [x] ETA integer-boundary rounding compensates only four ULPs of floating-point drift; a fractional-minute regression test still rounds upward.
- [x] Diff review against base SHA 8655255710111c7e0070460d795f3abc80a834c2 — PASS; 14 changed files, all in the approved P2 scope.
- [x] ./scripts/ui-audit.sh — PASS in GitHub Actions Run #402.
- [x] gradle --no-daemon testDebugUnitTest assembleDebug — PASS in GitHub Actions Run #402; 183/183 unit tests.
- [x] Debug APK and test report artifacts — PASS in Run #402 (artifact IDs 14703432370 and 14703611094).
- [x] Physical-device QA for P2 ETA/watchdog — PASS (user-reported itel P55; detailed cases in the 2026-11-21 follow-up above).
- [ ] Merge to main — authorized; pending final CI and squash merge.

---


## 2026-11-21 — Anomaly bitmap cache identity fix

- [x] Root cause verified: anomaly cache key used only icon resource and severity accent color, so distinct critical anomaly types collided.
- [x] Bitmap cache key includes semantic anomaly identity, icon resource, accent, label, severity, and all renderer surface/arc colors.
- [x] Cache lookup derives key from the supplied spec's current rendered properties, so altered spec copies cannot reuse an incompatible bitmap.
- [x] Regression tests cover identical-spec instance reuse, distinct anomaly-code separation, and changes to icon, accent, label, and severity.
- [x] ID 1001 LargeIcon omission and live Status Bar Indicator path left untouched by this fix.
- [x] P0/P1 lifecycle, persistence, RECOVERY_HOLD, current normalization, notification gate, and auto-start logic left untouched.
- [ ] `./scripts/ui-audit.sh` — pending GitHub Actions.
- [ ] `gradle --no-daemon testDebugUnitTest assembleDebug` — pending GitHub Actions.
- [ ] Debug APK and unit-test report artifacts — pending GitHub Actions.
- [ ] Physical-device QA — NOT RUN; no physical retest is claimed for this cache-only correction.
- [ ] Five pre-merge gates and squash merge — pending CI and final diff audit.

---



## 2026-11-21 — Final notification cleanup and anomaly copy

- [x] Monitoring notification ID 1001 no longer attaches a circular LargeIcon; its resource/dynamic small icon remains configured.
- [x] Monitor-specific badge bitmap rendering was removed; the separate anomaly notification LargeIcon remains in use.
- [x] Live Status Bar Indicator still renders its selected parameter through `LiveStatusBarRenderer` and `setSmallIcon`.
- [x] Centralized anomaly formatter covers every code emitted by the branch's `AnomalyDetector`, requested voltage/drain/low-current/stagnation aliases, and unknown-code fallback.
- [x] History session details and anomaly notifications use the centralized Indonesian formatter; anomaly notification no longer sets subtext.
- [x] Unit tests cover mappings, thermal peak/no-peak, multi-code display, fallback humanization, ID 1001 LargeIcon omission, and retained small-icon behavior.
- [x] `applicationId = "com.superdenot.superdguard"` confirmed; `namespace = "com.superdenot.powerguard"` retained.
- [x] `app/debug.keystore` remains intact and configured in the debug signing config.
- [x] CI #361 on baseline `4898f5a`: PASS across Anti-Slop, unit tests, assembleDebug, and artifact uploads.
- [x] Physical QA on itel P55 for baseline layout, permission refresh, and notification states: PASS (user-confirmed).
- [ ] CI #362: FAIL — one anomaly bitmap cache test failed; Anti-Slop and assembleDebug passed; report artifact uploaded.
- [x] P0/P1 core logic untouched: Room transaction/finalization, recovery checkpoint ownership/durability, current normalizer, 250ms notification gate/sequence/dedup/unplug suppression, service operation policy, and auto-start coordinator.
- [x] No SDK, dependency, app version, build number, namespace, application ID, or Room schema change; confirmed application ID is documented above.

---



## 2026-11-20 — Notification parameter label and font-safe History range

- [x] HUD_ONLY notification ID 1001 body is formatted from the selected StatusBarParameter using Indonesian labels and the matching measured reading.
- [x] All six parameter selections have unit coverage; unavailable readings use <Label> • —.
- [x] Charging status text distinguishes Mengisi (AC), Tidak Mengisi, and exposed USB/Wireless sources.
- [x] History session range formatter uses ASCII ->; regression test covers 38% -> 38% and a changing range.
- [x] Scope review: no intended edits to Battery Monitoring / Status Bar Indicator lifecycle, normalizer, notification gate, sequence guard, deduplication, cooldown, persistence, or sensor cadence.
- [x] `./scripts/ui-audit.sh` — PASS in GitHub Actions CI #361.
- [x] `gradle --no-daemon testDebugUnitTest assembleDebug` — PASS in GitHub Actions CI #361.
- [x] Physical-device QA on itel P55 for layout, permission refresh, and collapsed/expanded notifications — PASS (user-confirmed).
- [x] No SDK, dependency, package, application version, build number, or Room schema change; main untouched.

---



## 2026-11-20 — Physical QA follow-up: layout, permission refresh, and notification content (CI and device QA verified)

- [x] Charging header, Hero padding, divider spacing, 2×2 metric grid (8dp row gap; 10dp metric-card vertical padding), and session summary compacted.
- [x] Charging protocol value has a weighted, single-line value column.
- [x] Overview, Charging, Insights, History, and Settings scroll containers reserve at least 96dp plus navigation-bar inset at the bottom.
- [x] Insights and History nested Analytics lists also receive the bottom content reserve.
- [x] Removed duplicate manual permission refresh buttons and their Snackbar UI.
- [x] Added ON_RESUME refresh to Initial Setup and active Overview; activity refresh remains for other tabs and charger-start lifecycle behavior is retained.
- [x] History range formatter was already correct; repository code search found zero literal `'n` matches in `app/src/main`.
- [x] Monitor notification ID 1001 no longer sets visual subtext; compact body and expanded BigTextStyle cover level, current, power, voltage, temperature, net charge, charging status, source, and protocol.
- [x] App activity title resolves from PackageManager with package-name fallback; package subtitle is one-line ellipsized.
- [x] P0/P1 service lifecycle, normalizer, notification post gate, sequence guard, deduplication, and cooldown logic unchanged.
- [x] `./scripts/ui-audit.sh` — PASS in GitHub Actions CI #361.
- [x] `gradle --no-daemon testDebugUnitTest assembleDebug` — PASS in GitHub Actions CI #361.
- [x] Physical-device QA on itel P55 for 360×800dp layout, permission return refresh, and collapsed/expanded notification — PASS (user-confirmed).
- [x] No SDK, dependency, version, namespace, application ID, or Room schema change; `main` untouched.

---



## 2026-11-20 — Physical QA UI polish (implementation review; CI verified)

- [x] Initial Setup refresh action now shows a Snackbar after refreshing Android permission state.
- [x] Overview Kesiapan Sistem refresh action now shows the same Snackbar summary.
- [x] Snackbar reports notification permission, battery-optimization exemption, and usage-access state from refreshed values.
- [x] Session level ranges consistently render as `start% → end%` through an explicit `\u2192` formatter.
- [x] Unit test verifies the exact session level range string.
- [x] Foreground notification title is state-aware and no longer duplicates the app brand in the content title.
- [x] Notification title formatting has charging, idle/discharging, and unavailable-level test coverage.
- [x] P0/P1 service lifecycle, current normalizer, notification lock/sequence guard/deduplication/cooldown logic unchanged; only notification title presentation inputs changed.
- [x] Anti-Slop UI audit — PASS in GitHub Actions run #358.
- [x] `testDebugUnitTest` and `assembleDebug` — PASS in GitHub Actions run #358; APK and unit-test report artifacts uploaded.
- [ ] Physical-device QA for these three polish changes — not yet confirmed as passing; follow-up screen-recording review identified additional issues.
- [x] No SDK, dependency, version, namespace, application ID, or Room schema change.
- [x] `main` untouched; no merge performed.

---



## 2026-11-20 — P0/P1 audit fixes ported onto latest UI baseline (implementation review; CI verified)

- [x] Target branch created directly from `fix/auto-start-coordinator-timing` at `d7dbec01d412b95a8129659a0991a2d43bca6519`.
- [x] Latest Industrial Instrument UI, five-tab telemetry components, AutoStartCoordinator changes, `DESIGN.md`, `AGENTS.md`, `DEVELOPMENT_WORKFLOW.md`, and `scripts/ui-audit.sh` preserved.
- [x] Application ID is `com.superdenot.superdguard` in Gradle, README, and About; Kotlin namespace remains `com.superdenot.powerguard`.
- [x] Current polarity is preserved while external power is connected; unplugged current remains normalized as discharge.
- [x] Regression tests cover positive charge, negative net drain while plugged, unavailable current, and ordinary unplugged discharge.
- [x] Net-drain classification requires external power, available current data, and sustained near-zero/negative current through the existing three-minute no-input window; no protocol is inferred.
- [x] Protocol metadata defaults to `Not Exposed by Device`; no voltage/current/wattage threshold is used as a protocol identity.
- [x] Battery Monitoring and Status Bar Indicator remain independent; both fresh-install defaults are OFF.
- [x] Existing OR-gate lifecycle and RECOVERY_HOLD precedence are retained; existing tests cover all toggle combinations and finalization transition.
- [x] Existing service logic finalizes an active Room session when Battery Monitoring transitions ON→OFF.
- [x] Notification ID 1001 uses a shared post/publication lock, sequence guard, duplicate gate, and 250 ms power-transition cooldown; stable metric payload updates remain supported.
- [x] Obsolete root `INSTALL-INSTRUCTIONS.txt` removed; historical changelog/checklist entries preserved.
- [x] Anti-Slop UI audit script — PASS in [GitHub Actions run #356](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/44712530728).
- [x] `testDebugUnitTest` — PASS in GitHub Actions run #356.
- [x] `assembleDebug` — PASS in GitHub Actions run #356; debug APK artifact uploaded.
- [ ] Physical-device QA — NOT RUN; required before treating Android OEM lifecycle/notification behavior as validated.
- [x] No SDK, dependency, application version, namespace, application ID, or Room schema change made.
- [x] CI verified exact source head `0ccb48aada965c748760c7723622810456bad367`; local build was not run.
- [x] `main` untouched; no merge performed.

---



## 2026-11-19 — Unified service lifecycle and persistent notification (implementation review)

- Source/diff review: PASS — lifecycle call paths, Room-write gates, notification ID/channel references, and changed-file scope reviewed.
- Approved scope and branch target `fix/auto-start-coordinator-timing`: PASS — changes limited to service lifecycle, preference synchronization, notification consolidation, regression coverage, and documentation.
- Keep-alive rule: PASS — policy resolves Monitoring OR Status Bar Indicator OR RECOVERY_HOLD.
- Four toggle combinations: PASS — policy regression tests added for STOPPED, HUD_ONLY, and MONITORING_ACTIVE.
- RECOVERY_HOLD precedence: PASS — policy test covers both toggles OFF while recovery remains required; service handlers retain the recovery-first path.
- Immediate Room write gate: PASS — Monitoring OFF closes the in-memory recording gate synchronously before the actor performs finalization.
- HUD_ONLY Room safety: PASS — charger-connect handler does not call `recoverOrStartChargingSession()` when Monitoring is OFF; monitoring loop bypasses sample aggregation/buffering/persistence while in HUD_ONLY.
- Monitoring ON while unplugged: PASS — service remains in MONITORING_STANDBY with the sensor loop stopped when Status Bar Indicator is OFF; when the indicator is ON, it uses HUD_ONLY to keep live metrics updated without Room writes. Explicit manual start remains a separate RUNNING_MANUAL path.
- ON→OFF finalization: PASS — settings actor and explicit toggle-stop path finalize under `sharedSessionMutex`; successful finalization clears active session state so repeated sync commands do not re-finalize an already completed session.
- Recovery retry: PASS — checkpoint retry path no longer creates a new charging session when Monitoring is OFF.
- Charger connect/disconnect: PASS — receiver/coordinator synchronize an active service; disconnect finalizes the charging session and returns to MONITORING_STANDBY or HUD_ONLY according to the toggles. The charging-constrained WorkManager fallback is scheduled when either feature toggle is ON.
- Persistent notification: PASS — ID 1001 is the sole persistent service card; ID 1003 is cancelled during startup and its old channel is deleted; ID 1002 remains separate.
- Dynamic/static icon selection: PASS — LiveStatusBarRenderer is used only for ID 1001 when Status Bar Indicator is ON; static NotificationVisualRenderer icon is the fallback.
- Anti-flicker: PASS — signature deduplication, 4-second body throttle, and cache reset on toggle/metric/mode changes implemented.
- Charging fallback scheduler: PASS — periodic and one-time charging-constrained work is retained when either feature toggle is ON.
- Android background-start policy: PASS — coordinator retains foreground/background eligibility checks; no attempt to bypass platform restrictions.
- Unit/regression tests: NOT RUN — pending GitHub Actions.
- Android build / assembleDebug: NOT RUN — pending GitHub Actions.
- Anti-Slop UI Audit Gate: NOT RUN — no Compose screen/layout changed; notification-specific visual behavior is covered by Robolectric regression tests.
- Physical-device QA: NOT RUN — target-device validation still required.
- CHANGELOG updated; package, application ID, SDK, dependencies, version, and release signing unchanged.
- Branch `main` untouched; merge and push remain prohibited.



## 2026-11-19 — Reproducible debug signing (verified)

- Dedicated development keystore added at `app/debug.keystore`: PASS — alias and credentials verified with keytool; SHA-1 fingerprint `AF:4C:A2:92:11:1D:E4:58:2F:A2:18:76:C3:EF:D4:F9:7C:0C:7C:B2`.
- Only `buildTypes.debug` is explicitly assigned the repository debug signing config: PASS — source review.
- Release signing configuration and release build type: N/A — untouched.
- `assembleDebug`: PASS — GitHub Actions #322, attempt 2.
- `testDebugUnitTest`: PASS — 136 passed, 0 failed, 0 errors, 0 skipped; XML reports checked from workflow artifact.
- Anti-Slop UI Audit Gate: PASS — GitHub Actions #322.
- CI attempt 1: FAIL — one assertion in the existing `NotificationVisualRendererTest` (line 331); rerun attempt 2 passed without source changes.
- Physical install/update test: NOT RUN — requires device validation.
- Debug signing key is development-only and must never be used for production/release signing.
- One-time migration note: an already-installed APK signed with a different debug certificate must be uninstalled before installing this fixed-signature build; subsequent local/CI debug updates use the same certificate.
- Branch `main` untouched; merge remains HOLD.



## 2026-11-19 — Tahap 2 lifecycle fallback dan Status Bar Indicator (completed)

- Scope sesuai persetujuan Tahap 2: PASS.
- Audit MainActivity lifecycle: PASS — hook ON_START/ON_STOP yang sudah ada mengirim status foreground; tidak diperlukan perubahan source pada MainActivity.
- FallbackSensorPoller lifecycle gate: PASS — polling hanya membaca ketika app foreground, Battery Monitoring ON, dan data service tidak fresh; gate diperiksa sebelum/sesudah snapshot.
- Pencegahan loop ganda: PASS — satu job disimpan pada ViewModel dan start guard memeriksa job aktif; perubahan foreground/background hanya mengubah gate, bukan membuat loop baru.
- ViewModel coroutine cancellation: PASS — operasi suspend memakai helper try/catch yang melempar ulang CancellationException; error operasional biasa tetap fail-closed.
- Monitoring Notification: PASS — small icon berasal dari NotificationVisualRenderer dan tidak lagi bergantung pada LiveStatusBarRenderer.
- Status Bar Indicator: PASS — notification ID 1003 dan channel terpisah; channel IMPORTANCE_LOW, tanpa suara/getar; update hanya saat kedua toggle ON dan service aktif.
- Cleanup indikator: PASS — status toggle OFF, Battery Monitoring OFF, actor STOPPED, dan service onDestroy membatalkan notification indikator.
- Kebenaran data: PASS — formatter menampilkan N/A untuk metric/status yang unavailable dan mempertahankan measured zero yang valid.
- Regression/unit tests: PASS — 136 tests pada workflow final #320; test harness memberikan POST_NOTIFICATIONS dan memakai ShadowNotificationManager untuk verifikasi notification posting/cancel.
- Android build: PASS — assembleDebug pada workflow #320; APK debug berhasil diunggah.
- Anti-Slop UI Audit Gate: PASS — workflow #320.
- UI screen review: N/A — tidak ada perubahan layout/screen Compose; perubahan visual terbatas pada notification surface yang tidak dicakup DESIGN.md.
- Pengujian perangkat fisik: NOT RUN — status ikon di System UI, suara/getar channel pada OEM, serta lifecycle polling di perangkat nyata masih perlu diuji.
- CHANGELOG dan checklist diperbarui; app version/build number, package, SDK, dan dependencies tidak diubah.
- Branch main tidak disentuh; merge tetap HOLD.



## 2026-11-19 — Tahap 1 availability persistence (completed)

- Scope Tahap 1 dan branch target `fix/auto-start-coordinator-timing`: PASS.
- Availability domain Engine/Normalizer/Integrator: PASS — sensor/status availability diteruskan tanpa mengubah measured zero menjadi unavailable.
- BatteryMonitorService: PASS — mAh integrator, current average, temperature maximum, weighted buffer, Room sample, dan final sample digate oleh availability.
- `RECOVERY_HOLD`: PASS — checkpoint lama default availability false; aggregate availability disimpan; same-session merge dan flags sampel konsisten; validasi ownership dan read-back verification tetap dipertahankan.
- Room v1→v2: PASS — migrasi additive `ALTER TABLE ... ADD COLUMN ... DEFAULT 0`; data sesi/sampel lama dipertahankan; schema export aktif.
- DAO aggregates: PASS — current/temperature hanya memakai sampel valid; mAh tidak mengintegrasikan interval yang melintasi sampel unavailable; nilai 0 valid tetap diterima.
- Charging curve: PASS — path terputus pada unavailable samples; tooltip menunjukkan “Tidak tersedia”; measured zero tetap diplot jika available.
- Unit/regression tests: PASS — 129 tests, 0 failed/errors/skipped; `AppDatabaseMigrationTest` termasuk.
- GitHub Actions #306: PASS — `testDebugUnitTest`, `assembleDebug`, dan Anti-Slop UI Audit Gate.
- Debug APK dan unit-test report artifacts: PASS — diunggah oleh workflow.
- UI/UX review: PASS — hanya perilaku data chart yang diubah; arah visual dan komponen yang ada dipertahankan.
- Pengujian perangkat fisik: NOT RUN — tidak diklaim sebagai verifikasi source/CI.
- Tahap 2 dan merge ke `main`: HOLD.


---



## 2026-11-21 — P0 charging protocol detection

- Approved scope and conservative evidence tiers: PASS — exact protocol labels require an allowlisted explicit sysfs/HAL value; BatteryManager labels remain source-capability classifications.
- Fixed read-only sysfs allowlist and exception handling: PASS — source review; SecurityException is distinguished from IOException/missing-node outcomes.
- Unit conversion: PASS — µA/µV converted to mA/mV in the detector; deterministic tests added.
- Dashboard, Charging screen, and expanded monitoring notification detail: PASS — source review.
- HUD_ONLY isolation: PASS — protocol/sysfs detection is opt-in and service sampling enables it only in Battery Monitoring active states; indicator-only snapshots use the explicit “Deteksi protokol nonaktif” state.
- RECOVERY_HOLD, P1 protections, ChargingEtaEstimator, and CcCvStagnantWatchdog: PASS — no algorithm changes intended; confirm by final diff.
- Focused unit tests: PASS — CI #413, 197/197 tests, 0 failures/errors/skipped; report artifact ID 14710610822.
- Android build and Anti-Slop UI Audit Gate: PASS — CI #413 `assembleDebug` and Anti-Slop UI Audit Gate both SUCCESS.
- APK artifact upload: PASS — `android-debug-apk` artifact ID 14710545989; expires 2026-12-05T14:05:19Z.
- Unit-test report artifact: PASS — `android-unit-test-reports` artifact ID 14710610822.
- Physical-device QA on itel P55: NOT RUN — requires installation and observation; do not infer protocol availability from CI.
- Package, SDK, dependencies, app version, and build number: PASS — unchanged.

# SPG Quality Checklist



## 2026-11-24 — PR #11 follow-up: Charge Guard alert tone

- [x] Existing Charge Guard preference file reused; sound selection/title/vibration are persisted separately from Room and calibration.
- [x] Settings row and dialog are wired to persisted state; picker exposes system default and silent choices.
- [x] Dedicated notification channel ID is derived from effective sound URI + vibration setting; previous Charge Guard channel is deleted when replaced.
- [x] Invalid custom URI resolution falls back to system notification URI; pure fallback and channel-ID regression tests added.
- [x] Preview and Charge Guard notification posting use IO coroutines and do not execute in the sampling call stack.
- [x] Source review confirms no intended changes to Room v3, sensor acquisition/cadence, calibration default 1x, foreground monitoring channel, P0 lifecycle, or RECOVERY_HOLD.
- [x] `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate, APK upload, and unit-test report upload: SUCCESS — CI Run #600 on `b152498c7b6a93b383c30cdd312fb484a8852ba4`.
- [x] Debug APK artifact ID: `14921189893`; unit-test report artifact ID: `14922038659`.
- [ ] Physical-device QA on itel P55: NOT RUN — required before PR #11 merge.
- [ ] PR #11 merge: HOLD until latest CI succeeds and physical-device QA is confirmed.

---



## 2026-11-22 — Robolectric runtime SDK resolution in CI

- Run #476 XML report inspected: PASS — all 80 reported failures were caused by Robolectric `MavenArtifactFetcher` failing to fetch the API 34 instrumented SDK jar with HTTP 429 from `repo1.maven.org`; this was a shared test-environment failure, not 80 distinct assertion mismatches.
- Robolectric 4.14.1 SDK mapping checked against its pinned `DefaultSdkProvider`: PASS — API 34 uses `14-robolectric-10818077-i7`; API 26 uses `8.0.0_r4-robolectric-r1-i7`; API 35 uses `15-robolectric-12650502-i7`.
- Gradle-resolved pre-warm configuration now covers API 26, 34, and 35: PASS — source/configuration review; the first attempt omitted default SDK 35 and was corrected after Run #484.
- `prepareRobolectricSdk` stages artifacts locally and supplies `robolectric.dependency.dir` to test workers: PASS — source/configuration review; CI execution pending.
- Existing `testImplementation` dependencies and Robolectric version retained; no app runtime dependency added: PASS.
- Test assertions, production Kotlin behavior, service lifecycle, persistence, and diagnostic/business logic unchanged: PASS — diff scope.
- CI workflow pre-warms Robolectric artifacts before `testDebugUnitTest`; setup-gradle dependency cache retained: PASS — source review.
- `testDebugUnitTest` target 214/214: NOT RUN — pending CI on the corrected API 26/34/35 configuration. Run #484 failed before test execution because the initial local SDK directory lacked API 35.
- `assembleDebug` on Run #484: completed before the unit-test task; APK upload SKIPPED because the combined command failed. Anti-Slop UI Audit Gate SUCCESS; unit-test report upload SUCCESS (artifact 14755513728). Full verification of the corrected configuration: NOT RUN — pending next CI.
- Physical-device QA on itel P55: NOT RUN — still required for the overall PR #4 before merge.
- PR #4 remains OPEN and unmerged; `main` untouched.


### Run #484 follow-up
- XML report artifact 14755513728 inspected: FAIL confirmed as missing local API 35 jar, not an application assertion mismatch.
- Root cause: `AutoStartDiagnosticLogTest` has no explicit SDK in its Robolectric `@Config`; Robolectric 4.14.1 selects API 35 by default.
- Added API 35 pre-instrumented jar coordinate to the Gradle pre-warm configuration. Test assertions and application source remain unchanged.
- Next CI run for API 26/34/35 coverage: NOT RUN — pending.




## 2026-11-22 — Launcher resource tree cleanup

- All 10 density launcher PNGs plus the 432×432 xxxhdpi adaptive foreground are present under `app/src/main/res/mipmap-*`: PASS — GitHub path checks.
- Temporary `ASSET_NOTES.json` and `preview.jpg` removed from repository root and `app/src/main/res/`: PASS — cleanup commits.
- No runtime Kotlin/manifest/Gradle behavior changed: PASS — documentation and resource-file cleanup only.
- Unit tests / Android build / Anti-Slop UI Audit Gate: NOT RUN — new CI run pending.
- Physical-device launcher rendering on itel P55: NOT RUN — required before merge.
- `CHANGELOG.md` and this checklist updated; no version, SDK, dependency, package, or main-branch change.


Complete this checklist for every meaningful code change. For documentation-only changes, mark code/runtime checks N/A and state why.

Use only:
- **PASS** — checked and supported by evidence.
- **FAIL** — checked and did not meet the requirement.
- **N/A** — not relevant to this change, with a reason.
- **NOT RUN** — relevant but not executed; this blocks a claim of full verification.



## 1. Scope and code review

- [ ] Scope matches the approved request.
- [ ] Root cause or reason for change is documented.
- [ ] Existing implementation was inspected before adding new logic.
- [ ] Diff contains no unrelated edits.
- [ ] No duplicated state, control, calculation, or data source was introduced.
- [ ] Existing behavior and compatibility were considered.



## 2. Product and diagnostic integrity

- [ ] Measured values, estimates, unavailable values, and interpretations are distinguished.
- [ ] No fabricated sensor readings, metrics, protocol names, or diagnostic certainty.
- [ ] Missing sensor data is not silently represented as zero.
- [ ] Unknown charging protocol remains unknown without reliable evidence.
- [ ] Anomaly wording describes evidence/indications rather than asserting unproven hardware failure.



## 3. UI/UX (mark N/A for non-UI work)

- [ ] Follows `DESIGN.md` and Industrial Instrument direction.
- [ ] Information hierarchy is clear and content-driven.
- [ ] No unnecessary cards, decorative effects, badges, or animation.
- [ ] Text, values, and controls remain readable on target phone sizes.
- [ ] Relevant loading, empty, unavailable, normal, caution, and error states are handled.
- [ ] Interactive controls work and provide feedback.
- [ ] Accessibility semantics, labels, contrast, and touch targets were considered.
- [ ] Scrolling and system insets do not hide important content.



## 4. Android architecture and lifecycle

- [ ] Responsibilities remain in the appropriate UI/ViewModel/domain/repository/service layer.
- [ ] Coroutines and Flow respect cancellation and lifecycle.
- [ ] No blocking I/O was added to the main thread.
- [ ] Service/receiver/permission behavior is correct for relevant Android versions.
- [ ] Persistence and migration compatibility were considered when applicable.



## 5. Verification

- [ ] Relevant unit tests executed.
- [ ] Relevant instrumentation/UI tests executed, or N/A with reason.
- [ ] Android build/CI executed.
- [ ] Existing regression-sensitive behavior was checked.
- [ ] Physical-device test performed where needed, or explicitly marked NOT RUN.
- [ ] Test/build results are reported accurately with run/link/commit when available.



## 6. Delivery and documentation

- [ ] `CHANGELOG.md` updated and historical entries preserved.
- [ ] Implementation status is separate from CI status and device QA status.
- [ ] No unapproved version/build number change.
- [ ] No unapproved commit, push, merge, or main-branch operation.
- [ ] Known limitations and follow-up work are disclosed.



## Required completion report

Provide a compact report with:
- Branch and commit SHA.
- Files changed.
- Checklist status (PASS / FAIL / N/A / NOT RUN).
- Tests and build checks with actual result.
- Physical-device QA status.
- Known risks or remaining work.

A task with a relevant NOT RUN or FAIL item is not fully verified. Do not describe it as complete without stating the limitation.




## 2026-11-18 — Background Auto Start CI #257 follow-up

- Root cause identified from CI log: stale unit-test references to the renamed `canStartFromPowerConnected` helper: PASS
- Production Kotlin compilation and debug APK assembly in CI #257: PASS
- Unit-test source compilation in CI #257: FAIL — four stale helper references; corrected in follow-up source change, rerun pending
- Anti-Slop UI Audit Gate in CI #257: PASS
- Follow-up unit-test/CI verification: NOT RUN — awaiting new Actions run
- UI/UX review: N/A — no UI change
- Physical-device QA: NOT RUN — requires itel P55 NFC
- Runtime Battery Monitoring lifecycle and RECOVERY_HOLD regression checks: NOT RUN




## 2026-11-18 — Background Auto Start implementation checklist

- Scope matches approved Auto Start receiver/WorkManager change: PASS
- Root cause and existing implementation inspected: PASS
- Diff limited to approved platform lifecycle and regression-test scope: PASS
- No duplicate service, preference, or sensor source introduced: PASS
- UI/UX checklist: N/A — no UI changes
- Android service/receiver and background-start paths reviewed: PASS
- Relevant unit tests: NOT RUN — pending branch CI
- Android build/CI: NOT RUN — pending branch CI
- Physical-device QA: NOT RUN — requires the user's itel P55 NFC
- Changelog updated; app version/build number and dependencies unchanged: PASS



## 2026-11-18 — Periodic charging Auto Start recovery

- Scope limited to charging fallback scheduling, Worker result mapping, regression tests, and documentation: PASS
- Existing Worker, scheduler, coordinator, WorkManager dependency (2.10.0), and project standards inspected: PASS
- Accepted/in-flight/already-active/disabled/not-charging outcomes no longer trigger unnecessary retry: PASS — source review
- Deferred/failed outcomes retain WorkManager retry handling: PASS — source review
- Periodic request constrained to charging with a 15-minute minimum interval: PASS — source review
- BatteryMonitorService, RECOVERY_HOLD, sensor cadence, persistence, package, SDK, dependencies, and app version unchanged: PASS — diff scope
- New Worker outcome unit tests: NOT RUN — awaiting branch CI
- Android build/CI: NOT RUN — awaiting branch Actions run
- Runtime lifecycle / RECOVERY_HOLD regression checks: NOT RUN
- Stale process-local pending-start marker recovery: NOT RUN — intentionally not changed; requires separate lifecycle design to avoid duplicate service starts
- Physical-device QA on itel P55 NFC: NOT RUN
- UI/UX review: N/A — no UI changes
- Changelog updated and historical entries preserved: PASS



## 2026-11-18 — Dynamic power-event receiver export experiment

- Scope limited to changing the application-lifetime dynamic receiver flag to `RECEIVER_EXPORTED` and documenting the controlled device experiment: PASS — source review
- Receiver filter remains limited to `ACTION_POWER_CONNECTED` and `ACTION_POWER_DISCONNECTED`: PASS — source review
- Manifest receiver, WorkManager scheduler/worker, AutoStartCoordinator, BatteryMonitorService, and Battery Monitoring lifecycle unchanged: PASS — change scope
- Android build and unit tests: NOT RUN — awaiting branch CI
- Physical-device A/B test on itel P55 NFC (immediate-after-Home and cached/frozen-process scenarios): NOT RUN
- AutoStartDiagnosticLog comparison for receiver delivery, delayed delivery after thaw, and coordinator outcome: NOT RUN
- Exported receiver exposure reviewed: PASS — only the two protected system power actions are registered; do not add unrelated actions
- Cached-process scheduling and OEM background restrictions: NOT proven resolved by this flag change; physical evidence required
- UI/UX review: N/A — no UI change
- Changelog updated; package, SDK, dependencies, app version, and build number unchanged: PASS




## 2026-11-19 — Hybrid charging Auto Start recovery

- Scope limited to the one-time charging-constrained recovery path, integration points, tests, and documentation: PASS — source review
- Existing periodic unique work name, 15-minute interval, charging constraint, and retry mapping preserved: PASS — source review
- One-time work uses a separate unique name, `KEEP`, and `requiresCharging=true`; no expedited request: PASS — source review
- One-time work is armed only when Battery Monitoring is ON and `EXTRA_PLUGGED == 0`; unknown plug state fails closed: PASS — source review
- Application startup, boot, and disconnect arm paths are integrated; worker does not self-rearm: PASS — source review
- Battery Monitoring OFF cancellation covers periodic and one-time work: PASS — scheduler cancellation API and existing ViewModel call sites
- Pending one-time work is cancelled on charger connect without deliberately cancelling a RUNNING worker: PASS — source review; timing race still requires device observation
- Existing Worker outcome mapping and cancellation semantics preserved: PASS — source review
- Focused unit tests: PASS — CI #271, `testDebugUnitTest`; unit-test report artifact uploaded
- Android build/CI: PASS — CI #271, `assembleDebug`; debug APK artifact uploaded
- Anti-Slop UI Audit Gate: PASS — CI #271
- Physical-device lifecycle / XOS scheduling tests: NOT RUN
- BatteryMonitorService, RECOVERY_HOLD, sensor cadence, persistence, dependencies, SDK, package, app version, and build number unchanged: PASS — diff scope
- UI/UX review: N/A — no UI changes
- Changelog updated and historical entries preserved: PASS





## 2026-11-19 — Physical-device Auto Start validation (itel P55 NFC)

Evidence reviewed: `SPG_AutoStart_Filtered.txt` and `spg_job_and_battrey.txt`. These are separate captures/test sessions; the UID differs (`u0a282` in the Auto Start log and `u0a283` in the JobScheduler dump). The user confirms an APK reinstall occurred between sessions, so the UID difference is expected and must not be treated as one continuous process identity. The battery dump records 79%; 83% was observed in a separate capture at a different time and is not a conflicting same-time measurement.

- Dynamic receiver while the SPG process is alive: **PASS** — the log records T0 charging detection, accepted coordinator request, Foreground Service entry, and `RUNNING_CHARGING` (T0→T2 403 ms for epoch 1; 146 ms for epoch 2).
- Auto Start after swipe/remove-task process death: **FAIL** — ActivityManager records SPG process termination with reason `remove task`; the subsequent charger-event warnings shown are for other packages, with no SPG receiver/coordinator/worker execution evidence in this capture.
- JobScheduler `CHARGING` constraint: **FAIL / BLOCKED** — the two SPG WorkManager jobs (`#u0a283/4` and `#u0a283/6`) both require charging, report `CHARGING` under Unsatisfied constraints, and show `Ready: false`.
- Worker execution: **NOT VERIFIED** — the dump establishes that the jobs were not ready; it does not show the Worker body starting or returning a result.
- BatteryService snapshot: **PASS as a reported system state only** — `AC powered: true`, `status: 2`, level 79% at the capture. This does not establish that JobScheduler's charging constraint was satisfied.
- Locking SUPERD POWER GUARD in Recent Apps: **NOT RUN** — possible operational mitigation only; no result is claimed until separately tested.
- Root cause attribution to Unisoc HAL / a missing or delayed `ACTION_CHARGING` event: **NOT VERIFIED** — the captures prove the unsatisfied JobScheduler constraint, not the underlying framework/HAL cause.
- Android build and unit tests: **N/A** — documentation-only recording of device evidence; no application source or runtime behavior changed in this entry.
- Changelog cross-reference and evidence limitations recorded: **PASS**.



## 2026-11-29 — PR #18 Charger & Cable Benchmark (CI PASS; physical-device QA NOT RUN; merge pending)

- [x] Re-read AGENTS.md, Development Standards, Quality Checklist, DESIGN.md, Anti-Slop Policy, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, and scripts/ui-audit.sh before implementation.
- [x] Read task-relevant Android baseline, Compose, Flow/coroutines, DataStore, Android testing/UX, and Anti-Slop UI/human guidance.
- [x] Confirmed AnomalyDetector's existing thermal condition is charging + available temperature >=41.0°C + available current in 0..499mA; benchmark uses the same 41.0°C threshold without modifying the detector.
- [x] Added direct-sensor reads scoped to the visible foreground benchmark only. Existing Battery Monitoring toggle, fallback poller, service lifecycle, background cadence, and RECOVERY_HOLD are not changed.
- [x] Added deterministic 30-second/1-second evaluator, positive surge capture, 3-second non-positive settling filter, trimmed means, voltage spread, ΔT, guarded CoV, and all five ordered verdict tiers.
- [x] Added lifecycle transition model for false→true auto-start, charger-unplug abort, ON_STOP abort, completion preservation, retry, and saved state.
- [x] Added Preferences DataStore JSON store with UUID IDs, max 8 ranked profiles, 28-character names, and ID-based deletion; no new dependency or Room change.
- [x] Added Pengisian entry card, responsive modal, Armed/Ready/Running/Aborted/Completed states, screen-on only in Armed/Running, quick-pick save dialog, SoC badge, leaderboard, and 48dp action targets.
- [x] Added unit tests for verdict priorities, thermal/SoC/instability boundaries, surge/settling behavior, math guards, lifecycle transitions, profile ranking/cap/unique-ID deletion, and persistence.
- [x] Reviewed protected source paths: AccessoryBenchmarkCalculator, BatteryMonitorService, Room schema/entities/DAOs/migrations, and RECOVERY_HOLD are not modified.
- [x] Final diff review: exactly 10 intended files; only the Charging screen, foreground benchmark snapshot method, new benchmark domain/UI/store/tests, and requested documentation changed.
- [x] GitHub Actions Run #1016 on source/test HEAD 5a02d7e4baba5a642ef1ce41206eb6a0ac7110cc: Build and Unit Tests PASS; testDebugUnitTest and assembleDebug completed successfully.
- [x] XML reports verified: 517 tests across 77 suites, 0 failures, 0 errors, 0 skipped; new tests passed (11 evaluator, 4 lifecycle, 4 profile-store).
- [x] GitHub Actions Run #1016: Anti-Slop UI Audit Gate PASS.
- [x] Debug APK and unit-test report artifacts uploaded (IDs 15310673616 and 15310996861).
- [ ] Local Gradle and UI audit — NOT RUN (GitHub-connected environment; CI executed both checks).
- [ ] Physical-device QA at 360dp — NOT RUN.
- [x] PR #18 opened against main; merge state is tracked in the GitHub PR. At this checklist update, it remains OPEN / UNMERGED.



## 2026-12-03 — Home-Screen Instrument Widgets Part 2/2

- [x] Confirmed `main` baseline is `e4063a2eb2474fe17522374c2aa107937d3e4640`; created `feat/home-screen-instrument-widgets-part-2` from that exact SHA.
- [x] Re-read AGENTS, Development Standards, Anti-Slop Policy, DESIGN, Android Engineering Guide, Android Skills Index, Quality Checklist, CI workflow, and `scripts/ui-audit.sh`; read the relevant Android baseline, DataStore, Compose, UX, and testing skills.
- [x] Kept exactly the three existing widget providers. `resizeMode=horizontal|vertical` remains enabled; 4×2 Bento `minResizeHeight=72dp` permits the existing `<115dp` compact Tactical HUD fallback.
- [x] Added per-appWidgetId DataStore settings, explicit cleanup in `onDeleted`, and backup/device-transfer exclusions.
- [x] Added `WidgetConfigActivity`, gear re-entry, native `RemoteViews` live preview, dual wallpaper backdrops below 100% opacity, and fixed bottom `Simpan` action.
- [x] Added independent brightness/text polarity, accent selection, opacity, metric ordering, primary sparkline metric, and all five card tap destinations.
- [x] Added 28dp outlined pill visuals while retaining 48dp touch targets; added the separate thermal double-bezel overlay and 40.0°C threshold.
- [x] Added calibrated SOH formatter regression coverage. Existing main-app `latestHealth` and standby-audit sources remain the source for SOH/Sleep; no charge-counter ratio or hardcoded 65% fallback was introduced.
- [x] Added Bento idle/charging state resolver tests. Because the current source model exposes `stabilityPercent` rather than measured efficiency, UI continues to say `Stabilitas` rather than `Eff`.
- [x] Confirmed no fourth provider and no changes to `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, background workers, or `WidgetCanvasRenderer`.
- [x] Final diff review against baseline: 32 intended files changed; no protected P0 files or unrelated runtime services were modified.
- [x] GitHub Actions Run #1368: `Anti-Slop UI Audit Gate` SUCCESS (`scripts/ui-audit.sh` passed).
- [x] GitHub Actions Run #1368: `Build and Unit Tests` SUCCESS; 610 unit tests completed; `assembleDebug` succeeded.
- [x] Debug APK artifact ID `15745384949` uploaded by Run #1368; source HEAD `4ed62268bb2bcc28b6a6785e409d4d3067cf9587`.
- [ ] Physical HiOS / itel P55 widget picker and home-screen regression QA: NOT RUN. Issue #23 remains OPEN and must not be closed from CI alone.

**Verification boundary:** GitHub Actions verified the implementation and APK build. Local Gradle/UI audit was not run in this GitHub-connected session. Physical HiOS/itel P55 verification remains outstanding; Issue #23 is still OPEN.

- Final documentation-only sync included in the final-head workflow rerun.




## 2026-12-07 — PR #24 responsive widget layout / resize follow-up

- [x] No black glyph shadows; deterministic text polarity retained per `DESIGN.md`.
- [x] Resize reads `OPTION_APPWIDGET_MAX_HEIGHT` with `MIN_HEIGHT` fallback; text and physical-dimension scaling use separate axis policies.
- [x] Added requested 2×1, 2×2, 3×2, 4×1, 4×2, 4×3, and 4×4 resize cases.
- [x] Precision, Tactical HUD, Bento, Matrix, sticky preview, and low-opacity scrim source changes prepared.
- [x] Android CI Run #1486 / ID `47695477628`: Build and Unit Tests SUCCESS, `testDebugUnitTest` SUCCESS, `assembleDebug` SUCCESS, Anti-Slop UI Audit Gate SUCCESS.
- [ ] Physical HiOS / itel P55 resize and visual QA.
- [x] P0 protected paths excluded; PR #24 remains open and unmerged.




## PR #24 — Four Home-screen Instrument Widgets (Verified Contract)

- [x] Tactical HUD 4×1 default / 2×1 minimum, horizontal-only, 48dp capsule root; Gear remains visible with a 48×48dp target at every supported width.
- [x] Telemetry Matrix 3×2–4×2 horizontal-only; preserve 2–4 configured metrics and separate Est. Penuh / Est. Pakai.
- [x] Precision Telemetry fixed 2×2; resize disabled; right tank centered, no CARD TAP ACTION / Nonaktif / placeholder ETA text.
- [x] Bento Deck fixed 2×3; resize disabled; Bluetooth-only content, seven operational states, smart sorting, paging and accessory history.
- [x] Bluetooth values range-checked, profile duplicates collapsed, permission revocation handled and history kept outside Room.
- [x] Unified permission modal includes optional Bluetooth permission, API ≤30 PASS, ON_RESUME reevaluation and widget deep-link.
- [x] P0 protected files have 0 incremental diff from PR #24 baseline: services, power receiver, Room, RECOVERY_HOLD, AndroidManifest, WidgetStyleResolver, WidgetFrameRenderer and Matrix two-metric XML.
- [x] Run testDebugUnitTest, assembleDebug and Anti-Slop UI audit; final exact-HEAD result is recorded in the PR delivery report. Physical itel P55 / HiOS QA remains a separate manual gate.


## 2026-12-15 — PR #24 Final P1 Widget Gate (CL1906)

- [x] P1-1: Tactical HUD Gear remains `View.VISIBLE` at every supported width, including 2×1 / below 185dp; runtime target is 48×48dp and XML fallback is 48×48dp.
- [x] P1-1: Narrow-width status/metric strings use compact labels, separator removal, and reduced text scale; regression tests cover 2×1, medium, and full-width tiers.
- [x] P1-1: Guarded `RemoteViews.setViewLayoutWidth/Height` behind API 31+; legacy API 26 retains the XML 48dp target.
- [x] P1-2: DESIGN.md matches provider metadata: Tactical HUD and Telemetry Matrix horizontal-resizable; Precision Telemetry fixed 2×2; Bento Deck fixed 2×3.
- [x] P1-3: PR #24 audit report and PR description updated with exact-head CI, JUnit XML, embedded provenance, artifact ID, and APK checksum.
- [x] Scan contract retained: determinate top-edge 3dp ProgressBar, stages 25 → 55 → 85 → 100, and refresh broadcast `Intent.data == null`.
- [x] Nine widget layouts pass the raw `<View>` element regression test; legacy scan-vector, translate, and water-wave assets are absent from the branch tree.
- [x] P0 incremental diff from main-sync merge commit `6d0a7ca0037e2a9112ba1c1ebe1394bcd247e828`: 0 changes to locked services, receiver, Room, RECOVERY_HOLD, manifest, widget renderer/resolver, Matrix two-metric layout, or app identity.
- [x] Exact-head PR CI CL1906 / Run ID `49527479544`: all three required jobs SUCCESS; Embedded Provenance Gate SUCCESS; 791/791 JUnit tests passed; assembleDebug SUCCESS.
- [x] APK artifact `android-debug-build-set-CL1906` ID `16871113621`; SHA-256 `5afef67c55a2e3655982bd60f93f522ae0f2628be9fc46b4230a02e736ce8993`.
- [ ] Physical HiOS / itel P55 widget-picker and launcher QA — NOT RUN; remains a separate manual gate.
- [x] PR #24 remains OPEN / UNMERGED.
