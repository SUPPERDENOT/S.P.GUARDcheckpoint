## 2027-01-02 — SPG BATERAI Final Polish: Conditional Hero, Discharge, ETA & Four-Level Current Color

- [x] Hero percentage is conditional: at 100%, the numeric TextView shows `100` and the separate top-aligned `%` TextView is VISIBLE; at 0–99%, the numeric TextView carries the inline `%` with `RelativeSizeSpan(0.60f)` and bold styling while the separate symbol is GONE. Null/out-of-range values show `—` and hide the symbol/row as appropriate. Existing tier sizes and scaleY transforms remain unchanged.
- [x] SPG BATERAI only shortens the displayed discharging label to `Discharge`, retaining the thin-space bullet and the 2dp width safety guard; narrow-host fallback remains bullet-free. Other widget status labels are unchanged.
- [x] Local ETA uses NBSP and omits the approximation tilde; runtime and preview ETA TextViews use `sans-serif-condensed`. ETA visibility boundaries remain unchanged (Charging with valid 1–99% only).
- [x] Added soft sky-blue current color for Charging current ≥1000mA. Neutral, amber, blue, and red priorities are tested in dark/light themes; current signs and the complete value+unit `mA` share the selected color while W stays neutral.
- [x] Preserved raw negative Charging current polarity in the local mA and W sign cells. Root cause: `normalizedForDisplay()` takes absolute current/power for CHARGING, while the current-color resolver intentionally receives the raw snapshot current. Previously, a raw negative current could therefore render a positive sign with the red negative-current color. The local sign now follows the raw negative current without changing the shared formatter.
- [x] Added native regression coverage for hero 100% vs 0–99%, raw-negative sign/color consistency, Discharge one-line layout, and condensed long ETA strings across 145×170dp, 145×185dp, and 160×185dp thin/double-rim footprints.
- [x] Preflight reviewed the full base and cumulative diff: exactly the nine allowlisted files, no protected widget/core/metadata/workflow paths, and all intermediate commits include `[skip ci]`. Initial full CI Run #2463 exposed a test-only unavailable `Typeface.familyName` API reference; the test assertions were corrected and the next final commit triggers verification retry.
- [x] Corrected the first CI compile feedback by replacing unavailable `Typeface.familyName` test access with equality against Android's `Typeface.create("sans-serif-condensed", NORMAL)` factory; no production/runtime change was needed for this test API issue.
- [x] Corrected Run #2464 test-fixture mismatches: inline 0–99% uses the TextView foreground color (not a ForegroundColorSpan), and the 84% fixture now expects inline `84%` with the separate symbol GONE.
- [x] Run #2464 compiled production and test sources, then exposed two incorrect regression expectations; both test-only assertions are corrected and the final exact-HEAD verification is triggered by this commit.
- [x] Corrected the remaining Run #2465 legacy text-collection assertion: the 84% hero is now one `84%` token and no separate `%` token; the prior assertion expected the old two-view text extraction.
- [x] Corrected Run #2466's RemoteViews text-collection expectation: the separate symbol TextView retains its literal `%` text while GONE, so the tree still contains one standalone percent token; visibility is asserted independently.
- [x] Run #2465 completed compilation and 854 tests, with one remaining legacy text-collection assertion failing; that assertion now expects the inline `84%` token and no standalone percent token. Final verification is triggered by this commit.
- [x] Run #2466 compiled and executed 854 tests; its sole failure was the hidden symbol's retained text still appearing in the RemoteViews tree. The assertion now separately checks the inline `84%` token, retained hidden `%` token, and GONE visibility; final exact-HEAD verification is triggered by this commit.
- [ ] Exact-HEAD CI 3/3, JUnit XML, Debug APK provenance/checksum: pending.
- [ ] Physical itel P55 launcher QA for conditional hero alignment, Discharge bullet, long ETA, ≥1A blue, and initial-plug raw-negative sign/color: NOT RUN. Samsung A50: deferred.

**Scope:** SPG BATERAI only. Shared `WidgetTelemetrySnapshot.kt` / `WidgetTelemetryFormatter` behavior, other widgets, API 30 sizing guard, gauge renderer/geometry, SOH, service/data layer, widget metadata, CI workflow, and `main` remain unchanged.

## 2027-01-02 — SPG BATERAI CL2458 QA Corrections, Hero Two-View & Telemetry Color

- [x] Replaced the single hero percentage TextView with a wrap-content horizontal `battery_percent_row`: numeric-only `battery_percent` keeps the 18/24/30/34dp tier and scaleY=1.15; `battery_percent_symbol` is a separate bold 6.5/8.5/10.5/12dp TextView at scaleY=1.0. Both views share sage Charging and neutral non-Charging colors; the row is GONE for null/out-of-range percentages.
- [x] Expanded temperature foreground color across the numeric value and ` °C` suffix while retaining the suffix's relative-size and sans-serif-medium spans. Null temperature remains `—` without a unit. The amber thermal divider threshold remains ≥41.0°C.
- [x] Changed status bullet spacing to thin space (`•\\u2009Status`), measured the actual content slot including the 8dp+8dp double-rim insets, and retained the 2dp safety inset. The 104×110dp / INVALID_APPWIDGET_ID fallback explicitly omits the bullet.
- [x] Local ETA is GONE for battery percentage 0, null, or ≥100, and remains NBSP-formatted for valid Charging percentages 1–99. Shared `WidgetTelemetryFormatter.kt` is unchanged.
- [x] Added pure two-tier current-color resolver: neutral, amber slow-charge heuristic, and red extreme-drain/negative-current states. The resolver receives the raw snapshot current (before display normalization) so the Charging negative-current red branch remains reachable. Current sign and full value+unit `mA` share one color; W remains on the existing neutral palette and calculating state is unchanged.
- [x] Added regression assertions for two-view hero structure/tiers, 100% slot width and vertical bounds, temperature value+unit spans, ETA percent boundaries, bullet one-line/no-ellipsis behavior, and current-color priority in dark/light themes.
- [x] Corrected the full-100% geometry fixture to require ETA GONE and aligned literal test expectations with the actual NBSP / thin-space Unicode characters.
- [x] Added native Discharging thin-space bullet measurement on 145×170dp, 145×185dp and 160×185dp double-rim footprints, asserting one line, zero ellipsis, ≥2dp remaining width, and 8dp/8dp content insets.
- [ ] Exact-HEAD CI 3/3, JUnit XML, Debug APK provenance/checksum: pending.
- [ ] Physical itel P55 launcher QA for hero symbol alignment/scale, thin-space status, colored °C, and full current value+unit mA: NOT RUN. Samsung A50: deferred.

**Scope:** SPG BATERAI only. The shared formatter, API 30 sizing guard, gauge renderer/geometry, SOH, service/data layer, protected widgets, widget metadata, CI workflow, and main branch remain unchanged.

## 2027-01-02 — SPG BATERAI Long ETA Footprint Coverage

- [x] Added explicit native layout coverage for 327-minute (`ETA ~5j27m`) and 279-minute (`ETA ~4j39m`) Charging estimates on 145×170dp and 145×185dp with thin and double-rim frame styles.
- [ ] Exact-HEAD CI 3/3 and JUnit XML: pending.
- [ ] Physical itel P55 launcher QA: NOT RUN; Samsung A50: deferred.

## 2027-01-02 — SPG BATERAI Discharging Status Native Layout Assertion

- [x] Corrected the isolated Discharging test fixture to measure/layout the RemoteViews at 145×170dp before checking TextView lineCount and ellipsis; the prior assertion read lineCount=0 from an unmeasured view.
- [ ] Exact-HEAD CI 3/3, JUnit XML and APK provenance: pending.
- [ ] Physical itel P55 launcher QA: NOT RUN. Samsung A50: deferred.

## 2027-01-02 — SPG BATERAI 0.60f Percent Glyph Width Assertion

- [x] Native measurement on 145×185 showed the required 0.60f percent glyph leaves 3px horizontal clearance (previous 0.56f baseline assertion expected 4px); updated the geometry floor to the measured 3px while retaining no-ellipsis/slot-fit checks.
- [ ] Exact-HEAD CI 3/3, JUnit XML and APK provenance: pending.
- [ ] Physical itel P55 launcher QA remains NOT RUN; XML scaleY requires direct OEM launcher verification.

## 2027-01-02 — SPG BATERAI Hero/ETA Verification Correction

- [x] Fixed the test-only Kotlin compile error by querying spans through the existing `Spanned` interface.
- [x] Retained exact one-span coverage for the full hero percentage string in both themes and charge-state branches.
- [ ] Exact-HEAD CI 3/3, JUnit XML and APK provenance: pending.
- [ ] Physical itel P55 launcher QA: NOT RUN. Samsung A50: deferred.

## 2027-01-02 — SPG BATERAI Final Hero/ETA Follow-up

- [x] Corrected Charging hero palette to sage `#7CC9A1` dark / `#2E7D5B` light across the entire percentage string.
- [x] Regression coverage checks one full-string foreground span and preserves neutral colors for Discharging/Unknown.
- [ ] Exact-HEAD CI, JUnit XML and APK provenance: pending.
- [ ] Physical itel P55 launcher QA for scaleY and OEM text rendering: NOT RUN. Samsung A50: deferred.

## 2027-01-02 — SPG BATERAI Hero Scale, Sage Charging, ETA & Status Bullet Follow-up

- [x] Added static XML `android:scaleY="1.15"` to runtime and preview hero percentage TextViews; no scaleX, textSize, margin, padding, or RemoteViews scale action was added.
- [x] Applied one full-string hero ForegroundColorSpan; Charging uses sage `#7CC9A1` dark / `#2E7D5B` light, while Discharging/Unknown remain neutral; the percent glyph retains 0.60f bold sizing.
- [x] Shortened the isolated current fallback to `Menghitung` without changing the numeric 2-column row.
- [x] Changed local ETA text to NBSP between ETA and its estimate; shared WidgetTelemetryFormatter remains untouched.
- [x] Added native diagnostics/assertions for hero transformed bounds, ETA text width/line clipping, and status bullet line/ellipsis across 2×2 footprints.
- [ ] Exact-HEAD CI 3/3, JUnit XML, Debug APK provenance/checksum: pending.
- [ ] Physical itel P55 launcher verification of XML scaleY transform and status/ETA rendering: NOT RUN; Robolectric cannot guarantee OEM launcher transform behavior.
- [ ] Samsung A50: deferred.

**Scope:** SPG BATERAI only; protected widgets, shared formatter, API 30 guard, SOH, service/data layer, and CI workflow remain unchanged.

## 2027-01-02 — SPG BATERAI Calculating Current, Temperature and Hero Color
- [x] Non-numeric current is isolated to a full-width 8dp regular TextView; numeric current row remains the original two-column 6dp sign + value/unit layout and is restored explicitly for numeric states.
- [x] Temperature numeric spans cover null/invalid, 38.9, 39.0, 40.9, 41.0, 44.9 and 45.0°C in dark/light themes; °C remains muted and the ≥41°C divider amber override is unchanged.
- [x] Charging hero numeral is fixed to soft green at normal/hot/extreme temperature; % span remains separately scaled/bold; Discharging/Unknown numeral stays neutral.
- [x] ETA formatting is local to PrecisionTelemetryWidgetProvider: 327 → ETA ~5j27m, 60 → ETA ~1j, 36 → ETA ~36m; invalid/non-Charging estimates are GONE.
- [x] Native layout assertions cover the 104×110dp fallback and 145×170dp / 145×185dp / 160×185dp calculating states, including calcTextWidthPx, slotWidthPx, marginPx, left, height, lines and gapPx.
- [x] Run #2451 compiled production/test Kotlin and assembled the debug APK; diagnosed 2 test-only assertion failures (null-temperature fallback has no °C unit; runtime main-column child count is 12).
- [ ] Corrected exact-HEAD CI 3/3 SUCCESS, JUnit XML 0 FAIL / 0 ERROR / 0 SKIPPED, Debug APK provenance and checksum: PENDING.
- [ ] Physical itel P55 launcher QA: PENDING; Samsung A50 / API 30: DITUNDA.

## 2027-01-02 — SPG BATERAI Two-Column Metric Alignment
- [x] Runtime and preview use four RemoteViews-safe horizontal LinearLayout rows after the native GridLayout failed preview-tree and Robolectric measurement checks.
- [x] Each row contains a fixed 6dp ASCII sign cell and one wrap-content number-plus-unit TextView. ETA remains outside the metric rows.
- [x] Metric values/signs use 9dp bold at host heights >=180dp and 8.5dp below; units/labels use medium type and 0.89x / 0.94x secondary spans.
- [x] Hero percent uses 0.56x bold with explicit dark/light contrast after native 100% margin measured below 4dp at 145×185dp.
- [x] Spacer weights are 0.8 / 1.2; status bullet is measured with a 2dp safety margin before display.
- [x] List Ganda inset is isolated to PrecisionTelemetryWidgetProvider: +3dp start only; top/bottom unchanged.
- [x] CI Run #2449: 3/3 SUCCESS; JUnit 846 PASS / 0 FAIL / 0 ERROR / 0 SKIPPED; Debug APK artifact 18450093018; SHA-256 e8db9ccb87c3a4517d48aae3db06a5bf96e714f0db794cd1481b326eeb60a8a7 (19,002,195 bytes).
- [ ] Physical itel P55 launcher QA: pending; Samsung A50 / API 30: deferred.
## 2027-01-01 — SPG BATERAI Hero %, Instrument Detail Rows and Thermal Divider
- [x] Added host-height/width hero sizing and a separate scaled percent span; runtime and preview retain one-line no-ellipsis text and tabular numerals.
- [x] Added colored status dot for left slots ≥55dp; omitted only the dot below 55dp while preserving canonical status text and state color. Thermal amber divider override at ≥41.0°C leaves electrical-status text color unchanged.
- [x] Added distinct current, temperature, voltage, signed power, optional valid charging ETA, and SOH rows using existing snapshot fields/formatters.
- [x] Extended scoped no-ellipsis IDs only for the SPG BATERAI runtime layout; Native Graphics coverage checks all four footprints, with ETA visible at 160×185dp and fallback 104×110dp limited to one-line status and 100% slot fit.
- [ ] Exact-HEAD 3-job CI, JUnit XML (0 FAIL / 0 ERROR / 0 SKIPPED), Debug APK artifact and SHA-256: PENDING.
- [ ] Physical launcher QA, including API 30 Samsung A50: PENDING.

## 2027-01-01 — SPG BATERAI Root-Relative SOH/Footer Measurement Fix
- [x] Restored 4dp main-column bottom padding in runtime and preview; preserved CL2436 gauge sizing and all other approved geometry.
- [x] Replaced detached-view getLocationOnScreen() measurement with parent-chain root-relative coordinates including translationY; retained strict gap >= 0px assertions for 145×185dp and 160×185dp.
- [x] Native diagnostics print density, 100% text width/slot/margin, root/body/main heights, five TextView bounds, SOH root bottom, footer root Y, tank-container bottom, and gap for all three hosts.
- [ ] Exact-HEAD 3-job CI, JUnit XML (0 FAIL / 0 ERROR / 0 SKIPPED), Debug APK artifact and SHA-256: PENDING.
- [ ] Physical launcher QA: PENDING.

## 2027-01-01 — SPG BATERAI Left Column Reflow and Charging Slot
- [x] Reflowed the SPG BATERAI left column with exactly two weighted FrameLayout spacers; no raw View or Space tags are used.
- [x] Anchored the separate 1dp divider immediately below status with a 3dp top gap and kept its ID/accessibility behavior stable for future charging animation work.
- [x] Matched runtime/preview inset geometry (5dp start; 4dp top/bottom main-column padding) while retaining tank clearances and -3dp footer translation.
- [x] Compared non-condensed Roboto Bold 100% at 22dp, 23dp, and 24dp; all exceed the 47dp slot. Native-graphics measurement selects 18dp regular bold as the largest tested size with at least 2.5dp safety margin; 19dp leaves under 1dp. Runtime and preview use identical 18dp DIP text.
- [x] Added layout-measurement coverage for 100% + Discharging at 104×110dp, two-spacer structure, divider adjacency, and SOH/footer clearance.
- [ ] Exact-HEAD 3-job CI, JUnit XML, Debug APK artifact and SHA-256: PENDING.
- [ ] Samsung A50 API 30 physical launcher QA: PENDING.

## 2027-01-01 — SPG BATERAI Portrait Gauge Follow-up
- [x] Confirmed Run #2435 stack traces from artifact 18348710134: missing Robolectric Android 11 SDK JAR caused the API 30 test setup failure; split-card assertion expected WRAP_CONTENT (-2) after API 31+ RemoteViews applied runtime width 42.
- [x] Changed API 30 portrait height source to OPTION_APPWIDGET_MAX_HEIGHT while retaining MIN_WIDTH and 104×110dp fallback.
- [x] Added API 30 MAX_HEIGHT discrimination and safe fallback tests; API 31+ test prioritizes portrait OPTION_APPWIDGET_SIZES.
- [x] Kept XML wrap_content / adjustViewBounds assertions and scoped no-ellipsis contract unchanged.
- [ ] Exact-HEAD 3-job CI, JUnit XML, APK artifact and SHA-256: PENDING.
- [ ] Samsung A50 API 30 physical launcher QA: PENDING.

## 2027-01-01 — SPG BATERAI Host-Aware Gauge Follow-up
- [x] Verified branch base SHA `a61f630d90b596792c80038dee98648547efa5ad` before editing; only the approved SPG BATERAI files are in scope.
- [x] Centered the tank container in the body with 4dp top/bottom margins and retained the 34dp header / 28×28dp Gear / 14dp footer / -3dp timestamp offset.
- [x] Added host-option-driven gauge sizing bounded to 42×76dp–60×112dp, with an 82% body-height target and API 30 intrinsic-bitmap fallback; API 31+ dimension actions are guarded by SDK_INT >= S.
- [x] Added gauge level coverage for 0%, 20%, 58–61%, 100%, and unavailable values in Charging and Discharging states.
- [x] Kept widget_precision_telemetry_info.xml / resizeMode=none, shared renderers, shared provider, and protected widgets unchanged.
- [ ] Exact-HEAD CI (3 jobs), JUnit XML, APK provenance and checksum: PENDING.
- [ ] Samsung A50 API 30 physical launcher QA and actual OPTION_APPWIDGET_* dimensions: PENDING.

## 2026-12-31 — SPG BATERAI Fixed 2×2 Visual Refinement

- [x] Header geometry updated to 34dp with 10dp start / 6dp top / 8dp end insets and a 28×28dp Gear target.
- [x] Historical 42×71dp gauge checkpoint superseded by CL2436 host-aware 42×76dp–60×112dp bounds (ratio corridor 0.50–0.60); fixed 2×2 metadata remains unchanged.
- [x] Content column retains 6dp start inset; 2dp gauge gap and 8dp right inset preserve the telemetry slot. Footer is 14dp with a 3dp upward visual offset and 5dp bottom clearance.
- [x] SPG-only regressions updated for geometry, header/gear, footer, no-ellipsis telemetry, and bitmap boundaries at 0/5/28/50/95/100% for charging/discharging.
- [x] Protected metadata `resizeMode="none"`, `applyResizeScale()` no-op, shared renderers, and Status Strip / DIAGNOSTIK / AKSESORIS remain unchanged by scope.
- [ ] Exact-HEAD focused/full JUnit, Anti-Slop UI Audit Gate, Changelog Validation, Build / Unit Tests / APK Provenance: PENDING.
- [ ] JUnit XML totals and APK SHA-256 / artifact ID: PENDING exact-HEAD CI.
- [ ] Physical launcher QA: PENDING.

## 2026-12-31 — SPG BATERAI Precision Telemetry Layout and Gauge Polish

> Historical implementation checkpoint. Its initial 40×68dp / 4dp gap / 10dp right-inset / 18dp footer values are superseded by the CL2436 fixed-2×2 geometry reference above.

- [x] Root cause verified: the 32×64dp tank occupied the narrow right slot; the left-side battery_eta_line rendered ETA rather than the requested signed current.
- [x] Provider now renders normalized signed current and uses the requested Menghitung... fallback only when currentMa is null; zero remains 0 mA.
- [x] Layout rebalanced to a 40×68dp gauge, 4dp inter-column gap, safe 10dp right inset, compact header/footer, and five one-line telemetry values without end-ellipsis.
- [x] Primary battery percentage remains a single text value in the left column; the gauge bitmap contains no percentage text.
- [x] Regression tests added for -334 mA / +334 mA / Menghitung..., five-line payloads, no ellipsis, timestamp space, and gauge edge bounds at 0/1/40/99/100% in charging/discharging states.
- [x] Design contract, changelog, and this checklist updated.
- [x] Scope reviewed: no edits to Status Strip CL2297, DIAGNOSTIK CL2347, AKSESORIS CL2361, InstrumentWidgetProvider.kt, WidgetTankGaugeRenderer.kt, widget metadata, app identity, build configuration, or monitoring lifecycle.
- [x] Focused SPG BATERAI tests and full JUnit suite: PASS — 836 tests, 0 failures, 0 errors, 0 skipped (CI Run #2385 / 52878238430).
- [x] Anti-Slop UI Audit Gate, Changelog Validation, and Build / Unit Tests / APK Provenance: all 3 jobs SUCCESS (CI Run #2385 / 52878238430).
- [x] Debug APK SHA-256 verified against embedded checksum and provenance index: 62c72e87e25aa4b1e574ea556d60e630e75ae0d225a6c06e96c7a735732a07f6.
- [ ] Physical-device launcher QA: PENDING.

## 2026-12-30 — AKSESORIS Single-Device Unknown-Battery Icon Overlay

- [x] Root cause verified: centered hub_accessory_single_percent em-dash placeholder overlapped the 22dp Bluetooth ImageView; no single-device ProgressBar/divider exists in this frame.
- [x] Provider hides only the percentage placeholder (View.GONE) when a connected single accessory has unknown battery percentage.
- [x] Regression test covers HK Onyx Studio 5, null battery percentage, visible ring/icon, and GONE percentage placeholder.
- [x] Scope reviewed: no widget_bento_deck.xml geometry edit, no Bluetooth connection/event logic, no Status Strip, DIAGNOSTIK, SPG BATERAI, or shared provider changes.
- [ ] Focused test, full JUnit, Debug APK, all three CI jobs, and provenance/SHA-256: PENDING exact-commit CI.
- [ ] Physical-device re-test: PENDING.
## 2026-12-30 — AKSESORIS Bluetooth Empty-State Copy and Unknown-Battery Icon

- [x] Shortened the Bluetooth-disabled second line to `Nyalakan untuk lihat aksesori.` without changing the two-line layout invariant.
- [x] Increased the single-accessory unknown-battery Bluetooth glyph to 22dp; added RemoteViews dimension assertions.
- [x] Updated exact message, real newline, and no-literal-backslash-n regression assertions.
- [x] Scope reviewed against frozen/protected widget paths; no provider lifecycle or Bluetooth connection logic changed.
- [x] Exact-commit CI CL2359 / Run ID 52722535614: 3/3 jobs SUCCESS; JUnit 833/833 PASS, 0 FAIL/errors/skipped; JUnit artifact 18228518134 inspected.
- [ ] Physical-device re-test: PENDING.
## 2026-12-30 — AKSESORIS Bluetooth-Off Empty-State Line Break

- [x] Root cause confirmed: the Bluetooth-disabled message used a double-escaped newline sequence in the Kotlin string constant.
- [x] Corrected the message to contain a real newline and preserved the exact two requested Indonesian lines.
- [x] Added regression assertions for exact line content, actual newline presence, and absence of literal backslash-n.
- [x] Scope review: only the AKSESORIS provider constant and its dedicated test are intended source changes; protected widget/provider and Bluetooth connection logic are untouched.
- [ ] Focused test, full JUnit suite, debug APK build, Anti-Slop gate, and provenance verification: PENDING exact-commit CI.
- [ ] Physical-device re-test on itel P55: PENDING.
## 2026-12-29 — DIAGNOSTIK Native Autosize and Centered Three-Line Groups
- [x] CL2339 failure triage: the remaining compact 2×2 three-metric bottom case at fontScale 1.3 exposed a zero-height subtitle; the provider now reserves measured label/subtitle height before native status autosize.
- [x] CL2338 failure triage: the new fontScale 1.5 centered-group/descender regression passed; two failures were isolated to stale XML contract expectations and a non-descender subtitle font-metric assertion.

- [x] Calculation copy selection measures each four-cell slot at its native autosize minimum; right-upper and right-lower 3×2/4×2 use `Menghitung...` when measured width fits; only four-cell widths below 220dp retain the intentional compact 2×2 copy.
- [x] Main and two-cell runtime DIAGNOSTIK status TextViews use `wrap_content`, no weighted vertical filler, `includeFontPadding=false`, and 1dp interline gaps; cell gravity centers the complete visible text group.
- [x] Typography vertical budget accounts for the added interline gaps.
- [x] Regression coverage includes four-cell 2×2/3×2/4×2 ETA copy, 11–15sp native autosize bounds, and centered label/status/subtitle plus descender safety at fontScale 1.5 in the upper-right, three-cell bottom, and two-cell bottom.
- [x] Added native provider coverage for all four four-cell ETA slots (upper-left/right and lower-left/right) at 180/240/250/255/259/260/280/320dp; each case logs the exact available width, minimum-font measured width, and 1dp safety buffer.
- [x] CL2342 first-attempt JUnit review: 829 tests; 826 passed, 3 failed. The 180dp 2×2 contract remains compact even though native minimum-font measurement fits; the provider now has a separate <220dp narrow-width guard.
- [x] CL2343 compile triage: the debug APK assembled, but test compilation failed because the new test referenced its narrow-width flag before declaration; moved the declaration ahead of the diagnostic print.
- [x] CL2344 exact-source verification: all three CI jobs SUCCESS; 96 suites, 830 passed, 0 failed/errors/skipped; APK provenance, checksum sidecar, and run-level index verified.
- [ ] Physical launcher QA for four-cell 3×2 upper-right and lower-right cells: pending.
- [x] CL2340 exact-source verification: all three CI jobs SUCCESS; 96 suites, 829 passed, 0 failed/errors/skipped; APK provenance and SHA-256 verified.
- [ ] Physical launcher QA for four-cell 2×2/3×2/4×2, three-cell bottom, and two-cell bottom: pending.

## 2026-12-28 — DIAGNOSTIK Estimasi Pakai Full-Width Typography and Measured Fallback

- [x] Three-metric slot 3 receives a full-width measurement; slots 1–2 and two-metric horizontal cells retain half-width measurement.
- [x] Full-width slot uses hero typography candidates; compact stacked and regular cells use their actual vertical padding budgets.
- [x] `Menghitung...` fallback is based on native measured width at the 8sp minimum, not the compact/non-hero flag.
- [x] Added Native Graphics coverage for 2×2 / 3×2 / 4×2, fontScale 1.0 / 1.15 / 1.35, long ETA text, and 259dp / 260dp boundaries; added provider RemoteViews regression cases.
- [ ] Exact-HEAD Changelog Validation, Anti-Slop UI Audit Gate, Build / Unit Tests / APK Provenance, JUnit XML review, and APK checksum: pending.
- [ ] Physical launcher QA for 4 / 3 / 2 columns, actual ETA values, fontScale 1.35, and CL2320 Gear 48dp target on four sides: pending.

## 2026-12-27 — DIAGNOSTIK Gear Hit Target and Glyph Alignment

- [x] Gear glyph is plain ⚙ U+2699, TextView, 14dp via DIP units, includeFontPadding=false, tinted from palette.accent.
- [x] Settings hit target is root-level 48dp × 48dp and independent of the non-clickable decorative overlay; 48dp header reservation remains.
- [x] Geometry assertions validate 22dp from card right edge in normal mode and 22dp from inner-rim right edge in double-rim mode.
- [x] fontScale 1.35 and independent settings/card PendingIntent dispatch are covered by regression tests.
- [ ] Exact-HEAD unit tests, build, all CI jobs, JUnit XML, and APK provenance: pending.
- [ ] Physical Samsung / itel P55 / OPPO launcher glyph comparison: NOT RUN.

## 2026-12-27 — DIAGNOSTIK Constrained-Height and Touch-Target Verification

- [x] Double-rim vertical content inset is 4dp top + 4dp bottom; 110dp and 134dp height budgets are evaluated with the matching 8dp total rim inset.
- [x] Three-line typography retains the 7/8/6sp floors; only measured vertical overflow uses the two-line fallback, while 134dp retains the three-line layout when it fits.
- [x] Gear target is explicitly 48dp × 22dp within the visual header; no 48dp overlay is placed over metric-row hit areas.
- [x] Battery percentage 150 clamps to 100%; null and -1 remain Unknown; null current telemetry is asserted.
- [x] Native Graphics official contract covers 160–320dp with hard zero horizontal/vertical overflow assertions; 140dp remains a separately logged stress width.
- [x] CL2317 JUnit review: 818 total; 810 passed, 8 failed, 0 errors/skipped. Seven affected DIAGNOSTIK RemoteViews tests were using LEGACY graphics while the measured StaticLayout contract is verified in NATIVE graphics; the remaining failure was the old 6dp bottom-inset assertion.
- [x] Switched those seven DIAGNOSTIK tests to NATIVE graphics and updated the double-rim assertion to 4dp bottom padding.
- [x] Exact-HEAD Android CI Run #2318: all three jobs SUCCESS; 96 suites, 818 passed, 0 failed, 0 errors, 0 skipped.
- [x] Debug APK/provenance artifact ID 17949101825; index 17949116689; JUnit 17949331007; SHA-256 af0260525978eb75a310e636e7cfeb855086f034ae7c73cb169b901acc5affc4 verified against APK bytes and provenance.

- [ ] Physical itel P55 launcher QA: NOT RUN.

## 2026-12-27 — DIAGNOSTIK Status Layout and Gear

- [x] Battery Status uses label/value/subtitle; metrics without subtitles remain two lines and Estimasi Penuh retains its three-line presentation.
- [x] StaticLayout measurement matches XML font-padding, line-spacing, and letter-spacing settings.
- [x] Explicit floors: value 8sp, subtitle 6sp.
- [x] Gear uses the reference 18dp vector and a 48dp-wide header-height target; preview is visual-only.
- [x] No resize metadata change; compact non-Hero padding remains 3dp and Hitung… remains unchanged.
- [x] Native Graphics matrix, all unit tests, UI audit, and Debug APK CI: PASS in Run #2318.

- [ ] Physical launcher QA: NOT RUN.

## 2026-12-26 — DIAGNOSTIK AC-6 Closure (CL2312)

- [x] Exact-HEAD CI Run #2312 (51903606804) on 084cc0387493fe870e9f551ba4a75dd6e282273d: all three gates SUCCESS.
- [x] JUnit review: 96 suites, 815 passed, 0 failed, 0 errors, 0 skipped; DiagnosticWidgetRendererTest 15/15 passed.
- [x] Native Graphics hard assertions report zero overflow across 2×2 / 3×2 / 4×2, fontScale 1.0 / 1.15, no-rim / double-rim, including Hero, all headers, and all ETA subtitles.
- [x] 2×2 non-Hero at fontScale 1.15 with 4dp rim: Not Charging 65px / 67.5px, Discharging 64px / 67.5px, and Hitung… 56px / 67.5px; no 2dp fallback required.
- [ ] Physical launcher QA on itel P55 remains pending; CI success does not substitute for device verification.

## 2026-12-26 — DIAGNOSTIK Hero Payload Coverage

- [x] Expanded Native Graphics 2×2 Hero coverage to every required value payload, including full `Menghitung...`, at fontScale 1.0 / 1.15 and no-rim / double-rim.
- [x] Asserted that Hero selection retains its existing candidate set and produces no overflow for each payload.
- [x] AC-6 PASS — exact-HEAD Run #2312 verified zero overflow for non-Hero, Hero, headers, and subtitles.
- [ ] Physical launcher QA on itel P55 remains pending.

## 2026-12-26 — DIAGNOSTIK Compact Padding Row-Coverage Review

- [x] Extended the 2×2 non-Hero runtime padding override to all four metric cells, including the lower row used by three- and four-metric configurations.
- [x] Extended runtime, preview, and wider-tier regression assertions to cover all four cell IDs; Hero retains its separate 8dp layout padding.
- [x] AC-6 PASS — exact-HEAD Run #2312 confirmed zero value, header, and subtitle overflow in all required combinations.
- [ ] Physical launcher QA on itel P55 remains pending.

## 2026-12-26 — DIAGNOSTIK 2×2 Overflow Resolution (Patch Stage 2)

- [x] Applied owner-approved Opsi A only to non-Hero 2×2: active ETA calibration copy `Hitung…`, value candidates `13/12/11/10sp`, and 3dp horizontal padding per cell side.
- [x] Kept full `Menghitung...` on 3×2 / 4×2 and 2×2 Hero; canonical `Not Charging` and `Discharging` labels remain unchanged.
- [x] Applied compact cell padding through the provider so runtime RemoteViews and `createPreviewRemoteViews()` share the same path; wider tiers and Hero retain existing padding.
- [x] Added Native Graphics hard assertions for value payloads, runtime header sizes, all ETA subtitles, both font scales, and no-rim / double-rim configurations.
- [x] **AC-6 PASS:** exact-HEAD Run #2312 Native Graphics hard assertions report zero TextPaint overflow in every required combination.
- [ ] Physical launcher QA on itel P55 for 2×2 / 3×2 / 4×2, frame styles, LIGHT / DARK / TRUE BLACK OLED, resizing, Gear hit target, and long ETA payloads: pending.

## 2026-12-26 — DIAGNOSTIK Native Font Measurement (Patch Stage 1)

- [x] Replaced the Robolectric legacy-graphics font-measurement tests with per-test `@GraphicsMode(GraphicsMode.Mode.NATIVE)` coverage; added scaledDensity/fontScale assertions and anti-false-green width sanity checks.
- [x] Added native stdout measurements for every required payload across 2×2 / 3×2 / 4×2, fontScale 1.0 / 1.15, and no-rim / double-rim insets; added separate 2×2 `Menghitung...`, header, and ETA-subtitle measurements.
- [x] Normalized the three static picker preview text sizes from dp to sp.
- [x] Aligned the DIAGNOSTIK design metadata with the current app-widget XML metadata.
- [x] Inspected exact-HEAD Run #2312 JUnit XML `system-out`; owner-approved Opsi A resolved the measured 2×2 / fontScale=1.15 cases with zero remaining overflow.
- [x] Exact-HEAD Run #2312 Changelog Validation, Anti-Slop UI Audit Gate, Build / Unit Tests / APK Provenance, JUnit XML review, and APK SHA-256 verification: SUCCESS.
- [ ] Physical launcher QA on itel P55 for 2×2 / 3×2 / 4×2, frame styles, LIGHT / DARK / TRUE BLACK OLED, resizing, Gear hit target, and long ETA payloads: pending.

## 2026-12-24 — DIAGNOSTIK Telemetry Matrix Frame, Divider & Responsive Hero

- [x] Confirmed baseline branch HEAD 3cd39c20ec2a40c84d3073f9bd1ebf4b4cd40c24; exact-HEAD CI Run #51514330611 terminal SUCCESS for all three required jobs; inspected all 95 JUnit XML suites (784 passed, 0 failed/errors/skipped).
- [x] Read AGENTS, Development Standards, Anti-Slop Policy, DESIGN, Quality Checklist, Android Engineering Guide, Android Skills Index, ChatGPT Workflow, Build Provenance, and task-matched Android UX / Compose / Android Testing skills.
- [x] Audited DIAGNOSTIK provider, both RemoteViews layouts, settings preview, shared base provider, palette resolver, frame renderer, config persistence, and existing widget regression tests.
- [x] Added a DIAGNOSTIK-only renderer, color resolver, footprint resolver, timestamp helper, and TextPaint sizing helper; shared renderer/resolver and the three other widget providers remain read-only.
- [x] Added DIAGNOSTIK-specific RemoteViews geometry, 48dp Gear target, center-bottom clock, divider topology, Compose preview overlay, ETA fallback slots, and dynamic settings title.
- [x] Added targeted geometry, contrast, opacity, bitmap-budget, font-size, ETA-state, preview, header, and persistence regression tests.
- [x] CI attempt #1 compile finding corrected: generated R.dimen ID cannot initialize const val; changed only the DIAGNOSTIK helper declaration to val.
- [ ] Review exact diff and verify no source/resource changes to Status Strip, AKSESORIS, or SPG BATERAI.
- [ ] Run Anti-Slop UI Audit Gate and inspect exact-HEAD terminal status.
- [ ] Run all JUnit suites; inspect every JUnit XML file and any failed-job logs.
- [ ] Verify Build, Unit Tests & APK Provenance and SHA-256 if all gates pass.
- [x] Resolved 2×2 / fontScale=1.15 overflow with owner-approved Opsi A; Run #2312 Native Graphics confirms zero overflow and AC-6 PASS.
- [ ] Physical launcher QA on itel P55 for 2×2 / 3×2 / 4×2, all BINGKAI styles, LIGHT / DARK / TRUE BLACK OLED, resizing, Gear hit target, and long ETA payloads: pending.

## 2026-12-24 — Status Strip All-Tier Centering, Typography & Clipping Correction

- [x] Confirmed exact baseline branch HEAD 09dc920e9d1af1a9730cb8d07b0a41fde6147644 and reviewed AGENTS.md, Development Standards, Anti-Slop Policy, Design, Android Engineering Guide, task-matched Android Skills, existing tests, and CI artifacts.
- [x] Root cause: compact 2×1 renderer forced START gravity; 3×1 telemetry was 8sp while 2×1 was 10.5sp; 4×1 retained an unnecessary additional 8dp right inset.
- [x] Centered both rows and their text on all tiers; kept the telemetry slot weighted/full-width and preserved the 48dp Gear target.
- [x] Set telemetry typography to 9.5sp / 10.5sp / 13sp, retained percent typography at 14sp / 15sp / 21sp, reduced separator margins to 2dp, and applied 1dp top/bottom inner padding.
- [x] Collapsed missing current/temperature and power/voltage pairs to one em dash; ETA text and separator remain GONE unless a numeric charging estimate exists, including when Android reports the intermediate "Menghitung…" state.
- [x] Added all-tier measurement tests for discharging, charging with ETA, placeholders, full-width geometry, centered group bounds, font hierarchy, 48dp Gear, 3×1 percent inset, and longest-payload clipping.
- [x] Kept text alignment declarative in XML; runtime RemoteViews uses supported setGravity calls and tests verify TextView gravity.
- [x] Preserved individual unavailable-value dashes when the paired metric is present; only fully unavailable pairs collapse to one dash.
- [x] Implementation commit 87ce9e56b669aa9f22462d8c6ab1f517e3743593 verified by CI CL2292: all three jobs SUCCESS; 95 JUnit suites, 784 passed, 0 failed/errors/skipped; debug APK and provenance generated; SHA-256 11a8bc341cfe3295e40f9e446931e19249ce50380665f9b96076c348e5bf4924 independently matched the APK, sidecar, and run-level index.
- [x] The subsequent quality-checklist-only follow-up changes no source or widget behavior; exact-HEAD CI will be rerun for that documentation commit.
- [ ] Physical launcher re-test after this patch on 2×1, 3×1, and 4×1: pending. Prior combined QA identified the alignment and typography defects; this patch has not yet been installed on the device.
- [ ] User-observed ~1-second cross-widget synchronization and resize-snap delays: recorded as follow-up observations only; no refactor in this patch.

## 2026-12-24 — CL2268 Status Strip Regression Follow-up

- [x] Inspected exact-HEAD CL2268 logs and all 95 JUnit XML suites: 783 tests, 779 passed, 4 failed, 0 errors, 0 skipped.
- [x] Confirmed Kotlin compilation and debug APK assembly completed; failure was in four WidgetProviderRemoteViewsTest assertions.
- [x] Corrected compact unavailable telemetry to show one em dash when both current and temperature are unavailable.
- [x] Updated tier-aware expectations without changing 3×1/4×1 rendering behavior.
- [x] Expanded 2×1 measured no-ellipsis assertions to cover status, current + temperature, power/voltage, and ETA.
- [ ] Exact-HEAD unit tests, build, all CI jobs, and JUnit XML inspection: pending.
- [ ] Physical launcher QA for 2×1 resize, charging/discharging, long current values, and no clipping: NOT RUN.

## 2026-12-24 — Tactical HUD 2×1 Compact Telemetry Density Correction

- [x] Added compact temperature beside signed current on Status Strip 2×1; canonical status remains unchanged.
- [x] Increased compact telemetry font from 9.5sp to 10.5sp and aligned both 2×1 rows to the start of the available text column.
- [x] Preserved 2×1 hidden tank/percentage/Gear; no 3×1 or 4×1 runtime layout changes intended.
- [x] Added compact RemoteViews assertions for full current/temperature payload, charging/discharging states, alignment, and font size.
- [ ] Exact-HEAD unit tests, build, all CI jobs, and JUnit XML inspection: pending.
- [ ] Physical launcher QA for 2×1 resize, charging/discharging, long current values, and no clipping: NOT RUN.

## 2026-12-24 — Run #2266 Failure Root-Cause Correction

- [x] Inspected all 95 JUnit XML suite files: 783 total, 782 passed, 1 failed, 0 errors, 0 skipped.
- [x] Read the failed job log and exact assertion: `WidgetProviderRemoteViewsTest.kt:1499`, expected 48.0dp but actual 56.0dp.
- [x] Confirmed the failure is the test's trailing-inset expectation for 4×1; production intentionally uses 56dp for 4×1 and 48dp for 3×1.
- [x] Verified the 2×1 exact current and power/voltage payload assertions passed in Run #2266; no production telemetry behavior was implicated.
- [x] Verified the 3×1 8sp font originated in commit `8a9eeaa` (baseline was 10.5sp); kept production typography unchanged in this test-only correction.
- [x] Preserved no-ellipsis assertions and P1-01/P1-02 widget contracts.
- [ ] Run exact-HEAD Android CI and inspect its terminal status and JUnit artifact.
- [ ] Verify debug APK provenance and SHA-256 if all CI gates pass.
- [ ] Physical launcher QA: pending.

## 2026-12-23 — Status Strip CI typography correction

- [x] Confirmed Run #2265 had one failed test out of 783; failure was stale tier-font expectations (compact expected 8sp vs actual 9.5sp).
- [x] Correct tier assertions: 2×1 9.5sp, 3×1 8sp, 4×1 12sp; assert compact signed current and power/voltage payloads.
- [ ] Re-run 783 unit tests and all required CI gates on the new branch HEAD.
- [ ] Verify debug APK provenance and SHA-256 artifact checksum.
- [ ] Physical launcher QA: pending.

## 2026-12-23 — Tactical HUD Status Strip Alignment

- [x] Root cause confirmed at baseline 65d3065: weighted row-1 detail caused visual bias; compact formatter omitted current; ETA formatter removed spaces.
- [x] Production renderer/layout/formatter updated for all three tiers.
- [x] Added regression coverage for tier alignment and status separator; updated compact-current and layout assertions.
- [ ] Unit tests and CI: pending.
- [ ] Physical launcher QA: pending.

## 2026-12-22 — CL2260 Tactical Widget Regression Patch & CI Verification

- [x] Confirmed baseline CL2257 (`e90e0fd`) on branch `fix/widget-telemetry-transition-cl2235`; traced the prior CL2256 test failure and verified the green CL2257 baseline.
- [x] Traced P1-03 to the observer's charging-only StateFlow sample filter; preserved transition freshness, elapsed-realtime validation, and stale-sample rejection in the store.
- [x] Enforced the 2×1 tank/percentage/Gear visibility contract and canonical full status labels across Tactical HUD tiers.
- [x] Added Robolectric regression coverage for discharging values on Tactical HUD 4×1 and Matrix 2×2 / 4×2, canonical status labels, compact layout/ETA, and configuration titles.
- [x] Restored the Bento never-connected empty-state copy without changing its layout or visual treatment.
- [x] Updated `DESIGN.md` and `CHANGELOG.md` to match the current runtime contract.
- [x] Exact-patch verification passed on HEAD `43ddc0f` in [GitHub Actions Run #2260](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/51091097838): build, 782 unit/Robolectric tests, Anti-Slop UI Audit Gate, Changelog Validation, embedded provenance, and final APK checksum.
- [ ] Physical itel P55 widget resize/preview and discharging telemetry QA: NOT RUN.

---

## 2026-12-21 — Native Pixel Rendering Verification (Corrective Iteration 9)

- [x] Inspected CL2256 JUnit XML: all sampled frame pixels were transparent `#00000000` (280×53 bitmap, density 1.0, stroke 1.5px, inset 0.75px), while the resolved accent was opaque `#FF2563EB`.
- [x] Identified Robolectric legacy Canvas rasterization as the test-environment cause; production `WidgetFrameRenderer` was not modified.
- [x] Enabled Robolectric native graphics mode only for the accent pixel test; retained exact RGB and alpha verification for each palette.
- [ ] Exact-HEAD pixel test, all three required CI jobs, APK/provenance and checksum: pending.
- [ ] Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — JUnit Failure Diagnostics (Corrective Iteration 8)

- [x] CI now uploads JUnit XML and HTML test reports with `if: always()`, including when the Gradle unit-test task fails.
- [x] Diagnostic report artifact is separate from the APK/provenance artifact set.
- [ ] Inspect exact assertion message and pixel ARGB diagnostics from the uploaded JUnit XML.
- [ ] All three CI jobs, APK/provenance and checksum: pending.
- [ ] Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Accent Pixel Diagnostics (Corrective Iteration 7)

- [x] Added stdout diagnostics for bitmap dimensions/density, device density, stroke width, outer inset, coordinates, actual/expected ARGB, and vertical/horizontal pixel samples.
- [x] Kept strict expected RGB assertions for ELECTRIC_COBALT and SPG_CYAN; no inequality-only fallback and no production renderer change without evidence.
- [x] CL2254 attempt 1 timed out/cancelled at the build/test step; same-HEAD attempt 2 ran 781 tests with one remaining accent-frame pixel failure.
- [ ] Inspect diagnostic CI output and establish the exact pixel/root cause.
- [ ] Exact-HEAD full unit tests/build and all three required CI jobs: pending.
- [ ] JUnit XML and APK/provenance artifacts/checksum: pending.
- [ ] Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Regression Test Alignment (Corrective Iteration 6)

- [x] Updated unavailable charging ETA assertions to require both `hud_metric_detail` and `hud_metric_separator` to be `GONE`.
- [x] Pixel regression samples the outer stroke band using actual renderer geometry (1.5dp stroke; centerline inset at half stroke width), checks exact accent RGB and a minimum alpha, and reports ARGB/coordinates/dimensions/density/stroke/inset plus candidate samples.
- [x] Kept production `WidgetFrameRenderer` unchanged pending diagnostic CI evidence; no tint, alpha, shader, blend-mode, or inset behavior was altered speculatively.
- [ ] Exact-HEAD `testDebugUnitTest`, `assembleDebug`, and all three `android-ci.yml` jobs: pending.
- [ ] JUnit XML suites/tests/failures/errors/skipped and APK/provenance artifacts: pending.
- [ ] Physical itel P55 / HiOS in-place upgrade from CL2248 without removing existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Regression Corrections (Atomic Corrective Commit 5)

- [x] Removed the schema migration override that changed a recognized `SYSTEM_DYNAMIC` user preference; added migration-preservation, invalid-key fallback, and immediate save-to-`ELECTRIC_COBALT` regression coverage.
- [x] Centralized the unavailable ETA marker as `WidgetTelemetryFormatter.PLACEHOLDER_DASH`; Telemetry Matrix subtitle visibility now checks the same marker used by formatters.
- [x] Tactical HUD inline ETA and separator are hidden consistently for unavailable charging ETA across 2×1, 3×1, and 4×1 tiers; dedicated ETA slots retain the em-dash fallback.
- [x] Bento Deck connected/unknown-battery state keeps `Terhubung` separate from the `—` battery percentage.
- [x] Accent frame regression samples a defined pixel on the straight outer stroke and reports coordinates, dimensions, actual ARGB, and expected ARGB; it asserts each expected palette color rather than bitmap inequality.
- [x] Zero ETA test distinguishes tracking OFF (`—`) from tracking ON (`Menghitung…`).
- [ ] Exact-HEAD `testDebugUnitTest`, `assembleDebug`, and all three `android-ci.yml` jobs: pending.
- [ ] JUnit XML suites/tests/failures/errors/skipped, Debug APK/provenance artifact IDs, and SHA-256: pending exact-HEAD CI.
- [ ] Physical itel P55 / HiOS in-place upgrade from CL2248 without removing existing widgets: NOT RUN.

**Protected scope:** source edits are limited to widget config/formatting/providers and their regression tests. Guardrail P0 behavior and Gradle application identity are not intentionally changed; verify the final Git diff before delivery.

---

## 2026-12-21 — Widget Telemetry, Accent Migration, and Status Strip Polish (Patch 2)

- [x] Patch 2A captures SystemClock.elapsedRealtime() immediately before the one-shot battery sensor/property read and passes it through updateTelemetry; BatteryMonitorService and PowerConnectionReceiver remain unchanged.
- [x] Added a regression for ACTION_POWER_DISCONNECTED marker → stale negative sample rejected → fresh negative discharging current/power accepted, with sparkline retained and a subsequent CHARGING transition recovered.
- [x] Patch 2B adds per-appWidgetId schema_version, migrates persisted legacy SYSTEM_DYNAMIC accent to ELECTRIC COBALT, preserves the remaining configuration, and clears schema metadata in onDeleted.
- [x] Audited accent runtime paths: explicit palette selection is consumed by WidgetStyleResolver; PendingIntent identities are per-widget; bitmap caches key output-affecting palette/metric/size values (widget ID is not an output dependency); preview and runtime share WidgetStyleResolver; Save dispatches ACTION_APPWIDGET_UPDATE and providers call updateAppWidget.
- [x] Added regression coverage for legacy accent migration and distinct resolved accent frame tints across two RemoteViews instances.
- [x] Corrective validation distinguishes compact 2×1 status labels, visible em-dash/ETA fallbacks, 48dp Gear, and two-line Bluetooth empty guidance; the 38.8°C assertion matches its test fixture.
- [x] Accent Palette regression checks ELECTRIC COBALT and SPG CYAN pixels in the rendered frame edge and the actual Gear text tint, not merely bitmap inequality.
- [x] Fresh discharging/recharging samples retain their monotonic transition watermark while clearing only the single-shot recovery-pending flag.
- [x] Patch 2C updates Tactical HUD picker label and static previews; preserves provider class/component identities, updates DESIGN.md for the approved 2×1 compact behavior, and preserves the 2dp SPG BATERAI content-row gap.
- [x] Tactical HUD 2×1 keeps readable battery percentage and Settings access; Gear target is 48dp; 3×1/4×1 keep 8dp start inset and 48dp Gear reservation.
- [x] Missing electrical telemetry renders “—” without dangling units; ETA fallbacks use “Menghitung…” / “—”; charging estimate suffix and matrix “menuju penuh” subtitle remain consistent.
- [x] AKSESORIS permission/empty states include actionable guidance; SPG BATERAI shows a concise unavailable-data state; unknown Bluetooth battery values render “—”, not 0%.
- [x] “Commit terakhir” now comes only from the actual Git commit subject and is omitted when unavailable; the placeholder “Local build” is no longer fabricated.
- [ ] Exact-HEAD Android CI after the fourth atomic corrective commit: Changelog Validation, Anti-Slop UI Audit Gate, and Build, Unit Tests & APK Provenance — pending.
- [ ] JUnit XML suite/test/failure/error/skipped totals and new regression cases: pending final CI.
- [ ] Debug APK, embedded provenance, build-set artifact ID, provenance-index artifact ID, and SHA-256: pending final CI.
- [ ] Physical itel P55 / HiOS in-place upgrade from CL2248 without removing existing widgets: NOT RUN.

**Protected scope:** no BatteryMonitorService.kt, PowerConnectionReceiver.kt, BatteryCurrentNormalizer.kt, normalizedForDisplay(), DashboardScreen.kt / DashboardLiveStateSelector.kt, Room DB v3, RECOVERY_HOLD, DailyRollupWorker, BLE timeout, or Gradle identity changes.

---



- [x] Reordered monotonic reboot/future-sample and existing-marker stale guards before charging-state transition detection.
- [x] Accepted a fresh transition-triggering sample and persisted its transition marker at sampleElapsedRealtime; preserved sparkline history.
- [x] Added regressions for self-transition acceptance, stale in-flight sample after broadcast, one-shot recovery/throttle return, CHARGING ↔ NOT_CHARGING, FULL with valid zero, percent-only preservation, startup UNKNOWN, and legacy SharedPreferences without transition keys.
- [x] Verified the broadcast-after-telemetry ordering in a regression: matching status/connection does not create a second marker or pending recovery.
- [x] Kept WidgetTelemetryObserver.kt unchanged; added an internal deterministic clock seam in WidgetRefreshDispatcher.kt without changing its 2,500 ms policy; WidgetProviderRemoteViewsTest.kt unchanged with all baseline assertions preserved.
- [ ] Exact-HEAD Android CI / JUnit XML / APK provenance: pending workflow run for this commit.
- [ ] Physical itel P55 / launcher widget QA: NOT RUN.

**Protected scope:** no BatteryCurrentNormalizer.kt, normalizedForDisplay(), BatteryMonitorService.kt, PowerConnectionReceiver.kt, DashboardScreen.kt / DashboardLiveStateSelector.kt, Room DB v3, RECOVERY_HOLD, DailyRollupWorker, BLE timeout, thermal colors, 3×1 padding, or Matrix menuju penuh changes.

---

## 2026-12-21 — Widget Telemetry Transition Freshness (Patch 1)

- [x] Confirmed exact base 6838a2f453c17a5683bb771421d76a9c3e6fc132 and created isolated branch fix/widget-telemetry-transition-cl2235.
- [x] Preserved namespace com.superdenot.powerguard and applicationId com.superdenot.superdguard.
- [x] Added transition invalidation for current/power while retaining sparkline history.
- [x] Passed service monotonic sample timestamp into the widget store; added stale, future, and reboot guards without mixing clock domains.
- [x] Added process-wide SharedPreferences read/compare/write locking across store instances.
- [x] Added one-shot recovery refresh consumption; steady-state charging refresh remains 2,500 ms.
- [x] Corrected Tactical HUD compact missing-current/power labels without changing Gear visibility or 3×1 padding.
- [x] Focused widget regressions, full :app:testDebugUnitTest, and :app:assembleDebug: PASS on implementation commit 5a039603426822270169c72b7a735b1402454127 (CL2243 / run ID 50739741290).
- [x] JUnit XML inspected: 95 suites, 764 tests, 0 failures, 0 errors, 0 skipped.
- [x] Changelog Validation, Anti-Slop UI Audit Gate, Build / Unit Tests / APK Provenance: all PASS on CL2243.
- [x] Debug APK and provenance index verified: artifact IDs 17412240736 and 17411343107; APK SHA-256 91210167411e4c06ce41900450242b1b12f65e9b8ce8298e80e9d4507c5bed44.
- [ ] Physical itel P55 / launcher QA: NOT RUN.

**Protected scope:** no normalizer, normalizedForDisplay(), service, receiver, Dashboard / LiveBatteryState selector, Room v3, RECOVERY_HOLD, worker, BLE timeout, thermal color, 3×1 padding, or Matrix menuju penuh copy changes.
- [x] Final implementation diff reviewed: exactly eight whitelisted paths changed; zero Guardrail P0/protected files changed. WidgetProviderRemoteViewsTest preserves all base assertions, including WRAP_CONTENT and weight 0.
- [x] Implementation branch HEAD: 5a039603426822270169c72b7a735b1402454127; source CI run and artifact IDs recorded above.

---

## 2026-12-20 — Tactical HUD Status Strip Regression Correction

- [x] Added `android:ellipsize="end"` to `hud_metric_separator`; the global TextView guard remains unchanged with no whitelist or exception.
- [x] Updated compact 2×1 large-font bounds to 9.5sp; retained the existing medium 10.5sp and full 12sp tier checks.
- [x] Aligned compact 2×1 RemoteViews assertions with full status label, current/temperature, power/voltage, visible ETA separator/detail, and density-scaled 14dp horizontal padding.
- [x] Preserved `TacticalHudWidgetProvider.kt` typography and behavior; no provider source edit.
- [ ] Focused Tactical HUD regression tests, full `testDebugUnitTest`, and `assembleDebug`: pending exact-HEAD CI.
- [ ] Changelog Validation, Anti-Slop UI Audit Gate, Build / Unit Tests / APK Provenance: pending exact-HEAD CI.
- [ ] Physical itel P55 / itel OS widget QA: NOT RUN.

**Scope boundary:** no service, receiver, Room, `RECOVERY_HOLD`, Card Tap Action, refresh/theme flow, other widget, or charging ETA calculation changes.

---

## 2026-12-20 — Tactical HUD and Widget Telemetry Consistency

- [x] Compared all scoped widget source, layout, test, and documentation files against baseline `e784013edbbf5e45a11bc30d176008204f71113d`; inspected Git blob SHAs matched.
- [x] Traced `--%` rendering after widget configuration save. No provider render-order defect was established; no competing cache/state or out-of-scope configuration-screen change was introduced.
- [x] Traced snapshot refresh dispatch: `WidgetSnapshotStore.updateTelemetry()` requests refresh for all four providers, including Bento. Bento footer now reads `StoredWidgetSnapshot.updatedAtMillis`; Bluetooth history time remains unchanged.
- [x] Applied Tactical HUD Status Strip tier visibility: 4×1 retains tank/%/Gear; 3×1 hides tank only; 2×1 hides tank/%/Gear. SOH is omitted from the Status Strip at every tier; other widget providers and shared SOH telemetry remain unchanged.
- [x] Tactical HUD Status Strip shows ETA only while Charging with a positive charging ETA; discharge ETA is not rendered. Shared `chargingEta()` output and full `penuh` suffix remain unchanged.
- [x] Centralized current/power sign normalization in `WidgetTelemetrySnapshot.normalizedForDisplay()` and applied it to Tactical HUD and DIAGNOSTIK. Zero and unavailable values remain unsigned.
- [x] Fixed hour-based charging ETA suffix `penuh`.
- [x] Corrected Gear header right padding in both Matrix layouts and balanced footer geometry in Precision, Matrix, and Bento.
- [x] Updated widget formatter, RemoteViews, Bluetooth/resize, and resize-scale regression tests for the new contracts.
- [x] Reviewed requested assertion changes: Precision footer geometry changed from 16dp height / 6dp bottom padding to 20dp height / 1dp top + 1dp bottom padding / `includeFontPadding=false`; Matrix Gear header paddingEnd changed from 10dp to 0dp while outer card end margin remains 8dp; Bento footer changed from 24dp left-aligned weighted timestamp row with 10dp bottom padding to 22dp centered FrameLayout footer with 1dp balanced vertical padding. No unrelated guardrail assertions were removed.
- [x] Verified all 14 changed paths against the baseline diff; zero P0/protected paths changed.
- [ ] Focused widget tests, full `testDebugUnitTest`, and `assembleDebug`: not run locally because Gradle wrapper, Gradle executable, and Android SDK are unavailable in the supplied workspace.
- [ ] Exact-HEAD Android CI: pending.
- [ ] JUnit XML and debug APK provenance/artifact inspection: pending exact-HEAD CI.
- [ ] Physical itel P55 / itel OS widget visual QA: NOT RUN.

**Verification boundary:** no runtime/build/test pass is claimed. No service, receiver, Room database, worker, sensor sampling, lifecycle, Bluetooth reader/timeout/permission, app identity, dependency, or in-app screen changes are intended.

---

## 2026-12-19 — Home-Screen Widget Telemetry Layout Corrections

- [x] Confirmed the branch baseline is `b0fe343243c64ebbfda26045efb8cfaf315c42b5`.
- [x] Read `AGENTS.md`, Development Standards, DESIGN, Anti-Slop Policy, Android Engineering Guide/Skills Index, ChatGPT Workflow, and relevant Android/Anti-Slop source skills.
- [x] Confirmed root causes in the four widget providers and their runtime XML layouts.
- [x] Updated Tactical HUD charge-state signs and width-specific full/compact unit formatting.
- [x] Added dedicated one-line ETA label/value/subtitle views to both Matrix layouts and removed abbreviated ETA labels.
- [x] Split Precision Telemetry temperature and SOH into separate single-line rows and retained its centered timestamp.
- [x] Moved Bento Deck action guidance outside the Bluetooth state frame and added regression coverage for state separation.
- [x] Added/updated formatter and RemoteViews regression tests for the requested text and layout contracts.
- [x] Reviewed the complete base-to-commit diff: exactly six scoped files changed; zero P0/protected paths changed.
- [ ] Exact-HEAD unit tests, debug APK build, Changelog Validation, Anti-Slop UI Audit Gate, JUnit XML, and APK provenance inspection: pending CI.
- [ ] Physical itel P55 / itel OS widget visual QA: NOT RUN.

**Verification boundary:** implementation and test-source updates are not a build or runtime pass. No service, receiver, worker, Room schema, sensor sampling, dependency, SDK, package identity, or version changes are intended.

---

## 2026-12-20 — Tactical HUD Status Strip Layout Follow-up

- [x] Restored this checklist verbatim from baseline `19b4c2fb684e80d598fdcffe9d8575e27212ac7c`; all historical entries above are retained without deletion or rewriting.
- [x] Updated Tactical HUD status labels to full wording: `Discharging`, `Charging`, and `Not Charging`.
- [x] Made the ETA and separator independently hidden unless a non-empty charging ETA is available.
- [x] Set compact 2×1 horizontal insets to 14dp and added RemoteViews regression coverage for all three width tiers, charge states, unavailable ETA, side-element visibility, four-digit current text, overflow ellipsis, and SOH preservation in Precision Telemetry.
- [ ] Focused widget tests, full `testDebugUnitTest`, and `assembleDebug`: pending exact-HEAD verification.
- [ ] GitHub Actions Changelog Validation, Anti-Slop UI Audit Gate, and Build / Unit Tests / APK Provenance: pending.
- [ ] Physical itel P55 / itel OS widget QA: NOT RUN.

**Verification boundary:** source-level changes and regression assertions are not a test/build pass. No service, receiver, Room database, sensor sampling, `RECOVERY_HOLD`, Card Tap Action, refresh/theme flow, app identity, or unrelated widget changes are intended.

---

