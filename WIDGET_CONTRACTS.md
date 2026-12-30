# Widget Contracts — Superd Guard

## Baseline metadata

| Field | Verified baseline value |
|---|---|
| Product | Superd Guard |
| Application label | `Superd Guard` |
| applicationId | `com.superdenot.superdguard` |
| namespace | `com.superdenot.powerguard` |
| versionName | `1.0.0` |
| versionCode | `1` |
| Baseline commit | `2107bc53c24742a5ac7994a4b00e84d5a184ae7a` (`2107bc5`) |
| Baseline CI | CL2297, Run ID `51745796441`, SUCCESS |
| Initial working branch | `fix/diagnostik-from-cl2297` |

All file paths and behavior notes below describe the baseline commit, not a later branch state.

## Widget ownership matrix

| Widget contract | Launcher label / in-widget heading | Provider | Status |
|---|---|---|---|
| Status Strip | Launcher label: `4×1 Status Strip`; tiers: 2×1 / 3×1 / 4×1 | `TacticalHudWidgetProvider` | **TERKUNCI (FROZEN) — READ-ONLY** at CL2297 |
| DIAGNOSTIK / Telemetry Matrix | Launcher label: `SPG Telemetry Matrix`; header: `DIAGNOSTIK` | `TelemetryMatrixWidgetProvider` | **TERKUNCI (FROZEN) — READ-ONLY at CL2347** |
| SPG BATERAI / Precision Telemetry | Launcher label: `SPG Precision Telemetry`; header: `SPG BATERAI` | `PrecisionTelemetryWidgetProvider` | **DRAFT — MENYUSUL** |
| AKSESORIS / Device & TWS Battery Hub | Launcher label: `SPG Device & TWS Battery Hub`; header: `AKSESORIS` | `BentoDeckWidgetProvider` | **TERKUNCI (FROZEN) — READ-ONLY at CL2361** |

## 1. Status Strip — frozen ownership

### Exclusive files — zero-diff zone

The following files are exclusive to the Tactical HUD Status Strip at CL2297 and must remain byte-for-byte unchanged when another widget is being changed:

1. `app/src/main/java/com/superdenot/powerguard/ui/widget/TacticalHudWidgetProvider.kt`
2. `app/src/main/res/xml/widget_tactical_hud_info.xml`
3. `app/src/main/res/layout/widget_tactical_hud.xml`
4. `app/src/main/res/layout/widget_tactical_hud_preview.xml`
5. `app/src/main/res/drawable-nodpi/widget_preview_tactical_hud.png`
6. `app/src/main/res/drawable/ic_widget_battery_capsule.xml` (used by the Status Strip static preview layout).
7. `app/src/main/res/drawable/widget_preview_hud_signal.xml` (HUD-named legacy resource; no baseline code reference found).
8. `app/src/main/res/drawable/widget_preview_hud_surface.xml` (HUD-named legacy resource; no baseline code reference found).

There is no separate Status Strip-only test file in the baseline. The Status Strip regression coverage is embedded in mixed widget test files listed below.

HUD-named resources `app/src/main/res/drawable/widget_preview_hud_signal.xml` and `app/src/main/res/drawable/widget_preview_hud_surface.xml` exist, but GitHub code search at the baseline returned no code references to either resource. They are included in the conservative zero-diff set because their names identify them as HUD preview assets, despite no baseline code references being found. Do not delete or repurpose them as part of unrelated work.

### Shared / mixed files — locked Status Strip entries and behavior

For all files below, changes for another widget must be isolated. Do not change Status Strip-owned values, names, default visibility, rendering, refresh cadence, or behavior. Add separate resources/helpers or new entries instead.

| Shared path | Status Strip-owned contract to lock |
|---|---|
| `app/src/main/AndroidManifest.xml` | Receiver `.ui.widget.TacticalHudWidgetProvider`; label `@string/widget_tactical_name`; metadata `@xml/widget_tactical_hud_info`. Also preserve the shared `.ui.widget.WidgetConfigActivity` activity declaration (exported, empty task affinity, exclude-from-recents, widget-config theme), its use as `android:configure` in widget metadata, and `.receiver.WidgetPowerEventReceiver` registration with `ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED` (event-only refresh; not monitoring lifecycle). |
| `app/src/main/res/values/strings.xml` | `widget_tactical_name` = `4×1 Status Strip`; `widget_tactical_description`; shared `app_name` is `Superd Guard` (not Status Strip-owned, but note branding discrepancy below). |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetFrameRenderer.kt` | Shared native surface/rim bitmap renderer called by `InstrumentWidgetProvider.baseViews()`; preserve frame geometry, alpha, and rendering defaults consumed by Tactical HUD. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTankGaugeRenderer.kt` | Shared battery tank bitmap renderer used by Tactical HUD 4×1 and Precision Telemetry; preserve Tactical HUD 4×1 dimensions, colors, and stroke defaults. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetDeepLinkContract.kt` | Preserve `EXTRA_WIDGET_ACTION`, `EXTRA_OPEN_PERMISSIONS`, `ACTION_OVERVIEW`, `ACTION_CHARGING`, `ACTION_ANALYSIS`, `ACTION_POPUP_DETECTOR`, `ACTION_CHARGER_BENCHMARK_30D`, `ACTION_CHARGER_BENCHMARK`, `Action`, `createPermissionIntent()`, `createIntent()`, `createPendingIntent()`, and `consumeAction()`; these define shared card-tap and Gear navigation behavior. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetSkin.kt` | Shared skin/preset mapping consumed by widget configuration; preserve how existing Status Strip brightness, accent, opacity, and frame preferences resolve. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/InstrumentWidgetProvider.kt` | Shared provider lifecycle (`onUpdate`, resize/options update, deletion cleanup) and `baseViews(...)`: surface/rim defaults, Gear text/content description, Gear configuration PendingIntent, card tap action. Do not change shared defaults in a way that changes Tactical HUD. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetResizeScale.kt` | `TacticalHudTier`, `TacticalHudTierResolver.resolve()`, API 31+ size selection, pre-31 orientation fallback, and candidate boundaries: below 200dp = 2×1, 200–294dp = 3×1, 295dp+ = 4×1. The rest of this file is shared resize support. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTelemetrySnapshot.kt` | Status and signed metric formatting: `batteryChargeLabel()`, `currentForStatus()`, `powerForStatus()`, `tacticalHudCompactStatus()`, `tacticalHudCompactCurrentAndTemperature()`, `tacticalHudCompactPowerAndVoltage()`, `tacticalHudCompactEta()`; preserve shared normalization and formatter output relied on by Status Strip. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfigActivity.kt` | Preserve `widgetPreviewHeightDp()` Tactical HUD value (`48`), `tacticalHudConfigTitle()`, `resolveWidgetConfigTarget()` supported-provider set, Tactical HUD branch in `renderConfiguration()`, and shared preview/config lifecycle. The activity chooses the configuration title/preview; it does not override provider runtime visibility of `%`, tank, or Gear. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfig.kt` | Tactical HUD branch in `WidgetConfig.forProvider()` and its first-run metric defaults. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfigStore.kt` | `observe(appWidgetId)`, `read(appWidgetId)`, `save(appWidgetId, config)`, `delete(appWidgetIds)`, `writeConfig()`, `decode()`, and `key(id, suffix)`. Preserve per-widget key suffixes `brightness`, `accent`, `opacity`, `metrics`, `visible_metrics`, `sparkline`, `tap_action`, `frame_style`, and `schema_version`, including current defaults and schema version `1`. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetStyleResolver.kt` | Shared brightness, contrast, opacity, and frame-style resolution consumed by Tactical HUD; preserve Status Strip defaults. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetPalette.kt` | Shared palette tokens and color resolution consumed by Tactical HUD; preserve existing palette names, values, and fallback behavior. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetSnapshotStore.kt` | Shared telemetry snapshot persistence and refresh requests consumed by Tactical HUD. Preserve its existing data semantics. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTelemetryObserver.kt` | Shared observation/sampling lifecycle and snapshot publication. Preserve Status Strip update behavior. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetRefreshDispatcher.kt` | Tactical HUD provider registration in the shared refresh dispatch set and its refresh behavior. |
| `app/src/main/java/com/superdenot/powerguard/receiver/WidgetPowerEventReceiver.kt` | Preserve `onReceive()` handling for `Intent.ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED`, pinned-widget guard, monotonic sample boundary, `WidgetSnapshotStore.updateTelemetry(forceImmediate = true)`, `WidgetTelemetryObserver.ensureStarted()`, and failure fallback refresh. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetProviderRemoteViewsTest.kt` | Mixed Robolectric coverage. Status Strip methods include `tacticalHudUsesSpAndBoundsTextAtLargeSystemFontScale()` (lines 820–837), `tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers()` (838–916), `tacticalHudStatusAndMetricRowsAreCenteredAndStatusSeparatorExistsAcrossAllTiers()`, `tacticalHudCentersFullWidthRowsUsesMonotonicTypographyAndAvoidsLongPayloadClipping()`, `gearVisibilityFollowsTacticalHudWidthTierAndOtherWidgetContracts()`, `tacticalStatusStripUsesFullCanonicalStatusLabelsAcrossAllWidthTiers()`, `tacticalStatusStripHidesEtaAndSeparatorWhenChargingEtaIsUnavailable()`, and `tacticalStatusStripTierVisibilityCenteringAndCompactInsetsAreStable()`. Preserve all assertions and original render path. The two adjacent font/visibility ranges are disjoint; line 838 belongs only to the second test (the previous range notation overlapped at 838). |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetResizeScaleTest.kt` | Mixed tests for Tactical HUD metadata, tier resolver, width boundaries, and common resize behavior. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetSnapshotAndFormatterTest.kt` | Mixed tests for Status Strip preview/metadata and formatter output, plus shared widget formatters. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetBluetoothAndResizeTest.kt` | Mixed tests that verify all four providers' metadata and resize envelopes. |

Shared resources currently present at baseline include `strings.xml`; the resource tree contains no `colors.xml` or `dimens.xml`. `widget_diagnostic_dimensions.xml` is DIAGNOSTIK-specific, not a Status Strip resource. Do not create shared color/dimension tokens for a new widget by repurposing Tactical HUD defaults.

### Status Strip 2×1 invariants — baseline audit

**Result: PASS for runtime 2×1 rendering at CL2297.**

| Invariant | Baseline evidence | Result |
|---|---|---|
| No visible battery percentage (`%`) | `TacticalHudWidgetProvider.kt` sets `hud_battery_percent` to `View.GONE` when compact; verified by `tacticalHudUsesSpAndBoundsTextAtLargeSystemFontScale()` (820–837), `tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers()` (838–916), and `tacticalStatusStripTierVisibilityCenteringAndCompactInsetsAreStable()`. | PASS |
| No visible gauge / tank | `TacticalHudWidgetProvider.kt` sets `hud_battery_tank` to `View.VISIBLE` only for 4×1 and `View.GONE` for 2×1/3×1; the named tier Robolectric tests verify this. | PASS |
| No visible Gear icon | `TacticalHudWidgetProvider.kt` sets `widget_settings_button` to `View.GONE` when compact; verified by `tacticalHudUsesSpAndBoundsTextAtLargeSystemFontScale()`, `tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers()`, and `gearVisibilityFollowsTacticalHudWidthTierAndOtherWidgetContracts()`. | PASS |

The shared runtime layout still declares the tank, percentage, and Gear views (`widget_tactical_hud.xml`); the 2×1 provider explicitly makes all three `View.GONE`. This is an absolute runtime invariant, not a preference: no value selected in `WidgetConfigActivity`, no preview state, and no shared configuration option may make `%`, the tank/gauge, or Gear visible in 2×1. Keep `View.GONE`; do not substitute `View.INVISIBLE`.

The static launcher preview (`widget_tactical_hud_preview.xml`) depicts the default 4×1 capsule (battery icon, 79%, two telemetry rows, Gear). It is not a 2×1 runtime rendering. Do not use that static 4×1 preview as evidence of 2×1 visibility.

### Status Strip all-tier behavior frozen at CL2297

- 2×1 / 3×1 / 4×1 width candidates resolve at 200dp and 295dp boundaries.
- Both telemetry rows are centered across all tiers.
- Row 1: canonical charge status, signed current, and temperature.
- Row 2: signed power and voltage; charging ETA appears only when a valid charging estimate exists.
- ETA value and separator are both `View.GONE` when no numeric charging ETA is available.
- Canonical status strings remain `Charging`, `Discharging`, `Full`, `Not Charging`, and `Unknown`.
- Tank is shown only on 4×1; percentage and Gear are hidden on 2×1, shown on 3×1 and 4×1. Tank remains hidden on 3×1.
- The status row's formatting, signs, typography, insets, and no-clipping assertions are frozen.

## 2. DIAGNOSTIK / Telemetry Matrix

- Provider class: `com.superdenot.powerguard.ui.widget.TelemetryMatrixWidgetProvider`.
- Launcher label: `@string/widget_matrix_name` = `SPG Telemetry Matrix`; in-widget header: `DIAGNOSTIK`.
- Metadata: `app/src/main/res/xml/widget_telemetry_matrix_info.xml`.
- Primary layout: `app/src/main/res/layout/widget_telemetry_matrix.xml`.
- Compact 2×2 layout: `app/src/main/res/layout/widget_telemetry_matrix_two.xml`.
- Dedicated DIAGNOSTIK dimensions: `app/src/main/res/values/widget_diagnostic_dimensions.xml` (`widget_diagnostic_outer_radius`).
- Runtime usage of `widget_telemetry_matrix_two.xml`: **YES**. At baseline `2107bc5`, `TelemetryMatrixWidgetProvider.createRemoteViews()` selects `R.layout.widget_telemetry_matrix_two` when exactly two metrics are selected and the resolved footprint is `DiagnosticWidgetFootprint.TWO_BY_TWO` (`hero && compact`). It is not preview-only.
- Preview layout: `app/src/main/res/layout/widget_telemetry_matrix_preview.xml`.
- Preview image: `app/src/main/res/drawable-nodpi/widget_measurements_preview.png`.
### Frozen ownership — zero-diff zone

<badge>TERKUNCI (FROZEN) — READ-ONLY at CL2347</badge>

DIAGNOSTIK / Telemetry Matrix is frozen at the physically QA-approved CL2347 baseline. This section is a **frozen ownership / zero-diff zone**. Do not modify its exclusive files, layout contract, sizing thresholds, text, visibility, or rendering behavior unless repository owner `SUPPERDENOT` explicitly unlocks the named scope.

| Baseline field | Verified value |
|---|---|
| Commit | `eafafff59153c167f6429c49dac9812b53d7bbd8` (`CL2347`) |
| CI Run ID | `52505146833` |
| JUnit | `830/830 PASS` |
| Required CI gates | `3/3 SUCCESS` |
| APK SHA-256 | `8e1c38b345a5a49f8fa2bb5aff40c70f201acb1c9f9dc12e30aeb489529719c2` |
| Physical QA approval | `SUPPERDENOT` — `2026-12-29` |

#### Frozen layout and rendering contract

- Header and Gear reservation: `22dp` (`48×22dp`).
- Three-line content (`label` + `status` + `subtitle`) uses `wrap_content`, compact vertical centering, `margin 1dp`, and `includeFontPadding="false"`.
- The `"tersisa"` row remains `VISIBLE`.
- Estimate label by available width:
  - `4-cell` below `220dp` (narrow `2×2`) → `Hitung...`.
  - Starting at `220dp` (`3×2` and `4×2`), plus `3-cell` bottom / `2-cell` → `Menghitung...` using native autosize.

#### Exclusive files — zero-diff zone

The following DIAGNOSTIK-owned files must remain byte-for-byte unchanged during work on other widgets and must not be modified while this contract is frozen:

1. `app/src/main/java/com/superdenot/powerguard/ui/widget/TelemetryMatrixWidgetProvider.kt`
2. `app/src/main/java/com/superdenot/powerguard/ui/widget/DiagnosticWidgetSupport.kt`
3. `app/src/main/res/layout/widget_telemetry_matrix.xml`
4. `app/src/main/res/layout/widget_telemetry_matrix_two.xml`
5. `app/src/main/res/xml/widget_telemetry_matrix_info.xml`
6. `app/src/main/res/layout/widget_telemetry_matrix_preview.xml`
7. `app/src/main/res/values/widget_diagnostic_dimensions.xml`
8. `app/src/main/res/drawable-nodpi/widget_measurements_preview.png`

**Status:** `TERKUNCI (FROZEN) — READ-ONLY at CL2347`. Any future change requires explicit owner authorization to unlock the specific file(s) or behavior; unrelated widget work must preserve this zero-diff zone.

## 3. SPG BATERAI / Precision Telemetry

- Provider class: `com.superdenot.powerguard.ui.widget.PrecisionTelemetryWidgetProvider`.
- Launcher label: `@string/widget_precision_name` = `SPG Precision Telemetry`; in-widget header is set to `SPG BATERAI` by the provider.
- Metadata: `app/src/main/res/xml/widget_precision_telemetry_info.xml`.
- Layout: `app/src/main/res/layout/widget_precision_telemetry.xml`.
- Preview layout: `app/src/main/res/layout/widget_precision_telemetry_preview.xml`.
- Preview image: `app/src/main/res/drawable-nodpi/widget_preview_precision.png`.
- Status: **DRAFT — MENYUSUL**.

## 4. AKSESORIS / Device & TWS Battery Hub

- Provider class: `com.superdenot.powerguard.ui.widget.BentoDeckWidgetProvider`.
- Launcher label: `@string/widget_bento_name` = `SPG Device & TWS Battery Hub`; in-widget header: `AKSESORIS`.
- Metadata: `app/src/main/res/xml/widget_bento_deck_info.xml`.
- Layout: `app/src/main/res/layout/widget_bento_deck.xml`.
- Preview layout: `app/src/main/res/layout/widget_bento_deck_preview.xml`.
- Preview image: `app/src/main/res/drawable-nodpi/widget_preview_bento_deck.png`.

### Frozen ownership — zero-diff zone

<badge>TERKUNCI (FROZEN) — READ-ONLY at CL2361</badge>

AKSESORIS / Device & TWS Battery Hub is frozen after physical-device QA approval at CL2361. This section is a **frozen ownership / zero-diff zone**. Do not modify its exclusive files, layout contract, Bluetooth empty-state copy, visibility rules, action targets, or rendering behavior unless repository owner `SUPPERDENOT` explicitly unlocks the named scope.

| Baseline field | Verified value |
|---|---|
| Commit | `a8f8291af57b6f8b9c6039a67c98d8fe349f4774` (`CL2361`) |
| CI Run ID | `52727321798` |
| Physical QA approval | `SUPPERDENOT` — `2026-12-30` |

#### Frozen layout and rendering contract

- Header height: `36dp`.
- Refresh and Gear action targets: `24×36dp` each, with ripple feedback from `bg_widget_bento_action_ripple.xml`.
- Bluetooth-disabled empty state uses `maxLines="2"` and exactly these two lines, without a literal backslash-n sequence or ellipsis:
  - `Bluetooth sedang mati.`
  - `Nyalakan untuk lihat aksesori.`
- Single connected accessory with no exposed battery percentage: Bluetooth icon remains clean at `22dp`; `hub_accessory_single_percent` (em-dash placeholder `—`) is `View.GONE`.
- Two-device mode: divider is hidden.
- Three-device mode: content remains exactly three rows with two dividers.

**Status:** `TERKUNCI (FROZEN) — READ-ONLY at CL2361`. Any future change requires explicit owner authorization to unlock the specific file(s) or behavior; unrelated widget work must preserve this zero-diff zone.

## Change isolation and unlock protocol

1. Before work on DIAGNOSTIK, SPG BATERAI, or AKSESORIS, read this file, `AGENTS.md`, `DESIGN.md`, and the applicable guidance under `docs/engineering/` (including development standards and anti-slop policy when relevant). Treat these documents as required project constraints before editing.
2. Keep all eight (8) Status Strip-exclusive files above at zero diff. On local work, inspect `git diff --stat 2107bc53c24742a5ac7994a4b00e84d5a184ae7a -- <exclusive paths>`; on API-only work, compare `2107bc53c24742a5ac7994a4b00e84d5a184ae7a` with the candidate and verify none of the exclusive paths appears in `files[]`.
3. On every shared/mixed file that appears in `files[]` while another widget is being changed, attach a concise per-file hunk summary identifying the changed functions/entries and explaining, with baseline-to-candidate evidence, why Status Strip default values, visibility, rendering, refresh, configuration, and behavior remain unchanged. A bare statement that the change is isolated is insufficient. Changes to DIAGNOSTIK must also include regression evidence that SPG BATERAI and AKSESORIS behavior remains unchanged; include relevant test names/results for all affected provider families.
4. On shared/mixed files, preserve the Status Strip-owned functions, keys, values, visibility, provider registration, and default behavior listed above. Add new isolated functions/resources/entries for other widgets.
5. Never delete, skip, suppress, loosen, or reroute existing CL2297 tests. Add regression tests for new widget behavior without reducing prior coverage.
6. A widget may be proposed for **TERKUNCI** only after all of the following minimum conditions are met: (a) Android CI is green on all three required gates — Changelog Validation, Anti-Slop UI Audit Gate, and Build, Unit Tests & APK Provenance; (b) zero-regression automated tests cover every supported size tier and relevant system font-scale cases, with the pre-existing suite preserved; and (c) **SUPPERDENOT** has reviewed and explicitly approved physical-phone QA results for the widget. CI success alone does not satisfy physical QA approval.
7. Only repository owner **SUPPERDENOT** may change a widget's status to or from **TERKUNCI**. A task request from the owner must explicitly name the widget to unlock. No agent may infer permission to unlock from a request to work on a different widget.
8. Any unlock must be explicit, scoped to named paths/behaviors, and recorded in a follow-up commit. It does not implicitly unlock the other widget contracts.

## Branding note — baseline spelling

At baseline `2107bc5`, `app/src/main/res/values/strings.xml` defines `app_name` as `Superd Guard`. The generated build provenance label in `app/build.gradle.kts` also records `Superd Guard`. The repository `README.md` instead says the intended launcher name is `SuperD Guard`. This is a documentation/branding capitalization discrepancy; the Android resource and build provenance values are the verified runtime/build values. Do not silently normalize either spelling as part of unrelated widget work.

## Status Strip provider metadata — frozen baseline

`app/src/main/res/xml/widget_tactical_hud_info.xml` has these baseline values:

| Attribute | Value |
|---|---|
| `android:minWidth` | `250dp` |
| `android:minHeight` | `40dp` |
| `android:targetCellWidth` | `4` |
| `android:resizeMode` | `horizontal` |

The same metadata also declares `minResizeWidth=140dp`, `minResizeHeight=40dp`, `maxResizeWidth=360dp`, `maxResizeHeight=56dp`, `targetCellHeight=1`, `updatePeriodMillis=0`, and `widgetFeatures=reconfigurable`. These metadata values are frozen with the exclusive provider metadata file.

## Unlock log

| Tanggal | Widget | Path/Perilaku | Alasan | Commit/CI | Persetujuan `SUPPERDENOT` |
|---|---|---|---|---|---|
|  |  |  |  |  |  |
