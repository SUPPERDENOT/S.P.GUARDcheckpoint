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
| DIAGNOSTIK / Telemetry Matrix | Launcher label: `SPG Telemetry Matrix`; header: `DIAGNOSTIK` | `TelemetryMatrixWidgetProvider` | **DRAFT — AKTIF DIKERJAKAN** |
| SPG BATERAI / Precision Telemetry | Launcher label: `SPG Precision Telemetry`; header: `SPG BATERAI` | `PrecisionTelemetryWidgetProvider` | **DRAFT — MENYUSUL** |
| AKSESORIS / Device & TWS Battery Hub | Launcher label: `SPG Device & TWS Battery Hub`; header: `AKSESORIS` | `BentoDeckWidgetProvider` | **DRAFT — MENYUSUL** |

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
| `app/src/main/AndroidManifest.xml` | Receiver `.ui.widget.TacticalHudWidgetProvider`; label `@string/widget_tactical_name`; metadata `@xml/widget_tactical_hud_info` (baseline lines 86–97). |
| `app/src/main/res/values/strings.xml` | `widget_tactical_name` = `4×1 Status Strip`; `widget_tactical_description` (lines 6–7). |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetFrameRenderer.kt` | Shared native surface/rim bitmap renderer called by `InstrumentWidgetProvider.baseViews()`; preserve frame geometry, alpha, and rendering defaults consumed by Tactical HUD. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTankGaugeRenderer.kt` | Shared battery tank bitmap renderer used by Tactical HUD 4×1 and Precision Telemetry; preserve Tactical HUD 4×1 dimensions, colors, and stroke defaults. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetDeepLinkContract.kt` | Shared card-tap action mapping and PendingIntent contract used by `InstrumentWidgetProvider.baseViews()`; preserve Tactical HUD configured tap behavior. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetSkin.kt` | Shared skin/preset mapping consumed by widget configuration; preserve how existing Status Strip brightness, accent, opacity, and frame preferences resolve. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/InstrumentWidgetProvider.kt` | Shared provider lifecycle (`onUpdate`, resize/options update, deletion cleanup) and `baseViews(...)`: surface/rim defaults, Gear text/content description, Gear configuration PendingIntent, card tap action. Do not change shared defaults in a way that changes Tactical HUD. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetResizeScale.kt` | `TacticalHudTier`, `TacticalHudTierResolver.resolve()`, API 31+ size selection, pre-31 orientation fallback, and candidate boundaries: below 200dp = 2×1, 200–294dp = 3×1, 295dp+ = 4×1. The rest of this file is shared resize support. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTelemetrySnapshot.kt` | Status and signed metric formatting: `batteryChargeLabel()`, `currentForStatus()`, `powerForStatus()`, `tacticalHudCompactStatus()`, `tacticalHudCompactCurrentAndTemperature()`, `tacticalHudCompactPowerAndVoltage()`, `tacticalHudCompactEta()`; preserve shared normalization and formatter output relied on by Status Strip. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfigActivity.kt` | `widgetPreviewHeightDp()` Tactical HUD case; `tacticalHudConfigTitle()`; supported-provider list; Tactical HUD title selection; generic preview/config lifecycle. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfig.kt` | Tactical HUD branch in `WidgetConfig.forProvider()` and its first-run metric defaults. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetConfigStore.kt` | Shared per-widget configuration persistence; do not change existing Status Strip saved defaults or keys. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetStyleResolver.kt` and `WidgetPalette.kt` | Shared brightness, palette, contrast, opacity, and frame-style defaults consumed by Tactical HUD. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetSnapshotStore.kt` | Shared telemetry snapshot persistence and refresh requests consumed by Tactical HUD. Preserve its existing data semantics. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetTelemetryObserver.kt` | Shared observation/sampling lifecycle and snapshot publication. Preserve Status Strip update behavior. |
| `app/src/main/java/com/superdenot/powerguard/ui/widget/WidgetRefreshDispatcher.kt` | Tactical HUD provider registration in the shared refresh dispatch set and its refresh behavior. |
| `app/src/main/java/com/superdenot/powerguard/receiver/WidgetPowerEventReceiver.kt` | Shared charger connect/disconnect event refresh path used by Tactical HUD. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetProviderRemoteViewsTest.kt` | Mixed Robolectric tests for Status Strip visibility, all-tier telemetry, centering, typography, clipping, ETA, canonical status, signs, Gear, and other widgets. Keep all existing assertions and original render path. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetResizeScaleTest.kt` | Mixed tests for Tactical HUD metadata, tier resolver, width boundaries, and common resize behavior. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetSnapshotAndFormatterTest.kt` | Mixed tests for Status Strip preview/metadata and formatter output, plus shared widget formatters. |
| `app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetBluetoothAndResizeTest.kt` | Mixed tests that verify all four providers' metadata and resize envelopes. |

Shared resources currently present at baseline include `strings.xml`; the resource tree contains no `colors.xml` or `dimens.xml`. `widget_diagnostic_dimensions.xml` is DIAGNOSTIK-specific, not a Status Strip resource. Do not create shared color/dimension tokens for a new widget by repurposing Tactical HUD defaults.

### Status Strip 2×1 invariants — baseline audit

**Result: PASS for runtime 2×1 rendering at CL2297.**

| Invariant | Baseline evidence | Result |
|---|---|---|
| No visible battery percentage (`%`) | `TacticalHudWidgetProvider.kt:124` sets `hud_battery_percent` to `View.GONE` when compact; Robolectric checks in `WidgetProviderRemoteViewsTest.kt:820–838` and `:838–860`. | PASS |
| No visible gauge / tank | `TacticalHudWidgetProvider.kt:122` sets `hud_battery_tank` to `View.GONE` except the 4×1 tier; same Robolectric tier tests verify compact is GONE. | PASS |
| No visible Gear icon | `TacticalHudWidgetProvider.kt:125` sets `widget_settings_button` to `View.GONE` when compact; Robolectric test `WidgetProviderRemoteViewsTest.kt:820–838` verifies it. | PASS |

The shared runtime layout still declares the tank, percentage, and Gear views (`widget_tactical_hud.xml:17–18,52`); the 2×1 provider explicitly makes all three `View.GONE`. This is compliant with the invariant. Do not substitute `View.INVISIBLE`.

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
- Preview layout: `app/src/main/res/layout/widget_telemetry_matrix_preview.xml`.
- Preview image: `app/src/main/res/drawable-nodpi/widget_measurements_preview.png`.
- Status: **DRAFT — AKTIF DIKERJAKAN**. Keep all changes DIAGNOSTIK-scoped and do not modify Status Strip-exclusive paths or shared locked defaults.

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
- Status: **DRAFT — MENYUSUL**.

## Change isolation and unlock protocol

1. Before work on DIAGNOSTIK, SPG BATERAI, or AKSESORIS, read this file and `AGENTS.md`.
2. Keep the five Status Strip-exclusive files above at zero diff. On local work, inspect `git diff --stat 2107bc5 -- <exclusive paths>`; on API-only work, compare CL2297 with the candidate and verify none of the exclusive paths appears in `files[]`.
3. On shared/mixed files, preserve the Status Strip-owned functions, keys, values, visibility, provider registration, and default behavior listed above. Add new isolated functions/resources/entries for other widgets.
4. Never delete, skip, suppress, loosen, or reroute existing CL2297 tests. Add regression tests for new widget behavior without reducing prior coverage.
5. Only repository owner **SUPPERDENOT** may change a widget's status to or from **TERKUNCI**. A task request from the owner must explicitly name the widget to unlock. No agent may infer permission to unlock from a request to work on a different widget.
6. Any unlock must be explicit, scoped to named paths/behaviors, and recorded in a follow-up commit. It does not implicitly unlock the other widget contracts.
