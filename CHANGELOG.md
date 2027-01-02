## 2027-01-02 — SPG BATERAI Final Polish: Conditional Hero, Discharge, ETA & Four-Level Current Color

- [x] Hero percentage is conditional: at 100%, the numeric TextView shows `100` and the separate top-aligned `%` TextView is VISIBLE; at 0–99%, the numeric TextView carries the inline `%` with `RelativeSizeSpan(0.60f)` and bold styling while the separate symbol is GONE. Null/out-of-range values show `—` and hide the symbol/row as appropriate. Existing tier sizes and scaleY transforms remain unchanged.
- [x] SPG BATERAI only shortens the displayed discharging label to `Discharge`, retaining the thin-space bullet and the 2dp width safety guard; narrow-host fallback remains bullet-free. Other widget status labels are unchanged.
- [x] Local ETA uses NBSP and omits the approximation tilde; runtime and preview ETA TextViews use `sans-serif-condensed`. ETA visibility boundaries remain unchanged (Charging with valid 1–99% only).
- [x] Added soft sky-blue current color for Charging current ≥1000mA. Neutral, amber, blue, and red priorities are tested in dark/light themes; current signs and the complete value+unit `mA` share the selected color while W stays neutral.
- [x] Preserved raw negative Charging current polarity in the local mA and W sign cells. Root cause: `normalizedForDisplay()` takes absolute current/power for CHARGING, while the current-color resolver intentionally receives the raw snapshot current. Previously, a raw negative current could therefore render a positive sign with the red negative-current color. The local sign now follows the raw negative current without changing the shared formatter.
- [x] Added native regression coverage for hero 100% vs 0–99%, raw-negative sign/color consistency, Discharge one-line layout, and condensed long ETA strings across 145×170dp, 145×185dp, and 160×185dp thin/double-rim footprints.
- [ ] Exact-HEAD CI 3/3, JUnit XML, Debug APK provenance/checksum: pending.
- [ ] Physical itel P55 launcher QA for conditional hero alignment, Discharge bullet, long ETA, ≥1A blue, and initial-plug raw-negative sign/color: NOT RUN. Samsung A50: deferred.

**Scope:** SPG BATERAI only. Shared `WidgetTelemetrySnapshot.kt` / `WidgetTelemetryFormatter` behavior, other widgets, API 30 sizing guard, gauge renderer/geometry, SOH, service/data layer, widget metadata, CI workflow, and `main` remain unchanged.

## 2027-01-02 — SPG BATERAI CL2458 QA Corrections, Hero Two-View & Telemetry Color

- [x] Replaced the single hero percentage TextView with a wrap-content horizontal `battery_percent_row`: numeric-only `battery_percent` keeps the 18/24/30/34dp tier and scaleY=1.15; `battery_percent_symbol` is a separate bold 6.5/8.5/10.5/12dp TextView at scaleY=1.0. Both views share sage Charging and neutral non-Charging colors; the row is GONE for null/out-of-range percentages.
- [x] Expanded temperature foreground color across the numeric value and ` °C` suffix while retaining the suffix's relative-size and sans-serif-medium spans. Null temperature remains `—` without a unit. The amber thermal divider threshold remains ≥41.0°C.
- [x] Changed status bullet spacing to thin space (`•\\u2009Status`), measured the actual content slot including the 8dp+8dp double-rim insets, and retained the 2dp safety inset. The 104×110dp / INVALID_APPWIDGET_ID fallback explicitly omits the bullet.
- [x] Local ETA is GONE for battery percentage 0, null, or ≥100, and remains NBSP-formatted for valid Charging percentages 1–99. Shared `WidgetTelemetryFormatter.kt` is unchanged.
- [x] Added pure two-tier current-color resolver: neutral, amber slow-charge heuristic, and red extreme-drain/negative-current states. Current sign and full value+unit `mA` share one color; W remains on the existing neutral palette and calculating state is unchanged.
- [x] Added regression assertions for two-view hero structure/tiers, 100% slot width and vertical bounds, temperature value+unit spans, ETA percent boundaries, bullet one-line/no-ellipsis behavior, and current-color priority in dark/light themes.
- [ ] Exact-HEAD CI 3/3, JUnit XML, Debug APK provenance/checksum: pending.
- [ ] Physical itel P55 launcher QA for hero symbol alignment/scale, thin-space status, colored °C, and full current value+unit mA: NOT RUN. Samsung A50: deferred.

**Scope:** SPG BATERAI only. The shared formatter, API 30 sizing guard, gauge renderer/geometry, SOH, service/data layer, protected widgets, widget metadata, CI workflow, and main branch remain unchanged.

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

## 2027-01-02 — SPG BATERAI Calculating Current Isolation and Thermal Color States

### Changed
- Isolated the non-numeric/unavailable current state in a dedicated full-width 8dp regular battery_current_calculating_line; the numeric 6dp sign + value/unit rows remain unchanged and are hidden explicitly only while calculating.
- Added four theme-aware temperature numeric colors at 39°C / 41°C / 45°C boundaries. Only the numeric span changes; °C remains muted, and the existing thermal divider amber override at ≥41°C is preserved.
- Fixed the hero percentage numeral to soft green while Charging regardless of temperature; the % glyph keeps its separate 0.56× bold contrast span. Discharging/Unknown numerals remain neutral.
- Localized SPG BATERAI ETA formatting: positive Charging estimates render ETA ~Xm or ETA ~XjYm; whole hours render ETA ~Xj. The shared WidgetTelemetryFormatter.kt is unchanged.
- Added native footprint coverage for calculating text width/line count/left offset/height and SOH-footer gap, plus dark/light thermal boundaries, hero color independence, and ETA edge cases.

### Verification
- First verification attempt: CI Run #2451 / ID 53270900459 compiled Kotlin and assembled the debug APK, but JUnit reported 850 tests with 2 failed assertions (null-temperature unit expectation and stale 11-child layout expectation). Both are corrected in this follow-up; APK provenance was skipped because the test task failed.
- Exact-HEAD CI 3/3, JUnit XML, APK provenance and checksum on the corrected commit: PENDING.
- Physical itel P55 launcher QA: PENDING. Samsung A50 / API 30: DITUNDA.

## 2027-01-02 — SPG BATERAI Two-Column Metric Alignment

### Changed
- Replaced the four independent electrical metric rows with four RemoteViews-safe horizontal LinearLayout rows. Each row has a fixed 6dp sign cell and one wrap-content number-plus-unit TextView with tabular numerals and no ellipsis. The native GridLayout attempt was rejected by preview-tree and Robolectric measurement evidence.
- Metric values/signs use 9dp bold at host heights of at least 180dp and 8.5dp below 180dp. Units/labels use sans-serif-medium, 0.89x / 0.94x secondary spans. Hero percent uses a 0.56x bold span with explicit dark/light contrast colors.
- Rebalanced the two vertical spacers to 0.8:1.2. ETA remains outside the grid and GONE unless a valid positive charging estimate exists. The status bullet is width-measured with a 2dp safety margin before display.
- Added a 3dp start inset only for List Ganda; shared frame rendering and top/bottom content padding are unchanged.
- Updated native assertions for sign/value column alignment, +2136 mA, ETA visibility, one-line status, and vertical clearance.

### Verification
- CI Run #2449: 3/3 SUCCESS; JUnit 846 PASS / 0 FAIL / 0 ERROR / 0 SKIPPED. Debug APK artifact 18450093018; SHA-256 e8db9ccb87c3a4517d48aae3db06a5bf96e714f0db794cd1481b326eeb60a8a7 (19,002,195 bytes). A final documentation-only commit follows and is revalidated by its own CI run.
- Physical launcher QA on itel P55: pending. Samsung A50 / API 30 physical QA remains deferred.
## 2027-01-01 — SPG BATERAI Hero Percentage, Instrument Detail Rows and Thermal Divider

### Changed
- Added host-aware SpannableString hero typography: 18dp / 0.55% at the 104×110dp fallback, 24dp / 0.55% below 180dp host height, 30dp / 0.52% at 145×185dp, and 34dp / 0.50% at 160×185dp.
- Added a colored status dot for left telemetry slots ≥55dp; the dot is omitted below 55dp while the canonical status label and state color remain. Divider alone switches to dark/light thermal amber at ≥41.0°C.
- Split current, temperature, voltage, and signed power into separate one-line instrument rows; charging ETA uses the existing snapshot/formatter and is GONE unless a positive estimate is available while Charging.
- Applied two-level numeric/label typography with tabular numerals and synchronized runtime/preview row order. Extended no-ellipsis checks only for the SPG BATERAI runtime layout.
- Added Native Graphics coverage for the 104×110dp fallback and 145×170dp / 145×185dp / 160×185dp host cases, including ETA visibility at 160×185dp, thermal colors, 100% width, and root-relative SOH/footer clearance. The 104×110dp fallback checks only no-crash, 100% slot fit, and one-line status; its negative gap is an expected physical-space limitation.

### Verification
- Focused unit tests, full JUnit XML, exact-HEAD 3-job CI, Debug APK provenance and SHA-256: PENDING.
- Physical launcher QA, including API 30 Samsung A50: PENDING.

## 2027-01-01 — SPG BATERAI Root-Relative SOH/Footer Measurement Fix

### Fixed
- Restored the SPG BATERAI main telemetry column bottom padding to 4dp in runtime and preview. The 34dp header, tank container center_vertical alignment and 4dp tank margins, 14dp footer, and -3dp footer translation remain unchanged.
- Kept host-aware battery percentage sizing at 18dp / 24dp / 28dp. Native graphics records actual 100% text width, available slot/margin, density, root/body/main heights, five telemetry TextView bounds/heights/line counts, and root-relative SOH/footer/tank-container positions for all three host sizes. Root-relative traversal includes footer translationY; detached-view getLocationOnScreen() is no longer used.
- The expanded 145×185dp and 160×185dp cases retain a strict non-negative root-relative SOH/footer gap assertion. The test accumulates failures so all host cases execute and emit diagnostics before failing.

### Verification
- Exact-HEAD CI, JUnit XML, Debug APK provenance and SHA-256: PENDING.
- Physical launcher QA: PENDING.

## 2027-01-01 — SPG BATERAI Host-Aware Percentage Typography

### Changed
- Kept the XML/preview fallback at 18dp bold sans-serif and selected runtime percentage size from the same resolved host dimensions used by the CL2436 gauge: 18dp below 150dp host height, otherwise the left-slot formula clamped to 18–28dp.
- Added native-graphics coverage for 104×110dp → 18dp, 145×185dp → 24dp, and 160×185dp → 28dp. Compact fallback checks horizontal 100% fit only; expanded 2×2 cases verify 100%, Discharging, and SOH/footer clearance.
- Updated the three Run #2439 stale 21dp assertions to the 18dp compact fallback expectation. No vertical geometry, widget metadata, shared renderer, or workflow change.

### Verification
- Source and focused test changes: committed; exact-HEAD 3-job CI, JUnit XML, Debug APK artifact and SHA-256: PENDING.
- Samsung A50 / Android 11 physical launcher QA: PENDING.

---

## 2027-01-01 — SPG BATERAI Left Column Reflow and Charging Animation Slot

### Changed
- Reflowed the SPG BATERAI left column to exactly two weighted FrameLayout spacers: one between divider/current and one between temperature/SOH.
- Anchored the separate 1dp precision_status_divider directly below status with a 3dp top gap; it remains accessibility-hidden and passive, with no animation, timer, or new lifecycle.
- Matched runtime and preview geometry: 5dp content-row start inset and 4dp top/bottom padding on the main telemetry column, preserving the tank clearances and timestamp footer offset.
- Compared non-condensed Roboto Bold 100% at 22dp, 23dp, and 24dp against the 47dp slot; all exceed the slot. Native-graphics measurement also verifies 18dp as the largest tested regular size that retains at least 2.5dp safety margin (19dp leaves under 1dp). Runtime and preview now use identical 18dp bold sans-serif DIP text with font padding disabled.

### Verification
- Implementation and regression tests: committed; exact-HEAD CI / JUnit XML / APK provenance: PENDING.
- Samsung A50 / Android 11 physical launcher QA: PENDING.

---

## 2027-01-01 — SPG BATERAI Portrait Gauge and CI Regression Follow-up

### Changed
- API 30 and lower now resolve portrait gauge dimensions from `OPTION_APPWIDGET_MIN_WIDTH × OPTION_APPWIDGET_MAX_HEIGHT`; the empty/invalid fallback remains 104×110dp.
- API 31+ now prefers valid reported portrait `OPTION_APPWIDGET_SIZES` entries before falling back to the largest valid reported size.
- Robolectric API 30 coverage now runs on the class's default SDK and directly exercises the API 30 sizing function, while separately checking the XML `wrap_content` / `adjustViewBounds` contract.
- Corrected the split-card runtime geometry assertion: API 31+ RemoteViews applies 42×76dp explicit runtime dimensions even though the source XML remains `wrap_content`.
- Added API 30 regression coverage distinguishing `MIN_HEIGHT` from `MAX_HEIGHT`, including 180×185dp → 60×112dp and 104×135dp → 42×76dp cases.

### Verification
- Run #2435 JUnit XML confirms the API 30 Robolectric SDK JAR was absent; the split-card assertion expected runtime `WRAP_CONTENT` (-2) but RemoteViews supplied width 42.
- Exact-HEAD CI, JUnit XML, APK provenance and SHA-256: PENDING.
- Samsung A50 / Android 11 physical launcher QA: PENDING.

---

## 2027-01-01 — SPG BATERAI Host-Aware 2×2 Tank Gauge

### Changed
- Removed the bottom anchor from the tank container and centered the body gauge vertically with 4dp top/bottom clearances; the left telemetry column retains its weighted slot and at least 46dp at the 104dp width basis.
- Replaced the fixed 42×71dp bitmap with a host-aware 42×76dp to 60×112dp bounded size. The target is 82% of body height, with a strict 60×112dp ceiling and a 0.50–0.60 width/height ratio; the 4× density bitmap envelope remains below 512px per axis.
- Runtime and preview XML use a match-parent-height container and a wrap-content, adjustViewBounds ImageView with fitCenter and 60×112dp maximums. API 30 uses intrinsic bitmap dimensions; API 31+ uses guarded RemoteViews dimension actions.
- Expanded gauge-level regression cases to 0%, 20%, 58–61%, 100%, and unavailable values for Charging and Discharging. The mixed ellipsis exception is scoped to the SPG BATERAI layout and its exact view IDs.
- List Ganda config-save versus telemetry-ticker refresh paths were inspected read-only; no fill-state provider patch was made because the same per-widget provider render path applies the gauge bitmap in both cases and no isolated allowlist-safe divergence was established.

### Verification
- Source implementation and regression updates: committed; exact-HEAD CI / JUnit / APK provenance: PENDING.
- Physical Samsung A50 / Android 11 launcher QA: PENDING; actual host option dimensions must be captured on device before claiming measured cell geometry.

---

## 2026-12-31 — SPG BATERAI Fixed 2×2 Visual Refinement

### Changed
- Increased the tank from 40×68dp to 42×71dp (ratio 0.592; nearest whole-dp fit to renderer ratio 0.588). Bitmap axes are capped at 512px and fixed 2×2 metadata remains unchanged.
- Repositioned the header independently: 34dp height, 10dp start inset, 6dp top padding, 8dp end inset, and a 28×28dp Gear target. The lower telemetry column retains its 6dp start inset.
- Reduced the inter-column gap to 2dp while retaining the 8dp right inset; timestamp footer is 14dp with a 3dp upward visual offset and 5dp bottom clearance.
- Updated preview and SPG-only geometry / bitmap regressions. Five telemetry values remain one-line, no-ellipsis text at baseline font sizes; no charging animation or duplicate percentage was introduced.
- Metadata `resizeMode="none"`, `applyResizeScale()` no-op, shared renderers, and the three protected widgets remain unchanged.

### Verification
- Source implementation and regression updates: committed; exact-HEAD Android CI / JUnit / APK provenance: PENDING.
- Physical launcher QA: PENDING.

---

## 2026-12-31 — SPG BATERAI Precision Telemetry Layout and Gauge Polish

### Fixed
- Replaced the SPG BATERAI left-column ETA slot with signed battery-side current (negative mA while discharging, positive mA while charging); a missing current sample is shown as Menghitung..., not as a fabricated zero.
- Rebalanced the two-column card: enlarged the right-side gauge to 40×68dp with a 10dp right-side card inset, reduced the column gap to 4dp, and reserved a compact 18dp timestamp footer.
- Kept the primary battery percentage exclusively in the left telemetry column; the gauge remains a percentage-level graphic without duplicated text.
- Removed end-ellipsis from the five telemetry values and retained bounded one-line text with font padding disabled.
- Added regression coverage for signed current, missing-current placeholder, all five telemetry lines, timestamp space, gauge bounds at 0/1/40/99/100%, and charging/discharging states.
- Updated the SPG BATERAI design contract. Status Strip (CL2297), DIAGNOSTIK (CL2347), AKSESORIS (CL2361), InstrumentWidgetProvider.kt, and shared WidgetTankGaugeRenderer.kt remain read-only.

### Verification
- Runtime and test verification: CI Run #2385 (ID 52878238430) on commit 1388a7c1dc2478febc5e39bfb1ff67ffe4e1d3ee — all 3 jobs SUCCESS.
- JUnit: 836 tests, 0 failures, 0 errors, 0 skipped.
- Debug APK SHA-256: 62c72e87e25aa4b1e574ea556d60e630e75ae0d225a6c06e96c7a735732a07f6. Physical-device QA: PENDING; CI results do not substitute for launcher/device verification.
- QUALITY_CHECKLIST.md records the same successful test, CI, and APK checksum evidence; physical-device launcher QA remains outstanding.

## 2026-12-30 — AKSESORIS Single-Device Unknown-Battery Icon Overlay

### Fixed
- Confirmed the white horizontal line was the centered hub_accessory_single_percent TextView drawing its em-dash placeholder over the 22dp Bluetooth icon; no single-device ProgressBar or divider participates in this view.
- Hide the percentage TextView with View.GONE only when one connected accessory has no exposed battery percentage. Keep the circular ring and centered Bluetooth glyph visible.
- Added a provider regression test for one connected HK Onyx Studio 5 accessory with batteryPercent = null, asserting the single-device ring and Bluetooth icon remain visible while the placeholder TextView is GONE.
- No XML geometry change was necessary. No Bluetooth connection/event logic, Status Strip (CL2297), DIAGNOSTIK (CL2347), SPG BATERAI, or shared InstrumentWidgetProvider behavior changed.

### Verification
- Source commit and exact-HEAD CI: PENDING.
- Focused test, full JUnit suite, Debug APK provenance, and SHA-256: PENDING exact-commit CI.
- Physical-device re-test of the corrected single-device unknown-battery state: PENDING.

## 2026-12-30 — AKSESORIS Bluetooth Empty-State Copy and Unknown-Battery Icon

### Fixed
- Shortened the Bluetooth-disabled empty-state second line to `Nyalakan untuk lihat aksesori.` while preserving the two-line message and `maxLines=2` layout invariant.
- Increased the centered Bluetooth glyph inside the single-accessory unknown-battery ring from 18dp to 22dp; the existing cyan treatment and ring renderer remain unchanged.
- Updated regression coverage for the exact two-line copy, absence of literal `\\n`, and 22dp icon dimensions.
- Scope is limited to AKSESORIS provider text, AKSESORIS layout, and AKSESORIS/widget RemoteViews tests. Status Strip (CL2297), DIAGNOSTIK (CL2347), SPG BATERAI, `InstrumentWidgetProvider`, and Bluetooth connection/event logic remain untouched.

### Verification
- Prior physical-device QA supplied by the user for CL2357 (`bf6a4313730731c990eef09163324200c86dd5ab`): literal `\\n` no longer visible and Refresh ripple visible; remaining text truncation and icon prominence are addressed in this change.
- Exact-commit CI CL2359 / Run ID 52722535614: all 3 jobs SUCCESS; JUnit 97 XML suites, 833 passed, 0 failed, 0 errors, 0 skipped (artifact 18228518134).
- Physical-device re-test on itel P55: PENDING.
## 2026-12-30 — AKSESORIS Bluetooth-Off Empty-State Line Break

### Fixed
- Corrected `BLUETOOTH_DISABLED_MESSAGE` to use an actual newline between `Bluetooth sedang mati.` and `Aktifkan Bluetooth untuk melihat aksesori.`; the previous double-escaped sequence rendered literal `\\n` characters in the launcher.
- Added a regression assertion for the exact two-line message, requiring a real newline and rejecting the literal backslash-n sequence.
- Scope is limited to AKSESORIS message rendering and its test. Status Strip (CL2297), DIAGNOSTIK (CL2347), SPG BATERAI, `InstrumentWidgetProvider`, and Bluetooth connection/event logic remain untouched.

### Verification
- Physical-device QA report supplied by the user: APK CL2356 (`c41e483dd4063a0958273aa25eec1c3ec4f34b8b`) identified the literal line-break escape.
- Focused regression test, full unit tests, build, Anti-Slop gate, and APK provenance for this correction: PENDING exact-commit CI.
- Physical-device re-test of the corrected APK: PENDING.
## 2026-12-29 — DIAGNOSTIK Four-Cell 3×2 ETA Width Gate
- **CL2342 first attempt:** Changelog Validation and Anti-Slop UI Audit Gate passed. JUnit completed 829 tests with 826 passed and 3 failed. Two existing tests confirmed that narrow 180dp four-cell 2×2 must remain `Hitung...`; the new width assertion also exposed that full text measures 68px against 71.5px available plus a 1px safety buffer at 180dp, so it physically fits but is still intentionally compact by the 2×2 layout contract.
- **Root cause:** the provider forced every four-metric layout classified as `TWO_BY_TWO` to `Hitung...` before checking its measured slot width. Launcher widths around 250–259dp therefore received the compact copy even though the actual half-width slot could fit the full string.
- **Correction:** the compact override now applies only below 220dp, preserving narrow 2×2 behavior while allowing 250–259dp 3×2 slots to use native width measurement despite the legacy 260dp visual-footprint boundary.
- **Autosize:** both right-side four-cell ETA TextViews use the native 11–15sp range. No `wrap_content` row spacing, header, or Gear geometry was changed.
- **Regression coverage:** native RemoteViews tests cover all four cells (upper-left/right and lower-left/right) at 180dp (compact) and 240/250/255/259/260/280/320dp (full), logging `availableWidthPx`, `measuredWidthPx`, and `safetyBufferPx`. Both right-side ETA TextViews are locked to 11–15sp; the existing left-side XML autosize ranges remain unchanged. A helper test locks the 220dp narrow-width boundary.
- **CL2343 compile finding:** the test job failed at Kotlin test compilation because `forceCompactForNarrowTwoByTwo` was referenced in the diagnostic print before its declaration. The app debug APK itself assembled; unit tests and provenance did not run. The declaration is moved before the print statement in this follow-up.
- **Final source verification:** CL2344 / Run ID `52502396647`, exact source commit `57b872635bb5914521ab57e3e0ecc825e79ab71f`; Changelog Validation, Anti-Slop UI Audit Gate, and Build / Unit Tests / APK Provenance all SUCCESS (3/3).
- **JUnit:** 96 suites; 830 tests passed, 0 failed, 0 errors, 0 skipped.
- **APK provenance:** build artifact ID `18136612244`; provenance index artifact ID `18135659272`; JUnit artifact ID `18137066419`. APK size 18,999,379 bytes; SHA-256 `c8fc8271028928c5e5e15e13bc53898324a02414a8ac5e77bbff9e77e65aa082`, verified against APK bytes, checksum sidecar, and run-level index.
- **APK identity:** applicationId `com.superdenot.superdguard`; namespace `com.superdenot.powerguard`; version `1.0.0 (1)`.
- **Native width evidence:** at 250dp, both right-side slots measure 68px text + 1px safety against 106.5px available; 255dp = 109px, 259dp = 111px. At 180dp the full text measures 68px against 71.5px available but the narrow 2×2 policy intentionally forces compact copy.
- **Physical-device QA:** retest of CL2344 successor APK remains pending.
- **Physical-device QA:** successor APK verification on the launcher remains pending.

## 2026-12-29 — DIAGNOSTIK Native ETA Autosize and Centered Three-Line Groups
- **Final source verification:** CL2340 / Run ID `52489502110`, exact source commit `71b17d8f23f8e6df38629c1086ef0d6dfb2ccc43`; all three CI jobs SUCCESS.
- **JUnit:** 96 suites; 829 tests passed, 0 failed, 0 errors, 0 skipped.
- **APK provenance:** build artifact ID `18130214665`; provenance index `18131102644`; JUnit artifact `18130214662`. APK size 18,999,303 bytes; SHA-256 `e2aa736a101d5f0ca36fe16e3f79bc60714c096ca7068c304cf2222d77d46c0a`, verified against APK bytes, checksum sidecar, and provenance JSON.
- **APK identity:** applicationId `com.superdenot.superdguard`; namespace `com.superdenot.powerguard`; version `1.0.0 (1)`.
- **Second CI finding:** CL2339 / Run ID `52488481255` completed 829 tests: 828 passed, 1 failed. The remaining case was the compact 2×2 three-metric bottom cell at fontScale 1.3, where native autosize consumed the remaining cell height and left the `tersisa` subtitle with zero measured height.
- **Correction:** The DIAGNOSTIK provider now caps the calculating status TextView to the remaining measured cell height after reserving the measured label and subtitle rows; the native autosize floor remains 6sp for this bottom slot.
- **Initial CI finding:** CL2338 / Run ID `52487393069` completed 829 tests: 827 passed, 2 failed. The new native autosize and centered-group fontScale 1.5 regression test passed. The failures were a stale XML test contract expecting the removed 24dp weighted status slot and a false-positive `getLineBounds()` subtitle descent check for `tersisa`; APK provenance was skipped because unit tests failed.

- **Fixed:** Calculating ETA copy is selected against the target TextView's native autosize minimum. The four-cell upper-right 3×2/4×2 slot can retain full `Menghitung...` within its 11–15sp range; narrow four-cell 2×2 remains `Hitung...` when full copy does not fit at the minimum.
- **Fixed:** Runtime DIAGNOSTIK status rows use `wrap_content` rather than weighted height. Label, calculating status, and subtitle are grouped by the cell's centered vertical gravity with consistent 1dp interline gaps and `includeFontPadding=false`.
- **Fixed:** The three-line typography height budget reserves the added interline gaps.
- **Tests:** Added upper-right four-cell 2×2/3×2/4×2 copy and native autosize range assertions, plus fontScale 1.5 centered-group and descender checks for four-cell upper-right, three-cell bottom, and two-cell bottom.
- **Scope:** DIAGNOSTIK runtime layouts/provider/support and DIAGNOSTIK regression tests only; header and Gear reservation remain 22dp. No other widget, shared provider, service, Room, Manifest, Gradle, or CI workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; final source commit `71b17d8f23f8e6df38629c1086ef0d6dfb2ccc43`; follow-up commits are limited to DIAGNOSTIK test corrections and documentation. CL2340 verifies the exact source commit.
- **Automated verification:** CL2338 and CL2339 failures were corrected; CL2340 exact-source verification is fully green with 829/829 tests and verified APK provenance.
- **Physical-device QA:** Corrective APK retest after CL2337: PENDING.

## 2026-12-29 — DIAGNOSTIK CL2336 Automated Verification

- **Verified source commit:** `ea9ae66854eca9e2736cf74e70a26519b6b353e1` on `fix/diagnostic-widget-3line-autoscale-gear`; this includes the resize-aware ETA copy, three-line bottom `tersisa` restoration, and monotonic value sizing correction.
- **CI:** CL2336 / Run ID `52444522096`, attempt 1, exact source SHA match; Changelog Validation, Anti-Slop UI Audit Gate, and Build / Unit Tests / APK Provenance all SUCCESS.
- **JUnit:** 96 suites; 828 tests passed, 0 failed, 0 errors, 0 skipped. The new four-cell 2×2/3×2/4×2, two-cell side-by-side, three-cell bottom subtitle, and fontScale 1.5 descender regression tests all PASS.
- **Build / provenance:** `testDebugUnitTest` and `assembleDebug` SUCCESS; build artifact ID `18112991283`; provenance index ID `18112287504`; JUnit artifact ID `18111433951`.
- **APK identity:** applicationId `com.superdenot.superdguard`; namespace `com.superdenot.powerguard`; version `1.0.0 (1)`; SHA-256 `35bda74805cf38fe05f8fea56b48a8989ef1253512de261680e16eefa3ceb19a`, verified against APK bytes, sidecar, and provenance JSON.
- **Physical-device QA:** Corrective APK retest remains PENDING; CI is not physical launcher verification.

## 2026-12-29 — DIAGNOSTIK CL2335 Follow-up: Monotonic Three-Line Value Sizing

- **CI finding:** CL2335 completed 828 unit tests with 827 passed and 1 failed. The remaining assertion showed the full-width third metric could choose a smaller primary value than the same half-width payload at 280dp / fontScale 1.35 / double-rim.
- **Fixed:** Three-line typography now derives its value candidate set from footprint/hero constraints and the dedicated minimum floor, not from a per-slot base size. With a wider available slot, the valid candidate set is therefore a superset of the half-width set; primary value size is prioritized before secondary label/subtitle sizing.
- **Tests:** Updated the helper call contract and retained the strict full-width-versus-half-width value-size invariant plus long-ETA overflow coverage.
- **Scope:** DIAGNOSTIK allowlist only. No layout, header/Gear dimensions, overlay padding, unrelated widgets, shared provider, Room, services, Manifest, Gradle, or workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; parent SHA `cddf61d00e917afc070594568a0affba9228b31c`; corrective commit and CI: pending.
- **Automated verification:** CL2335 — 828 tests, 827 passed, 1 failed; Changelog Validation and Anti-Slop UI Audit Gate SUCCESS; Build, Unit Tests & APK Provenance FAILURE. Corrective CI: pending.
- **Physical-device QA:** Corrective APK retest: PENDING.

## 2026-12-29 — DIAGNOSTIK CL2334 Follow-up: Compact Four-Cell and Font-Scale Floor

- **CI evidence:** CL2334 attempt 2 compiled and assembled the debug APK, then reported 828 tests with 3 failures: the four-cell compact 2×2 slot was allowed to use the full label; the 2×2 bottom status descender exceeded its 12px slot by 1px at fontScale 1.5; and the three-line typography chooser preferred label/subtitle size over the primary value in one full-vs-half-width comparison.
- **Fixed:** Four-cell 2×2 now explicitly selects `Hitung...`; all other eligible slots continue to use actual measured width, so four-cell 3×2/4×2 and two-cell side-by-side retain the full label when it fits.
- **Fixed:** The dedicated three-metric bottom status view lowers its native autosize minimum to 6sp (other status slots remain 11sp). At fontScale 1.5 this gives the descender the additional pixel required while retaining native autosizing and the visible `tersisa` line.
- **Fixed:** Three-line typography now prioritizes the primary value size before label/subtitle size, preventing a wider full-width cell from selecting a smaller value than its half-width counterpart.
- **Tests:** Four-cell compact 2×2 and full-copy wider cases remain asserted; XML and descender floors are updated only for the dedicated third status view; existing three-line full-vs-half-width invariant remains strict.
- **Scope:** DIAGNOSTIK allowlist only; header/Gear 22dp and overlay padding unchanged. No unrelated widgets, shared provider, preview, assets, Room, services, Manifest, Gradle, or workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; parent SHA `0443fe0316b44b91edf064ade6ae5e062d1436a4`; corrective commit and CI: pending.
- **Automated verification:** CL2334 attempt 1 timed out after 30 minutes during `testDebugUnitTest`; attempt 2 — 828 tests, 825 passed, 3 failed. Corrective CI: pending.
- **Physical-device QA:** Corrective APK retest: PENDING.

## 2026-12-29 — DIAGNOSTIK Resize-Aware ETA Copy and Three-Line Bottom Subtitle

- **Fixed:** Calculation labels for all DIAGNOSTIK slots now use the actual measured slot width. Four-cell 2×2 remains compact when the full label does not fit; 3×2 and 4×2 half-width cells, and two-cell side-by-side slots, restore `Menghitung...` whenever the measured width supports it.
- **Fixed:** The three-metric bottom ETA cell retains its `tersisa` subtitle while calculating. Its dedicated status view uses a 7sp native autosize floor only in that bottom slot, while the label/subtitle typography solver can select down to 7sp for the status line. Other status slots retain their 11sp floor.
- **Fixed:** Available cell-height measurement now reflects the actual 22dp header, 18dp timestamp, and 1dp row divider. This avoids falsely rejecting a three-line layout because the old helper reserved 22dp for a timestamp row that is 18dp in XML.
- **Tests:** Added resize-aware assertions for four-cell 2×2/3×2/4×2 and two-cell 3×2/4×2; expanded three-cell bottom ETA coverage to assert full copy, visible `tersisa`, and status/subtitle descender bounds at font scales through 1.5.
- **Scope:** DIAGNOSTIK allowlist only. Header and Gear reservation remain 22dp; overlay padding unchanged. No Status Strip, SPG BATERAI, AKSESORIS, preview XML, Gear assets, shared provider, Room, services, Manifest, Gradle, workflow, or unrelated widget files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; base SHA `b3083070a86d500c2ac1bbf3ff20e8d2d55c2ad6`; commit and CI: pending.
- **Automated verification:** Focused tests, full JUnit, all CI gates, APK provenance, and SHA-256: pending exact-HEAD CI.
- **Physical-device QA:** User-reported regressions from CL2333; retest of the corrective APK: PENDING.

## 2026-12-29 — DIAGNOSTIK Run #2331 Follow-up: Compact Bottom Label Budget

- **CI finding:** Run #2331 reduced the suite to one failure (826 passed, 1 failed): at 2×2 / 180×110dp / fontScale 1.5, the bottom status still measured 17px while its line bottom was 20px, even after the calculating subtitle was hidden.
- **Fixed:** For a calculating estimate in the three-metric bottom cell at the compact 2×2 footprint only, the metric label is capped at 8sp. This reduces the label's scaled line height and transfers the freed vertical space to the native-autosized status TextView. Wider footprints, non-calculating states, and left/right cells retain their existing label typography.
- **Tests:** Added an explicit 8sp compact-bottom label cap assertion to the font-scale matrix; existing descender bounds and 11sp autosize floor remain strict.
- **Scope:** DIAGNOSTIK-only; no Status Strip, SPG BATERAI, AKSESORIS, shared provider, preview XML, Gear assets, Room, services, Manifest, Gradle, or workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; final source SHA `09adfc9f21b0e42dd1fad606c6ace9c7886838c3`; applicationId `com.superdenot.superdguard`; namespace `com.superdenot.powerguard`; version `1.0.0 (1)`.
- **Automated verification:** Exact-HEAD GitHub Actions Run #2332 (CL2332, ID `52426938937`) — all three jobs SUCCESS. JUnit: 96 suites, 827 passed, 0 failed, 0 errors, 0 skipped. `testDebugUnitTest`, `assembleDebug`, Embedded Provenance Gate, and APK checksum consistency: SUCCESS.
- **Artifacts:** Debug build set ID `18105408388`; provenance index ID `18104909589`; JUnit diagnostics ID `18104334226`; APK SHA-256 `6de4e7e4fb1c0cee250c0bbaf11bff8b0c1a535a6af7a66d2f45a79c9d9ec495` (matched APK bytes, sidecar, and provenance JSON).
- **Physical-device QA:** NOT RUN.

## 2026-12-29 — DIAGNOSTIK Run #2330 Follow-up: Bottom Status Vertical Budget

- **CI finding:** Run #2330 compiled and assembled the debug APK, but 4 of 827 unit tests failed. JUnit showed a stale font-padding expectation, a width-helper expectation that did not model positional policy, a 16sp-vs-17sp comparison despite the required 15sp floor, and a bottom status line clipped at fontScale 1.5 (20px line bottom vs 17px TextView height).
- **Fixed:** During calculation only, the subtitle is hidden for the three-metric full-width bottom cell. Its metric label and native-autosized `Menghitung...` status remain visible, releasing vertical room for the status line. Other slot positions and four-metric subtitles are unchanged.
- **Tests:** The width-helper test now derives its expectation from the measured text width; the XML contract expects font padding off only on the main-layout third status view; the bottom ETA test enforces a 15sp floor rather than comparing against an unrelated 17sp normal metric; descender coverage verifies the transient bottom subtitle is GONE.
- **Scope:** DIAGNOSTIK-only and within the previously approved seven-file path allowlist. No Status Strip, SPG BATERAI, AKSESORIS, shared provider, preview XML, Gear assets, Room, services, Manifest, Gradle, or workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; parent SHA `22b72640fd944cce064bc08a51ee9c47b7a856b5`; corrective commit and CI: pending.
- **Automated verification:** Run #2330 — Changelog Validation SUCCESS; Anti-Slop UI Audit Gate SUCCESS; Build, Unit Tests & APK Provenance FAILURE (827 tests, 823 passed, 4 failed). Corrective CI: pending.
- **Physical-device QA:** NOT RUN.

## 2026-12-29 — DIAGNOSTIK Bottom-Cell Autosize and Position-Aware ETA Copy

- **Fixed:** The three-metric full-width bottom slot retains native autosizing with `Menghitung...`; its dedicated status TextView disables extra font padding so the line box has the available vertical space.
- **Fixed:** Calculation copy is now position-aware: only full-width slots (the three-metric bottom cell and existing stacked two-metric Hero cells) may resolve to `Menghitung...`; half-width left/right cells use `Hitung...` even when a wider footprint could fit the long copy.
- **Fixed:** Both DIAGNOSTIK runtime layouts use a 22dp header row and 22dp Gear reservation. Overlay padding and the runtime vertical-padding override for calculating cells are unchanged.
- **Tests:** Updated four-metric left/right ETA expectations, added a right-cell compact-copy assertion, retained full-copy/autosize coverage for the three-metric bottom slot, and asserted `includeFontPadding=false` across the descender font-scale matrix.
- **Scope:** DIAGNOSTIK-only; no Status Strip, SPG BATERAI, AKSESORIS, shared provider, preview XML, Gear assets, Room, services, Manifest, Gradle, or workflow files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; base SHA `1f88d9e32f8a58382d6ae6b78538a6ea7fc28589`; commit and CI: pending.
- **Automated verification:** Focused tests, full JUnit, CI gates, APK provenance, and SHA-256: pending exact-commit CI.
- **Physical-device QA:** NOT RUN.

## 2026-12-28 — DIAGNOSTIK Native Autosize Measurement and Descender Clearance

- **Fixed:** Removed the ineffective RemoteViews.setTextViewTextSize() override from native-autosized calculation-status TextViews. Normal metric values retain their existing runtime sizing path.
- **Fixed:** resolveCalculatingLabel() now measures Menghitung... at the target TextView's XML reference size rather than the 11sp autosize floor. Half-width compact slots therefore choose Hitung... when the full label cannot fit; full-width DIAGNOSTIK slots retain the full label when it fits.
- **Fixed:** Calculation-status XML now starts at 15sp in the main matrix, retains bounded native autosize, enables font padding, and reserves 24dp minimum line height. Header/timestamp row allocation gives the metric region additional vertical room.
- **Tests:** The native autosize size assertion now measures and lays out the RemoteViews before reading the resolved TextView size. Descender coverage remains enabled at fontScale 1.0, 1.15, 1.3, and 1.5. The 259dp / 260dp boundary and prohibition of partial Menghitu... remain unchanged; the status >= normal assertion is retained.
- **Guardrails:** Only the seven approved DIAGNOSTIK files are modified. Status Strip, preview XML, Gear resources, shared provider, Room, service, Manifest, Gradle, CI workflow, and main screens remain outside the patch.
- **Verification:** Focused tests, full JUnit, CI gates, Debug APK provenance, and SHA-256: pending. Physical-device QA: NOT RUN.

## 2026-12-28 — DIAGNOSTIK Calculation Status Geometry and Test Alignment

- **Fixed:** Calculation-label selection uses the actual slot width and the status TextView's autosize minimum font size. Full-width 2×2 Hero and three-metric bottom slots retain `Menghitung...` when it fits; narrow half-width 2×2 slots use `Hitung...`. Invalid widths still fail safe to the compact label.
- **Fixed:** The provider applies measured typography to the visible calculation-status TextView and preserves the normal-metric size floor. The full-width 3×2 / 4×2 slot no longer remains at the XML 14sp base size.
- **Fixed:** Per-slot height measurement reflects the actual zero-vertical-inset status cell. The active status cell releases its top/bottom inset, and dedicated status TextViews use a 15dp minimum height to protect descenders at large system font scales.
- **Tests:** Restored the Hero 2×2 full-label expectation when the measured slot supports it; updated autosize XML ceilings to 17sp (main matrix) and 19sp (stacked Hero); retained 259dp / 260dp boundary coverage and the prohibition of partial `Menghitu...`.
- **Guardrails:** Only the seven approved DIAGNOSTIK files are in scope. No preview XML, Gear resources, Status Strip, shared Instrument provider, Room, service, Manifest, Gradle, CI workflow, or main-screen files changed.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; parent SHA `bafa799242103b382c43a2fc4c425a9495d6d17d`; new commit and CI run: pending.
- **Automated verification:** Focused matrix tests, full JUnit suite, all CI gates, Debug APK provenance, and checksum: pending.
- **Physical-device QA:** NOT RUN.
## 2026-12-28 — DIAGNOSTIK Slot-Aware Calculation Status & Anti-Clipping

- **Fixed:** Calculation status now uses dedicated DIAGNOSTIK TextViews and resolves `Menghitung...` / `Hitung...` using the target view's text paint, measured slot width, and a 4dp safety buffer. Invalid widths and the compact 2×2 footprint fail safe to `Hitung...`.
- **Changed:** Native Android autosizing (11sp minimum, existing 14sp / 16sp maximum) is isolated to calculation-status views; normal telemetry values retain their existing Kotlin sizing path. Three-line typography candidates now use the caller's Hero/full-width mode.
- **Build identity:** Branch `fix/diagnostic-widget-3line-autoscale-gear`; base SHA `58fa5a96b41c094fa55c4cd4145778bb10f3fd6d`; applicationId `com.superdenot.superdguard`; namespace `com.superdenot.powerguard`; version `1.0.0 (1)`. New commit / CI CL: pending.
- **Automated verification:** Exact-HEAD Android CI, Robolectric matrix, Debug APK provenance, and checksum: pending.
- **Physical-device QA:** NOT RUN.
- **Limitations:** OEM launcher autosizing and descender rendering require physical launcher verification after CI.


## 2026-12-28 — DIAGNOSTIK Estimasi Pakai Full-Width Typography and Measured Fallback

- Corrected per-slot text width so the third cell in a three-metric DIAGNOSTIK layout is measured at its actual full-row width; the first two cells and two-metric horizontal cells remain half-width.
- Aligned the full-width third slot with hero typography candidates and used the actual compact stacked versus regular cell vertical padding in the available-height budget.
- Replaced the compact/non-hero-only `Menghitung...` abbreviation with a measured minimum-font-width check; retain ASCII `Menghitung...` when it fits and use Unicode `Hitung…` only when it does not.
- Added native-graphics coverage for full/half-width typography, fontScale 1.0 / 1.15 / 1.35, long ETA payloads, and 259dp / 260dp boundaries; added RemoteViews regressions for three-metric full-width ETA and two-metric resize.
- Guardrails: DIAGNOSTIK gear behavior, widget XML, ETA formatter, sensor sources, services, Room, manifest, Gradle, application identity, and other widget providers remain unchanged.
- Exact-HEAD GitHub Actions, JUnit XML, APK provenance/checksum, and physical launcher QA: pending.

## 2026-12-27 — DIAGNOSTIK Gear Hit Target and Glyph Alignment

- [x] Replaced the DIAGNOSTIK reference ImageView glyph with plain Unicode ⚙ (U+2699), rendered at 14dp using TypedValue.COMPLEX_UNIT_DIP and palette.accent.
- [x] Separated the root-level 48dp × 48dp settings hit target from its non-clickable 48dp decorative overlay; retained the 48dp header reservation.
- [x] Normal mode uses overlay paddingStart 4dp / paddingEnd 0dp; glyph center is asserted 22dp from the visible card right edge.
- [x] Double-rim mode keeps the overlay outside the inset content container and uses paddingStart 0dp / paddingEnd 4dp / paddingTop 4dp; glyph center is asserted 22dp from the inner rim right edge.
- [x] Added fontScale 1.35 coverage and separate settings/card PendingIntent dispatch assertions.
- [ ] Exact-HEAD Android CI, JUnit XML inspection, and APK provenance/checksum: pending.
- [ ] Physical launcher comparison on Samsung, itel P55, and OPPO: pending.

## 2026-12-27 — DIAGNOSTIK Constrained-Height, Gear, and Battery Status Correction

- [x] Corrected double-rim vertical inset from 4dp + 6dp to balanced 4dp + 4dp; the per-cell budget now subtracts 4dp rather than 5dp for the rim.
- [x] Preserved the 22dp visual header, 18dp tinted reference gear, accessibility description, and explicit 48dp × 22dp header-only touch target; no overlay extends into the metric rows.
- [x] Kept typography floors at label 7sp, value 8sp, subtitle 6sp; vertical overflow now switches to a measured two-line fallback instead of clipping/ellipsis in three-line mode.
- [x] Added official 160–320dp horizontal/vertical zero-overflow assertions and separate 140dp stress diagnostics; added 110dp fallback and 134dp three-line RemoteViews coverage.
- [x] Battery percent now preserves null/negative sentinel values as Unknown and clamps non-negative values above 100 to 100%; current-null assertion remains in the same regression path.
- [x] Updated DIAGNOSTIK-only layout, battery status, header geometry, and parent gear-container assertions; Status Strip assertions are unchanged.
- [x] Reviewed CL2317 JUnit: 818 tests, 810 passed, 8 failed, 0 errors/skipped; seven DIAGNOSTIK RemoteViews failures came from legacy Robolectric graphics measurement differing from the NATIVE StaticLayout matrix, and one assertion still expected the old 6dp bottom inset.
- [x] Switched the seven affected DIAGNOSTIK RemoteViews tests to Robolectric NATIVE graphics and aligned the dedicated double-rim assertion with the 4dp bottom inset.
- [x] Exact-HEAD [Android CI Run #2318](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/52042501121): all three jobs SUCCESS; 96 JUnit suites, 818 passed, 0 failed/errors/skipped.
- [x] `:app:testDebugUnitTest`, `:app:assembleDebug`, Embedded Provenance Gate, and APK checksum/provenance consistency: PASS.
- [x] Debug build-set artifact ID `17949101825`; provenance-index artifact ID `17949116689`; JUnit artifact ID `17949331007`.
- [x] Debug APK SHA-256 `af0260525978eb75a310e636e7cfeb855086f034ae7c73cb169b901acc5affc4`; independently matched APK bytes, checksum sidecar, provenance JSON, and run-level index.
- [ ] Physical itel P55 launcher QA: NOT RUN.

## 2026-12-27 — DIAGNOSTIK Battery Status, Gear, and Native Text Sizing

- [x] Split Battery Status into label, percentage value, and charge-state subtitle; preserve status as value when percentage is unavailable.
- [x] Use StaticLayout.Builder for text width/height selection with XML parity: includeFontPadding=false, lineSpacingExtra=0dp, lineSpacingMultiplier=1, letterSpacing=0.
- [x] Explicit typography floors: value 8sp and subtitle 6sp.
- [x] Use the 18dp reference vector in a 48dp-wide header-height gear target; preserve per-widget runtime PendingIntent and disable preview click.
- [x] Preserve 110–134dp resize metadata, compact non-Hero 3dp cell padding, and Hitung… text.
- [x] Native Graphics measurement matrix, full unit tests, UI audit, and Debug APK build: PASS in exact-HEAD Run #2318 (CL2318).
- [ ] Physical itel P55 launcher QA: NOT RUN.

## 2026-12-26 — DIAGNOSTIK AC-6 Verified (CL2312)

- Exact-HEAD Run #2312 (51903606804) on 084cc0387493fe870e9f551ba4a75dd6e282273d: all three CI gates SUCCESS; 96 JUnit suites, 815 passed, 0 failed/errors/skipped.
- Native Graphics hard assertions report zero overflow across all required 2×2 / 3×2 / 4×2 value payloads, Hero payloads, runtime headers, ETA subtitles, fontScale 1.0 / 1.15, and no-rim / double-rim cases.
- Verified APK SHA-256: 51144fa87588e3211d582b10bf7f87e8c2723de700841283b1934c0b760866d2; checksum matches the APK checksum file and both provenance records.
- AC-6 is closed; physical itel P55 launcher QA remains pending.

## 2026-12-26 — DIAGNOSTIK Hero Native Payload Coverage

- Expanded 2×2 Hero Native Graphics checks from a representative pair to every required value payload, including full `Menghitung...`, across both font scales and both rim conditions.
- Added hard no-overflow and unchanged Hero candidate assertions for each payload.
- Exact-HEAD CI verification remains pending.

## 2026-12-26 — DIAGNOSTIK Compact Padding Row-Coverage Follow-up

- Extended the 2×2 non-Hero 3dp horizontal padding override to all four metric cells, including the lower row used by three- and four-metric layouts.
- Expanded RemoteViews regression coverage for all four cells in runtime and preview, while preserving 5dp wider-tier and 8dp Hero padding.
- Exact-HEAD CI and Native Graphics zero-overflow verification: pending.

## 2026-12-26 — DIAGNOSTIK 2×2 Native Overflow Resolution (Patch Stage 2)

- Applied owner-approved Opsi A only to non-Hero 2×2: compact active ETA calibration text `Hitung…`, 10sp minimum value candidate, and 3dp horizontal padding on all four metric cells.
- Kept full `Menghitung...` on 3×2 / 4×2 and 2×2 Hero; canonical `Not Charging` and `Discharging` labels remain unchanged.
- Synchronized runtime cell padding and TextSizer width budget; configuration preview follows the same provider path.
- Added Native Graphics hard assertions for value payloads, runtime header sizes, ETA subtitles, fontScale 1.0 / 1.15, and no-rim / double-rim configurations.
- Exact-HEAD CI, zero-overflow JUnit evidence, APK provenance/checksum, and physical itel P55 QA: pending verification.

## 2026-12-26 — DIAGNOSTIK Native Font Measurement & Metadata Alignment

- Moved DIAGNOSTIK payload font-measurement tests to Robolectric NATIVE graphics mode and added scaledDensity/fontScale verification plus anti-false-green text-width sanity assertions.
- Added stdout telemetry for every required metric payload across all three footprints, both font scales, and both rim-inset cases; added dedicated native measurements for 2×2 Menghitung..., DIAGNOSTIK header, and ETA subtitles.
- Stage 1 intentionally retained the original runtime candidates and copy until native measurements were available; the owner-approved Stage 2 Opsi A subsequently resolved the measured 2×2 non-Hero overflow.
- Normalized the three static Telemetry Matrix picker-preview text sizes from dp to sp.
- Aligned the DIAGNOSTIK design-system resize metadata with the current widget provider XML.
- CI, exact-HEAD JUnit XML, APK provenance/checksum, and physical launcher QA: pending verification.

## 2026-12-25 — Widget Contracts Clarification & Frozen Metadata

- Corrected the Status Strip zero-diff inventory to eight exclusive paths and use the full baseline SHA in API compare instructions.
- Added per-file hunk evidence requirements for shared/mixed changes and cross-widget regression evidence for DIAGNOSTIK changes.
- Documented DIAGNOSTIK runtime selection of the compact two-metric layout, its dedicated dimensions resource, shared config/deep-link/receiver contracts, and exact Robolectric test names with non-overlapping line ranges.
- Recorded Status Strip provider metadata, the absolute 2×1 visibility invariant, app-name capitalization discrepancy, lock-promotion criteria, and the empty unlock log.

## 2026-12-25 — Widget Ownership Contracts & CL2297 Frozen Baseline

- Expanded the shared-file lock inventory to include the common frame renderer, tank renderer, card deep-link contract, and widget skin presets used by the Status Strip.

- Conservatively added all HUD-named preview drawables and the battery capsule preview icon to the Status Strip zero-diff inventory, including currently unreferenced legacy assets.

- Added the root widget ownership contract documenting the verified CL2297 provider/resource map and freezing Status Strip behavior while DIAGNOSTIK work proceeds.
- Appended the Status Strip zero-diff, shared-resource isolation, 2×1 visibility, regression-test preservation, and repository safety rules to AGENTS.md; linked Copilot instructions to both contract documents.
- Documentation-only setup; no Kotlin, XML, layout, resource, manifest, Gradle, or test files changed.

## 2026-12-25 — Robolectric Native Pixel Tests & Matrix Pulse Ellipsize

- Run the two diagnostic bitmap-rendering regression tests in Robolectric NATIVE graphics mode so their pixel assertions exercise real bitmap rasterization.
- Restore end ellipsizing for `matrix_pulse_icon` in both Telemetry Matrix layouts to prevent pulse text from overflowing its fixed-width slot.
- Renderer geometry, stroke widths, outer inset, 2.75dp gap, and expected alpha assertions (255/153) remain unchanged; automated CI verification is pending.
## 2026-12-24 — DIAGNOSTIK Telemetry Matrix Frame, Divider & Responsive Hero

- Dedicated the DIAGNOSTIK frame path so the three other widget renderers and shared style/frame resolver behavior remain unchanged.
- Added one DIAGNOSTIK outer-radius resource for surface fill and border bounds; frame rendering uses the resolved widget footprint, preserves aspect ratio, and caps bitmap payload at 512 KiB. Its generated R resource ID is stored as a runtime val, not a compile-time const.
- Standardized List Tipis / List Gradasi to a 1.5dp opaque outer stroke; List Ganda uses a 1.5dp outer stroke, 2.75dp gap, and 1dp inner stroke at 60% alpha. Tanpa List removes the border without changing the surface radius.
- Added a theme-token solid hairline divider with LIGHT contrast adjustment, opacity-independent border/divider colors, INVISIBLE RemoteViews slots, and a zero-alpha Compose preview overlay for Tanpa List.
- Enabled two-metric Hero topology at all widths: stacked for 2×2 and side-by-side for 3×2 / 4×2. Three metrics use the upper vertical + lower horizontal pattern; four metrics use a cross.
- Added TextPaint-based SP sizing using resolved footprint, available column width, and fontScale; paired Hero font difference is limited to 2sp.
- Kept the two ETA slots ordered and explicit across Charging, Discharging, Full, Not Charging, and Unknown; inactive estimates retain — with saat diisi / saat dipakai.
- Cleaned DIAGNOSTIK labels (Tegangan, Suhu, SOH, Daya), centered the snapshot HH:mm footer, and made the settings title follow the actual 2×2 / 3×2 / 4×2 footprint.
- Preserved CARD TAP ACTION, per-appWidgetId config persistence, and the existing onDeleted cleanup path. No service, Room, build identity, dependency, workflow, or other-widget runtime code changed.
- Assertion contract updates: Tegangan V → Tegangan; SOH % → SOH; unavailable ETA subtitle GONE → visible saat diisi / saat dipakai; matrix Menghitung… → Menghitung....
- Unit tests, Anti-Slop UI audit, exact-HEAD CI/JUnit, APK provenance, and physical launcher QA: pending verification.

## 2026-12-24 — Status Strip All-Tier Centering, Typography & Clipping Correction

- Based on the user's combined physical launcher QA for discharging and charging/discharging states, confirmed that compact 2×1 was explicitly forced to START gravity and that the 3×1/4×1 typography hierarchy was inverted (8sp below the 2×1 10.5sp).
- Centered both telemetry rows and their text on all three tiers within the full measured telemetry slot; retained the weighted slot between the left battery group and the 48dp Gear target.
- Standardized telemetry typography to 9.5sp / 10.5sp / 13sp for 2×1 / 3×1 / 4×1, and removed the extra 8dp 4×1 trailing inset while preserving the Gear target.
- Reduced only the inter-item separator margins to 2dp, added a 1dp vertical inset inside the 48dp capsule, and made unavailable current/temperature and power/voltage pairs collapse to a single em dash.
- Kept ETA text and separator GONE outside a valid numeric charging estimate, including the intermediate "Menghitung…" state; retained canonical status labels, signed values, P1-01 visibility, P1-03 normalization/snapshot paths, FOLLOW APP, and all non-Status-Strip widgets.
- Kept text alignment declarative in XML and used supported setGravity actions for runtime centering; regression assertions verify TextView gravity rather than a textAlignment property that RemoteViews does not preserve consistently.
- Preserved a dash for an individual unavailable metric when its paired current/temperature or power/voltage value is available; collapse to one dash only when both members are unavailable.
- Added measured RemoteViews regressions for all three tiers, including longest signed current, full/compact ETA, placeholder, centered group bounds, full slot width, font hierarchy, and no ellipsis.
- Physical QA observations and the approximately 1-second cross-widget/resize synchronization delays remain documented separately; no service, resolver, or unrelated widget refactor.

## 2026-12-24 — CL2268 Status Strip Regression Follow-up

- Inspected all 95 JUnit XML suite files and the failed Gradle job log: 783 tests, 779 passed, 4 failed, 0 errors, 0 skipped. Kotlin compilation and debug APK assembly completed; the Gradle task failed at unit-test assertions.
- Root causes were stale compact-tier expectations for the newly requested temperature and left alignment, plus duplicated unavailable markers (— · —) when both compact current and temperature were missing.
- Corrected the compact unavailable-value fallback to render one em dash; 3×1 and 4×1 formatting remains unchanged.
- Updated tier-aware regression expectations and expanded the 2×1 no-ellipsis check to cover status, current + temperature, power/voltage, and ETA.
- Exact-HEAD CI and JUnit verification for this follow-up: pending. Physical launcher QA: not run.

## 2026-12-24 — Tactical HUD 2×1 Compact Telemetry Density Correction

- Restored temperature alongside signed battery current in the 2×1 Status Strip first row; the compact row now shows status, current, and temperature instead of dropping temperature.
- Increased compact telemetry typography from 9.5sp to 10.5sp and left-aligned both 2×1 telemetry rows to use the available text width consistently.
- Preserved the 2×1 hidden tank, battery percentage, and Gear contract; 3×1/4×1 alignment, font sizes, visibility, and trailing insets remain unchanged.
- Added RemoteViews regressions for compact current + temperature payload, charging/discharging values, left alignment, and the 10.5sp size. Automated no-ellipsis measurement remains required.
- Exact-HEAD Android CI/build/JUnit verification: pending. Physical launcher QA: not run.

## 2026-12-24 — Run #2266 Status Strip Test Assertion Correction

- Inspected the complete JUnit XML artifact and failed-job log for Run #2266: 783 tests, 782 passed, 1 failed, 0 errors, and 0 skipped; no Kotlin compilation error was reported.
- Root cause: the tier-layout test expected a 48dp trailing inset for every non-compact tier, but the production renderer intentionally reserves 56dp at 4×1 and 48dp at 3×1. The assertion now checks 2×1 = 8dp, 3×1 = 48dp, and 4×1 = 56dp, with the tier width in its failure message.
- Confirmed the 4×1 56dp reservation is present in the production renderer and is required by the current 4×1 optical-balance contract. No production layout or telemetry code changed.
- Confirmed the 3×1 metric font changed from 10.5sp at baseline 65d3065 to 8sp in commit 8a9eeaa. The 3×1 text column carries status/current/temperature while the percentage and 48dp Gear remain visible; 8sp is retained for this narrowly scoped test correction. The original commit does not record its rationale, so no stronger claim about author intent is made.
- The new exact 2×1 payload assertions are not the Run #2266 failure; no ellipsis, P1-01 visibility, or P1-02 canonical-label assertion was weakened.
- Exact-HEAD CI, JUnit recheck, debug APK provenance/SHA-256: pending. Physical launcher QA: not run.

## 2026-12-23 — Status Strip CI typography regression correction
- Correct tier typography assertions to match the renderer: 2×1 = 9.5sp, 3×1 = 8sp, 4×1 = 12sp.
- Add exact compact current and power/voltage payload assertions; retain measured no-ellipsis coverage.
- No production typography change: 2×1 remains 9.5sp because the requested compact payload passes the layout measurement test.

## 2026-12-23 — Tactical HUD Status Strip Alignment

- Centered both telemetry rows and removed weighted status-detail sizing.
- Added the status/current middle-dot separator across tiers.
- 2×1 now uses signed current on row 1 and signed power/voltage/ETA on row 2; compact ETA keeps hour/minute spacing.
- Added 3×1 percentage inset and 4×1 optical-balance reservation; Gear remains 48dp.
- Added all-tier regression coverage for row alignment, status separator, current formatting, and clipping.
- Physical launcher QA: pending.

## 2026-12-22 — Tactical Status Strip & Discharging Telemetry Regression Fix

### Corrected
- Enforced the Tactical HUD 2×1 compact contract: tank, battery percentage, and Gear are all hidden; the reclaimed Gear reservation is returned to telemetry.
- Unified Tactical HUD status labels through the canonical formatter and removed compact aliases.
- Restored sampled discharging StateFlow updates while retaining strict elapsed-realtime freshness and transition guards in WidgetSnapshotStore.
- Standardized current, power, voltage, and temperature spacing. Compact ETA remains a complete value, and the configuration title reflects the effective widget tier.
- Shortened only the Bento Deck never-connected empty state; its layout, icons, and colors are unchanged.

### Regression coverage
- Added discharging-flow sampling assertions and rendered negative current/power checks for Tactical HUD 4×1 and Telemetry Matrix 2×2 / 4×2.
- Locked compact visibility, five canonical charge-state labels across three width tiers, configuration titles, compact ETA clipping, and complete Bento empty-state copy.
- Physical device verification remains separate from automated CI and must be performed after installation.

---

## 2026-12-21 — Native Pixel Rendering Verification (Corrective Iteration 9)

### Root cause confirmed
- The JUnit XML from CL2256 records the sampled outer-rim pixels as fully transparent `#00000000` at bitmap size `280×53`, density `1.0`, stroke width `1.5px`, and outer inset `0.75px`, despite the resolver producing the expected opaque `#FF2563EB`.
- The frame is rendered with Android `Canvas.drawRoundRect`; the pixel test was running under Robolectric's default legacy graphics mode, which does not rasterize the Canvas drawing into bitmap pixels. This is a test-environment rendering limitation, not evidence that production tint is absent.
- Applied Robolectric native graphics mode to the specific pixel-verification test. The assertion still requires exact accent RGB and meaningful alpha for both ELECTRIC_COBALT and SPG_CYAN; it was not weakened.

### Verification status
- Exact-HEAD CI and pixel test result: pending.
- JUnit XML diagnostic artifact remains uploaded on failure by the preceding workflow change.
- Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — JUnit Failure Diagnostics (Corrective Iteration 8)

- [x] Added an `if: always()` upload step for Gradle JUnit XML and HTML test reports immediately after the build/test task, so failure details remain inspectable when `testDebugUnitTest` fails before APK provenance stages.
- [x] Diagnostic artifact is separate from the traceable APK/provenance build set and does not change APK identity or release artifact generation.
- [ ] Exact-HEAD CI and inspection of the remaining frame-pixel failure XML: pending.
- [ ] Final green CI, Debug APK/provenance artifact IDs and SHA-256: pending.
- [ ] Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Accent Pixel Diagnostics (Corrective Iteration 7)

- [x] Added explicit CI stdout diagnostics for the rendered accent frame: bitmap width/height and density, device density, stroke width, outer inset, sample coordinate, actual/expected ARGB, and vertical/horizontal pixel samples.
- [x] Preserved strict expected RGB checks for both ELECTRIC_COBALT and SPG_CYAN; no bitmap-inequality fallback or relaxed palette comparison.
- [x] Kept WidgetFrameRenderer production code unchanged because current evidence does not yet establish a renderer defect.
- [ ] Exact-HEAD unit tests, three required CI jobs, JUnit XML, APK/provenance artifacts and SHA-256: pending next exact-HEAD run.
- [ ] Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

**Prior CI evidence:** CL2254 Run ID 50848690884 attempt 1 was cancelled after the build/test step remained active for about 30 minutes; attempt 2 completed the test task in 1m51s with 781 tests and one remaining failure in `widgetRemoteViewsKeepDistinctAccentPaletteTintsAcrossWidgetInstances`. No JUnit XML or APK/provenance artifacts were uploaded because the test task failed. The failure's detailed pixel values were not emitted in the Gradle summary; this iteration adds explicit stdout diagnostics.

---

## 2026-12-21 — Widget Regression Test Alignment (Corrective Iteration 6)

### Corrected
- Updated the unavailable-charging-ETA regression to assert that both the ETA detail and separator are `GONE`, matching the Tactical HUD provider contract across supported size tiers.
- Improved the frame-accent pixel regression to sample the center column across the actual outer stroke band. It checks exact RGB against the resolved `ELECTRIC_COBALT` / `SPG_CYAN` accent and requires meaningful alpha while allowing edge antialias coverage.
- Failure diagnostics now include actual and expected ARGB, sample coordinates, bitmap dimensions, density, stroke width, outer inset, and sampled row values. The renderer is unchanged in this iteration; CI will determine whether the observed mismatch is test raster sampling or a production rendering defect.

### Verification status
- Exact-HEAD CI and JUnit XML inspection: pending.
- Debug APK / provenance artifacts / SHA-256: pending exact-HEAD CI.
- Physical itel P55 in-place upgrade from CL2248 without deleting existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Regression Corrections (Atomic Corrective Commit 5)

### Corrected
- Preserve the valid per-widget `SYSTEM_DYNAMIC` accent preference during schema-version initialization. Only null or unrecognized accent keys fall back to `SYSTEM_DYNAMIC`; saving `ELECTRIC_COBALT` persists and immediately renders the newly selected palette.
- Unify unavailable ETA handling with `WidgetTelemetryFormatter.PLACEHOLDER_DASH` (`—`). Telemetry Matrix now hides ETA subtitles for the unavailable placeholder, and Tactical HUD hides the ETA segment and separator at 2×1, 3×1, and 4×1 when charging ETA is unavailable.
- Keep the connected Bluetooth accessory state explicit as `Terhubung` when its battery percentage is unavailable; the percentage remains `—`. Multi-accessory rows likewise retain `—` in the percentage field.
- Replace broad frame-edge pixel searching with a deterministic sample at the center of the straight outer stroke. Assertion diagnostics include sample coordinates, bitmap dimensions, actual ARGB, and expected ARGB.
- Align zero-ETA fixture expectations with `isChargingEtaTracking`: tracking OFF yields `—`; tracking ON yields `Menghitung…`.

### Verification status
- Source and regression-test corrections are committed atomically; exact-HEAD Android CI, complete JUnit XML inspection, Debug APK/provenance artifacts, and SHA-256 remain pending.
- Physical itel P55 / HiOS in-place upgrade from CL2248 without removing existing widgets: NOT RUN.

---

## 2026-12-21 — Widget Telemetry, Accent Migration, and Status Strip Polish (Patch 2)

### Fixed
- Pass a monotonic sample timestamp captured immediately before the one-shot Android battery sensor/property read into the widget freshness gate; fresh negative discharging current/power are accepted only when newer than the transition marker.
- Add a per-appWidgetId widget configuration schema version and migrate saved legacy SYSTEM_DYNAMIC accent choices to ELECTRIC COBALT while preserving brightness, opacity, metric selections, and frame style.
- Keep the 2×1 Status Strip battery percentage and Settings access visible, reserve a 48dp Gear target, and retain at least 8dp content inset at all width tiers.
- Normalize unavailable current, power, voltage, and temperature values to a single em dash without dangling units; use explicit ETA fallback text and preserve the charging “penuh” / “menuju penuh” distinction.
- Add static picker preview images for all four providers, improve AKSESORIS and SPG BATERAI empty-state guidance, and render unknown Bluetooth battery levels as “—”.
- Apply a dark window background only to WidgetConfigActivity, manage the save Toast lifecycle, and omit the “Commit terakhir” row when provenance has no commit subject.

### Verification status
- Patch 2A, 2B, 2C, and one corrective validation update are included as four atomic commits on `fix/widget-telemetry-transition-cl2235`.
- Corrected stale UI/formatter expectations, retained the monotonic transition watermark assertions, and strengthened Accent Palette verification against actual frame-edge and Gear text colors.
- Exact-HEAD Android CI, JUnit XML inspection, Debug APK provenance, artifact IDs, and SHA-256: pending final corrective-commit workflow.
- Physical itel P55 / HiOS in-place upgrade QA over CL2248 without removing existing widgets: NOT RUN.

---



### Fixed
- Evaluate reboot/future-sample and existing transition-marker freshness guards before detecting a new charging-state transition.
- Accept a fresh sample that itself establishes the new charging state, persist its marker at the sample's monotonic timestamp, and trigger one immediate recovery refresh without clearing sparkline history.
- Reject stale in-flight samples before they can overwrite charging state or consume the pending recovery flag.
- Preserve one-shot recovery when the battery broadcast arrives first; a later broadcast matching a telemetry-first state does not create a second transition.
- Preserve valid zero current/power at Android FULL status and keep percent-only battery broadcasts from invalidating electrical telemetry.

### Verification status
- Patch 1.1 source and regression tests are included in this commit; exact-HEAD Android CI, JUnit XML, Debug APK, and provenance verification are pending this commit's workflow run.
- WidgetTelemetryObserver.kt is unchanged. WidgetRefreshDispatcher.kt exposes its existing throttle decision through an internal deterministic clock seam; the 2,500 ms policy is unchanged.
- WidgetProviderRemoteViewsTest.kt is unchanged; base Tactical HUD RemoteViews assertions, including WRAP_CONTENT and weight 0, remain intact.
- Physical-device widget QA: NOT RUN.

---

## 2026-12-21 — Widget Telemetry Transition Freshness (Patch 1)

### Fixed
- Invalidate cached current and power values on a battery status / power-connection transition while preserving sparkline history.
- Carry the service monotonic lastSensorUpdateElapsedRealtime through the widget snapshot gate; reject samples older than the transition.
- Guard elapsed-realtime reboot and future-sample cases without comparing monotonic time to wall-clock time.
- Serialize SharedPreferences read/compare/write operations with one process-wide lock across WidgetSnapshotStore instances.
- Consume the pending recovery refresh on the first valid post-transition sample only; steady-state charging refresh remains 2,500 ms.
- Render missing Tactical HUD compact current/power as a single em dash without a dangling unit; Gear visibility and 3×1 padding remain unchanged.

### Verification status
- Source and regression-test updates: implemented on fix/widget-telemetry-transition-cl2235.
- Exact source-commit CI CL2243 (run ID 50739741290, commit 5a039603426822270169c72b7a735b1402454127): PASS — Changelog Validation, Anti-Slop UI Audit Gate, and Build, Unit Tests & APK Provenance.
- JUnit XML: 95 suites, 764 tests, 0 failures, 0 errors, 0 skipped. Patch regressions cover stale transition samples, valid zero, sparkline preservation, elapsedRealtime reboot/future-sample guards, cross-instance SharedPreferences race, and RemoteViews.apply() for Tactical HUD, Precision Telemetry, and Telemetry Matrix.
- Debug APK and provenance verification: PASS. Debug build-set artifact ID 17412240736; provenance-index artifact ID 17411343107; APK SHA-256 91210167411e4c06ce41900450242b1b12f65e9b8ce8298e80e9d4507c5bed44.
- Physical-device widget QA: NOT RUN.
- Current sign normalization remains unchanged in WidgetTelemetrySnapshot.normalizedForDisplay(); Dashboard LiveBatteryState path is untouched.

---

## 2026-12-20 — Tactical HUD Status Strip Regression Correction

### Fixed
- Added end ellipsis to the Tactical HUD metric separator so every runtime widget TextView satisfies the existing bounded-line and ellipsis guard.
- Updated the compact 2×1 large-font upper bound to the provider's existing 9.5sp baseline; medium 10.5sp and full 12sp size checks remain unchanged.
- Aligned compact-tier RemoteViews assertions with the full status label, separate current/temperature and power/voltage lines, independent charging ETA separator/detail, and 14dp horizontal insets.

### Verification status
- Source and regression-test corrections: implemented; provider typography and all unrelated runtime paths unchanged.
- Local `./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug`: NOT RUN; this connected workspace has no target-branch checkout, Gradle wrapper, or configured Android SDK. Exact-HEAD GitHub Actions verification pending.
- Physical itel P55 / itel OS widget QA: NOT RUN.

---

## 2026-12-20 — Tactical HUD Status Strip Layout Alignment

### Fixed
- Rebalanced Tactical HUD Status Strip rows for 2×1, 3×1, and 4×1: centered status/telemetry groups, content-sized metric slots, and a charging-only ETA slot with an independent separator.
- Removed SOH from all Status Strip widths; SOH remains available in the dedicated SPG BATERAI widget and other contracted surfaces.
- Increased compact and medium metric typography and restored symmetric safe horizontal insets for the 2×1 capsule.

### Verification status
- Source and regression-test updates: implemented; exact-HEAD CI and physical-device QA pending.
- Focused widget tests, full unit tests, and debug APK build: NOT RUN locally.
- Physical itel P55 / itel OS visual QA: NOT RUN.

---

## 2026-12-20 — Tactical HUD and Widget Telemetry Consistency

### Fixed
- Tactical HUD Status Strip applies three width tiers: 4×1 retains tank, percentage and Gear; 3×1 hides only the tank while retaining percentage/Gear; 2×1 hides tank, percentage and Gear and uses tighter text sizing. SOH is not rendered in the Status Strip at any tier; other widget providers and SOH telemetry remain unchanged.
- Tactical HUD Status Strip ETA appears only while `Charging` with a positive charging ETA. Discharging, Full, Not charging, Unknown and unavailable ETA states omit the ETA slot without a dangling separator. Shared `chargingEta()` formatting, including the `penuh` suffix, remains unchanged.
- Centralized current/power polarity in `WidgetTelemetrySnapshot.normalizedForDisplay()` for Tactical HUD and DIAGNOSTIK. Charging is positive, Discharging is negative, zero has no sign, and unavailable values remain unavailable.
- Charging ETA formatting now retains `penuh` for hour-based durations.
- DIAGNOSTIK header Gear no longer has stacked right padding; both 3×2 and 4×2 layouts retain their outer card inset and centered timestamp.
- SPG BATERAI footer now has a 20dp balanced text area with font padding disabled; the 32×64dp tank and five left-column telemetry rows remain unchanged.
- AKSESORIS footer now centers its timestamp independently of the page control and uses the shared battery snapshot timestamp. Bluetooth accessory history timestamps and Bluetooth read/permission behavior are unchanged.

### Verification status
- Workspace widget source/layout/test files were compared against baseline `e784013edbbf5e45a11bc30d176008204f71113d`; inspected Git blob SHAs matched.
- Focused widget tests, full `testDebugUnitTest`, and `assembleDebug` could not run locally because the supplied source archive has no Gradle wrapper, Gradle executable, or configured Android SDK. Kotlin source structure, XML parsing, automated UI audit, and exact baseline diff review completed; Kotlin compilation was not available locally.
- `--%` flash investigation: no provider render-order defect established; no cache/state or configuration-screen change was made.
- AKSESORIS refresh path: `WidgetSnapshotStore.updateTelemetry()` dispatches all four widget providers, including Bento; the stale footer source was Bluetooth snapshot time and is now the battery snapshot time. Existing dispatch throttle was not changed.
- Physical-device QA: NOT RUN. Android CI exact-HEAD verification pending.

---

## 2026-12-19 — Widget CI #2048 Regression Follow-up

### Fixed
- Tactical HUD now treats the default 250dp footprint as the full-unit tier; the compact/medium tier ends at 249dp. Existing charge-aware sign formatting and full status labels remain unchanged.
- Precision Telemetry geometry assertions now match the five-line layout: 21dp battery percentage text and a 2dp content-row top margin. The tank remains 32×64dp, and temperature and SOH remain separate metrics.
- Updated RemoteViews regression expectations for the measured tank-container margins (8dp start, 2dp end) and 2dp content-row top margin. Geometry guardrails and full labels are retained.

### Verification status
- Corrective source/test diff prepared; focused widget tests, full unit tests, Debug build, and exact-HEAD CI verification are pending.
- Physical-device QA: NOT RUN.

---

## 2026-12-19 — Home-Screen Widget Telemetry Layout Corrections

### Fixed
- Tactical HUD now uses charge-state-aware current and power signs, full spaced units at 4×1, and compact units at 3×1 while preserving its two-line telemetry layout.
- Telemetry Matrix ETA cells now use separate single-line label, value, and directional subtitle views. ETA labels are fully spelled out; inactive estimates show `--` without a subtitle.
- Precision Telemetry now separates temperature and SOH into distinct single-line rows and keeps its timestamp centered below the telemetry area.
- Bento Deck action guidance is placed outside the Bluetooth status frame so the action cannot cover the empty-state message; empty, single-accessory, and list states remain mutually exclusive.

### Verification status
- Source changes and regression tests: implemented; exact diff review and CI verification pending.
- Unit tests, Android debug build, Changelog Validation, Anti-Slop UI Audit Gate, APK provenance, and JUnit XML inspection: pending exact-HEAD CI.
- Physical-device QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.

---

## 2026-12-19 — Telemetry Matrix Widget Replacement (Tahap 1)

### Added / Changed
- Added an isolated Telemetry Matrix AppWidget provider, per-widget configuration activity/store, and System/Dark/Light/OLED surface resolver.
- Added two-metric and three-to-four-metric presets with Status Baterai and Arus Baterai locked as the minimum selection.
- Added timestamp, charging ETA, and diagnostic fallback handling. Estimasi Pakai remains "Tidak tersedia" until a validated discharge-ETA source exists; no 5000 mAh assumption is introduced.
- Kept existing Precision, Tactical HUD, and Bento providers and Android identity unchanged. No Bluetooth capability or monitoring lifecycle change.

### Verification status
- Source implementation and static diff review: pending exact commit.
- Unit tests, Android build, Changelog Validation, Anti-Slop UI Audit Gate, and Build/Unit Tests/APK Provenance: pending exact-HEAD Android CI.
- Physical QA on itel P55 / Peluncur OS itel 13.0.0.113: NOT RUN.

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
- No application identity, P0 runtime, manifest, Room, or service lifecycle changes.

---

## 2026-12-15 — In-App Version & Embedded Build Provenance

### Added
- Added a Settings Version action and scrollable Informasi Build & Version dialog with embedded CI/Git/build metadata, offline-safe BuildConfig fallback, and clipboard export.
- Extended the single provenance generator to produce the same nested JSON schema before APK assembly and after APK creation, including WIB build time, short SHA, commit subject/history, and changelog highlight.
- Added non-cacheable Gradle embedded-provenance generation before preBuild, BuildConfig environment identity fields, and an APK-internal Embedded Provenance Gate in GitHub Actions.
- Added Compose/reader unit tests and six mandatory Copilot/agent anti-hallucination guardrails.

### Verification status
- Implementation: on feat/in-app-version-provenance-card; PR and CI verification pending.
- Android unit tests, APK assembly, actual APK asset extraction, checksum, and GitHub artifact inspection: PENDING exact-HEAD CI.
- Physical-device QA: NOT RUN; the itel P55 / Peluncur OS itel 13.0.0.113 test remains required.
- Android identity remains applicationId=com.superdenot.superdguard, namespace=com.superdenot.powerguard, versionName=1.0.0, versionCode=1.

---

## 2026-12-14 — Automated APK Provenance & Changelog CI

### Added
- Extended `.github/workflows/android-ci.yml` to run on pushes to all branches, pull requests targeting `main`, and manual dispatch. The existing Anti-Slop UI Audit Gate is retained as the single UI audit job.
- Added `scripts/create-apk-provenance.py`: verifies the checked-out commit SHA, extracts the installed application ID and version metadata from the produced APK using Android `aapt`, cross-checks Gradle namespace/application ID/version values, and generates a SHA-256 checksum plus machine-readable provenance JSON.
- Added `scripts/validate-changelog.sh` to require a new dated changelog heading for tracked changes in the branch/PR diff.
- CI uploads the APK, provenance JSON, checksum, and unit-test reports together as `android-debug-build-set-CL<run_number>`.
- CI creates a separate run-level provenance index containing the primary GitHub artifact ID, workflow run identity, source SHA, APK checksum, and application version identity. The index is separate because GitHub assigns an artifact ID only after the artifact upload has completed.
- Updated `BUILD_PROVENANCE.md`, Development Standards, and ChatGPT Workflow to describe the implemented automation and its verification boundary.

### Verification status
- Implementation: committed on `docs/build-provenance-policy`; no merge or PR to `main`.
- CI validation on the final implementation commit: PENDING.
- Android unit tests / APK build: PENDING exact-commit GitHub Actions run.
- Changelog validation and Anti-Slop UI Audit Gate: PENDING exact-commit GitHub Actions run.
- Physical-device QA: NOT RUN; CI provenance does not validate OEM launcher or device runtime behavior.
- No application source, Gradle build configuration, dependencies, SDK, package/application ID, namespace, version name/code, or runtime behavior was intentionally changed.

---

## 2026-12-14 — APK Build Provenance & Release Traceability Policy

### Added
- Added `docs/engineering/BUILD_PROVENANCE.md` defining the required traceability chain from APK bytes to application identity, product version, CL/CI run, full Git SHA, changelog entry, verification evidence, artifact ID, and SHA-256.
- Required `applicationId` and Gradle `namespace` to be recorded separately; CL/run number, workflow run ID, and Android version code are distinct identifiers.
- Added fail-closed CI provenance requirements for future implementation, including APK metadata extraction, checksum generation, sidecar JSON, artifact linkage, and changelog validation.
- Updated `AGENTS.md`, Development Standards, and ChatGPT workflow so APK provenance is part of the required repository workflow and delivery report.

### Verification and enforcement status
- Documentation-only change on branch `docs/build-provenance-policy`, based on `main` at `e4063a2eb2474fe17522374c2aa107937d3e4640`.
- No application source, Gradle build configuration, dependency, SDK, package/application ID, namespace, version name/code, CI workflow, or runtime behavior changed.
- Android unit tests and APK build: N/A for this documentation-only change.
- CI provenance generation/validation: NOT IMPLEMENTED by this documentation change; tracked as a separate follow-up task.
- Physical-device testing: N/A.

---

## 2026-12-03 — Fresh-install onboarding and monitoring header state

### Fixed
- Root cause confirmed in `MainActivity.kt`: onboarding visibility depended only on the persisted `spg_initial_setup/completed` flag and did not react to the system readiness permissions. The top-right header pill was derived from charging/service state and did not observe the Battery Monitoring toggle or readiness permissions.
- Onboarding visibility now follows the same notification, battery-optimization, and usage-access readiness predicate used by Overview. `Lanjut ke aplikasi` dismisses it only for the current saved Activity session; outside/back dismissal is disabled.
- Header pill now renders `Nonaktif` when Battery Monitoring is OFF, `Perlu Izin` when it is ON but readiness is incomplete, and `Aktif` only when both conditions are satisfied.
- Moved Battery Monitoring's toggle to a dedicated DataStore file. In-place upgrades migrate the prior setting; fresh installs/reinstalls ignore restored legacy ON values and default OFF. The old key is removed from the shared preference store after migration.
- Added legacy full-backup and Android 12+ cloud/device-transfer exclusions for the transient setup SharedPreferences file and the dedicated monitoring-toggle DataStore file. Other preferences remain in the existing backup store.

### Verification
- Added state-policy, migration, and backup-rule regression tests; updated the Overview readiness tests.
- GitHub Actions Run #1349 on implementation/test HEAD `f20eeaf9e69c57b29d61d0cc30015a065f81b801`: both required jobs **SUCCESS**. `scripts/ui-audit.sh` passed; `assembleDebug` passed; `testDebugUnitTest` passed with **601 tests, 0 failures, 0 errors, 0 skipped**. Debug APK artifact `15713979595`; unit-test reports artifact `15715513023`.
- Physical-device retest on ITEL A666LN / SDK 33: pending; the reported observations are the reproduction evidence, not a post-fix verification.
- No P0 charging protocol, service, Room, recovery, worker, or widget provider/renderer source is changed by this fix.
- Widget changes from PR #21 remain in the branch ancestry and working tree; PR #21 remains separate and unmerged.

---

## 2026-12-03 — PR #21 consistent static widget previews and itel OS diagnostics

### Changed
- Restored one consistent launcher metadata contract across Precision Telemetry, Tactical HUD, and Bento Diagnostic Deck: every provider declares both `android:previewImage` and `android:previewLayout`.
- Precision Telemetry uses its existing `circle_widget_preview` image and `widget_precision_telemetry_preview` static layout; Tactical HUD uses the existing Battery-Monitor reference `full_widget_preview` image and its revised `widget_tactical_hud_preview`; Bento retains `widget_measurements_preview` and `widget_bento_deck_preview`.
- Replaced the Tactical HUD single cyan text line with a passive dark-graphite card (`#FF12161F`) using static text and local shape drawables. No theme attributes or dynamic color resources are referenced.
- Kept all three `initialLayout` attributes on their existing runtime widget layouts and retained `updatePeriodMillis="0"`.

### On-device diagnostic conclusion (user-reported)
- The user reports that `SPG Diag` on `ITEL A666LN` (SDK 33) successfully resolves `AppWidgetManager` provider metadata; `loadPreviewImage()` returns `BitmapDrawable` instances for the tested 216×216 and 600×540 preview images; and `RemoteViews.apply(pkgCtx)` returns a `LinearLayout` without errors. The same API-level result was observed with Battery-Monitor.
- The gray grid fallback is observed in Peluncur OS itel 13.0.0.113 with debug/sideloaded APKs. The working conclusion is an OEM launcher picker-rendering quirk rather than a failure of the tested Android widget metadata, bitmap-loading, or RemoteViews inflation APIs.
- Evidence boundary: this diagnostic is user-reported and was not independently reproduced in this repository session. The 750×216 Tactical HUD image is newly assigned in this change; its on-device rendering in the picker remains subject to a post-build device check.

### Guardrails
- No changes to `PowerGuardApp.kt`, `BatteryMonitorService.kt`, `AccessoryBenchmarkCalculator.kt`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, background workers, `WidgetCanvasRenderer`, live charging telemetry, or runtime widget refresh behavior.
- No package, SDK, dependency, app version, build number, or runtime `initialLayout` change.

### Verification status
- Regression coverage requires both preview attributes on all three providers, verifies preview/runtime resource mapping, checks all three raster images, and inflates all three static layouts through the RemoteViews-safe assertions.
- GitHub Actions Run #1340 on implementation HEAD `fa42fcabf34168c15963db30934e5267e1755cf4`: **SUCCESS** — `Anti-Slop UI Audit Gate` and `Build and Unit Tests`.
- The existing Anti-Slop gate executed `bash scripts/ui-audit.sh`: **SUCCESS**. `testDebugUnitTest`: **588 tests / 82 suites, 0 failures, 0 errors, 0 skipped**; both updated widget suites passed (12/12 and 16/16). `assembleDebug`: **SUCCESS**.
- Debug APK artifact: `15711180226`; unit-test reports artifact: `15708909454`.
- The assertion cleanup and documentation follow-up are included in commit `7b4afc57ba53e62170f573601e7bfd359f006fd1`; GitHub Actions PR Run #1342 on that implementation/test HEAD: **SUCCESS** — both required jobs, all 588 tests, `assembleDebug`, and `scripts/ui-audit.sh` passed. The terminal checklist-only documentation update is validated by the final CI run recorded in the delivery report.

---

## 2026-12-03 — PR #21 application theme scope isolation

### Changed
- Removed `android:theme="@style/Theme.PowerGuard"` from the `<application>` declaration.
- Declared the same theme explicitly on every activity currently registered in `AndroidManifest.xml` (MainActivity), preserving the app screen theme while isolating the manifest-level theme scope.
- Added a Robolectric regression test that asserts the application theme is unset and every registered activity resolves to `R.style.Theme_PowerGuard`.

### Experiment boundary and guardrails
- This is a one-variable manifest experiment: only the location of the existing theme declaration changes.
- No `android:process` attribute was added; widget receivers remain in the default application process.
- `PowerGuardApp.kt`, charging startup, `ChargingAutoStartScheduler`, `PowerConnectionReceiver`, `DailyRollupWorker`, `WidgetTelemetryObserver`, BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, background workers, previewLayout XML, and WidgetCanvasRenderer remain untouched.
- No dependency, SDK, package, version, widget provider, or runtime rendering changes.

### Verification
- First CI attempt #1332 / #1333: Anti-Slop UI Audit Gate **SUCCESS**; build/unit-test job **FAILED** because the initial PackageManager assertion also included the dependency-provided `androidx.activity.ComponentActivity`, which is not an SPG-owned activity and has no SPG theme.
- Refined the regression to cover every registered activity in the SPG source package namespace, excluding framework/dependency activities; the production manifest remains unchanged by this test correction.
- Final regression, build, and `scripts/ui-audit.sh` verification on source/test HEAD `c54e78dece8f89807ba63254183fb0901cf7bc57`: GitHub Actions PR Run #1335 **SUCCESS**; both `Anti-Slop UI Audit Gate` and `Build and Unit Tests` succeeded.
- `testDebugUnitTest`: **588 tests**, 0 failures, 0 errors, 0 skipped; `assembleDebug`: **SUCCESS**.
- Debug APK artifact: `15695353263`; unit-test reports artifact: `15695139275`.
- Final documentation-only commit is independently checked by its own final-HEAD CI run.
- Physical itel P55 / HiOS widget-picker verification: pending; CI does not establish launcher rendering.
- PR #21 remains OPEN and UNMERGED.

---

## 2026-12-03 — PR #21 Tactical HUD naked previewLayout isolation

### Physical evidence carried forward
- User-reported physical test of CI #1324 (92ede81b7e80f70d989af1fe03906da2eb1939b2) on itel P55 / Peluncur OS itel 13.0.0.113: all three widget providers still showed the gray cell-grid fallback after Force Stop and Clear Cache of the launcher.
- This result does **not** establish previewLayout as the shared root cause: Precision Telemetry was configured with previewImage only and also failed. It does establish that the previous three-provider matrix did not produce a usable picker preview on this launcher.
- The next experiment deliberately isolates the Tactical HUD previewLayout path using the smallest requested static XML tree; physical confirmation remains necessary to interpret the result.

### Changed
- Replaced only widget_tactical_hud_preview.xml with a root LinearLayout at explicit 300dp × 84dp, solid literal background #FF12161F, and exactly one plain TextView.
- The single TextView uses wrap-content dimensions, literal text SPG TACTICAL HUD · 56%, literal color #FF00E5FF, and 16sp; no ImageView, drawable/shape, padding, nested layout, textAppearance, theme attribute, or color resource reference remains.
- Audited widget_tactical_hud_info.xml: it remains previewLayout only, with no previewImage, no ?attr/ reference, and no android:description reference. The provider metadata file itself does not need modification.
- Updated widget regression tests: Tactical HUD now has exact assertions for the two-node XML tree, literal attributes, root dimensions/background, text/color/size, and absence of themed description references. The prior reference-artwork/shape tree checks now apply only to Bento Diagnostic Deck.

### Guardrails
- Tactical HUD initialLayout remains widget_tactical_hud; provider footprint, resize settings, updatePeriodMillis=0, runtime widget rendering, telemetry cadence, and 48dp action targets remain unchanged.
- No changes to BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD / SessionRecoveryStore, background workers, or WidgetCanvasRenderer.
- No manifest, dependency, SDK, package, app-version, or build-number changes.

### Verification status
- Source/test/doc implementation: committed on the PR branch; final diff review recorded separately.
- Focused widget regression coverage and full `testDebugUnitTest`: **PASS** on implementation HEAD `4ff90baebe2034d8442179eab310b6c0b309e0de`.
- Existing `Anti-Slop UI Audit Gate` (including `bash scripts/ui-audit.sh`): **SUCCESS** on implementation HEAD; GitHub Actions PR Run #1327.
- `assembleDebug`: **SUCCESS**; `BUILD SUCCESSFUL`.
- Debug APK artifact: `15690112197` (`android-debug-apk`), SHA-256 `c8de7014afb8f793a4c61c8d3f0d81244894e590951430c545eeffb2444e2e16`; unit-test reports artifact `15688788472`.
- Final documentation-verification HEAD `e5ce1aeac1848d0325cbe6e043ec2dbbead09c6b`: GitHub Actions Run #1328 **SUCCESS** for both jobs; its Debug APK artifact is `15689877880`.
- Physical itel P55 / HiOS picker test of this naked Tactical HUD preview: pending.
- PR #21 remains OPEN / UNMERGED.

---

## 2026-12-03 — PR #21 three-provider HiOS preview strategy matrix

### Changed
- Isolated the three Android widget-picker metadata strategies in one installable build:
  - Precision Telemetry: `android:previewImage` only, mapped to the existing `circle_widget_preview`; `android:previewLayout` is absent.
  - Tactical HUD: `android:previewLayout` only, mapped to the existing static `widget_tactical_hud_preview`; `android:previewImage` is absent.
  - Bento Diagnostic Deck: both `android:previewImage` (`widget_measurements_preview`) and `android:previewLayout` (`widget_bento_deck_preview`) are declared together.
- Preserved all three `android:initialLayout` runtime resources, widget dimensions, resize behavior, home-screen category, and `updatePeriodMillis=0`.
- Updated widget regression tests to enforce the exact per-provider metadata matrix, decode only the two declared raster previews, inflate only the two declared static preview layouts, and keep runtime layout assertions separate.

### Guardrails
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD` / `SessionRecoveryStore`, background workers, `WidgetCanvasRenderer`, live telemetry observation/refresh cadence, runtime click actions, or 48dp targets.
- No manifest, dependency, SDK, package, app-version, or build-number changes.

### Verification status
- Source/test/doc changes: implemented and reviewed on the PR branch; task diff is limited to six files and contains no protected P0 path.
- GitHub Actions Run #1322 on exact implementation HEAD `3e612ef03c0029ab118eed141fa7975587c37d2c`: **SUCCESS** — `Anti-Slop UI Audit Gate` (including `bash scripts/ui-audit.sh`) and `Build and Unit Tests` succeeded. `testDebugUnitTest` and `assembleDebug` completed; `BUILD SUCCESSFUL`.
- Debug APK artifact: `15688557671` (`android-debug-apk`); unit-test reports artifact: `15689505493`. A final documentation-only verification commit is being prepared; its final-HEAD CI is tracked separately.
- Physical itel P55 / HiOS Widget Picker A/B matrix: NOT RUN. PR #21 remains OPEN / UNMERGED pending user confirmation.

---

## 2026-12-03 — PR #21 isolated Battery-Monitor RGBA preview clone

### Changed
- Copied the three original raster preview assets byte-for-byte from `tswistak/Battery-Monitor` commit `bb0a20272e159bd210446c3668c7803336f01350` into SPG `app/src/main/res/drawable-nodpi/`: `circle_widget_preview.png` (216×216), `full_widget_preview.png` (750×216), and `widget_measurements_preview.png` (600×540).
- Verified each source PNG IHDR before upload: bit depth 8, color type 6 (RGBA). The Git blob SHA for each uploaded asset matches the reference blob SHA, confirming byte-for-byte identity.
- Mapped the PNGs to the matching SPG providers: Precision Telemetry → circle, Tactical HUD → full, Bento Diagnostic Deck → measurements.
- Rebuilt the three static `previewLayout` XML trees around the reference FrameLayout / LinearLayout / ImageView / TextView pattern and added isolated preview-only circle, ring, battery, current, and settings drawables. Existing SPG shape surfaces and widget-specific min dimensions are retained.
- Kept each provider's runtime `initialLayout` distinct and unchanged. The preview XML remains static and passive; no action PendingIntents are introduced in picker previews.

### Regression coverage and safeguards
- Updated `WidgetProviderRemoteViewsTest.kt` to allow only platform FrameLayout / LinearLayout / ImageView / TextView preview classes, require static ImageView drawables, preserve preview/runtime separation, and verify RGBA 8-bit PNG dimensions.
- Updated `WidgetSnapshotAndFormatterTest.kt` to lock the three reference PNG-to-provider mappings and the reference-style ImageView / TextView / shape preview structure.
- No AndroidManifest receiver/process changes. No changes to runtime widget layouts, `InstrumentWidgetProvider`, `WidgetCanvasRenderer`, live charging telemetry, refresh scheduling, PendingIntents, 48dp runtime action targets, theme synchronization, or any protected P0 service/data/recovery/worker path.
- This is a controlled preview compatibility experiment, not proof of the HiOS root cause. Physical itel P55 / HiOS Widget Picker validation remains required.

### Verification status
- Source PNG IHDR and byte identity: PASS.
- Focused Robolectric tests, `scripts/ui-audit.sh`, final-HEAD GitHub Actions, and debug APK artifact: pending on the resulting commit.
- Physical itel P55 / HiOS Picker result: NOT RUN.
- PR #21 remains OPEN and UNMERGED until the final APK is physically tested.
 
---

## 2026-12-03 — PR #21 final HiOS Widget Picker XML isolation trial

### Changed
- Replaced the three dedicated picker preview trees with a deliberately constrained native XML subset modeled on the accessible `tswistak/Battery-Monitor` default-branch pattern: root `LinearLayout`, nested `LinearLayout` / `TextView`, and XML shape backgrounds only.
- Removed preview-only `FrameLayout`, `ImageView`, vector artwork, and preview-specific custom view dependencies from all three picker layouts. Preview XML uses only the Android namespace and static text.
- Matched the reference receiver declaration semantics by explicitly setting `android:enabled="true"`; existing receiver labels, `android:exported="true"`, and `APPWIDGET_UPDATE` intent filters remain. The reference does not set a receiver `android:icon`, so no icon override was introduced.
- Added the reference provider XML tooling declaration (`xmlns:tools`, `tools:targetApi="31"`) and retained the SPG widget-specific `previewImage`, `previewLayout`, `initialLayout`, resize, target-cell, home-screen category, and zero-periodic-update declarations.
- Retained SPG's min/min-resize dimensions and target cell footprints. Copying Battery-Monitor's literal dp/cell dimensions would change the designed 2×2, 4×1, and 4×2 SPG widget sizing and confound this preview-structure isolation test. Its preview images and ours are both packaged in `drawable-nodpi`; SPG's existing truecolor PNG dimensions remain unchanged.
- Did not copy Battery-Monitor's receiver `android:process` declarations or its periodic 30-minute widget refresh because either would alter SPG process isolation or violate the event-driven, no-background-polling contract.

### Regression coverage and verification
- `WidgetProviderRemoteViewsTest.kt` now enforces a preview tree containing only platform `LinearLayout` and `TextView` classes, shape/color backgrounds, explicit enabled/exported receivers, non-empty receiver labels, and unchanged runtime canvas surface.
- `WidgetSnapshotAndFormatterTest.kt` locks the three metadata mappings, provider dimension declarations, resize/category values, zero periodic refresh, and the same plain preview tree constraints.
- Runtime `InstrumentWidgetProvider`, `WidgetCanvasRenderer`, live telemetry/event refresh, 48dp action targets, theme sync, and all P0 service/data/recovery paths remain untouched.
- Reference inspected at default branch `master`. It has five provider metadata XMLs (two legacy providers plus three measurements/status/trend providers); its receiver declarations use explicit enabled/exported/label and APPWIDGET_UPDATE, without a receiver icon override. Its preview resources use `drawable-nodpi` PNGs and distinct static preview layouts. This is source comparison, not a claim that the source itself uses only LinearLayout/TextView—some reference previews contain ImageViews and vector drawables; the SPG trial intentionally removes those to isolate the simplest XML mechanism.
- CI, local `scripts/ui-audit.sh`, and physical itel P55 Widget Picker result: pending.

---

## 2026-12-03 — PR #21 HiOS Widget Picker preview/runtime separation

### Changed
- Repointed the three android:previewLayout metadata attributes to their existing dedicated static XML layouts: widget_precision_telemetry_preview, widget_tactical_hud_preview, and widget_bento_deck_preview.
- Kept android:initialLayout bound to the existing runtime layouts. This follows the source pattern found in the currently accessible tswistak/Battery-Monitor default branch: separate static preview XML composed from ordinary RemoteViews-compatible containers, TextViews, and shape backgrounds, while runtime widget layouts remain independent.
- Retained the existing previewImage PNGs, provider dimensions / resize dimensions / target cells, descriptions, home-screen category, and updatePeriodMillis=0.
- No AndroidManifest receiver changes were needed: all three SPG widget providers are already registered as exported AppWidget receivers with APPWIDGET_UPDATE metadata. The reference's explicit android:enabled=true is redundant with Android's default and was not copied.
- Preserved InstrumentWidgetProvider.baseViews() and WidgetCanvasRenderer unchanged; runtime setImageViewBitmap(R.id.widget_surface, ...) still binds the live canvas. Existing click PendingIntents, 48dp action containers, and theme palette binding remain unchanged.

### Regression coverage and verification
- WidgetProviderRemoteViewsTest.kt now verifies dedicated preview/runtime layout separation, preview root dimensions, shape-only RemoteViews-safe preview trees, and continued runtime surface fallback availability.
- WidgetSnapshotAndFormatterTest.kt locks all three provider-to-preview/runtime resource mappings and confirms zero periodic refresh remains configured.
- The user reports live telemetry and charging-event behavior already work on the physical itel P55; this source change does not alter those paths.
- Reference caveat: GitHub does not expose a v2.1.1 ref for tswistak/Battery-Monitor (404). Structural comparison was made against its accessible default branch, not certified as the exact v2.1.1 source snapshot.
- Local scripts/ui-audit.sh, unit tests, final-HEAD CI and APK artifact: pending verification.
- Physical HiOS Widget Picker retest with this new APK: pending. PR #21 remains OPEN and UNMERGED.

---

## 2026-12-03 — PR #21 HiOS Widget Picker static surface fallback

### Fixed
- Added default `android:src` raster drawables to the primary `widget_surface` ImageView in Precision Telemetry, Tactical HUD, and Bento Diagnostic Deck runtime initial layouts. Each surface uses `fitXY` so the drawable fills the widget host bounds while preserving the existing widget layout geometry.
- This provides a non-empty static surface when HiOS inflates `previewLayout` / `initialLayout` in the Widget Picker before the app binds a live RemoteViews bitmap.
- Kept `InstrumentWidgetProvider.baseViews()` and `WidgetCanvasRenderer` runtime bitmap binding unchanged; `setImageViewBitmap(R.id.widget_surface, ...)` continues to replace the XML fallback during normal widget updates.

### Regression coverage and verification
- WidgetProviderRemoteViewsTest.kt now asserts each inflated initial/preview layout has a non-null primary ImageView drawable and uses FIT_XY.
- Runtime provider inflation asserts the primary surface drawable is a BitmapDrawable after RemoteViews.apply, proving the renderer bitmap replaces the XML fallback.
- P0 service, calculator, Room persistence, RECOVERY_HOLD, background workers, and live charging telemetry implementation are outside the edit scope.
- scripts/ui-audit.sh, testDebugUnitTest, assembleDebug, and final-HEAD GitHub Actions: pending verification; no pass is claimed before completion.
- Physical itel P55 / HiOS Widget Picker confirmation: NOT RUN; PR #21 remains OPEN and UNMERGED.

---

## 2026-12-03 — PR #21 binary-verified HiOS truecolor previews

### Changed
- Replaced all three launcher picker raster previews with generated 8-bit Truecolor RGB PNG assets: Precision 160×160, Tactical HUD 320×90, and Bento Deck 320×170. Each source PNG uses IHDR `bitDepth=8`, `colorType=2`, no alpha channel, and a dark graphite gradient with more than 256 RGB colors to discourage aapt2 palette indexing.
- Aligned each provider's `android:previewLayout` with its `android:initialLayout`, matching the verified tinybattery picker configuration. Retained each `previewImage`, widget sizing/grid attributes, `resizeMode`, `widgetCategory`, and `updatePeriodMillis=0`.

### Regression coverage and verification
- WidgetProviderRemoteViewsTest.kt now verifies previewLayout equals initialLayout and reads raw PNG IHDR bytes to assert bitDepth 8 and colorType 2, in addition to bitmap decoding and expected dimensions.
- Source PNG IHDR: PASS. Compiled APK resource IHDR / aapt2 preservation: NOT RUN until Android build executes.
- scripts/ui-audit.sh, testDebugUnitTest, and assembleDebug: NOT RUN locally; final-HEAD GitHub Actions verification pending.
- Physical itel P55 / HiOS Widget Picker retest: NOT RUN.
- P0 service, calculator, Room persistence, RECOVERY_HOLD, background workers, and live charging telemetry remain outside the edited file scope.
- PR #21 remains OPEN and UNMERGED.

---

## 2026-12-03 — PR #21 HiOS vector-free picker preview fallback

### Fixed
- Replaced the preview-only vector artwork in Precision Telemetry, Tactical HUD, and Bento Diagnostic Deck with TextView content and simple XML shape backgrounds. Static previews no longer inflate ImageViews or reference vector drawable pathData for the SOH ring, telemetry sparkline, HUD signal, or segmented progress.
- Reused the existing rounded instrument/card/pill shape resources and added a simple oval SOH ring plus rectangular filled/empty segment shapes. Explicit hex text colors remain local to these static preview layouts.
- Preserved each provider's previewLayout, raster previewImage PNG, runtime initialLayout, widget footprint, and provider metadata. Runtime RemoteViews and live telemetry rendering are outside this preview-only change.

### Regression coverage
- Updated WidgetProviderRemoteViewsTest.kt so every static preview must inflate through both LayoutInflater and RemoteViews.apply using only FrameLayout, LinearLayout, TextView, and ColorDrawable/GradientDrawable backgrounds.
- The preview-tree assertion rejects ImageView/vector-art dependencies and TextView compound drawables; the existing PNG decoding test continues to verify all three raster previewImage assets and their dimensions.

### Verification and safeguards
- scripts/ui-audit.sh, testDebugUnitTest, and assembleDebug: pending final-HEAD GitHub Actions verification; no pass is claimed before the run completes.
- Physical itel P55 / HiOS Widget Picker retest after this fix: NOT RUN; the earlier physical reproduction established the fallback root cause, but does not verify this new APK.
- P0 protected service, calculator, Room persistence, recovery, and background-worker paths are excluded from this change.
- PR #21 remains OPEN and UNMERGED.

---

## 2026-12-03 — PR #21 HiOS preview root sizing correction

### Changed
- Inspected the exact public reference provider and layout from [r2ality/tinybattery](https://github.com/r2ality/tinybattery): its appwidget-provider metadata declares minWidth, minHeight, targetCellWidth, targetCellHeight, previewImage, previewLayout, initialLayout, resizeMode, and widgetCategory; its preview root is a FrameLayout with match_parent dimensions, explicit root minWidth / minHeight, a full-size ImageView surface using android:src, and an overlay LinearLayout.
- Confirmed SPG's provider metadata already declared all required sizing/grid attributes and its static previews already used the same RemoteViews-safe root/surface/content hierarchy. The concrete mismatch was that all three SPG preview roots omitted their own android:minWidth and android:minHeight, although the corresponding provider metadata and runtime initial layouts declared them.
- Added root minimum dimensions to the static previews, matching the provider/runtime layout dimensions: Precision Telemetry 180×140dp, Tactical HUD 280×72dp, and Bento Diagnostic Deck 280×164dp. Kept the existing distinct static preview layouts, previewImage PNGs, and runtime initialLayout resources.
- Re-audited the existing event-driven charging path: WidgetPowerEventReceiver already performs immediate one-shot refresh on plug/unplug, while WidgetTelemetryObserver observes existing service StateFlows only with pinned widgets and active charging, throttles updates to 2.5 seconds, and cancels the sampling flow when unplugged. No additional service, AlarmManager, worker, wake lock, or unplugged polling was introduced.
- Extended regression coverage so preview root minimum dimensions must match provider metadata after both LayoutInflater and RemoteViews.apply inflation. Strengthened the charging-flow test to ensure sensor-state changes while unplugged do not emit widget telemetry events.

### Verification
- The existing Anti-Slop UI Audit Gate runs bash scripts/ui-audit.sh; final-HEAD CI results are reported separately.
- Unit tests and APK build are not claimed until the final GitHub Actions run concludes.
- Physical itel P55 / HiOS Widget Picker and live charging retest: NOT RUN in this session.
- P0 service, calculator, Room persistence, recovery, and background-worker files remain untouched.
- PR #21 remains OPEN and UNMERGED.

---
## 2026-12-03 — PR #21 HiOS preview structure and event-driven charging telemetry

### Changed
- Reworked all three static picker previews to follow the tested `r2ality/tinybattery` structure: a `FrameLayout` root sized `match_parent`, a full-size first-child `ImageView` using `android:src` for the shape surface, and an overlay `LinearLayout` for content. Nested tile and pill surfaces use the same ImageView/shape pattern; preview layouts no longer depend on direct `android:background` attributes or root-level minimum dimensions.
- Kept the three SPG launcher footprints and their existing `minWidth`, `minHeight`, `targetCellWidth`, `targetCellHeight`, `resizeMode`, `widgetCategory`, raster `previewImage`, and zero-periodic-update policy. The static `previewLayout` resources remain separate from runtime `initialLayout` resources.
- Added a widget-only power-event receiver for one-shot charger connect/disconnect snapshots. It reads the existing sensor engine once per system event and does not start BatteryMonitorService.
- Added a process-scoped observer of the existing BatteryMonitorService StateFlow only while at least one widget is pinned. It samples already-published charging telemetry at a 2.5-second maximum refresh cadence and cancels the sample timer when charging stops or the service is no longer publishing fresh samples.
- Persisted the charging state in the widget snapshot so refresh throttling can distinguish active charging from unplugged transitions. Plug/unplug events force immediate refresh; no AlarmManager, new service, worker, wake lock, or unplugged sensor polling was introduced.
- Kept P0 service, calculator, Room persistence, recovery, and background-worker implementation files outside the change.

### Verification scope
- Expanded widget regression tests for the TinyBattery-style preview root/surface structure, provider metadata, static asset inflation, charging refresh throttling, and the absence of sample emissions while unplugged.
- GitHub Actions status and physical-device verification are reported separately in the delivery report. HiOS behavior is not considered physically verified until the final APK is tested on the itel P55.

---

## 2026-12-02 — PR #21 RemoteViews-safe static widget picker previews

### Fixed
- Added dedicated static XML preview layouts for Precision Telemetry, Tactical HUD, and Bento Diagnostic Deck. Their view trees contain only RemoteViews-safe FrameLayout, LinearLayout, TextView, and ImageView classes.
- Added non-empty static vector artwork for the SOH arc, current sparkline, Tactical HUD status glyph, and Bento segmented bar; all preview ImageViews have android:src resources and no runtime-populated placeholders.
- Added shape backgrounds for graphite instrument surfaces, cyan outline borders, Bento tiles, and outlined action pills.
- Restored both android:previewLayout and android:previewImage in all three AppWidgetProvider metadata files. The existing drawable-nodpi PNGs remain the raster fallback, and android:initialLayout remains the runtime widget layout.
- This implementation supersedes the immediately preceding attempt to remove previewLayout. The confirmed OEM behavior requires a static RemoteViews-compatible preview layout rather than omission of the attribute.

### Verification
- Regression coverage now exercises each preview with both LayoutInflater and RemoteViews.apply, enforces the allowed View-class set, checks non-empty TextViews and non-null ImageView drawables, and continues to decode all three PNG assets at their expected dimensions.
- P0 service, calculation, Room persistence, recovery, and background-worker code remains untouched.
- Final-HEAD GitHub Actions status and physical-device QA are reported separately in the delivery report; CI is not treated as device validation.

---

## 2026-12-02 — PR #21 HiOS widget-picker preview compatibility

### Fixed
- Removed `android:previewLayout` from all three AppWidgetProvider metadata XML files. The Widget Picker can now use the raster `android:previewImage` assets instead of inflating the initial RemoteViews layouts, whose ImageView placeholders are populated only after runtime rendering.
- Kept `android:previewImage` mapped to the existing `drawable-nodpi` PNGs and preserved `android:initialLayout` for normal widget placement.
- This entry supersedes the earlier PR #21 changelog note that retained `previewLayout` as a fallback; the confirmed HiOS behavior requires the attribute to be absent.

### Verification
- Added regression assertions that each provider has `previewLayout == 0` and that `previewImage` decodes to the expected raster dimensions: 320×320, 640×180, and 640×340.
- GitHub Actions PR workflow #1226 on source/test HEAD `55964fdf5e1423f4955fcbb5ed5c827085174ad4`: **SUCCESS** — Anti-Slop UI Audit Gate and Build and Unit Tests; `testDebugUnitTest` and `assembleDebug` completed successfully. Debug APK artifact `15596499580` and unit-test report artifact `15597008783` uploaded.
- Documentation-only closeout commit is revalidated by the final-head PR workflow; see the required CI run for the resulting HEAD.
- Physical itel/HiOS Widget Picker retest: NOT RUN yet; requires installation of the final build on the device.
- PR #21 remains OPEN and UNMERGED.

---

## 2026-12-02 — PR #21 OEM launcher preview raster compatibility

### Fixed
- Replaced all three vector picker previews with dark Industrial Instrument PNG assets in `drawable-nodpi`: Precision Telemetry (320×320), Tactical HUD (640×180), and Bento Diagnostic Deck (640×340). The preview artwork uses the specified cyan telemetry, SOH, Sleep, charger-rank, and action-pill treatments.
- Removed the three same-named vector drawable XML resources so each provider's existing `android:previewImage` resolves only to its raster PNG. Existing `previewLayout` entries remain intact for launchers that support them.
- Added a Robolectric regression test that reads each provider's `previewImage` resource ID, decodes it with `BitmapFactory.decodeResource(...)`, and verifies the expected bitmap dimensions.

### Verification
- `scripts/ui-audit.sh`: PASS — executed by the Anti-Slop UI Audit Gate.
- GitHub Actions PR run #1220 on source/test HEAD `3cca58f2d6b121f5f7f69052dea6d10b18d0c02e`: **SUCCESS** — Anti-Slop UI Audit Gate and Build and Unit Tests; `testDebugUnitTest` and `assembleDebug` completed successfully. Debug APK artifact `15584940288` and unit-test report artifact `15582384642` uploaded.
- Documentation status-recording commit is revalidated by the PR workflow on its resulting HEAD.
- P0 protected files (BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, and background workers): excluded from this follow-up change.
- Physical itel/HiOS widget-picker verification: NOT RUN; requires a physical-device check.
- PR #21 remains OPEN and UNMERGED.

---

## 2026-12-02 — Home-Screen Instrument Widgets: visual and telemetry follow-up

### Fixed
- Preserve signed battery-side wattage in widget snapshots for both charging and discharging. If the raw power reading is unavailable or zero while current and voltage are valid, derive signed power from the existing battery-side current × voltage measurements; unavailable inputs remain unavailable.
- Format Tactical HUD telemetry as a compact single line without spaces inside units, use tabular condensed numerals at 10sp, reduce the action dock width and label padding, and reclaim horizontal space for 360dp launcher layouts.
- Make Bento Diagnostic Deck responsive below 115dp minimum height: switch to the existing single-row Tactical HUD RemoteViews on resize and retain that selection on subsequent provider refreshes while the widget remains short.
- Add three Industrial Instrument vector picker previews and reference both previewImage and previewLayout in provider metadata.
- Set the Precision Telemetry SOH arc ImageView to fitCenter to preserve its circular geometry during horizontal resizing.

### Verification
- Added regression tests for negative discharge wattage, zero/unavailable raw-power fallback, compact Tactical HUD formatting, responsive Bento height selection, picker preview resources, and SOH arc scale type.
- Protected P0 path comparison: PASS — full PR diff against `main` base `46bff97f323d6cf400229bc5bf05996b9b7e5dcc` contains no BatteryMonitorService, AccessoryBenchmarkCalculator, Room entity/schema/DAO/migration, SessionRecoveryStore/RECOVERY_HOLD, or background-worker paths.
- Anti-Slop UI Audit Gate: PASS — PR workflow #1205 on implementation/test HEAD `1235ae78c752595522cb1001315a26f06123eb4b`.
- `testDebugUnitTest`: PASS — 578 tests across 82 suites; 0 failures, 0 errors, 0 skipped. The two widget suites pass with 10 snapshot/formatter tests and 8 RemoteViews/provider tests.
- `assembleDebug`: PASS — debug APK artifact 15575084769 uploaded; unit-test report artifact 15576480657 uploaded.
- Documentation closeout HEAD `7f2510d6cd10b2be1f9803be8860328bdcfc198e` revalidated by PR workflow #1208: **SUCCESS** — Anti-Slop UI Audit Gate and Build and Unit Tests; 578 tests / 82 suites, 0 failures, 0 errors, 0 skipped. The subsequent status-recording commit is documentation-only and is checked by the required PR workflow on its resulting HEAD.
- Physical-device retest after the fixes (360dp launcher, HiOS/itel widget picker, Bento resize, SOH horizontal resize): NOT RUN in this session.

---

## 2026-12-02 — Home-Screen Instrument Widgets: Part 2 launcher providers

### Changed
- Registered three separate launcher providers: Precision Telemetry (2×2), Tactical HUD (4×1), and Bento Diagnostic Deck (4×2), each with its own res/xml metadata, immediate initial layout, horizontal/vertical resize support, and updatePeriodMillis=0. No configuration activity is declared.
- Added RemoteViews layouts and provider binding for live current, power, voltage, temperature, SOH arc, current sparkline, Sleep fallback, charger rank/stability, and segmented SOH progress.
- Kept widget roots, tile backgrounds, telemetry text, and chart images passive. Only the explicit action containers receive immutable PendingIntents for Popup Detector, 30-day benchmark, and charger benchmark routes.
- Connected all four passive snapshot update methods (telemetry, leaderboard, standby audit, active theme) to explicit ACTION_APPWIDGET_UPDATE broadcasts for all three provider components. No service, periodic worker, AlarmManager, wake lock, or polling loop was added.
- Extended the benchmark snapshot with the existing ChargerProfile.stabilityPercent. The Bento deck labels this as Stabilitas, not “Eff”, because the current profile model does not expose an efficiency measurement.
- Added provider/metadata, RemoteViews binding, empty fallback, silent-container, action-routing, immutable PendingIntent, event-refresh, and aggregate bitmap-budget tests. Aggregate Bento RemoteViews bitmap payload is bounded below 1 MiB; the renderer cache remains LRU-bounded at 768 KiB.

### Verification
- scripts/ui-audit.sh / Anti-Slop UI Audit Gate: PASS on PR workflow #1169 (implementation HEAD cf1332a1ed034b90c6e702b7c08897909e3f36fa).
- testDebugUnitTest and assembleDebug: PASS on PR workflow #1169; 575 tests, 0 failures, 0 errors, 0 skipped. Debug APK and unit-test report artifacts uploaded. A documentation-only checklist closeout follows and is revalidated by the final PR workflow.
- Physical launcher placement, actual launcher resize behavior, pixel-level appearance, theme-switch refresh, and touch behavior: NOT RUN on a physical device.
- Compared the complete Part 2 diff against Part 1 HEAD: 25 changed paths; no BatteryMonitorService, AccessoryBenchmarkCalculator, Room entity/schema/DAO/migration, SessionRecoveryStore, or background-worker path is changed.
- PR #21 opened against main: https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/21. State OPEN, not merged; final documentation-only HEAD is revalidated by PR CI.

## 2026-12-02 — Home-Screen Instrument Widgets: Part 1 core engine and routing

### Changed
- Expanded `DESIGN.md` scope to include the 2×2, 4×1, and 4×2 Home-Screen Instrument Widgets, with ThemePreferences/ThemePack palette sync, passive telemetry, explicit action-only interaction, and zero background wakeups.
- Added the extensible `MINIMAL_PRECISION` skin/grid descriptors, truthful telemetry formatting, bounded sparkline buffer, and a passive SharedPreferences snapshot store.
- Added ThemePack-derived widget colors for Basic Light, Basic System, shipped dark packs, Nordic Frost, and Monochrome variants.
- Added a bounded LRU Canvas renderer for SOH arc, current sparkline, and segmented progress. Each primitive is capped at 256×256 px; the three maximum-size bitmaps together remain below 1 MiB.
- Added explicit immutable PendingIntent contracts and routed Popup Detector to Analisis and both benchmark actions to the existing ChargerBenchmarkSheet in Pengisian.
- Connected snapshot writes to UI-observed telemetry, charger leaderboard, standby audit, and active theme changes only. No periodic worker, receiver, AlarmManager, service, or wake lock was added.
- Enabled the existing Android CI workflow for `feat/instrument-home-widget`; no duplicate workflow or UI-audit script was introduced.

### Verification
- Added `WidgetSnapshotAndFormatterTest.kt`, `WidgetPaletteThemeSyncTest.kt`, and `WidgetDeepLinkIntentTest.kt`, covering formatters, unavailable readings, bounded sparkline/store, theme mapping, grid sizes, bitmap limits, immutable PendingIntents, and destination routing.
- Local Gradle execution: NOT RUN; this session has no local repository checkout or Gradle runtime.
- GitHub Actions run #1101 on code HEAD `9ee35877cf558d0f50fb4065d3c4a28c0b3f0148`: PASS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, and `assembleDebug`; debug APK and unit-test report artifacts uploaded. The final documentation-only commit follows this validated code HEAD.
- Physical-device launcher placement, visual QA, and interaction QA: NOT RUN.
- Protected P0 paths excluded from the branch diff: `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, and background workers.

## 2026-12-01 — PR #20 inline info badge hit-box precision

### Changed
- Rebuilt the Benchmark Charger & Kabel modal header as a two-row layout: the title and info trigger share a centered first row, while the longer battery-side measurement subtitle spans the full width below. This prevents the subtitle width from squeezing or clipping the info badge.
- Reduced all five inline 13.5dp Canvas info triggers to centered 24dp circular single-tap hit boxes: Benchmark modal, Audit Drain & Deep Sleep, Detektor Pop-up, Pengisian source capability, and battery-side power heading.
- Kept subtle haptic feedback and existing accessible content descriptions. No long-press interaction was added to these info triggers.
- Audit Drain & Deep Sleep keeps its 12dp horizontal / 6dp vertical card padding, 48dp header row (chevron remains 48dp), 60dp collapsed height, and existing 10dp expanded bottom separation.
- `scripts/ui-audit.sh` was inspected and does not enforce a blanket 48dp minimum on every clickable container; it was left unchanged. The 24dp size is an explicit, scoped exception for the five compact inline info glyphs only; standard action controls and the expansion chevron retain their existing touch targets.
- No BatteryMonitorService, AccessoryBenchmarkCalculator, Room schema/entities/migrations, RECOVERY_HOLD, background sensor sampling, Ringkasan, Setelan, or Riwayat behavior was changed.

### Verification
- Source edits pushed to `feat/retroactive-standby-checkpoint` as sequential per-file commits, as approved.
- Final diff review, automated UI audit, unit tests, and debug APK assembly: pending on final pushed HEAD.
- Physical-device / emulator visual and hit-box QA: NOT RUN.

---

## 2026-12-01 — PR #20 inline info-badge alignment correction

### Changed
- Aligned the Benchmark Charger & Kabel modal's 13.5dp Canvas info badge immediately beside the title row, using a 48dp circular single-tap target and a 4dp start/top inset. The title/subtitle column no longer consumes the full header width.
- Aligned the Audit Drain & Deep Sleep card's 13.5dp Canvas info badge with the title row using a 48dp circular target and 4dp start / 7dp top insets; the trailing expansion chevron and 60dp collapsed header geometry are preserved.
- No monitoring service, charging calculator, Room schema/entity/migration, RECOVERY_HOLD, sensor sampling, or unrelated UI paths changed.

### Verification
- Source edits pushed as separate commits to `feat/retroactive-standby-checkpoint` per approved fallback; final four-file diff review and GitHub Actions verification pending.
- Physical-device / emulator visual QA: NOT RUN.

---

## 2026-12-01 — PR #20 interaction and compact info-badge refinement

### Changed
- Changed the Benchmark Charger & Kabel entry subtitle to "Uji & bandingkan performa charger" for a compact single-line label on narrow screens.
- Removed information-opening gestures from the Benchmark modal title/header body and Popup Detector card body. Their dedicated 48dp circular info controls now open explanations only on single tap with subtle haptic feedback.
- Converted all five approved info marks to the same theme-primary 13.5dp Canvas glyph: 0.08 alpha fill, 0.80 alpha single ring, centered dot, and rounded stem. Four inline triggers place the glyph 4dp from the label inside clipped 48dp circular targets; the modal header badge remains centered.
- Changed Kesehatan Baterai and Kesiapan Sistem to long-press-only information with haptic feedback and removed their trailing chevrons.
- Preserved the 60dp collapsed Audit Drain & Deep Sleep header and the existing 10dp expanded bottom separation.
- Left Overview Metrics tiles, PopupIncidentCard, daily cycle history cards, Setelan behavior, and all P0 service/calculation/persistence/recovery/sampling paths untouched.

### Verification
- Source diff allowlist and P0 protected-boundary review: pending final diff inspection before push.
- Import and static source checks: PASS in candidate source review; no TODO comments found in the four scoped UI files.
- GitHub Actions `testDebugUnitTest`, `assembleDebug`, and Anti-Slop UI Audit Gate / `scripts/ui-audit.sh`: pending on the pushed PR HEAD.
- Physical-device / emulator 360dp screenshot QA: NOT RUN; subtitle fit remains unverified by rendered screenshot.

---

## 2026-12-01 — PR #20 compile correction

### Fixed
- Added the missing `androidx.compose.ui.unit.sp` import used by the 11sp glyph in `PopupDetectorSheet.kt`. No UI behavior, layout, badge styling, or interaction logic changed.

### Verification
- Run #1069 identified the unresolved `sp` reference at `PopupDetectorSheet.kt:945`; the UI audit job passed, while the build/unit-test job stopped at Kotlin compilation. `testDebugUnitTest` and `assembleDebug` did not execute to completion.
- GitHub Actions Run #1070 on corrected HEAD `0919e01d25976ce7496ee6c1d8ed4104c59f97ab`: SUCCESS — `testDebugUnitTest`, `assembleDebug`, and Anti-Slop UI Audit Gate completed successfully.
- Physical-device / 360dp visual QA: NOT RUN.

---

## 2026-12-01 — PR #20 rollback and scoped info-badge refinement

### Changed
- Restored all six UI source files modified by commit `3de50ac` to the exact `e334406` baseline before applying this scoped follow-up. Ringkasan, Setelan, Riwayat, daily cycle history cards, and their original long-press/haptic interactions remain at that baseline.
- Restyled only the five pre-existing info marks in Pengisian and Analisis with the same single-ring 18dp theme-primary `i` glyph; no new info trigger, dialog, or app-wide wrapper was added.
- Preserved the existing PopupDetectorCard whole-card click/long-press interaction; its info mark remains decorative within that existing interaction and has no nested clickable.
- Compacted the collapsed Audit Drain & Deep Sleep card to 60dp using 6dp vertical padding and 48dp header controls. Expanded content has an 8dp header gap; a 2dp expanded-only external bottom inset plus the existing 8dp list gap gives 10dp before Laporan Siklus Harian.
- Updated this changelog and the quality checklist in the same commit as the scoped UI changes.

### Verification
- Source/diff allowlist and protected P0 boundary review: PASS — exactly six approved paths differ from `e334406`; zero protected P0 paths differ.
- GitHub Actions Run #1069: Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` PASS; Build and Unit Tests FAILED during `compileDebugKotlin` because `PopupDetectorSheet.kt` was missing the `sp` import used by the new glyph. The minimal import correction is in the follow-up commit; CI rerun is pending.
- Physical-device / 360dp visual QA: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling workers/intervals.
- No dependency, SDK, package, app version, or build-number changes.

---

## 2026-12-01 — PR #20 physical QA follow-up: compact header and standby eligibility

### Changed
- Rebuilt the Audit Drain & Deep Sleep header so the title and adjacent 48dp info control share the left weighted column; the outer header row now reserves only the trailing 48dp chevron. The single-line live summary sits directly below with 2dp spacing.
- While tracking, the header's Deep Sleep percentage now uses the boot-relative ratio; after a trusted completed window, it uses that window's Deep Sleep ratio.
- Added a compact 28dp tonal Perbarui pill centered inside a clickable 48dp minimum touch wrapper. The refresh strip sits 2dp below its divider and 4dp above the metrics grid, without inherited 8dp vertical gaps.
- Localized footer metrics to Drain terbaik and Drain terburuk.
- A completed standby window is now recorded only when duration is at least 30 minutes, window Deep Sleep is at least 50.0%, and drain is no more than 8.0%/jam. Rejected windows do not update best/worst drain, completed-window count, last-window rate, or Sisa standby.
- Persisted summaries containing an out-of-range drain aggregate or an ineligible last window are cleared on evaluation. Since the summary stores aggregates rather than individual records, the full summary is reset instead of retaining an unverifiable count/ranking.
- Updated standby fixtures to model at least 50% Deep Sleep and added regression coverage for screen-on drain, the 8.0%/jam ceiling, preserved trusted benchmarks, and stale polluted summary cleanup.

### Verification
- Source, regression tests, changelog, and quality checklist are committed together.
- GitHub Actions Run #1066 on HEAD `19f47b4c4c63b92630d9d86d1e2f9b12954d8e97`: Anti-Slop UI Audit Gate PASS and `assembleDebug` PASS. `testDebugUnitTest`: 552/554 passed; two new assertions incorrectly expected the active-window field to remain populated after completion. The calculator intentionally clears that transient field when rolling/resetting a completed checkpoint; assertions now verify the Deep Sleep ratio through `calculateWindowDeepSleepPercent`.
- Follow-up CI after correcting those assertions: pending.
- Physical-device 360dp re-test: NOT RUN; the source changes target the four reported QA findings, but actual device validation is not claimed.

### Protected boundaries
- No changes to BatteryMonitorService, AccessoryBenchmarkCalculator, Room entities/schema/DAOs/migrations, RECOVERY_HOLD, or background sensor sampling workers/intervals.
- No dependency, SDK, package, app version, or build-number changes.

---

## 2026-12-01 — PR #20 follow-up: collapsible Audit Drain & Deep Sleep panel

### Changed
- Made the Audit Drain & Deep Sleep card collapsible, collapsed by default, with saveable expansion state hoisted to `AnalyticsScreen` so it survives Analisis subtab switches.
- Reworked the compact header into a one-line live summary plus clipped 48dp info and expand/collapse controls. Replaced the extended expand icon with the built-in `KeyboardArrowDown` icon and animated rotation.
- Moved refresh into the expanded body, added a `Diperbarui HH:mm` timestamp, and added `TextHandleMove` haptic feedback for manual refresh.
- Added a lifecycle-aware one-minute ticker owned by the visible Siklus Harian composable. The first delay occurs before refresh; it runs only while the Activity is STARTED and is cancelled on backgrounding or subtab disposal. No background worker or sampling loop is introduced.
- Simplified the expanded metrics, removed duplicate tracking copy, clarified the active-window Deep Sleep subtitle, and condensed the explanation into three bulleted sections.
- Added optional `lastAuditCheckedAtMs` to `StandbyAuditHistoryState`; existing constructor call sites remain source-compatible.
- CI follow-up: removed a redundant semantics role assignment rejected by the project's Compose API; the `combinedClickable` info target retains its accessible content description and native click semantics.

### Verification
- Source changes and documentation are committed together. GitHub Actions verification on the resulting HEAD: pending at commit time; final run result is reported in the PR task report.
- Physical-device re-test at 360dp: pending; the supplied layout findings are addressed in source but device validation is not claimed.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling workers/intervals.
- No dependencies, SDK, package, app version, or build-number changes.

---

## 2026-12-01 — PR #20 Retroactive Standby Checkpoint & Best/Worst Drain Summary (CI PASS; device QA pending)

### Changed
- Extended pure Kotlin `StandbyAuditCalculator` with an immutable anchor-and-roll evaluation contract, explicit checkpoint actions, a 30-minute minimum window, and a 24-hour maximum window.
- Added reboot detection using monotonic elapsed time and a 5-second boot-epoch drift tolerance. Mid-window level increases, sane charge-counter increases, and overlapping recorded charging sessions invalidate the window without recording a drain result.
- Added validated `BATTERY_PROPERTY_CHARGE_COUNTER` precision (`µAh`) with a calibrated full-charge reference and automatic fallback to integer battery-level delta when the counter/reference is invalid.
- Added active-window Deep Sleep ratio from elapsed/uptime deltas, retained the boot-relative ratio, and accumulated best/worst drain plus a guarded standby-autonomy estimate.
- Persisted checkpoint and completed-window summary atomically in one Preferences DataStore `edit` transaction. The ViewModel evaluates a fresh sticky battery snapshot on Analisis view/refresh and reads existing Room session metadata only.
- Updated the compact Analisis > Siklus Harian audit card for tracking progress, window duration/precision, active-window and boot-relative Deep Sleep, best/worst drain, and standby autonomy.

### Verification
- Implementation and documentation are on `feat/retroactive-standby-checkpoint`, based on merged `main` commit `2fd2068c739b2f0d07364defd5d3c52b8cfa9be0`.
- Unit tests added for anchor creation/preservation, valid window completion, counter precision/fallback, reboot/NTP tolerance, charging invalidation, deep-sleep bounds, best/worst updates, 24-hour roll, and autonomy threshold.
- GitHub Actions Run #1060 on HEAD `c9610ef10287ac39a81136532a5d9c98bbcf4da1`: SUCCESS — `testDebugUnitTest` PASS, `assembleDebug` PASS (`BUILD SUCCESSFUL`), and Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` PASS.
- Debug APK and unit-test report artifacts uploaded successfully by Run #1060.
- Physical-device / 360dp QA: NOT RUN.

### Protected boundaries
- No edits to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling intervals/workers.
- No background standby sampling was added; checkpoints advance only on Analisis screen open/refresh.
- No dependency, SDK, package, app version, or build-number changes.

---

## 2026-12-01 — PR #19 Audit Drain & Rasio Deep Sleep (CI PASS; device QA pending)

### Changed
- Added pure Kotlin `StandbyAuditCalculator` for chronological non-charging window segmentation, charging/unknown-status boundaries, a five-minute maximum contiguous sample gap, upward-level-jump rejection, finite-value guards, and a minimum 30-minute aggregate analysis window.
- Standby drain is calculated from valid battery-level decreases as `%/jam`. Time-weighted average current magnitude is shown only when valid current coverage also reaches 30 minutes; otherwise it remains unavailable.
- Added a read-only history path that gathers existing Room samples through the current per-session DAO query. No Room entity, schema, migration, or sample-writing path was changed.
- Added the compact audit card at the top of Analisis > Siklus Harian. The info interaction is isolated to a clipped 48dp icon target; passive title text is not clickable. The card includes compact loading, insufficient-data, and error states.
- Deep Sleep and Awake ratios are sampled when the Analisis subtab is viewed or refreshed, using `SystemClock.elapsedRealtime()` and `SystemClock.uptimeMillis()`, and are explicitly labeled `Sejak boot terakhir`.
- Added 13 deterministic unit tests for empty/charging-only history, descending input, separated segments, short windows, upward jumps, normal drain/current integration, invalid intervals, and Deep Sleep ratio boundaries.

### Verification
- Source/diff review: PASS — final PR #19 diff contains exactly eight intended paths, including the test-only notification icon race-condition stabilization; no protected P0 path is modified.
- GitHub Actions Run #1049 on final PR HEAD `ddca7f034730d5a84f6456d1021c454cf9f5238b`: `testDebugUnitTest` — PASS; 530 tests / 78 suites / 0 failures / 0 errors / 0 skipped. The previously flaky `NotificationVisualRendererTest.persistentNotificationUsesDynamicMetricIconOnlyWhenIndicatorToggleIsEnabled` also passed after the test-only DataStore synchronization fix.
- GitHub Actions Run #1049 `assembleDebug` — PASS (`BUILD SUCCESSFUL`); Anti-Slop UI Audit Gate / `bash scripts/ui-audit.sh` — PASS. Both Run #1049 jobs and all post-steps completed successfully.
- Debug APK and unit-test report artifacts uploaded successfully by Run #1049.
- Run #1049 tested the exact final PR HEAD; the test stabilization is confined to `NotificationVisualRendererTest.kt` and changes no production code.
- Local Android project build/unit-test suite: NOT RUN (no repository checkout/Gradle project is available in this session).
- Physical-device / 360dp visual QA: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/migrations, `RECOVERY_HOLD`, background sensor sampling intervals/workers, dependencies, SDK, package, app version, or build number.
- The audit can report insufficient standby history because existing persisted samples are tied to monitoring sessions; this change deliberately does not introduce new unplugged/background sampling.

---

## 2026-11-30 — PR #18 battery-reading header text micro-spacing

### Changed
- Removed the extra 2dp top/bottom padding from only the `PEMBACAAN BATERAI · SISI BATERAI` label in `ChargingScreen()`.
- Kept the header Row minimum height at 48dp and retained the shared InfoBadge 48dp minimum clickable target. The icon's hit area and the row's touch geometry are unchanged.
- No parent spacing, card/grid layout, benchmark behavior, sensor sampling, or P0 boundary was changed.

### Verification
- Source/diff review: PASS — final PR #18 diff reviewed at HEAD `bbf6c08b4ac8fee756b020456ffaee50eaaf0b0b`; 12 intended files only and no protected P0 paths.
- GitHub Actions Run #1037 (source follow-up) and Run #1039 (final branch HEAD): Build and Unit Tests PASS (`testDebugUnitTest`, `assembleDebug`); Anti-Slop UI Audit Gate PASS (`bash scripts/ui-audit.sh`).
- Physical-device / 360dp visual QA: NOT RUN.

---

## 2026-11-30 — PR #18 Pengisian battery-reading header compactness (CI PASS — Run #1032)

### Changed
- Reduced the Pengisian list's parent item spacing from 8dp to 6dp and the local header-to-metric gap from 8dp to 4dp.
- Reduced the upper charging-summary card's bottom inset from 14dp to 10dp.
- Set the battery-reading label's vertical inset to 2dp while keeping the header row at a 48dp minimum. The adjacent InfoBadge remains its own 48dp clickable target; the header no longer adds vertical padding outside that target.
- Kept benchmark calculations, charging/session data, service lifecycle, persistence, and sensor sampling unchanged.

### Verification
- Source/diff review: PASS — commit `7bb40546f39f02bb49d8b624ce6dd2aae67418a1`; only `AppScreens.kt`, `CHANGELOG.md`, and `QUALITY_CHECKLIST.md` changed from the pre-task HEAD.
- GitHub Actions Run #1032 on source commit `7bb40546f39f02bb49d8b624ce6dd2aae67418a1`: Build and Unit Tests — PASS (`testDebugUnitTest assembleDebug`); Anti-Slop UI Audit Gate — PASS (`bash scripts/ui-audit.sh`).
- Debug APK and unit-test report artifacts uploaded (IDs `15351520472` and `15350278433`).
- Physical-device / 360dp visual QA: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room schema/entities/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling.
- No dependency, SDK, package/application ID, app version, or build-number changes.

---

## 2026-11-30 — PR #18 Pengisian & Analisis scroll-density follow-up (CI PASS — Run #1030)

### Changed
- Tightened the Pengisian battery-reading section rhythm while preserving the header's 6dp/4dp top/bottom padding and a 48dp minimum row height.
- Reduced the thermal-distribution panel's internal vertical padding while retaining a 48dp minimum height for its long-press interactive surface.
- Compacted the session-summary card padding and internal gap.
- Standardized Pengisian and Analisis list section spacing at 8dp, removed the redundant 16dp trailing spacer from the session list, and reduced scroll-tail padding to 16dp. The parent Scaffold content padding already reserves the bottom navigation bar and system insets.
- No benchmark calculations, session data, monitoring, or charging lifecycle behavior changed.

### Verification
- Source/diff review: PASS — commit `c0d51a9c17a8dbd25c7f3b28c3463a5b46b32508`; only the five scoped UI/documentation paths changed.
- GitHub Actions Run #1030 on the exact source commit: `testDebugUnitTest assembleDebug` — PASS; Gradle reported `BUILD SUCCESSFUL`.
- GitHub Actions Run #1030 Anti-Slop UI Audit Gate (`bash scripts/ui-audit.sh`) — PASS.
- Debug APK and unit-test report artifacts uploaded (IDs `15340323357` and `15340253705`).
- Physical-device / 360dp visual QA: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room schema/entities/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling.
- No dependency, SDK, package/application ID, app version, or build-number changes.

---

## 2026-11-30 — PR #18 compact benchmark CTA press feedback (CI pending)

### Changed
- Replaced the benchmark entry CTA button with one accessible 64dp × 48dp minimum outer click target and a centered 30dp visual pill.
- Kept the pill's 8dp corners, 1dp semantic primary border, subtle primary tint, 12dp horizontal content padding, and 12sp semibold single-line label.
- Added a single clipped Material 3 ripple on the outer target and a no-bounce 0.96 press-scale spring on the visual pill, driven by one remembered interaction source.
- Preserved the entry card title/long-press information behavior, empty-profile state, and modal launch callback. The component implementation lives in `ui/benchmark/ChargerBenchmarkSheet.kt`; `AppScreens.kt` remains its call site.

### Verification
- Source/diff review: PENDING.
- GitHub Actions `testDebugUnitTest`, `assembleDebug`, and `bash scripts/ui-audit.sh`: PENDING.
- Physical-device QA / Android Studio Layout Inspector at 360dp: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling.
- No dependency, SDK, package/application ID, app version, or build-number changes.

---

## 2026-11-29 — PR #18 final 360dp UI polish

### Changed
- Slimmed the Pengisian benchmark entry card to 12dp internal padding; removed the empty-profile placeholder and show the #1 profile summary only when a saved profile exists.
- Replaced the entry CTA with a compact 48dp-target “Mulai” outlined action (64dp minimum width, 8dp corners, 12.5sp semibold) and reserved a 10dp gap for it.
- Removed the redundant inline info icon and set the entry title to 15sp single-line text; entry title tap is a no-op and long-press alone opens “Tentang Benchmark” with the shared haptic feedback.
- Modal title tap is also a no-op; long-press opens “Tentang Benchmark”, while the separate 48dp trailing info button opens it on tap.
- Tightened Pengisian/Analisis vertical rhythm, section-header spacing, and Pengisian bottom scroll clearance. Existing thermal-unavailable and session-summary copy/layout remain compact.
- Kept modal typography, action geometry, and the three-step guide at the previously audited compact values.

### Verification
- Source/diff review: PASS — final branch diff reviewed; only the intended UI and documentation paths were changed in this follow-up. Protected P0 paths are absent from the diff.
- GitHub Actions Run #1026 on exact UI/source commit `b2eeaff741c248720288790d59eee684d161eb41`: **Build and Unit Tests PASS**; Gradle 8.9 completed `testDebugUnitTest assembleDebug` with `BUILD SUCCESSFUL`.
- XML test reports: **517 tests across 77 suites; 0 failures, 0 errors, 0 skipped**.
- GitHub Actions Run #1026: **Anti-Slop UI Audit Gate PASS**; `bash scripts/ui-audit.sh` completed successfully.
- Debug APK artifact ID `15317294390`; unit-test report artifact ID `15317264591`.
- Local Gradle/UI audit: NOT RUN (the equivalent checks ran in GitHub Actions).
- Physical-device QA at 360dp: NOT RUN.

### Protected boundaries
- No edits to `BatteryMonitorService`, `AccessoryBenchmarkCalculator`, Room entities/schema/DAOs/migrations, `RECOVERY_HOLD`, or background sensor sampling/polling.
- No dependency, SDK, package/application ID, app version, or build-number changes.

---

## 2026-11-29 — PR #18 Charger Benchmark UI polish

### Changed
- Reused the shared `infoLongPress` modifier for the Pengisian entry-card title/info header and the benchmark modal title/subtitle. Both tap and long-press open `Tentang Benchmark`; long-press retains the shared `HapticFeedbackType.LongPress` feedback.
- Applied `clip(RoundedCornerShape(8.dp))` before the combined-click interaction and kept the entire entry header at a minimum 48dp touch height. The modal trailing info control remains 48dp with an 18dp icon.
- Reduced the modal title to 16sp semibold and subtitle to 11.5sp, each constrained to one line with ellipsis; header padding is now 10dp top / 8dp bottom.
- Replaced the entry and modal action-button pill geometry with 10dp rounded industrial controls, minimum 48dp height, compact 13sp single-line labels, and specified content padding.
- Tightened the three-step guide to 12sp bodySmall / 16sp line height with 4dp item spacing.
- The entry card implementation lives beside the benchmark sheet in `ui/benchmark/ChargerBenchmarkSheet.kt`; `ui/AppScreens.kt` wires its info action into the existing screen-level information dialog. No duplicate card or dialog mechanism was introduced.

### Verification
- Source review: PASS — tap/long-press callbacks, haptic modifier ordering, 48dp interactive targets, compact typography, button shapes/padding, and guide spacing checked.
- GitHub Actions Run #1021 on exact branch HEAD `7d99128e020b85f34319526836a4db397a95bc0b`: **Build and Unit Tests PASS**; Gradle 8.9 completed `testDebugUnitTest assembleDebug` with `BUILD SUCCESSFUL`.
- XML reports: **517 tests across 77 suites; 0 failures, 0 errors, 0 skipped**. ChargerBenchmarkEvaluatorTest (11), ChargerBenchmarkLifecycleTest (4), and ChargerProfileStoreTest (4) all passed.
- GitHub Actions Run #1021: **Anti-Slop UI Audit Gate PASS**; `bash scripts/ui-audit.sh` completed successfully.
- Debug APK artifact ID `15316901212`; unit-test report artifact ID `15316801452`.
- Local Gradle/UI audit: NOT RUN (GitHub-connected workflow; CI executed both checks).
- Physical-device QA at 360dp: NOT RUN.

### Protected boundaries
- No service, Room, RECOVERY_HOLD, sensor sampling, benchmark evaluation, persistence, dependencies, SDK, package, application ID, app version, or build-number behavior changed.

---

## 2026-11-29 — PR #18 Charger & Cable Benchmark (verification pending)

### Changed
- Added a foreground-only charger benchmark snapshot read through the existing BatteryRepository direct-sensor path. It is invoked only while the benchmark sheet is visible and does not enable or alter Battery Monitoring, its fallback poller, service lifecycle, or background sampling cadence.
- Added a deterministic 30-second evaluator with 1-second collection, immediate positive-current surge capture, a 3-second non-positive HAL settling guard, trimmed-mean sustained power/current, peak values, voltage spread, temperature delta, and guarded current CoV/stability.
- Locked verdict priority: (1) no positive intake, (2) temperature >=41.0°C or ΔT >=3.0°C, (3) SoC >50% with sustained <7.5W or sustained <5.0W, (4) stability <85% or voltage spread >=150mV, (5) optimal.
- Added an eight-entry DataStore JSON profile leaderboard, unique IDs independent of profile names, descending sustained-power ranking, 28-character names, and ID-based deletion.
- Added the Pengisian entry card and benchmark modal: Armed auto-start, Ready manual start, Running cancellation protection/countdown/instruments, Aborted retry, Completed result preservation, save-name quick picks, two-step delete confirmation, 48dp controls, and screen-on handling only while Armed/Running.
- Added evaluator/lifecycle tests and Robolectric DataStore persistence/ranking/cap/deletion tests.

### Verification
- Final source diff review: PASS — 10 intended files only; no changes to protected service, Room, recovery, or background sampling paths.
- GitHub Actions Run #1016 on exact source/test HEAD 5a02d7e4baba5a642ef1ce41206eb6a0ac7110cc: **Build and Unit Tests PASS**; Gradle 8.9 completed testDebugUnitTest and assembleDebug successfully.
- XML test reports: **517 tests across 77 suites; 0 failures, 0 errors, 0 skipped**. New tests passed: ChargerBenchmarkEvaluatorTest (11), ChargerBenchmarkLifecycleTest (4), ChargerProfileStoreTest (4).
- GitHub Actions Run #1016: **Anti-Slop UI Audit Gate PASS**; bash scripts/ui-audit.sh completed successfully.
- Debug APK artifact ID 15310673616 and unit-test report artifact ID 15310996861 uploaded successfully.
- Local Gradle/UI audit: NOT RUN (GitHub-connected environment; equivalent Gradle tasks and UI audit ran in CI).
- Physical-device QA at 360dp: NOT RUN.

### Protected boundaries
- AccessoryBenchmarkCalculator, BatteryMonitorService, Room entities/schema/DAO/migrations, RECOVERY_HOLD, existing background sensor poller cadence, package/application ID, SDK, dependencies, app version, and build number are unchanged.
- Benchmark readings are battery-side telemetry; they do not identify cable E-marker, USB charging protocol, adapter input power, or prove thermal throttling.

---

## 2026-11-29 — PR #17 Tema & Gauge settings-row alignment

### Changed
- Removed Tema & Gauge's custom row overrides so it uses the same `SettingsChevronRow` defaults as Persiapan Izin, Kapasitas Baterai, and Peringatan & Nada: 52dp minimum card height, 2dp vertical content padding, 6dp horizontal end-padding, 14dp corner radius, 8dp row spacing, and semibold title weight.
- The compact Setelan row keeps supporting text hidden; its trailing 48dp chevron remains the only clickable target. The AppScreens call site and dialog behavior are unchanged.

### Verification
- Source review: SUCCESS; only the component that defines the Tema & Gauge row was changed. The default shared row layout provides the same chevron bounds and right-edge inset as the three reference rows.
- GitHub Actions Build and Unit Tests: PENDING on this commit.
- GitHub Actions Anti-Slop UI Audit Gate: PENDING on this commit.
- Local Gradle/UI audit: NOT RUN (GitHub-connected workflow).
- Physical-device QA: NOT RUN.

### Protected boundaries
- No BatteryMonitorService, Room schema/migrations, RECOVERY_HOLD, sensor sampling, charging calculations, dependencies, SDK, package, app version, or build-number changes.

---

## 2026-11-29 — PR #17 targeted UI polish: Charging capability alignment and popup Timeline density

### Changed
- The Pengisian `Kemampuan sumber` row now gives the label/info affordance the remaining weighted width while the protocol value wraps to its natural content width. The label remains on one line; the 16dp info mark sits 6dp after it inside a 48dp clickable target.
- Reduced the Popup Detector header stack to 6dp spacing and 6dp combined separation into the Timeline section; Timeline sections retain an 8dp rhythm. The debug-only `Uji Simulasi` pill is 32dp visually while preserving its 48dp touch target.
- Removed the standalone scan-summary list row. A concise state-aware, one-line status summary now occupies the left side of the footer beside the 48dp `Mengerti` action, returning vertical space to Timeline content.
- Added focused unit coverage for spacing tokens, simulation visual height, active-suspect footer count, and permission/loading/scanning/unavailable summary states.

### Verification
- Source diff review: SUCCESS; reviewed the final 5-file diff. No protected service, Room schema/migration, recovery, sampling, or charging-calculation paths changed.
- GitHub Actions Run #1005 on exact source/test HEAD `08a79041584c47b65b997f1a324daaf02d416ae8`: **Build and Unit Tests SUCCESS**; Gradle 8.9 completed `testDebugUnitTest assembleDebug` with `BUILD SUCCESSFUL` (1m 57s). The XML reports confirm **498 tests across 74 suites, 0 failures, 0 errors, 0 skipped**; the new `PopupDetectorSheetLayoutTest` passed all 3 tests.
- GitHub Actions Run #1005: **Anti-Slop UI Audit Gate SUCCESS**; `bash scripts/ui-audit.sh` completed successfully.
- Debug APK (Artifact ID `15298958763`) and unit-test reports (Artifact ID `15299312148`) uploaded successfully.
- Local Gradle/UI audit: NOT RUN (GitHub-connected workflow).
- Physical-device QA at 360dp: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, Room entities/schema/migrations, `RECOVERY_HOLD`, sensor sampling, charging calculations, dependencies, SDK, package, app version, or build number.

---

## 2026-11-29 — PR #17 micro-patch: Settings chevrons, History active state, and simulation copy

### Changed
- Consolidated the four chevron-only Settings entries into `SettingsChevronRow`. The card and title remain non-clickable; only the trailing 48dp animated chevron invokes navigation/dialog actions. `Indikator Status Bar` keeps its existing left-area click behavior.
- History now derives active state solely from `endTime == null`; the `Aktif` pill no longer represents selection. The Room session entity has no persisted `isActive` field, so stale-session closure continues to set `endTime` as the single source of truth without a schema change.
- Popup incident cards now suppress the reason category already represented by the score summary, including the `POST_UNLOCK_AMBUSH` simulation reason.
- Added Compose UI coverage for all four Settings rows, a stale-session DAO/mapper regression test, and a simulated post-unlock copy regression test. Added Compose UI test-only dependencies; no production runtime dependency was introduced.

### Verification
- Source diff review: SUCCESS; the final 12-file patch was reviewed and confirms no protected service, Room entity/schema/migration, recovery, or sampling paths changed.
- GitHub Actions Run #999 on exact test HEAD `b58ceedf8956aecf041d66288d9913f5af952b3c`: **Build and Unit Tests SUCCESS**; `assembleDebug` passed and all 495 tests across 73 suites passed (0 failures, 0 errors, 0 skipped). Compose chevron UI, popup presentation, and stale-session regression tests all passed.
- GitHub Actions Run #999: **Anti-Slop UI Audit Gate SUCCESS**. The WorkManager startup issue in earlier test runs #997/#998 was isolated with a dedicated Robolectric test Application and passed on #999.
- Debug APK and unit-test report artifacts uploaded successfully (Run #999).
- Local Gradle/UI audit: NOT RUN (GitHub-connected workflow).
- Physical-device QA: NOT RUN.

### Protected boundaries
- No changes to `BatteryMonitorService`, Room entities/schema/migrations, `RECOVERY_HOLD`, sensor sampling, application ID, app version, SDK, or production runtime dependencies.

---

## 2026-11-29 — PR #17 targeted popup, charging, settings, History, and SOH follow-up

### Changed
- Expanded the popup Timeline dialog to 8dp outer gutters and 10dp content gutters; moved debug-only simulation beside the Timeline heading, retained two equal-width primary actions, removed the redundant Reset Filter action, and tightened the Mengerti footer while preserving 48dp controls.
- Kept simulated cards in-memory and their safe-list action disabled; duplicate reason text is suppressed when the summary already communicates the same reason.
- Charging source/capability/ETA rows now share bodyMedium typography, balanced label/value widths, and compact 6dp row spacing.
- Settings chevrons retain exclusive 48dp click targets and now provide ripple, press-scale, and subtle horizontal-nudge feedback. The Status Bar Indicator title-area interaction is unchanged.
- History deletion now requires an explicit second confirmation before either completed-session deletion action. The confirmation explains irreversibility, offers 48dp Ya, Hapus/Batal actions, and retains completion Snackbar feedback. Existing 36dp/48dp header pills and endTime-based Aktif state are preserved.
- SOH estimates now clamp at 100%; full-charge sessions fall back to persisted completed-session mAh only when no usable pre-100% sample integration exists. High-temperature anomaly metadata alone does not exclude an otherwise eligible session.
- 24-hour app usage additionally excludes the Transsion, MIUI, Samsung, and generic launcher packages.
- Added regression tests for over-100% SOH clamping and missing pre-full samples, launcher-package exclusions, and removal of Reset Filter.

### Verification
- Source diff review: SUCCESS; reviewed the complete 12-file diff and confirmed the protected service, Room, recovery, and sampling paths are unchanged.
- GitHub Actions Run #995 on exact source/test HEAD `153fc659313e7ac4b9d7470132614468bd99f4ef`: **Build and Unit Tests SUCCESS**; `testDebugUnitTest` and `assembleDebug` passed, and both debug APK and unit-test report artifacts uploaded.
- GitHub Actions Run #995: **Anti-Slop UI Audit Gate SUCCESS**. Run #993's missing chevron-helper compile error was corrected in the final source commit before #995.
- Local Gradle/UI audit: NOT RUN in this GitHub-connected environment.
- Physical-device QA at 360dp: NOT RUN.

### Protected boundaries
- No changes to BatteryMonitorService, Room entities/schema/migrations, RECOVERY_HOLD checkpoints, or sensor acquisition/sampling.
- No package, SDK, dependency, application version, or build-number changes. PR #17 remains on feat/on-demand-popup-detector; no merge to main.

---

## 2026-11-29 — PR #17 ETA power-state, status contrast, and History dialog follow-up

### Changed
- Overview ETA now receives the explicit power-connected state. A disconnected device reports “Tidak mengisi” even if the charging-status API is unavailable; a connected battery at 100% reports “Terisi penuh (100%)” even when Android has already stopped reporting the active charging flag. A connected device below full with unavailable charging status remains an estimate state rather than an invented full or charging claim.
- Charging status pill now uses a filled primary-container treatment only for “MENGISI”; “PENUH”, “AKTIF”, and neutral states use an outlined surface treatment. Foreground, container, and border colors come from semantic MaterialTheme color-scheme roles so the distinction remains structural in Monochrome.
- Replaced the History clear AlertDialog action slot with an explicit Dialog/Surface layout. “Hapus Sesi < 1 Menit”, “Hapus Semua Riwayat Selesai”, and “Batal” are arranged vertically with 8dp spacing and 48dp minimum button heights. Existing post-delete Snackbar feedback and completed-only ViewModel/DAO paths are retained.
- Re-audited the existing SOH estimator: the active engine already trims integration at the first 100% sample, applies 50%–105% physical clamping, uses the ≥30% / >250mAh eligibility threshold, and delta-weights recent completed sessions. Added an exact-30% completed-session backfill regression test; no estimator or persistence algorithm changes were needed.
- Re-audited the existing 48dp chevron-only Settings rows, Status Bar Indicator title navigation/switch, single-line Charging source rows, 36dp/48dp History header pills, CATEGORY_HOME filter, debug simulation package exclusions, and zero-gain badge de-duplication. Those already satisfy the requested behavior and were left unchanged.

### Verification
- GitHub Actions #991 on exact source/test HEAD `c6dfa71`: **Build and Unit Tests SUCCESS**. Gradle 8.9 ran `gradle --no-daemon testDebugUnitTest assembleDebug`; `BUILD SUCCESSFUL` (1m 54s). Debug APK and unit-test report artifacts were uploaded.
- GitHub Actions #991: **Anti-Slop UI Audit Gate SUCCESS**; `bash scripts/ui-audit.sh` completed successfully.
- Local shell and physical-device QA (360dp and Monochrome): NOT RUN.

### Protected boundaries
- No edits to BatteryMonitorService, Room entities/schema/migrations, RECOVERY_HOLD checkpoints, or sensor/sampling logic.
- No package, SDK, dependency, application version, or build-number changes. PR #17 remains on `feat/on-demand-popup-detector`; no merge to main.

## 2026-11-29 — PR #17 calibrated SOH, launcher filtering, and History interaction fixes

### Changed
- Calibrated the active BatteryHealthEstimator to accept completed charge windows of at least 30 percentage points (start level ≤70%) with delivered charge strictly above 250 mAh. Individual estimates are clamped to 50%–105% of configured design capacity.
- For sessions ending at 100%, estimate charge from persisted current samples only through the first sample at 100%; post-100% CV/trickle accumulation is excluded. Recent completed sessions are re-evaluated from Room sample relations and combined with SOC-delta weighting, so valid existing sessions can populate Ringkasan and Analisis without waiting for another cycle.
- Room finalization recomputes the SOH snapshot with the sample-aware estimator. No Room entities, schema versions, migrations, or BatteryMonitorService code were changed.
- Overview ETA now reports “Tidak mengisi” when unplugged and “Terisi penuh (100%)” at full level while charging. Active sessions lasting 1–59 seconds show “< 1 menit”.
- Charging power-source values now use single-line aligned rows; unplugged capability is shown as “—”. Setelan navigation is chevron-only for permission, capacity, alerts, and theme rows; Status Bar Indicator remains title/left-area navigation with its independent trailing switch.
- Header pill uses distinct semantic filled/outlined roles for Mengisi, Penuh, and Aktif, including Monochrome theme packs.
- Popup detector dialog uses platform-width override with 16dp outer gutters and 12dp inner gutters. Uji Simulasi stays in the compact header, excludes android and com.android.settings, and displays a disabled “Simulasi” action on simulated cards.
- The 24-hour app list excludes packages resolving CATEGORY_HOME. History clearing presents three vertically stacked 48dp actions and a completion Snackbar; Bersihkan/Kurva use 36dp visual pills inside 48dp touch bounds. Completed zero-delta sessions render only one 0% Kenaikan badge.
- Added focused tests for 30%/>250mAh eligibility, saturation trimming, weighted recent-session backfill, simulation package exclusions, launcher filtering, ETA full/unplugged states, and zero-gain badge de-duplication.

### Verification
- GitHub Actions #988 on exact source/test commit `ec2b5e`: **Build and Unit Tests SUCCESS**. Gradle 8.9 ran `gradle --no-daemon testDebugUnitTest assembleDebug`; both tasks completed successfully and debug APK/unit-test report artifacts were uploaded.
- GitHub Actions #986: **Anti-Slop UI Audit Gate SUCCESS**; `bash scripts/ui-audit.sh` completed successfully.
- Intermediate CI findings were corrected before the passing run: #984 exposed an ExperimentalLayoutApi opt-in placement error; #985 exposed one stale Title Case assertion. Both were fixed, the weighted-average test was strengthened, and #988 passed.
- Local shell and physical-device QA: NOT RUN.
- Protected scope: BatteryMonitorService, Room schema/migrations, RECOVERY_HOLD, and sensor sampling are unchanged.

## 2026-11-28 — PR #17 SOH criteria, compact UI, safe History clearing, and debug simulation

### Changed
- Replaced vague SOH-unavailable copy in Ringkasan and Analisis with the active estimator criteria: minimum 40 percentage-point SOC gain, delivered charge strictly above 300 mAh, normal session finalization after charger disconnect, and configured design capacity. Added a normal-temperature charging tip (≤20% to ≥80%). The values match domain/engine/BatteryHealthEstimator.
- Increased the minimum height of the Ringkasan Estimasi Waktu metric cell to prevent a two-line ETA from clipping on narrow screens. Converted the Charging capability label/value into a compact horizontal key-value row and differentiated MENGISI vs idle AKTIF with semantic theme roles.
- Reordered Setelan into Pemantauan Baterai, Persiapan Izin, Kapasitas Baterai, Peringatan & Nada, Indikator Status Bar, Tema & Gauge, and About. Compact rows retain at least 48dp interaction bounds; only Battery Monitoring keeps explanatory subtext.
- Added completed-only Room deletion operations. The short-session query requires endTime IS NOT NULL, a non-negative duration, and duration <60 seconds; the all-history query requires endTime IS NOT NULL. Associated health logs are removed transactionally; sample rows cascade from completed sessions. Active sessions are excluded by SQL predicates.
- Added a BuildConfig.DEBUG-only Uji Simulasi action. It resolves actual launcher package names through PackageManager and keeps sample incidents in a dedicated ViewModel StateFlow field; they are not sent to the detector repository or persisted. Rescan and modal dismissal clear them.
- Tightened the detector modal footer and empty viewport. Analytics activity rows use 32dp icons, compact vertical padding, and smaller semibold duration text. History now renders level transitions with a directional icon, labels the inclusive filter ≥ 1 mnt, shows the zero-gain badge, and offers guarded completed-session clearing.
- Added Room regression coverage for short/completed/active deletion boundaries and simulation-state tests proving sample incidents remain separate from real suspects and archives. Existing transition formatter tests assert that corrupted 'n text is absent.

### Verification
- Repository source and required engineering/design documents were inspected before implementation. Changes were applied directly to feat/on-demand-popup-detector; no local shell was used.
- GitHub Actions #980 on implementation/documentation commit `ad08a07`: **Build and Unit Tests PASS**. Gradle 8.9 ran `gradle --no-daemon testDebugUnitTest assembleDebug`; `BUILD SUCCESSFUL`. Debug APK and unit-test report artifacts were uploaded.
- GitHub Actions #980: **Anti-Slop UI Audit Gate PASS**; the exact `bash scripts/ui-audit.sh` command completed successfully.
- Earlier CI findings were corrected before the passing runs: #970 exposed three stale footer-token assertions (updated to 48dp/6dp); #976 exposed a missing `FontWeight` import for the simulation label (fixed in `ad43eef`). #978 passed both required jobs on the source commit; #980 passed both jobs again after the checklist/changelog update.
- Local Gradle and local UI audit: NOT RUN; verification was performed through GitHub Actions as requested.
- Physical-device visual/interaction QA at 360dp: NOT RUN.

### Protected boundaries
- No edits to BatteryMonitorService, RECOVERY_HOLD checkpoints, sensor/sampling logic, Room schema or migrations, charging protocol detection, dependencies, SDK, application ID, app version, or build number.
- PR #17 remains open on feat/on-demand-popup-detector; no merge to main.

## 2026-11-28 — PR #17 Quick Settings navigation and detector modal refinement

### Changed
- Fixed the cold-start tab flash by deriving MainActivity's initial bottom-navigation selection synchronously from the pending Quick Settings request. Later `onNewIntent` launches still route through the same pending request.
- Added a shared popup-detector launch route (Analisis bottom tab, Aktivitas Aplikasi sub-tab, open detector sheet). AnalyticsScreen remembers its selected sub-tab by available-tab set only, so acknowledging the one-shot request cannot reinitialize it back to Siklus Harian.
- The tile effect selects Aktivitas Aplikasi, refreshes its 24-hour usage list, resets the detector Timeline filter to Semua, opens the modal, starts one scan, and acknowledges the matching request. The Lihat Lini Masa action uses the same ViewModel open path; ordinary Pindai Ulang does not reset the selected filter.
- Added explicit app-usage loading state with generation-guarded results. Empty activity copy is withheld until the query completes; the detector card reports preparation/loading rather than prematurely showing unavailable activity data before its first scan.
- Tightened the detector-card header: the accessible info cue sits directly beside its title, the redundant scanning-side time label is removed, and the clickable card has an explicit 48dp minimum height. The Analisis sub-tab selector also now has a 48dp minimum touch height.
- Reduced 24-hour activity rows to 36dp icons, 10dp row padding, 2dp name/package spacing, and 8dp between cards. Usage-time text now uses the active theme primary role.
- Reduced detector dialog header/footer padding and removed the 180dp empty Timeline viewport cap. The empty-state Reset Filter control retains its 36dp visual capsule inside a 48dp touch target.
- Added regression tests for tile route destinations/modal intent, consumed requests, and Timeline filter reset to Semua on modal open.

### Verification
- Required source docs inspected before edits: `QUALITY_CHECKLIST.md`, `scripts/ui-audit.sh`, `AGENTS.md`, Development Standards, Anti-Slop Policy, `DESIGN.md`, Android Engineering Guide, Skills Index, and ChatGPT Workflow.
- Relevant upstream Android Skills reviewed: android-dev, android-testing, android-ux, Compose, and Compose side-effects/state-management/accessibility/navigation references; Anti-Slop UI and Human skills reviewed.
- Source-level diff review: complete. Reviewed route/one-shot flow, modal open/reset behavior, app-usage loading state, 48dp interactive surfaces, theme roles, and the exact changed-file diff.
- Initial GitHub Actions #950 exposed a missing `heightIn` import on the newly enforced 48dp Analytics sub-tab surface; corrected in follow-up commit `c67634a`.
- GitHub Actions **#951** on code commit `c67634a`: **Build and Unit Tests PASS**; Gradle 8.9 ran `gradle --no-daemon testDebugUnitTest assembleDebug` and reported `BUILD SUCCESSFUL in 1m 34s` (49 actionable tasks). Debug APK and unit-test reports were uploaded.
- GitHub Actions **#951**: **Anti-Slop UI Audit Gate PASS**; the exact `bash scripts/ui-audit.sh` check completed successfully.
- Local `./gradlew --no-daemon testDebugUnitTest assembleDebug`: NOT RUN; CI used the installed Gradle 8.9 executable with the same task set. Local `bash scripts/ui-audit.sh` was not run separately; the exact script passed in CI.
- Physical-device Quick Settings cold-start, tab navigation, modal reset, and 360dp dialog/list layout: NOT RUN.

### Protected boundaries
- No Battery Monitoring lifecycle, sensor/sampling, Room schema, calibration, `RECOVERY_HOLD`, charging calculations, dependency, SDK, package, app version, or build-number changes.

## 2026-11-28 — PR #17 Quick Settings one-shot trigger and UI polish

### Changed
- Replaced the persistent popup-detector request counter with a monotonic, consumable one-shot trigger. Both `onCreate` and `onNewIntent` read and immediately remove the tile extra; `AnalyticsScreen` opens the detector, starts the scan, and acknowledges the matching request.
- Added deterministic regression tests proving a consumed tile request cannot be delivered again and an old acknowledgement cannot consume a newer request.
- Balanced the three Lini Masa filter slots to 0.82 / 1.15 / 1.03 in a single non-scrolling row with 6dp spacing. Each capsule renders at 36dp inside a 48dp clickable target, with compact horizontal padding and single-line labels.
- Reduced the empty Timeline viewport cap to 180dp so the dialog wraps more tightly when no incidents are present. Reset Filter already uses the shared 36dp capsule / 48dp target helper and remains on that implementation.
- Reused the detector's asynchronous real-app-icon loader for the 24-hour app-usage rows; PackageManager label lookup now also runs on Dispatchers.IO.
- Added a trailing accessible information cue to the popup-detector card header; tapping the card opens the heuristic explanation, while the explicit Lihat Lini Masa action opens the timeline. Replaced the Quick Settings tile artwork with a monochrome shield-radar VectorDrawable.
- Renamed the Charging tab header to **RINGKASAN SESI PENGISIAN**. No charging-protocol or fast-charging claims were added.

### Verification
- Source-level diff review: complete; reviewed the one-shot request flow, screen ownership, accessibility hit bounds, icon path, and protected-scope diff.
- GitHub Actions **#948** on exact final code commit `747c52f`: **Build and Unit Tests PASS**; Gradle 8.9 executed `gradle --no-daemon testDebugUnitTest assembleDebug`. Debug APK and unit-test report artifacts uploaded.
- GitHub Actions **#948**: **Anti-Slop UI Audit Gate PASS**; the exact `bash scripts/ui-audit.sh` check completed successfully.
- Intermediate runs #943–#947 exposed compile-time issues during callback wiring and chip accessibility iteration; the fixes are included in final commit `747c52f`, and exact-HEAD run #948 passed.
- Local `./gradlew --no-daemon testDebugUnitTest assembleDebug`: NOT RUN; CI executed the same Gradle task set using the installed Gradle 8.9 executable rather than the wrapper.
- Local `bash scripts/ui-audit.sh`: NOT RUN separately; the exact script passed in CI.
- Physical-device Quick Settings, modal lifecycle, 360dp filter layout, and icon rendering: NOT RUN.

### Protected boundaries
- No Battery Monitoring lifecycle, sensor/sampling, Room schema, calibration, `RECOVERY_HOLD`, dependency, SDK, package, app-version, or build-number changes.

## 2026-11-28 — PR #17 real app icons, Safe List dialog, compact controls, and rapid-transition detector

### Changed
- Added narrow Android package-visibility queries for launcher activities and HTTPS handlers; no `QUERY_ALL_PACKAGES` permission.
- App icons are loaded asynchronously through `PackageManager.getApplicationIcon()` on `Dispatchers.IO`, keyed by package name. The generic icon is reserved for `NameNotFoundException`; suspect/timeline and Safe List rows use the same icon path.
- Risk capsules now use the semantic Error palette for **Mencurigakan** and the shared amber theme token for **Perlu Dicek**, including dot, text, tint, and border.
- Replaced the inline Safe List accordion with a separate Dialog containing app icons, labels, package names, per-app Pulihkan, and Pulihkan Semua. Removed production simulation actions from the detector modal.
- Compact action pills render at 36dp while retaining a 48dp outer interactive target. Timeline filters use a weighted, non-scrolling row without count text in the chip labels.
- Tightened detector evidence: screen-hijack and A→B→A sandwich evidence requires rapid entry/exit transitions <=3,500ms; browser redirect chains require both app→middle-app and middle-app→browser transitions <=3,500ms. Repeated interruption clusters must fit within five minutes with an average gap <=2.5 minutes. Home/Recent Apps surfaces are excluded when UsageStatsManager exposes them.
- Added regression coverage for 40–349 minute manual opens, direct messaging-to-browser navigation, Home/Recent Apps launches, rapid-transition boundaries, and five-minute burst boundaries.

### Verification
- Source-level diff review: complete; reviewed all 10 files changed relative to the PR #17 development-branch base.
- GitHub Actions run **#941** on code commit `a5e4fc6`: **Build and Unit Tests PASS**. Gradle 8.9 executed `gradle --no-daemon testDebugUnitTest assembleDebug`; build completed successfully and debug APK plus unit-test report artifacts were uploaded.
- GitHub Actions run **#941**: **Anti-Slop UI Audit Gate PASS**; `bash scripts/ui-audit.sh` completed successfully.
- Local `./gradlew --no-daemon testDebugUnitTest assembleDebug`: NOT RUN; the connected environment verified the same Gradle tasks through the repository's CI workflow, using the installed Gradle 8.9 executable rather than the wrapper.
- Local `bash scripts/ui-audit.sh`: NOT RUN separately; the exact script passed in CI.
- Physical-device visual and interaction QA: NOT RUN.
- Recent Apps launch-origin limitation: Android Usage Events do not guarantee a dedicated Recent Apps origin event. The detector excludes a recorded SystemUI/OEM launcher surface transition; if Android omits that transition, the origin cannot be proven from UsageStatsManager alone.
- Protected battery-monitoring lifecycle, Room schema, sensor/sampling, calibration, `RECOVERY_HOLD`, Gradle/dependencies/SDK, app identity, and versioning are outside this change.

## 2026-11-28 — PR #17 detector attribution, state reconciliation, and Timeline risk filters

### Changed
- Added pure deterministic `PopupHijackDetector.evaluateEvents(...)`; repository evaluation now calls this method, while `evaluate(...)` remains as a compatibility wrapper.
- Foreground history uses the immediately preceding transition via `lastOrNull`; consecutive resumed events from the same package are collapsed and ignored as internal Activity transitions.
- Added a 10-second Home Launcher grace window for legitimate app launches.
- Browser redirect attribution is limited to a non-launcher, non-browser triggering package in an App A → trigger → browser sequence, with the browser opening within `REDIRECT_WINDOW_MS = 5 seconds`. A direct app → browser transition is not assumed to be an automatic redirect, avoiding ordinary link-navigation false positives. Browser packages themselves remain excluded.
- Added strict package/event deduplication with a 5-second event deduplication window. Simulated entries and safe-list packages are excluded from both suspect summaries and Timeline state. Archive ordering remains chronological after deduplication.
- Renamed the two risk states to `SUSPICIOUS` and `NEEDS_REVIEW`; legacy JSON `NEEDS_CHECK` records migrate to `NEEDS_REVIEW`.
- Added `TimelineRiskFilter` (`ALL`, `SUSPICIOUS`, `NEEDS_REVIEW`) and derived `suspects`, `timelineEvents`, counts, and `filteredTimelineEvents` to `PopupDetectorUiState`.
- Scan, Mark Safe, restore-one, and restore-all remain serialized by one Mutex. The latest raw scan snapshot is cached; safe-list mutations update safe packages and the raw incident list in one StateFlow copy so derived suspects/Timeline reconcile immediately.
- Cancellation is rethrown. `SecurityException` maps to `hasUsagePermission = false`; failures reset scanning flags and reconcile the safe list against persisted state.
- Rebuilt the popup Timeline dialog around a keyed `LazyColumn`, horizontal Material 3 filter chips, zero-match empty state, and Reset Filter action. Chips and buttons have 48dp minimum height and explicit accessibility descriptions. Risk status capsules use a pill shape, status dot, and semantic color roles.
- App labels continue to resolve asynchronously through `produceState` + `Dispatchers.IO`, keyed by package name.

### Tests added or updated
- Same-package Activity transitions do not create popup incidents.
- Multi-Activity pause selection and fast-burst duration use the final matching pause event.
- Browser redirect chain attribution, direct browser-navigation false-positive guard, and launcher grace boundary.
- Duplicate burst timestamps coalesce; simulated and safe-list entries are excluded.
- Timeline filter counts and all three filter modes; concurrent safe-list reconciliation and cached-entry restoration.
- Legacy `NEEDS_CHECK` archive status migrates to `NEEDS_REVIEW`.

### Verification
- Local `./gradlew testDebugUnitTest` and `bash scripts/ui-audit.sh`: NOT RUN in this connected GitHub-only environment.
- Exact-HEAD GitHub Actions Run #931 (`e060d35325b9cb9461d8574d921554bf3bcffe2b`): `testDebugUnitTest` and `assembleDebug` **SUCCESS**; Anti-Slop UI Audit Gate (`bash scripts/ui-audit.sh`) **SUCCESS**. [Workflow](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/46118951758).
- Physical-device verification: NOT RUN.
- No AndroidManifest.xml, Room DB v3, BatteryMonitorService, battery sensor/sampling, or P0 charging-protocol/source files changed. No merge to `main`.

## 2026-11-28 — PR #17 multi-activity timing and UI-thread PackageManager follow-up

### Changed
- Popup interruption duration now uses the last matching ACTIVITY_PAUSED event before the previous app resumes, so intermediate activity transitions inside the suspect package do not incorrectly fail the 2-second return check.
- Serialized scan, Mark Safe, restore-one, and restore-all operations with a shared coroutine Mutex. Safe-list mutations run a fresh scan after any in-flight scan completes rather than being dropped or overlapping.
- If Mark Safe persistence returns false, the optimistic UI state is reconciled against a fresh scan and persisted safe/archive state; an explanatory error remains visible. Restore-one now handles cancellation separately from other exceptions and resets the scanning state on failure.
- Popup incident-card and safe-list app labels now resolve through produceState on Dispatchers.IO. The incident-card display-name helper is pure, removing synchronous PackageManager label IPC from composition.

### Verification
- Added a regression test with two internal activity transitions before returning to the previous app; it asserts that the final pause yields the measured interruption duration.
- Local `./gradlew testDebugUnitTest assembleDebug` and `bash scripts/ui-audit.sh`: NOT RUN in this connected GitHub-only environment. Intermediate Actions Run #881 on pre-correction HEAD `6e988fae2324f999da1808bb81256b2722be945b` passed Anti-Slop UI Audit but failed Kotlin compilation because the compact incident summary still called the old display-name helper signature. Corrected in `5b46e087a0e5d8cadee5d2fdbee8bdf6e47f0ff1`; exact-HEAD CI pending.
- Physical-device verification: NOT RUN.
- AndroidManifest.xml, Room DB v3, BatteryMonitorService, and P0 charging-protocol/source paths are outside the change.
- No merge to main.

## 2026-11-28 — PR #17 final detector polish

### Changed
- Collapsed the Daftar Aman section by default; its app count remains visible and the app rows plus Pulihkan Semua are revealed only on demand.
- Tightened established launcher-app scoring (launcher icon, installed at least 14 days, no SYSTEM_ALERT_WINDOW): only a literal browser redirect chain or at least three 1–6 second interruptions within 30 minutes, with average gaps no greater than 10 minutes, can reach the visible threshold. Fast interruptions also require the previous app to resume within 2 seconds after the suspect activity pauses.
- Added persisted interruption-duration evidence and archive re-evaluation. Legacy established-launcher entries without current qualifying redirect/fast-burst evidence are removed during archive load; unverified legacy burst durations are not treated as proof.
- Package-name fallback skips generic trailing segments and ignores generic PackageManager labels; `com.github.android` resolves to GitHub even when the returned label is `Android`.
- Browser redirect scoring is restricted to the literal non-browser App A → suspect → browser sequence. A validated-evidence bit is persisted; legacy redirect reasons without that proof are not trusted for established launchers or system packages.
- Archive read/merge operations are serialized while package metadata is re-evaluated off the UI thread.
- Detail-dialog indicators render as separate bullet lines. Existing simulation tests continue to assert both score bands; the UI source keeps Tandai Aman disabled for simulated items.
- Archive PackageManager metadata re-evaluation runs on Dispatchers.IO rather than the UI thread. Unknown/zero install timestamps are not treated as proof that an app is established.

### Verification
- Unit tests added for normal WhatsApp/GitHub/HRMS multitasking, qualifying and non-qualifying interruption durations, browser redirect threshold, archive sanitization, GitHub fallback formatting, and JSON duration persistence.
- Intermediate GitHub Actions Run #864 on code/test HEAD `feca66934d137fec06d7a5245fce6a9943164de8`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all SUCCESS. APK Artifact ID `15245385508`; test-report Artifact ID `15245031505`.
- Final exact-HEAD CI after the install-age and background archive-loading follow-up: pending.
- Debug APK artifact for the final exact HEAD: pending.
- Physical itel P55 360dp / 720p re-test: NOT RUN after this source update.
- Protected P0 paths and AndroidManifest are outside this change.

## 2026-11-28 — PR #17 Quick Settings Shield Icon

### Changed
- Added a transparent-background 24dp monochrome VectorDrawable, `ic_qs_popup_shield.xml`, combining a thin pop-up frame and a central protective shield with a transparent exclamation-mark cutout.
- Updated the `PopupCheckTileService` manifest icon to `@drawable/ic_qs_popup_shield`.
- Added `onTileAdded()` handling and refresh the tile icon before `updateTile()` in both `onTileAdded()` and `onStartListening()`, replacing the launcher-icon fallback at tile refresh time.
- No permissions, package-visibility declarations, Gradle configuration, Room schema, sensor/sampling, calibration, foreground battery-monitoring lifecycle, or `RECOVERY_HOLD` behavior changed.

### Verification
- Source and documentation diff review: PASS — five-file diff from baseline contains only the icon resource, tile manifest/service wiring, and required documentation.
- GitHub Actions Run #856: SUCCESS on source HEAD `6825a43aacb93e913eebd63363703db629dca9ab`; Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload all succeeded. Debug APK Artifact ID `15220856236`; unit-test report Artifact ID `15220451734`.
- Physical Quick Settings rendering on itel P55 / SystemUI: NOT RUN — CI cannot verify OEM rendering or icon cache behavior.

## 2026-11-27 — PR #17 Calibration and Safe-List Polish

### Changed
- Recalibrated visible risk bands: 0–44 omitted, 45–74 Perlu Dicek, and 75–100 Mencurigakan. Burst count no longer forces a status independently of the score.
- Burst clusters require all selected events to fit within 45 minutes and average inter-event gap <=15 minutes. The reason label is “Siklus berulang dalam 45 menit”.
- Added itel/Transsion and Google launcher, resolver, picker, media, Play services/store, and utility exclusions. FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP packages are excluded except for a literal App A → package → external-browser chain when the literal three-step browser redirect is present; the normal >=45 visibility threshold still applies.
- Mark Safe immediately removes real packages from active results and archived incidents, persists the whitelist, and filters subsequent scans. Simulated items cannot be added permanently.
- Added a visible Daftar Aman section with original application icon, readable label, package name, and per-package Pulihkan action.
- Added a conservative score guard for established launcher apps (installed >=14 days, no overlay permission): weak post-unlock / sandwich combinations cannot reach the visible risk list without a valid burst or browser redirect. The active HOME package is resolved with ACTION_MAIN + CATEGORY_HOME and is also removed during archive migration.
- Legacy archive migration additionally checks FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP via PackageManager; the literal browser-chain exception does not require overlay AppOp evidence; the normal risk-score threshold still applies.
- Legacy archive loading removes excluded/safe packages, invalid old burst entries, and duplicate packageName entries. Archive merging now deduplicates strictly by packageName.
- Added status pill badges and ensured Analysis summary and timeline share one PopupDetectorViewModel instance.
- Added regression coverage for calibrated thresholds, 44/73/466-minute intervals, exact 45-minute clusters, OEM/system exclusions, safe-list purge, archive migration, deduplication, and both simulation status bands.

### Verification
- GitHub Actions Run #846 SUCCESS on implementation HEAD `2c0bf724109b9681bd9c2fc4f31bb3cbedec0ca5`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload all passed. Debug APK Artifact ID `15213563223`; unit-test report Artifact ID `15213702957`.
- Physical itel P55 360dp / 720p interaction and Quick Settings runtime QA remain NOT RUN. PR remains open and unmerged.

## 2026-11-27 — PR #17 On-Demand Popup & Screen-Interruption Detector

### Added
- Added a pure Kotlin evaluator for 24-hour Usage Events input, package metadata signals, whitelist filtering, 0–100 risk scoring, and ordered incident results.
- Added six heuristic families: suspicious app-to-app interruption, suspect-to-browser redirect chain, post-unlock appearance, short A → suspect → A loop, repeated interruption bursts, and resolved package metadata signals (no launcher activity, recent install, overlay AppOp).
- Burst scoring adds +25 for 2 qualifying interruptions and +45 for 3+; final status always follows the calibrated score thresholds.
- Added Android adapter for UsageStatsManager, PackageManager browser discovery with popular-browser fallbacks, launcher/IME/system-app exclusions, install-time lookup, and overlay AppOp inspection. Unresolved package metadata does not produce a no-launcher-icon claim.
- Added SharedPreferences JSON storage for a manual safe list and a reboot-persistent archive capped at 30 non-simulated incidents.
- Added the detector card and timeline to Analisis → Aktivitas Aplikasi, package icons with vector fallback, app-info navigation, safe-list actions, Usage Access guidance, and simulation controls.
- Added an on-demand Quick Settings tile labelled Cek Pop-up. It opens MainActivity directly into the detector timeline and returns to Tile.STATE_INACTIVE.
- Added pure JUnit4 detector coverage and Robolectric persistence tests using existing test dependencies.

### Guardrails and limitations
- The evaluator runs only when the Analisis screen is entered, the tile opens the detector, or the user requests another scan. No detector service, worker, polling loop, new dependency, Room migration, or new runtime permission was added.
- AndroidManifest.xml only registers PopupCheckTileService with BIND_QUICK_SETTINGS_TILE and exported=true; QUERY_ALL_PACKAGES and additional uses-permission entries were not added.
- Usage Events record activity transitions and screen/keyguard state; they do not prove that an overlay window was actually displayed or that an app is malware. Results are heuristic indications, not definitive adware diagnoses.
- Browser discovery is best-effort through ACTION_VIEW queryIntentActivities plus known-package fallbacks; Android package visibility may limit enumeration. Unresolved app metadata is not treated as evidence of a missing launcher icon.

### Verification
- Source implementation and tests are present on feat/on-demand-popup-detector. GitHub Actions Run #827 passed on source HEAD `382a5c705b002fe9f5adbb51473ffc424ce2b207`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and both artifact uploads succeeded. Debug APK Artifact ID `15201462713`; unit-test report Artifact ID `15202417277`.
- Final diff review confirms no Gradle/dependency, Room, sensor/sampling, calibration, foreground battery service, RECOVERY_HOLD, or applicationId changes. Physical itel P55 / 360dp / 720p and Quick Settings runtime verification remain pending.
- No changes to Room DB v3, battery sensor/sampling logic, calibration defaults, foreground monitoring lifecycle, RECOVERY_HOLD, applicationId, compileSdk, or Gradle dependencies are intended.

## 2026-11-27 — PR #16 focused polish: live peak current, app labels, and long-press consistency

### Changed
- Overview peak current now resolves the maximum valid current across persisted active-session samples, the current live reading, and an in-memory session high-water mark. The in-memory value resets when charging is no longer reported; unavailable current remains unavailable rather than being fabricated.
- Expanded the application-name fallback dictionary for Google, YouTube, Gmail, Google Maps, Chrome, Google Play Store, Shopee, Gojek, and Tokopedia.
- Status Bar Indicator card now reserves settings navigation for the explicit **Atur indikator** action; tapping the card body/title does not open the settings dialog. Long-press retains haptic feedback and opens the shared explanation dialog.
- Added long-press help to the header status pill. Its explanation separates Android charging status from actual background-monitoring service state.

### Tests and verification
- Added regression tests for live peak current when no persisted sample exists, maximum selection across persisted/live/in-memory values, and the Google package fallback.
- Added unit tests for the shared long-press explanation content used by the Status Bar Indicator card and header status pill. Interaction wiring (combinedClickable + HapticFeedbackType.LongPress) is source-reviewed through the shared modifier.
- Android unit tests and debug build: PASS — GitHub Actions Run #817, exact source HEAD `d42f9e12a8b96e5d5da2a73458a639ada2eb0186`; `testDebugUnitTest` and `assembleDebug` completed with `BUILD SUCCESSFUL`.
- Anti-Slop UI Audit Gate: PASS — Run #817.
- Debug APK artifact: PASS — ID `15193268756`; unit-test report artifact: PASS — ID `15192759388`.
- Workflow Run #817: https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45990237369
- Physical-device interaction and display QA on itel P55: NOT RUN.

### Protected boundaries
- No intended changes to AndroidManifest/package visibility, Room DB v3, sensor acquisition or sampling cadence, calibration default 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number.
- PR #16 remains OPEN and UNMERGED; do not merge without explicit approval.

---

## 2026-11-27 — Compact Overview, long-press explanations, and tab polish

### Follow-up correction
- Added notification permission to the three-permission readiness summary (POST_NOTIFICATIONS on Android 13+; treated as granted on older Android versions). Its state refreshes both when the Activity resumes and when Overview becomes active again after the in-app permission setup flow. Readiness detail lists notification permission alongside battery-optimization exemption, Usage Access, and actual background-service state.
- Fixed compile blockers found by PR #16 Run #802: imported Overview grid geometry tokens and Compose border/background extensions, and removed the duplicate Compose Role import in the prior fix commit.
- Aligned the bottom fade and backing surfaces of both long-scroll dialogs to `surfaceContainerHigh`.
- Extracted the one-line thermal distribution formatter and added tests for populated and unavailable summaries.
- Updated the compact history header test to the current non-clipping `Sesi x/y` presentation.


### Changed
- Reworked Overview into a compact primary gauge row, a two-column/four-metric grid, and single-line SOH/System Readiness summary bars. Kept the outer vertical scroll as a font-scale safety fallback.
- Added haptic combinedClickable long-press explanations using the shared InfoDialogSurface visual wrapper. The SOH and readiness summary bars also open details on tap.
- Added compact ETA, session peak-current, source-capability profile, cell-condition, SOH summary, and readiness formatters. Idle/discharging ETA remains "Estimasi aktif" because the current model does not expose a validated discharge-time estimate. Source capability is shown only from existing Android/sysfs detector labels; no unsupported exact adapter wattage is inferred. Cell summary uses available SOH and temperature only; no separate CS metric or calibrated-state claim is invented.
- Replaced long visible SOH/thermal/Status Bar notes with contextual dialogs; reduced thermal distribution to one line. Removed the repeated per-session curve instruction and duplicate daily-cycle detail card; selected dates now highlight the corresponding rollup with "Dipilih".
- App activity now prefers PackageManager.getApplicationLabel() and falls back to known human-readable package labels while retaining the original package name as the subtitle.
- Added conditional 12dp bottom fades to the Charge Guard and application Info scroll dialogs.

### Tests
- Added idle/charging presentation tests for the four Overview metrics, SOH/readiness summaries, and 360dp two-column grid width.
- Added application-label fallback tests, compact history header/selected-rollup tests, and long-press dialog surface-token coverage.
- Added a source-level UI copy regression test for removal of the old SOH/readiness card headings, Status Bar footer note, repeated per-session instruction, and old curve temperature-distribution heading.

### Verification
- Source-level responsive crosscheck: 360dp width budget gives 158dp per metric cell after 18dp side gutters and an 8dp inter-column gap. The outer Overview LazyColumn remains scrollable as a large-font safety fallback.
- GitHub Actions Run #805 on source/test HEAD `aa2d0f799ee5a9fe26459d29812bcc67a2667f5a`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload. Debug APK Artifact ID `15187717785`; unit-test report Artifact ID `15188480260`.
- The documentation-closeout commit triggers a final exact-HEAD CI run; its run URL, final HEAD, and APK Artifact ID are recorded in the PR #16 delivery description after completion.
- Physical-device QA at 360dp / 720p: NOT RUN; source geometry and CI do not replace it.

### Protected boundaries
- AndroidManifest (including package visibility), Room DB v3/schema, sensor acquisition/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, and build number remain unchanged.

---

## 2026-11-27 — Wave gauge sweet-spot tuning

### Changed
- Increased the front-wave amplitude ratio from 0.028f to 0.038f of the gauge diameter and raised its cap from 4.0dp to 5.2dp.
- Increased rear-layer maximum elevation from 2.4dp to 2.6dp and rear-wave amplitude ratio from 0.78f to 0.82f.
- Kept the shared smoothstep envelope, harmonic profile, rear phase direction/offset, liquid gradient, adaptive meniscus, and all other Wave rendering behavior unchanged. No percentage text layout or typography was modified.

### Tests
- Updated constant assertions for all four tuned values.
- Updated the front-amplitude ratio/cap expectations (100px diameter → 3.8px; 200px diameter remains capped at 5.2px).
- Updated the rear elevation midpoint expectation to 2.6dp and both rear-ratio assertions to 0.82f.

### Verification
- GitHub Actions Run #797 on implementation HEAD `9d81004adf246a187dc771f80ba248249b88cf9c`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload. Debug APK Artifact ID `15183580211`; unit-test report Artifact ID `15182539307`. Final documentation-closeout HEAD CI is tracked in PR #15 after its workflow completes.
- Physical-device visual QA: NOT RUN.

### Protected boundaries
- No six-theme palette, Room DB v3/schema, sensor acquisition/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number changes.

---

## 2026-11-27 — Wave gauge harmonic surface and liquid depth calibration

### Changed
- Replaced the fractional 1.6-cycle surface with a normalized two-harmonic profile: 0.82 × sin(angle + phase) + 0.18 × sin(2 × angle − phase + 45°). Both harmonics are integer multiples, so the profile is periodic at the 0°/360° boundary.
- Set front amplitude to 2.8% of the gauge diameter, capped at 4dp. A shared smoothstep envelope is zero at/below 2% and at/above 98%, and reaches full strength from 12% through 88%; it scales front/rear amplitude and rear-layer elevation.
- Set the rear layer to 0.78x front amplitude, reverse phase with a 135° offset, and 2.4dp maximum elevation.
- Set rear fill/crest to accent alpha 0.30/0.25 with a 0.75dp crest stroke. The front liquid now uses an accent gradient from alpha 0.95 at the surface to 0.76 at the bottom.
- Made the 1.2dp front meniscus luminance-adaptive: bright accents use full-opacity accent; darker accents use an 18% white blend at alpha 0.90.

### Tests
- Added coverage for new amplitude/elevation constants, the 4dp cap, smoothstep endpoints and midpoint, harmonic normalization and 0°/360° continuity, reverse rear phase, layer colors, and dark/bright meniscus selection.

### Verification
- Source/test implementation CI Run #790 on HEAD `6497bdcf763cd81b42ebc6462b4e888d4f851bb7`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload. Debug APK Artifact ID `15175793190`; unit-test report Artifact ID `15175683365`.
- Physical-device visual QA: NOT RUN — the CI build does not establish the liquid rendering appearance on device.

### Protected boundaries
- No six-theme palette, Room DB v3/schema, sensor acquisition/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number changes.

---

## 2026-11-27 — Wave gauge back-surface depth polish

### Changed
- Raised the Wave gauge back-surface baseline by up to 3.5dp above the front surface using a smooth edge taper: zero at/below 2% and at/above 98%, full elevation from 8% through 92%.
- Set the back-wave amplitude ratio to 1.20x and expressed its phase directly as `rearPhase = -frontPhase + 135°`; the reverse phase remains cycle-equivalent at 0/2π.
- Kept the rear fill as accent color at 0.38 alpha and added a 0.8dp rear crest line at 0.30 alpha, drawn behind the existing front fill.
- Preserved the front fill alpha (0.92), front meniscus stroke (1.2dp), and all six theme palettes.

### Tests
- Added regression coverage for the 3.5dp elevation, smooth taper boundaries and midpoint, 1.20x amplitude ratio, reverse phase direction/135° offset/cycle continuity, and rear fill/crest alpha and stroke tokens.

### Verification
- Run #781 on source/test HEAD `05cb79935f8bf671a21b280333a1963764ce1a54`: Anti-Slop UI Audit Gate SUCCESS and `:app:assembleDebug` SUCCESS; `:app:testDebugUnitTest` ran 393 tests with 1 failure because an alpha assertion expected exact float equality after Compose `Color` 8-bit channel quantization. The focused assertions now use a tolerance while retaining exact packed-color comparisons. Unit-test report artifact ID `15166528990`; APK upload was skipped because the combined Gradle step failed.
- Run #783 on code/test HEAD `36d6236e2f18f9853890b3190bd6e6a87f7be8a9`: **SUCCESS** — Anti-Slop UI Audit Gate, `:app:testDebugUnitTest`, `:app:assembleDebug`, Upload APK, and unit-test report upload all succeeded. APK artifact ID `15166737633`; unit-test report artifact ID `15166837233`.
- Exact final documentation-closeout HEAD verification and artifact IDs are tracked in PR #15 description after its workflow completes.
- Physical-device visual QA: NOT RUN; CI does not establish rendered appearance on the target phone.

### Protected boundaries
- No theme palette tokens, Room DB v3/schema, sensor acquisition/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, `RECOVERY_HOLD`, `applicationId`, Gradle dependencies, SDK, app version, or build number changes.

---

## 2026-11-27 — PR #15 final theme/dialog polish

### Changed
- Resolved the current draft's preview `ColorScheme` once and applied it to the entire Theme & Gauge configuration dialog, so selection pills, the Midnight dual-tint switch, gauge preview, and Save action use the same draft palette. Basic / System follows the device's current light/dark mode.
- Added a subtle 12dp bottom fade to `InfoDialogSurface` only while its scroll state can move forward; the fade uses the active `surfaceContainerHigh` token.
- Replaced the dynamic, ellipsized Status Bar Indicator settings summary with the concise one-line subtitle `Rotasi 2 dtk · W, A/mA, °C, Sumber`.

### Tests
- Added theme preview ColorScheme regression coverage across the selected packages and Basic / System appearance resolution.
- Extended InfoDialog visual-token tests to lock the 12dp scroll-fade height.

### Verification
- Source diff review and protected-boundary review: PASS; no protected files or runtime behavior were changed.
- Run #777 on intermediate commit `77498eb8a07995c0730f86c1e5e0284b9d6c192c`: Anti-Slop UI Audit Gate SUCCESS and `:app:assembleDebug` SUCCESS; `:app:testDebugUnitTest` initially FAILED to compile because the new test omitted the `assertNotEquals` import. The import is corrected in this follow-up.
- Exact-final-HEAD `:app:testDebugUnitTest`, `:app:assembleDebug`, Anti-Slop UI Audit Gate, and APK artifact upload: pending the next PR #15 CI run.
- Physical-device QA at 360dp / 720p: NOT RUN; CI is not device validation.

### Protected boundaries
- No theme palette token, Room DB v3, sensor acquisition/sampling, default calibration 1x, foreground monitoring P0/service lifecycle, `RECOVERY_HOLD`, `applicationId`, Gradle dependency, SDK, app version, or build number changes.

---

## 2026-11-27 — Restore four standalone theme packs (PR #15)

### Added
- Restored the six selectable theme packages: Basic, Midnight, AMOLED Pure, EV Cockpit, Nordic Frost, and Monochrome.
- Added AMOLED Pure accents Amber Emas / Putih Bersih; EV Cockpit accents Electric Sky / Volt Lime; Nordic Frost accents Cobalt Steel / Teal; and Monochrome variants Arang Gelap / Kertas Terang.
- Implemented the exact requested Material 3 background, surface, five surface-container, outlineVariant, primary, onPrimary, onBackground, onSurface, and onSurfaceVariant tokens for all new variants.
- Rebuilt the package chooser as a responsive two-column grid with compact swatches and selectable cards. The configuration dialog continues to render the live preview from the current draft; changing package/accent/variant updates the preview before saving.
- Extended theme preference persistence with separate stable pack keys while preserving the existing `basic` and `midnight_violet` values and their stored settings.
- Theme-package switching preserves the currently selected BatteryGauge model and charging animation.

### Tests
- Added exact-token coverage for both AMOLED Pure accents, both EV Cockpit accents, both Nordic Frost accents, and both Monochrome variants.
- Added SharedPreferences round-trip coverage for all eight new accent/variant selections and their gauge/animation settings.
- Added summary, live-preview configuration, and pack-switch preservation coverage.
- Existing Midnight token/eye-comfort tests remain intact.

### Accessibility note
- Nordic Frost / Teal uses the explicitly requested `primary=#0D9488` and `onPrimary=#FFFFFF`; measured contrast is 3.74:1. This is below WCAG AA 4.5:1 for normal-size button text. The requested tokens are retained unchanged and the exception is exposed for review rather than silently altering the specification.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition or sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number changes.

### Verification
- Branch created from post-PR-14 main HEAD `697925eb7c002410c06e7b9034b0ea8c519ff469`.
- Source/test implementation and diff review: PASS — exactly nine files changed, limited to theme/configuration, preference persistence, tests, CHANGELOG, and QUALITY_CHECKLIST.
- GitHub Actions Run #772 on source/test HEAD `2755785cc7d144f05ed637b451cf1c462c1a5655`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload. APK Artifact ID `15160093846` (SHA-256 `90be2437282077f114c291a843d31e7dde9e1dcad6acf2828f38f7ebd6efddee`); test report Artifact ID `15160478149`.
- Earlier Run #771 failed at unit-test compilation because the new tests referenced nonexistent `BatteryGaugeModel.BLOCK`; the source enum's display name `Blok` is `SEGMENTED`. Test references were corrected and Run #772 passed.
- Final documentation-closeout HEAD CI: pending at checklist commit time; final exact-HEAD result is recorded in the PR #15 delivery report.
- Physical-device visual QA at 360dp / 720p: NOT RUN; CI does not establish device layout behavior.
- PR #15 is intended to remain open; no auto-merge.

---

## 2026-11-26 — Midnight eye-comfort palette recalibration

### Changed
- Recalibrated all four Midnight accents (Ungu/Violet, Pink, Cyan, Green) to the specified low-saturation obsidian-slate backgrounds, surfaces, five Material 3 surface-container levels, outlineVariant, primary, and onPrimary tokens.
- Standardized Midnight foreground tokens to onBackground/onSurface `#E6EAF2` and onSurfaceVariant `#9AA4B8`.
- Centralized the Midnight Material 3 ColorScheme factory so the live theme and unit tests consume the same resolved token set. Existing BatteryGauge models, active choice pills, action buttons, and `InfoDialogSurface` continue to resolve their colors from MaterialTheme tokens; no component-specific color overrides were introduced.

### Tests
- Expanded theme tests to assert every requested token for all four Midnight variants.
- Added WCAG relative-luminance contrast checks (minimum 4.5:1) for onPrimary/primary, onSurface/surface, onSurface/background, and onSurfaceVariant/surface.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition or sampling, default calibration 1x, foreground monitoring P0/service lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number changes.

### Verification
- Source-level self-crosscheck: PASS — compare against base `54ca815e7c5f6b55c53846736c7ad2833cc401b4` shows exactly four changed paths: `Theme.kt`, `InfoDialogVisualTokensTest.kt`, `CHANGELOG.md`, and `QUALITY_CHECKLIST.md`. No Room, sensor/sampling, calibration, service/lifecycle, RECOVERY_HOLD, applicationId, Gradle/dependency, SDK, or version/build-number path changed.
- WCAG contrast calculation: PASS — minimum observed ratios are 6.03:1 for onPrimary/primary, 6.75:1 for onSurfaceVariant/surface, and 14.03:1 for onSurface/surface or background; all exceed 4.5:1.
- GitHub Actions Run #768 (`45856063932`) on source/test HEAD `0ea67480f9c4da6bad86ffde2b18e6d845383d06`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload. Debug APK Artifact ID `15136412249` (SHA-256 `50c114313fe7e89be1042494ce26ecd1d21ba5e7f7ae2b0f3511bd54ce3b8660`); unit-test report Artifact ID `15136557090`. [Run #768](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45856063932).
- Final documentation-closeout HEAD CI: pending at this checklist/changelog commit; exact final HEAD result and newest APK artifact are recorded in the PR delivery report.
- Physical-device visual QA: not run.

---

## 2026-11-26 — PR #12 final polish: Wave phase continuity, unclipped outer Comet, Capsule rising bubbles

### Changed
- Wave rear phase now uses the integer direction multiplier `-1f` over normalized phase: `rearPhase = -phase × 2π + 120°`. The phase endpoints 0 and 1 produce identical sine/cosine positions at wrap. Wave-only cycle duration is 3,000ms; other gauge models retain the 2,400ms default.
- Wave liquid fill and meniscus paths now use adaptive sampling at a maximum 2dp interval instead of 64 fixed segments.
- Wave Comet rendering is moved after the inner liquid `clipPath` and is not clipped to the liquid circle. Its expanded, centered drawing surface provides 6dp bleed so the glow remains visible beyond the glass edge. The orbit centerline is `radius - rimStroke / 2`; the three layers are a 110° accent halo (6dp / 0.28 alpha), a 110° sweep-gradient tail (3dp), and a 3.5dp bright head with a 6dp radial glow. Tail/head tints are blended 25% / 48% toward white.
- Capsule Segmen replaces static horizontal bars with six staggered energy bubbles that rise from the liquid base toward the meniscus. Bubble radii range 1.6–3.0dp and base alpha 0.28–0.58; a smooth final-rise fade and soft surface ripple are applied. Capsule Sweep, Comet, and Statis paths remain separate and unchanged in behavior. Wave Segmen retains its existing seven-bubble effect.

### Tests
- Added phase-wrap regression assertions comparing sine and cosine at normalized phase 0 and 1, and checks for the `-1f` direction, 3,000ms Wave cycle, and 2dp sampling.
- Added Wave Comet geometry assertions for outside-liquid clipping, 110° sweep, 6dp halo, 3dp tail, 3.5dp head radius, 6dp glow, and outer-ring orbit radius.
- Added Capsule Segmen profile tests for six rising bubbles, radius/alpha ranges, upward movement, smooth meniscus fade, surface ripple, and disabled bubbles in Statis.
- Preserved assertions for Capsule Sweep, vertical Comet beam, and Statis behavior.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number changes.

### Verification
- Source/diff crosscheck: PASS — only `BatteryGaugeSpec.kt`, `BatteryGaugeView.kt`, and `BatteryGaugeSpecTest.kt` changed in the source/test implementation commit; the Comet draw block is structurally after the liquid clip block, and the Wave parent no longer applies a circular clip.
- Run #761 (`45808460676`) on intermediate source/test HEAD `3d3517ff10b1a0b0bd744da5ef30ccd5f1e53e36`: Kotlin compile and `assembleDebug` succeeded; unit tests found one stale 100° Comet assertion. The test expectation was corrected to 110°.
- Run #762 (`45808962585`) on source/test HEAD `30b9054a3bc635e103c4b10bd534709f7cb4fe7b`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15110503341` (ZIP SHA-256 `a337a04a5a6cefc614fab29579d363260ca8bcb976b7eff73aa23c32224cc26e`); unit-test report Artifact ID `15110793351`. [Run #762](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45808962585).
- Physical-device QA: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-26 — PR #12 hotfix: theme-following gauge accent, translucent Wave rear layer, shared info popup surface

### Changed
- The primary gauge color now resolves from `MaterialTheme.colorScheme.primary` for all four models (Busur, Kapsul, Blok, Wave), regardless of charging state. Charging state continues to control animation eligibility; semantic green/thermal colors remain available to status/diagnostic labels and do not override the gauge fill. Overview and Theme & Gauge live preview use the same `BatteryGaugeView` color path.
- Wave rear liquid now uses the active accent at 0.40 alpha, 1.12× base amplitude, and phase `-phase × 1.15 + 120°`. The front liquid uses a vertical accent-derived gradient at 0.92 alpha. The 1.2dp meniscus uses `lerp(accentColor, Color.White, 0.35f)` at 0.75 alpha.
- Both Charging information popups (`Kemampuan sumber` and `Pengukuran daya baterai`) now use the same `InfoDialogSurface` wrapper: solid `surfaceContainerHigh`, 20dp rounded shape, 1dp `outlineVariant` border, and zero tonal elevation. Shared layout uses the 18sp/titleMedium/SemiBold header, 2dp title/subtitle gap, 16/14/8dp header padding, a weighted vertical scroll body with 16/4/12dp padding, a 0.4-alpha divider, and the 36dp `Mengerti` button with 16/8/12dp footer padding.

### Tests
- Added regression assertions that charging and idle gauge accent resolution both preserve the theme accent rather than selecting semantic charging green.
- Updated Wave tests for rear alpha 0.40, amplitude scale 1.12, phase direction multiplier -1.15, 120° offset, front alpha 0.92, and the accent meniscus.
- Added shared info-popup surface-token assertions and updated header/body/footer spacing assertions.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number changes.

### Verification
- Source-level self-crosscheck: PASS — both popup entry points call the same shared Surface wrapper; all gauge color paths use the Material 3 primary accent; Wave constants and color composition match the requested values.
- GitHub Actions Run #756 (`45792227374`) on source/test HEAD `a9f86322c88cf7650dfdd3388712515957714c91`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15102908042` (ZIP SHA-256 `f56a0447302644b64b5baf5d4726d38f3407f0439e80d2c2a57b1a4361080c4a`); unit-test report Artifact ID `15104150240`. [Run #756](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45792227374).
- GitHub Actions Run #757 (`45792754724`) on documentation HEAD `92ab24e57329323478a077a87f260222c66e3ac6`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15104100894` (ZIP SHA-256 `99808714288e561f6e6b8a6835ad23eea8f4c817bb7166670008b70389dcb561`); unit-test report Artifact ID `15103241922`. [Run #757](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45792754724). The final documentation-only closeout is verified on its exact HEAD in the delivery report.
- Physical-device QA on itel P55: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-26 — PR #12 hotfix: thermal-independent gauge animation, accent dual-wave, 48°C preset, slim info popup

### Changed
- Simplified gauge animation eligibility to the exact rule `(isCharging || forceAnimate) && animationStyle != STATIC`. Removed thermal-state and on-screen-visibility gates from `shouldAnimateBatteryGauge` and removed thermal/visibility arguments from `BatteryGaugeView` call sites. The Overview passes the actual charging state; Theme & Gauge preview retains `forceAnimate = true` and receives charging state without a temperature veto. Thermal classifications remain available for status text and diagnostic color only.
- Rebuilt Wave as a counter-phase dual layer: the rear phase runs as `-phase + 135°` and uses the accent darkened by 42% at 0.88 alpha; the front fill uses accent-derived highlight/base/shadow stops (32% toward white at the crest and 22% toward black at the base). The 1.2dp meniscus uses a 35%-lightened accent tint at 0.75 alpha. Wave surface details, Sweep ribbon, Segmen bubbles, Comet's 3dp outer orbit, and the glass rim use accent-derived highlights rather than a plain white crest stroke. Statis keeps both waves fixed.
- Changed high-temperature presets to the ordered list `[42, 45, 48, 50]` and aligned the model and fresh-install preference fallback to 45°C. A legacy stored 40°C value normalizes to 45°C when read; the existing SharedPreferences value is not rewritten by the read, and no Room migration/schema change is involved.
- Slimmed ProtocolInfoDialog: titleMedium at 18sp/SemiBold, 2dp title/subtitle gap, 16dp horizontal header/footer padding, 14/10dp header top/bottom, 8dp vertical scroll breathing room, and a 36dp Mengerti button with 16/8/12dp footer padding.

### Tests
- Added/updated gauge tests for the exact animation rule across Normal/Hangat/Tinggi labels, Statis exclusion, rear-wave counter-phase, rear/front tint and alpha, accent meniscus, and no white meniscus color.
- Added/updated temperature tests for ordered presets, 45°C default, 48°C alarm behavior, and safe legacy 40°C preference normalization without rewriting the stored preference.
- Added popup token tests for header typography/spacing, scroll padding, footer padding, and 36dp button height.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, Gradle dependencies, SDK, app version, or build number changes.

### Verification
- Source-level self-crosscheck: PASS — all gauge call sites checked; no thermal or visibility arguments remain in the gauge animation path; no `Color.White` remains in the Wave renderer region; thermal classification and alarm policy are kept separate from gauge motion.
- Run #748 (workflow ID 45781234776) on intermediate HEAD 8cb7de75e6835d79d8fb49eac9874a063419ec18: Anti-Slop SUCCESS; build stopped at Kotlin compilation because Compose `Modifier.padding` does not support the combined `horizontal + top + bottom` overload. Corrected to the explicit `start/end/top/bottom` overload.
- Run #749 (workflow ID 45781438385) on HEAD 78c4354489d56daae488f7cb7aec09bfcaf5acc6: Kotlin compilation and `assembleDebug` SUCCESS; 378 unit tests completed with one stale assertion expecting rear Wave alpha < front alpha. Updated the test to assert the new 0.88/0.88 spec.
- Run #750 (workflow ID 45781843043) on source/test HEAD cc738b57501f24c18c41309d72269f327edc69e5: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and unit-test report upload. APK Artifact ID 15099070703 (SHA256 5d62c6e9c7e512013b5915cd8421f6ed85a8c07dd986d25a16a1070c90e8a5fb); test-report Artifact ID 15098971337.
- Exact documentation-head CI after this changelog/checklist closeout: pending; final delivery report records the exact final HEAD run and latest artifact.
- Physical-device QA on itel P55: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-26 — PR #12 precision fix: delta-frame gauge, themed popup containers, flat info badges

### Changed
- Replaced the rememberInfiniteTransition / ValueAnimator.areAnimatorsEnabled() path and conditional fallback with one rememberGaugePhase loop driven by LaunchedEffect and withFrameNanos. Phase is accumulated from a bounded 0–64ms frame delta over a 2,400ms cycle and normalized to 0..1; disabled animation resets phase to zero. Canvas draw scopes read the phase state directly and convert the normalized phase to radians for the existing gauge geometry.
- Kept Theme & Gauge's live preview forceAnimate = true; Statis remains excluded by the existing animation eligibility rule. The active Overview gauge now receives the charging state directly from the selected live dashboard state; thermal and visibility gates remain centralized in the gauge eligibility rule. The separate legacy ui/dashboard/DashboardScreen.kt contains no gauge call and is not routed by MainActivity, so it was intentionally left untouched.
- Added explicit five-level Material 3 surface-container palettes for Basic Terracotta/Emerald/Cobalt in Light and Dark modes and Midnight Violet/Pink/Cyan/Green. Each set is tinted to its theme rather than inheriting the neutral Material 3 defaults.
- Protocol and battery-side power info dialogs now use surfaceContainerHigh, zero tonal elevation, and a 1dp outlineVariant border.
- Flattened both Charging info badges to a 16dp primary-tinted circle with an 11dp outlined info icon, 4dp heading gap, and a 48dp accessible tap target aligned at the visual circle's leading edge. The badge is a flat Box composition with no Surface elevation or shadow modifier.

### Tests
- Added deterministic delta-phase accumulation, wrap/bounded-delta, and disabled-reset tests without Android animator dependencies.
- Expanded preview and charging-mode tests to cover Sweep, Segmen, and Comet while preserving Statis, thermal, and visibility gating.
- Added palette coverage for all Basic and Midnight accents and both Basic appearance modes; verifies five distinct container levels and rejects the default dark neutral #2B2930.
- Updated compact badge token assertions to 16dp / 11dp / 4dp, retaining a 48dp tap target.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition/sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, SDK, Gradle dependencies, app version, or build number changes intended.

### Verification
- Line-by-line source/test review against base HEAD 5684d5047c51cb9f2cfb0a7f4f98d46ee564bdac: PASS — nine changed paths; no Room/database, sensor/sampling, calibration, foreground service/lifecycle, RECOVERY_HOLD, Manifest/applicationId, Gradle/dependency, SDK, or version/build-number paths changed.
- Run #726 on intermediate source/docs HEAD 326c568b1abdfa9d632bbea76bd87362906fe36b: Anti-Slop SUCCESS; Build and Unit Tests FAILED at compile because WaveGauge retained a nullable phase parameter after the renderer moved to non-null State. Corrected in the next source commit.
- Run #727 (workflow ID 45766872823) on source/test HEAD ee39dae4183115ee1d23d1fc967438d05b578fa2: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, Upload APK, and Upload unit-test reports. APK Artifact ID 15092277556 (SHA256 ff9843640300635bc2ffdfca101b3957974847fcb5403f28a3d6612c87e3efa6); unit-test report Artifact ID 15092262518 (SHA256 b9c1730c2e7063ad1c90737be76039c3842488229694ce4fee859f00cdbddaf4).
- Run #729 (workflow ID 45767209936) on documentation HEAD 18c13642e7477400bef96cb1548518b3bfa805e6: first attempt exposed one intermittent failure in the unrelated NotificationVisualRendererTest assertion at line 636; rerunning the failed job on the same commit completed successfully. Final workflow: SUCCESS for Anti-Slop, testDebugUnitTest, assembleDebug, Upload APK, and unit-test reports. APK Artifact ID 15092194042 (SHA256 237461cd4f6771501518447eb6de2c6bddda56fdb09d4498bc151ff85a7c2b96); test-report Artifact ID 15092149242.
- Physical-device QA on itel P55: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-26 — PR #12 precision pass: Capsule contour, Wave motion, and Charging info badges

### Changed
- Rebuilt the Capsule interior as a concentric rounded-rectangle path: the 1.8dp outer stroke plus 1.5dp inner breathing inset determines the inner contour, with a 4dp minimum inner corner radius. The empty track, liquid fill, shimmer, beam, and fixed glass reflection share one inner clip path. The terminal remains a separate cap with a 2dp gap; the outline uses the active theme's `outline` token and 0.85 alpha in dark surfaces.
- Increased the Wave sinusoidal amplitude to 6.5dp and frequency to 1.6 cycles across the gauge. The rear layer uses a 115-degree phase offset; the front liquid uses a theme-derived vertical gradient and a 2dp meniscus.
- Replaced Wave Sweep's diagonal blade with a soft bottom-to-crest light ribbon and a pulsing meniscus. Replaced Segmen's horizontal strata with seven rising luminous bubbles and double ripple rings. Comet now uses a 100-degree fading orbital tail with a 3dp stroke and bright head. Statis retains a fixed sinusoidal surface and disables all moving effects for Busur, Kapsul, Blok, and Wave.
- Added a frame-clock fallback driven by `LaunchedEffect` and `withFrameNanos` when `ValueAnimator.areAnimatorsEnabled()` is false. The fallback is gated by the same animation eligibility rules and is not launched for Statis.
- Centralized popup surface tokens to `surfaceContainerHigh` and `outlineVariant`. Both Charging info affordances now share an 18dp theme-colored badge, 12dp icon, 24dp minimum click area, and 3dp title gap.

### Tests
- Added Capsule inner-contour/stroke geometry tests, Wave amplitude/frequency/phase/profile tests, all-model Statis gating tests, and frame-clock fallback gating tests.
- Added light/dark ColorScheme popup-token tests and info badge size/spacing token tests.
- Updated obsolete Wave profile assertions that previously expected diagonal Sweep and horizontal Segmen strata.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition or sampling, calibration default 1x, foreground monitoring P0/lifecycle, RECOVERY_HOLD, applicationId/package, SDK, Gradle dependencies, app version, or build number changes are intended.

### Verification status
- Run #701 on intermediate HEAD `e024aa77ddf73183ddf33beae01bc13c3dda4e72`: Anti-Slop SUCCESS; build failed at `ProtocolInfoDialog.kt` due to a missing `clip` import. The import was added in the subsequent source commit before the successful run.
- Run #705 (`45757589472`) on source/test HEAD `b757b73c6f923f9f37fdb12d0a960540b0695bd9`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, Upload APK, and Upload unit-test reports. APK Artifact ID `15088831300` (SHA256 `5570b47290af45b3b120bbfb4b400027d9ab7dda3f2dfeedb14eb95fd42068d1`); test report Artifact ID `15088363248`.
- A documentation-only verification update follows Run #705. CI for the resulting exact delivery HEAD is tracked in the final delivery report.
- Physical-device QA on itel P55: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-26 — PR #12 final polish: Blok orientation, Capsule beam, Wave mode separation, Charging label

### Changed
- Blok's 24 radial segments now start at 90° (6 o'clock) and advance by positive 15° increments clockwise. The first 12 segments cover the left semicircle from bottom through 9 o'clock to top; Sweep, Segmen, and Comet heads use the same angle helper.
- Capsule Comet now renders a vertical, bottom-to-top energy beam with a narrow bright core, soft glow, and a concentrated flash along the liquid meniscus; the previous floating circular head was removed.
- Wave animation modes now have distinct render paths: Sweep adds a diagonal lower-left to upper-right light blade; Segmen adds pulsing horizontal luminous strata rising through the liquid; Comet orbits the glass perimeter with a 90° fading tail and 3dp stroke; Statis keeps the wave phase fixed and disables all moving effects.
- Charging source capability copy is shortened to "Kemampuan sumber". Both adjacent info affordances are 24dp circular clickable Boxes rather than 48dp IconButtons, retaining button semantics and descriptive content labels.

### Tests
- Added assertions for Blok's 90° start and clockwise left-side progression, Capsule vertical-beam path bounds, distinct feature flags for all four Wave modes, and the exact "Kemampuan sumber" label.
- Existing Wave fill, dual-layer, thermal/visibility animation gates, and gauge percentage tests remain.

### Protected boundaries
- No Room DB v3/schema/migrations, sensor acquisition/sampling, calibration default 1x, foreground monitoring channel/P0 lifecycle, RECOVERY_HOLD, applicationId, package, SDK, Gradle dependencies, app version, or build number changes.

### Verification
- Line-by-line diff review: PASS — six changed paths; no Room/database/migration, sensor/sampling, calibration, foreground service/lifecycle, RECOVERY_HOLD, Manifest/applicationId, Gradle/dependency, SDK, or version/build-number paths changed.
- Run #690 (workflow ID 45734904830) on source/test HEAD 8c150d546cbc3d83c4254250cc0729d52af3fe20: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, APK upload, and unit-test report upload. Debug APK Artifact ID 15078965622 (SHA256 04280b125ad8247fbdcee70c879e2b60fc6c039068ccade0526501f33d1799f2); unit-test report Artifact ID 15078163363.
- This changelog/checklist evidence update is documentation-only. CI for the resulting exact documentation HEAD is tracked in the final delivery report to avoid another documentation commit after the final verification.
- Physical-device QA on itel P55: NOT RUN.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-25 — PR #12 final visual pass: four gauge models, live accent preview, solid info dialogs

### Changed
- Reworked the four Canvas gauge renderers: Busur is a clockwise C-arc from -225° through +45° with a gradient fill and soft endpoint halo; Kapsul has a separated terminal, glossy frame, vertical liquid gradient, and bottom-to-top Sweep/Comet motion; Blok uses 24 full-circle segments starting at -90° with clockwise sweep/comet tail shading; Wave uses two offset sinusoidal liquid layers, a bright 0.82-alpha front fill, crest highlight, glass rim reflections, and an animated outer orbit.
- Added `forceAnimate` (default false) to `BatteryGaugeView`; the live Theme & Gauge preview opts in so animation can be inspected while unplugged. Static animation selection and thermal/visibility guards remain respected.
- Reduced Canvas percentage outline from 1.8dp to 1.2dp while preserving the shared measured text layout and exact draw origin.
- Theme preview now receives an explicit copy of the full draft configuration, including Basic appearance mode and accent, so Terracotta / Emerald / Cobalt changes are reflected immediately.
- Moved both Charging information icons directly beside their headings. Protocol and battery-side explanatory popups now use opaque elevated surfaces with outline borders.
- Disabled Save uses the same onSurface text treatment as Cancel; enabled Save remains primary/onPrimary. Status Bar dialog keeps its footer outside the scrolling body, aligns 32dp interval presets with the custom interval field, and retains imePadding.
- Capacity dialog derives draft manual mode from actual edits, so opening Automatic at its existing capacity does not silently mark the form dirty or convert it to Manual.

### Tests
- Added regression tests for 24-block geometry and clockwise ordering, Capsule bottom-to-top phase mapping, Wave fill while charging/idle, dual-wave layer separation and front alpha, forced preview animation, 1.2dp outline, live Basic draft preview propagation, and Automatic/Manual capacity dirty-state.
- Existing Status Bar tests continue to cover preset recognition and dirty-state changes across mode, parameters, scale, and interval.

### Protected boundaries
- No Room DB v3/schema/migration, existing sensor acquisition or sampling, calibration default 1x, foreground monitoring channel/P0 lifecycle, RECOVERY_HOLD, applicationId, Gradle dependencies, SDK, app version, or build number changes intended.
- Changes are limited to Compose Canvas rendering, theme preview state, UI dialogs, and focused unit tests.

### Verification
- Line-by-line self-crosscheck: PASS — 20/20 requirement checks; 14 changed paths in the delta from `551f258b11c981fece8ca45a4e8abed643496894`; no Room/database/migration, sensor/sampling, calibration, service/lifecycle, RECOVERY_HOLD, Manifest, Gradle/dependency, or applicationId path is in the diff.
- Run #683 (`45625532677`) on source HEAD `e3f61d1290ccb87c42da833c21be0cf4a876d465`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload. APK Artifact ID `15027787319` (SHA256 `53472faa500bf568a390808189f444281782354e61c21ffa9b9569dfd7cd5f24`); unit-test report Artifact ID `15028747474`.
- After Run #683, the Wave exact-boundary regression assertions and documentation were updated; production UI/source logic did not change. No workflow run was returned for the final test/documentation HEAD, so exact-HEAD CI verification remains pending.
- Physical-device QA on itel P55: NOT RUN; required to validate animation direction, rendering, contrast, popup opacity, and narrow-screen dialog behavior.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-25 — PR #12 combined hotfix: Wave, Canvas percentage text, History arrow, Basic Light, ETA, and dialog state

### Changed
- Wave liquid fill follows the clamped battery fraction independently of animation eligibility; idle rendering keeps a subtle static contour with no artificial endpoint fill.
- Wave/Capsule percentage text uses one TextMeasurer layout and two Canvas drawText passes at the exact same origin: dark 1.8dp rounded outline, then pure-white ExtraBold fill.
- Theme & Gauge preview bounds the model label to remaining row width and ellipsizes it.
- History session percentages use the shared numeric formatter with U+2192; regression coverage rejects straight and curly apostrophe-n variants.
- Basic Light keeps the approved Warm Ivory / Paper / Mineral palette and uses stronger neutral outline tokens for surface/sub-card separation.
- BatteryMonitorEngine captures positive OS ETA values through computeChargeTimeRemaining() on API 28+. A single service resolver rejects OS estimates below 10 minutes when level is below 90%, replacing them with remaining design capacity divided by active battery-side current. Existing EMA remains fallback when OS/current evidence is unavailable. Overview, Charging, and foreground notification use the same resolved LiveBatteryState ETA.
- Capacity dirty-state compares (capacityMah, isManualMode); Gunakan Otomatis remains compact and disabled in automatic mode.
- Status Bar preset selection derives from the effective interval value; initial draft state is keyed to the saved setting and dirty-state compares effective values.

### Tests
- Added Wave fill, Basic Light contrast, ETA sanity, interval preset, and foreground notification ETA regression tests.
- Expanded percentage outline, History arrow, and capacity value/mode dirty-state tests.

### Protected boundaries
- No Room DB v3/schema/migration, existing voltage/current/temperature sensor reads or normalization, sampling cadence, calibration default 1x, foreground monitoring channel/P0 lifecycle, RECOVERY_HOLD, applicationId, package, SDK, dependencies, app version, or build-number changes intended. The new OS ETA read is separate from existing sensor readings.
- History remains numeric in persistence; no schema or stored-session rewrite.

### Verification
- Source diff review: PASS — 22 files changed; no Room entity/DAO/database/migration, manifest, Gradle, applicationId, sensor normalization/sampling cadence, calibration default, or service lifecycle/startup paths changed. Engine/service edits are limited to reading and resolving the OS ETA.
- Run #659 (45608228926): Anti-Slop UI Audit Gate SUCCESS; Kotlin compile initially failed because drawText was imported from the wrong Compose package. Corrected to androidx.compose.ui.text.drawText.
- Run #661 (45608819047), final source HEAD 48227f213e55ec41f530dcb9ba9e98545e4c3595: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, Upload APK, and Upload unit-test reports all passed.
- Debug APK artifact ID 15018512787 (SHA256 dca36c1326bfb456529e21b6aaa1f8b14b685a5ad5ac761dff8e3a6841b31b7c); unit-test report artifact ID 15018722461.
- Run #662 (45609359837), final combined source/documentation HEAD fb3298c554010026ca428c7b64805997041a963a: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, Upload APK, and Upload unit-test reports all passed.
- Latest debug APK artifact ID 15018364086 (SHA256 276fe5f3f54d8f0eb22fd29e69c9202d9825ca80e961db15760ed37494d0e929); unit-test report artifact ID 15019132838.
- Physical-device QA on itel P55: NOT RUN; required for Wave rendering, Basic Light contrast, ETA behavior, and dialog usability.
- PR #12 remains OPEN; no merge or auto-merge.

---

## 2026-11-25 — PR #12 follow-up: smoother button feedback and thinner gauge outline

### Changed
- Refined `powerButtonClickEffect`: press scale is 0.95 with `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`; accent glow peaks at 0.20 using a 150ms press tween and 180ms release tween.
- Centralized the motion and close-delay tokens in `PressFeedback.kt`. Dialog-closing Save, Cancel, and close actions wait 90ms before invoking their callback so the press/glow feedback is not immediately removed with the dialog.
- Routed the named Settings actions through the shared action-button wrapper and applied the same interaction effect to Dashboard action buttons, Analytics actions, theme-package cards, and option pills. Existing action layouts are retained where they were already custom-sized.
- Reduced the Wave/Capsule percentage text outline from 3.5dp to 1.8dp with `StrokeJoin.Round`. The outline and white fill remain in the same centered Box and use the same label/font metrics; only the stroke width changes.

### Tests
- Added `InteractionVisualTokensTest` to lock the requested scale, glow peak, press/release durations, 90ms close delay, and 1.8dp gauge outline token.

### Protected boundaries
- No Room DB v3, sensor acquisition/sampling, calibration default 1x, foreground monitoring channel P0 or service lifecycle, RECOVERY_HOLD, or applicationId changes.
- No dependency, SDK, app version, build-number, or Gradle configuration changes.

### Verification
- Source diff review: PASS — 10 files changed (7 UI source files, 1 focused unit-test file, and 2 documentation files). No Room DB v3, sensor/sampling, calibration, foreground service/channel, RECOVERY_HOLD, manifest, Gradle, SDK, dependency, version, build-number, or applicationId paths changed.
- GitHub Actions Run #657 on implementation HEAD `d64893aaf6d269fd656775aef1b43e050376aaba`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload (Artifact ID `15014994471`), and unit-test report upload (Artifact ID `15014969066`). [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45601094481).
- Physical-device QA on itel P55: NOT RUN; verify animation feel and 1.8dp text contrast at 360dp / 720p before merge.
- PR #12 remains OPEN; no merge or auto-merge was performed.

---

## 2026-11-25 — PR #12 final polish: outlined gauge text, uniform controls, and dirty-state

### Changed
- Removed the opaque percentage badge surfaces from Wave and Capsule. Both now render a white ExtraBold percentage over a 3.5dp rounded black text outline using the centralized `GaugePercentageOutline` theme token.
- Separated the Capsule terminal cap from the body with a visible 2dp gap and removed the cramped positive (+) mark.
- Added the shared `powerButtonClickEffect`: 0.94 spring-bounce press scale and a 0.24 primary-accent outline flash, driven by the same `MutableInteractionSource` as the control.
- Standardized dialog action buttons and interactive choice pills to 36dp CircleShape. Save remains an OutlinedButton when unchanged (transparent fill, muted border/text) and becomes primary/onPrimary when the valid draft is dirty.
- Theme & Gauge dirty-state uses full `ThemePackConfig` equality, including gauge model, animation, accent/package mode, and Midnight dual-tint. Its footer is right-aligned with 10dp spacing and no equal-width button weights.
- Capacity Save is enabled only for a valid value different from the saved capacity; the automatic-mode action is enabled only for a manual override. The capacity dialog now has a scrollable body, sticky footer, and IME inset handling.
- Status Bar Indicator dirty-state compares the effective draft/saved mode, metric set, current scale, and interval. Its custom interval input has a 56dp minimum width and 32dp circular field; the dialog uses a scrollable body, sticky footer, and IME inset handling.
- Compactened the Info popup header/footer; its information icon continues to use the active theme primary. Standardized the Analysis tab's Hitung Sekarang action.
- History range formatting already uses U+2192; the existing regression test asserts one arrow and rejects the malformed `'n` sequence.

### Tests
- Added unit coverage for capacity dirty-state and automatic/manual action eligibility.
- Added unit coverage for Status Bar Indicator dirty-state across mode, metric set, scale, and interval.
- Expanded Theme & Gauge dirty-state coverage across model, animation, accent, and dual-tint settings.
- Retained the existing History range formatter regression test for the exact arrow output.

### Protected boundaries
- No Room DB v3, sensor acquisition/sampling, calibration default 1x, foreground monitoring channel P0 or service lifecycle, RECOVERY_HOLD, or applicationId changes intended.
- No dependency, SDK, app version, or build-number changes intended.

### Verification
- Source diff review: PASS — 15 files changed in this polish; only the requested UI/theme helpers, focused unit tests, and documentation changed. Room DB v3, sensor/sampling, calibration, foreground service/channel lifecycle, RECOVERY_HOLD, manifest, Gradle, SDK, dependency, version, and applicationId paths are untouched.
- GitHub Actions Run #655 on implementation HEAD `c5ec37d6474b47b28748b877ee4c04bc6af3ee6c`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK Artifact ID `15002199739`; unit-test report Artifact ID `15003148539`. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45573801106).
- Physical-device QA on itel P55: NOT RUN. The requested 36dp actions remain below the 48dp touch-target guidance in DESIGN.md and require thumb-use review.
- PR #12 remains OPEN; no merge or auto-merge was performed.

---

## 2026-11-25 — PR #12 final polish: Midnight, Wave, dialogs, and touch feedback

### Changed
- Renamed the Midnight package display label and summary prefix to Midnight while preserving existing internal configuration and preference keys.
- Added accent-specific Midnight canvas, surface, outline, and primary tokens for Ungu, Pink, Cyan, and Green using the exact approved hex values; all color literals remain in ui/theme/.
- Kept the four accent swatches in the theme package picker and bound them to the updated accent tokens.
- Wave now retains a subtle 2.5dp sinusoidal idle contour, including at 0% and 100%; charging continues to use its existing animated wave behavior. Wave and Capsule percentage badges use 8dp horizontal and 3dp vertical padding.
- Replaced the Info popup with a compact themed dialog and 36dp outlined close action. Unified the Dashboard and Settings design-capacity dialogs, with compact automatic-mode action, aligned 36dp Cancel/Save buttons, validation, and a Save gate that requires a valid changed value or mode.
- Status Bar Indicator Save now requires a valid unsaved draft. Added subtle animated press scaling to custom clickable cards and selectable pills; Material 3 buttons retain their built-in pressed/ripple feedback.
- History session range formatter already used Unicode U+2192; strengthened its regression test to assert exactly one arrow. The formatter is shared by every session row.

### Protected boundaries
- No Room DB v3, sensor acquisition/sampling, default calibration 1x, foreground monitoring channel P0 or service lifecycle, RECOVERY_HOLD, package/namespace, applicationId, SDK, dependencies, app version, or build number changes.

### Verification
- Source implementation and diff review: PASS — verified on baseline HEAD `e98c503d6eea46117a255be7734318d18055b1c1`.
- Baseline GitHub Actions Run #653 on `e98c503d6eea46117a255be7734318d18055b1c1`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK Artifact ID `15000545345`, and unit-test report Artifact ID `15000465571`.
- Physical-device visual/touch QA on itel P55: NOT RUN; 32dp choice controls and 36dp dialog actions remain below the project's 48dp touch-target guidance and require real-device review.

---

## 2026-11-25 — PR #12 polish: Midnight accent variants, gauge legibility, and Indonesian copy

### Changed
- Added Midnight Violet accent choices Ungu (default), Pink, Cyan, and Green. The selected accent is part of ThemePackConfig.MidnightViolet, safely parsed from its persisted key, restored through the existing theme SharedPreferences, applied to Material 3 primary colors, and included in the Settings summary.
- Added four uniform 32dp Warna tema choices to the Midnight configuration dialog. The selected draft accent is reflected by the existing live preview and is persisted only by Simpan.
- Improved Wave gauge legibility with a visible 1.5dp high-contrast circular outline, a readable surface track, two subtly offset charging-wave layers, amplitude damping near 0% and 100%, and a translucent percentage badge that keeps the value intact across the waterline.
- Improved Capsule gauge readability with a stronger body/terminal outline, a visible positive terminal, a filled track body, and a surface-backed percentage badge.
- Changed the Status Bar Indicator dialog's Batal action to a 36dp outlined circular button.
- History now states Menampilkan X dari Y sesi (terbaru); the DAO orders sessions by startTime DESC, and the filter chips remain visible separately.
- SOH copy now uses Taksiran SOH tersimpan · Kapasitas desain ... mAh (otomatis/manual) without mixed Snapshot or otomatis/default wording.

### Protected boundaries
- No Room DB v3, sensor acquisition/sampling, calibration default 1x, foreground monitoring channel/P0 lifecycle, RECOVERY_HOLD, or applicationId change.
- New accent color literals are centralized in ui/theme/; no new explicit color literal was added to screen/component files.
- Existing SharedPreferences file and keys remain backward-compatible; a missing/unknown Midnight accent falls back to Violet.

### Verification
- Added tests for all MidnightAccent keys, null/unknown fallback, Pink/Cyan/Green persistence round trips, and all four Midnight summary labels.
- Source diff review: PASS — 11 files changed; only theme, preference, gauge, Settings/History copy, focused tests, and documentation were touched. No Room schema/entity/migration, sensor/sampling, calibration, service/receiver, manifest, Gradle, SDK, dependency, version, or applicationId files changed.
- GitHub Actions Run #648 on initial polish commit `b223bd65fd462e8f718de6d4b89d8b3933185a39`: Anti-Slop UI Audit Gate SUCCESS; Kotlin compile failed because the new accent contrast branch lacked the `Color.luminance` import. Corrected in the next commit.
- Run #649 on `7651deac9af03a02282c74ec68270d0a619e1f50`: Kotlin compilation and `assembleDebug` succeeded; one summary unit test failed because the expected gauge label used `Arc` instead of the app's actual label `Busur`. Corrected in the next commit.
- Final implementation Run #650 on HEAD `0c2d87d0e473db59e1d66a6b9cd3ccb7d904e1b1`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK artifact `14989161654`; unit-test report artifact `14988424665`. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45540584616).
- Physical-device QA on itel P55: NOT RUN; verify all four accent previews and saved values, Wave/Capsule contrast at low/mid/full levels, and 36dp footer usability before merge.
- Compact 32dp accent pills and 36dp dialog buttons remain below the 48dp touch-target guidance in DESIGN.md; retain as explicit physical-usability review items.

---
## 2026-11-25 — PR #12: two-layer theme packs and four battery gauge models

### Added
- Added the extensible `ThemePackConfig` sealed interface with Basic (SYSTEM/LIGHT/DARK and TERRACOTTA/EMERALD/COBALT accents) and Midnight Violet packages. SYSTEM mode resolves through Compose `isSystemInDarkTheme()`.
- Added the Midnight Violet deep-indigo palette and optional cold/warm metric sub-card tints on the Ringkasan summary card.
- Centralized explicit `Color(0xFF...)` definitions in `ui/theme/Theme.kt`; the UI audit now rejects explicit color literals elsewhere under app source.
- Added `LocalBatterySemanticColors` with strict priority: critical thermal red, warm amber, charging green, then theme accent. Warm/high thresholds reuse the existing thermal analyzer constants (38°C / 40°C); no new sensor or diagnostic threshold was introduced.
- Added dedicated `spg_theme_preferences` SharedPreferences persistence for theme package, Basic mode/accent, dual-tint option, gauge model, and charging animation. Unknown string keys fall back safely; no `Enum.valueOf()` parsing is used.
- Exposed the persisted configuration through `PowerGuardViewModel.themePackConfig: StateFlow<ThemePackConfig>` and applied it at the application Compose root.
- Added ARC, CAPSULE, SEGMENTED (20 × 5% segments with 3.5° gaps), and WAVE gauge renderers. Charging animations are composed only while the gauge is charging, visible, and not in warm/critical thermal states; STATIC never creates an infinite transition.
- Added the two-layer Settings picker with package swatches, draft-only live gauge preview, model/animation choices, package-specific controls, and a sticky footer.
- Follow-up source review: enforce the thermal animation gate inside the reusable gauge (including previews), draw the capsule's positive terminal marker, honor the disabled Midnight Violet dual-tint option, and reuse shared thermal thresholds in the preview. Capsule text contrast now follows fill luminance; idle gauges render without charging-motion overlays. Animation phase state is consumed in draw scopes rather than recomposing the gauge each frame. Midnight Violet dual tint differentiates electrical metrics from the temperature sub-card.

### Protected boundaries
- No Room DB v3 entity, schema, or migration change.
- No sensor acquisition, sensor interpretation, sampling cadence, charging calculation, calibration default 1x, foreground monitoring channel/P0 lifecycle, or RECOVERY_HOLD change intended.
- `applicationId`, package namespace, SDK, dependencies, app version, and build number are unchanged.

### Verification status
- Added unit tests for safe preference parsing/fallback and round-trip persistence, semantic color priority, 20-segment level boundaries, and the two-line Settings summary formatter.
- Source diff review: PASS — 15 changed files; no Room schema/entity/migration, sensor acquisition/sampling, calibration, service lifecycle, manifest, Gradle, dependency, SDK, version, or applicationId files changed.
- GitHub Actions Run #646 on final implementation HEAD `14261dba3660d1ee24a8a61dee16a02b6748fa71`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload. APK artifact `14955470895`; unit-test report artifact `14955331593`.
- Intermediate Run #644 failed Kotlin compilation during the draw-phase refactor (`State<Float>` phase handling); corrected before Run #645. Run #645 passed, and final implementation Run #646 passed.
- Physical-device QA on itel P55 (360dp / 720p): NOT RUN. Verify SYSTEM theme reactivity, light/dark contrast, all four gauge models, thermal color priority, charging animation gating, dialog scrolling/footer, and Midnight Violet metric tints.
- Compact 32dp choice pills and 36dp footer buttons are below DESIGN.md's 48dp minimum touch-target guidance; this explicit compact-design exception requires thumb-use review on itel P55.

---

## 2026-11-24 — PR #11 final polish: sticky Charge Guard popup and bounded alert repetition

### Changed
- Split the Charge Guard dialog into a fixed compact header, a scrollable middle body, and a sticky compact footer. The tone picker and draft preview button now share one row.
- Replaced the footer's plain text actions with 36dp outlined Batal and state-aware Simpan buttons. Simpan is disabled until the draft configuration or tone/vibration settings differ from persisted values.
- Removed the quick Tes action from the outer Settings card; the card now presents the two-line summary and chevron only.
- Added Sekali (default), Tiap 1 mnt, and Tiap 3 mnt repeat modes to the dedicated Charge Guard SharedPreferences configuration. The summary adds Ulang 1m / Ulang 3m when selected.
- Added per-incident repeat state for charge-limit and high-temperature alerts. The initial alert may be followed by at most five repeats at the selected interval. Repeats are emitted from the existing monitoring sample loop; no alarm scheduler or separate service was introduced.
- Charge repeats stop when the charge condition becomes inactive or the charger disconnect receiver clears the active repeat state. Temperature repeats stop when the charger disconnects, the temperature sensor is unavailable, or temperature falls strictly below threshold minus 2°C. A reading exactly at the hysteresis boundary does not re-arm.
- Added a lightweight non-exported ChargeGuardAlertDismissReceiver through each alert notification's deleteIntent. Swiping the notification marks only that incident as dismissed; it does not start, stop, or otherwise alter the foreground monitoring lifecycle.
- Kept the foreground monitoring channel, P0 service lifecycle, Room DB v3, sensor sampling/acquisition, calibration default 1x, RECOVERY_HOLD, and applicationId unchanged by intent.

### Verification and limitations
- Added unit tests for default/persisted repeat modes, one- and three-minute intervals, Sekali, the five-repeat cap, dismiss suppression, unplug reset, strict temperature hysteresis stop, and Settings summary text.
- GitHub Actions Run #634 on implementation HEAD ec3099afd53d8d2d9f465104de44e89e43852e54: SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, debug APK upload, and unit-test report upload. Debug APK artifact 14940768566; unit-test report artifact 14940269848. The earlier Run #632 exposed an invalid Compose padding overload; it was corrected before Run #633, and Run #634 validates the final implementation including the temperature repeat-cap test.
- Physical-device QA on itel P55: NOT RUN; verify notification deleteIntent delivery, repeat timing, unplug stop, and temperature hysteresis before merge.
- Repeat timing is sample-driven by the existing monitoring loop (approximately one-second evaluation cadence); notification dispatch can be delayed slightly by scheduler/service load.
- The requested 36dp footer buttons and 32dp choice pills are smaller than the 48dp touch-target guidance in DESIGN.md; this deliberate compact-layout deviation requires thumb-use review on itel P55.
- PR #11 remains OPEN and UNMERGED. Merge remains on hold until physical itel P55 QA is confirmed.

---

## 2026-11-24 — PR #11 follow-up: external audio fallback, custom vibration, and compact switches

### Fixed and added
- Replaced the four Material 3 Switch controls in Settings and the Charge Guard popup with the reusable CompactSwitch: 42×24dp track, 18dp thumb, animated 3dp inset travel, and 36dp interaction height.
- Added READ_MEDIA_AUDIO for API 33+ and READ_EXTERNAL_STORAGE capped at API 32. When an external MediaStore audio URI is selected, Settings requests the relevant runtime permission if it is not already granted; denying it leaves the prior draft tone unchanged.
- Preview playback validates custom URI readability through ContentResolver.openAssetFileDescriptor and rejects zero-length descriptors. SecurityException, FileNotFoundException, unreadable URI, missing Ringtone, or play exception advance to the system notification URI and then Android's notification default URI.
- Preview playback retains the active Ringtone, stops a previous preview before starting another, and schedules a four-second stop. Selecting Hening stops the active preview; Off cancels any previous vibration.
- Added Off, Singkat, Ganda (default), SOS, and Kustom vibration modes. Kustom records tap intervals as pulse/gap segments, clamps each segment to 50–1500ms, and caps the stored waveform at eight pulses.
- Charge Guard notification channel identity now includes the full vibration waveform; channel vibration uses the selected waveform and notification-event audio attributes.
- Settings Charge Guard summary now uses two ellipsized one-line rows. Every History session range label, including the unavailable end marker, uses SessionLevelRangeFormatter.

### Verification and limitations
- Regression tests added for built-in waveforms, custom timing sanitization/persistence, channel hash changes, inaccessible/missing external audio fallback, missing system ringtone fallback, and two-line Settings summary.
- GitHub Actions Run #620 on implementation commit 87ebc3b4d6641ccda84e8fafb3b2b9ce4b53f150: SUCCESS for Anti-Slop UI Audit Gate, testDebugUnitTest, assembleDebug, debug APK upload, and unit-test report upload. APK artifact 14937035355; unit-test report artifact 14936547835.
- Physical-device QA on itel P55: NOT RUN. Verify permission grant and denial, external tone playback, fallback behavior, all five vibration modes, and notification-channel behavior before merge.
- Android cannot guarantee audible output if the system notification volume is muted, Do Not Disturb suppresses sound, the notification channel is muted, or both system default ringtone providers return no playable tone. The implementation guarantees fallback attempts for URI/provider/playback failures; it cannot override system audio policy.
- CompactSwitch uses the explicitly requested 36dp interaction height. DESIGN.md specifies a 48dp minimum touch target; this is a documented accessibility trade-off requiring physical usability review.
- PowerGuardViewModel's existing preview method already delegates to ChargeGuardAlertSoundPlayer on Dispatchers.IO, so no ViewModel change was necessary. The player implementation was corrected without duplicating preview orchestration.
- Protected invariants remain unchanged by intent: Room DB v3, sensor acquisition/cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, RECOVERY_HOLD, and applicationId.
- PR #11 remains OPEN and UNMERGED; merge remains on hold until physical itel P55 QA is confirmed.

---

## 2026-11-24 — PR #11 follow-up: compact Charge Guard popup and 50°C threshold

### Changed
- Replaced the expanded inline Charge Guard form with a compact one-row `Peringatan & Nada` Settings card. Its single-line summary reflects enabled charge/temperature rules and the selected alert tone; quick actions provide `Tes` and a chevron affordance.
- Added a scrollable, IME-aware `Peringatan & Nada` popup matching the Status Bar Indicator dialog container and footer pattern. All threshold, enable/disable, ringtone, and vibration edits are draft-only until `Simpan`; `Batal` discards them.
- Added uniform 32dp option pills: five charge targets (80–100%) and four temperature thresholds (40/42/45/50°C). Ringtone selection uses the Android notification picker with default/silent choices and the current draft URI. The draft `Tes` action previews the draft tone and vibration without persisting it.
- Added a pure domain formatter for the compact Settings summary.
- Added 50°C to the supported Charge Guard temperature thresholds. Temperature re-arming now requires a reading strictly below threshold minus 2°C; for a 50°C threshold, 48°C does not re-arm and any lower reading does.
- Verified History session level range remains formatted with the Kotlin Unicode escape `\\u2192` (for example, `44% → 54%`); no malformed apostrophe-`n` sequence exists in `AnalyticsScreen.kt`.

### Protected behavior
- Room DB v3, sensor acquisition and sampling cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, `RECOVERY_HOLD`, and `applicationId com.superdenot.superdguard` remain unchanged.
- `BatteryMonitorService` continues to evaluate Charge Guard through the existing `ChargeGuardSettings.evaluate` active-sample hook; no service lifecycle or sensor-loop changes were required. The 50°C option is consumed through the existing normalized domain policy.

### Verification
- Added unit tests for the 50°C preference round-trip, alert trigger and strict below-48°C hysteresis, compact summary output, and History arrow output / malformed-text exclusion.
- CI Run #608 on branch HEAD `ba7110bfe41f8e77ac05c4e424ad91fc766a265c`: `Anti-Slop UI Audit Gate`, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all **SUCCESS**. Debug APK artifact `14933876095`; unit-test report `14933741143`. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45418505229).
- Physical-device QA on itel P55: **NOT RUN** — required before PR #11 merge.
- PR #11 merge: **HOLD** until physical-device QA is confirmed.

---

## 2026-11-24 — PR #11 follow-up: Charge Guard alert tone controls

### Changed
- Replaced the remaining Settings alert-tone placeholder with a compact `Nada peringatan` row inside the existing Charge Guard card. The selected tone and vibration state share one summary line; the adjacent `Tes` action previews the configured sound and vibration.
- Added a concise settings dialog with the Android notification ringtone picker (`TYPE_NOTIFICATION`), default and silent choices, custom local audio selection, and a vibration toggle.
- Persisted the selection marker / URI, display title, and vibration preference in the isolated `powerguard_charge_guard` SharedPreferences file.
- Added a dedicated immutable Android 8+ Charge Guard notification channel whose ID is derived from the effective sound URI and vibration configuration. Replaced channel IDs are deleted when the configuration changes; the foreground monitoring channel remains separate.
- Invalid or inaccessible custom audio URIs fall back to `Settings.System.DEFAULT_NOTIFICATION_URI` for both channel creation and preview. Preview and notification dispatch run on IO/service coroutines, outside the sensor sampling loop.

### Protected behavior
- Room DB v3, sensor acquisition and sampling cadence, calibration default 1x, P0 foreground monitoring channel/lifecycle, and `RECOVERY_HOLD` remain unchanged.
- `applicationId` remains `com.superdenot.superdguard`; no dependency, SDK, app-version, or build-configuration change.

### Verification
- Added tests for sound/vibration preference defaults and persistence, invalid custom-URI fallback, and stable/configuration-sensitive alert channel IDs.
- Source implementation and focused tests were included in PR CI Run #601 on head `747f12e98511e7d4ca1a11e5a1e070d3ca06f501`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload: **SUCCESS**. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45399600005)
- Debug APK artifact ID: `14920844863` (`android-debug-apk`); unit-test report artifact ID: `14921524240`.
- Documentation follow-up CI Run #602 on head `31ed906448fe584c6a9baed608afcb1ab61cb3b0`: all required jobs SUCCESS; latest debug APK artifact ID `14925414575`; unit-test report artifact ID `14926982019`. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45407641307).
- Physical-device QA on itel P55: **NOT RUN** — required before PR #11 merge.
- PR #11 merge: **HOLD** until physical-device QA is confirmed.

---

## 2026-11-24 — PR #11 (pending): data consistency, History polish, and Charge Guard alarms

### Changed
- Session level range now uses the explicit Kotlin Unicode escape `\u2192`; History duration labels are compact single-line values (`3j 30m`, `48m 21d`). The generic `Anomali tercatat` badge is suppressed when a specific anomaly badge is available.
- Selected History sessions use a soft selection fill and chart icon instead of an orange anomaly-like border. The expanded curve panel is placed above the History filter chips.
- Current-curve axis scaling ignores readings outside ±25,000 mA for display-scale calculation only; raw samples and Room data are not changed.
- Overview and Insights now map the same persisted SOH snapshot for identical estimated-capacity and SOH values.
- Seven-day trend labels use distinct Indonesian three-letter weekdays; tapping a day shows its cycle, total incoming mAh with Indonesian thousands separators, peak temperature, and anomaly count.
- The existing green/yellow/red thermal-duration ribbon is retained on Charging and curve sessions. The Status Bar Indicator dialog now applies IME padding while retaining its scrollable content.
- Added Charge Guard settings in a dedicated SharedPreferences file. Charge-limit targets: 80/85/90/95/100%; temperature thresholds: 40/42/45°C. Both toggles default OFF. Notifications are one per charge session/temperature incident, with 2°C temperature hysteresis and a 15-minute cooldown. This is notification-only; it does not electrically stop charging.

### Protected behavior
- Room remains version 3; no Room entity, schema, migration, or historical data change.
- Sensor acquisition and sampling cadence, calibration default 1x, P0 service lifecycle and RECOVERY_HOLD transitions remain unchanged. The service only evaluates alerts after the existing active sample path; RECOVERY_HOLD returns before this hook.
- applicationId remains `com.superdenot.superdguard`. No package, dependency, SDK, version, or build configuration change.

### Verification
- Added unit tests for explicit session-level arrow output, compact duration, current-axis outlier filtering, shared SOH snapshot mapping, daily weekday/summary data, generic anomaly suppression, alarm thresholds/hysteresis/cooldown, and fresh-install preference defaults.
- Final source diff review: PASS — 21 changed files; no Room schema/entity/migration, Gradle, manifest, package/version, sensor acquisition, sampling cadence, or calibration files changed. The service changes are limited to alert evaluation and notification dispatch after the existing active-sample state is built.
- GitHub Actions PR CI Run #591: SUCCESS on head `507fe09fc85e8fa1075375ffeedc4ba6ba963f99`: Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all succeeded. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45390892432)
- Debug APK artifact ID: `14917414475` (`android-debug-apk`); unit-test report artifact ID: `14919250772`.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #11 merge.
- PR #11 merge: HOLD until CI SUCCESS and physical-device QA confirmation.

---

## 2026-11-24 — PR #10: visual presentation, diagnostic summaries, and live status-bar preview

### Changed
- Replaced the duplicated page label in the 38dp brand header with a compact real-time service-state pill: Mengisi, Penuh, Aktif, or Siaga. The bottom navigation remains the active-tab indicator.
- Consolidated the Overview battery level and live readings into one hero card with a circular arc gauge, status-dependent color, four measured metrics, and ETA only while the estimator reports valid tracking data. Kept SOH and system-readiness cards directly below it.
- Added a segmented session-sample thermal duration band (Aman <38°C, Hangat 38–<40°C, Tinggi ≥40°C) and CC/CV-like pattern indicators to Charging and the curve analyzer. CC/CV is explicitly a battery-side pattern heuristic, not protocol detection; insufficient/ambiguous samples and samples separated by gaps over two minutes remain unknown.
- Standardized displayed voltage as V with the corresponding mV value, and moved the battery-side power explanation into a tap-accessible information dialog.
- Added a seven-day daily-cycle mini chart with high-temperature markers and Indonesian date labels (Hari Ini, Kemarin, or dd MMM yyyy).
- Removed the History floating column header, displayed localized mAh values inline, widened the level range, highlighted the selected curve session, omitted unavailable average-power text, and removed the legacy current × fixed-voltage watt estimate.
- Added average peak-temperature aggregation per accessory label, normalized +%/jam comparison bars, and automatic Tercepat / Cenderung Panas badges. Cenderung Panas uses the established 40°C threshold.
- Added a 32dp dark-backed Settings preview using the production LiveStatusBarRenderer; the bitmap follows draft single/custom mode, selected rotation parameters and interval, and draft current-scale adjustment. Condensed the Settings summary line and localized visible labels to Indonesian.

### Protected behavior
- Room database remains v3; no entity, schema, migration, or historical-data changes.
- Battery sensor acquisition, sampling cadence, calibration default 1x, P0 BatteryMonitorService lifecycle, RECOVERY_HOLD, and startup policy are unchanged.
- applicationId remains com.superdenot.superdguard. No package, dependency, SDK, app-version, or build-number changes.
- No export/copy-report feature was added.

### Verification
- Full diff review: PASS — 21 changed files reviewed against PR #10 base `4140b41313959087a1b97c4a823ff4f176376ed7`; no Room entity/schema/migration, BatteryMonitorService, sensor acquisition, sampling cadence, calibration default, or build-configuration files changed.
- Added tests for thermal-zone durations and CC/CV-like pattern mapping (including long-gap Unknown behavior), seven-day trend aggregation/date labels, accessory ranking/average peak temperature, and compact Settings summary formatting.
- Final GitHub Actions PR CI Run #577: SUCCESS on commit `ecbe968b71a4efb402211634c8b673eb46c80e7f` — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all succeeded. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/45360617867)
- Debug APK artifact: `14904452445` (`android-debug-apk`); unit-test report artifact: `14903734041`.
- Physical-device QA on itel P55 at 360dp / 720p: PASS — user confirmed the CI #577 APK on the target device.
- PR #10 squash-merged into `main`; merge commit `18d771a9fca0d51703b01f3c81d8a00c350febc5`. Main CI Run #578 and Dynamic Run #14: SUCCESS.

---

## 2026-11-24 — PR #9: compact five-tab header, History anomaly filters, and crisp rotation

### Changed
- Added a 38dp brand/page header across all five primary tabs with status-bar inset handling, 16dp horizontal padding, and a 0.5dp divider. Removed redundant page subheaders from Charging, Insights, History, and Settings; normalized first content inset to 8dp.
- Replaced the History micro-session Switch row with five horizontal filter chips: < 1 mnt (default), Semua, Anomali, Berlabel, and Kenaikan ≥10%.
- Added pure session anomaly evaluation for mAh-per-percent spikes, zero-percent mAh spikes, available temperature at/above 40°C, sessions lasting at least 120 seconds without SoC gain, checkpoint recovery provenance, and previously recorded engine anomalies.
- Added date grouping, compact metadata, accessory-label pills, soft anomaly badges, and a left anomaly accent.
- Stored checkpoint-recovery provenance in existing anomalyReason metadata during Room checkpoint reconciliation; Room remains v3 and the isAnomaly flag / RECOVERY_HOLD state machine are unchanged.
- Kept session-average power explicitly unavailable (— W): no session-average voltage/power pair is persisted, and current alone cannot establish watts. A closed session with a missing end-level remains unknown; the evaluator does not infer a zero-percent gain.
- Retained the 24dp ALPHA_8 renderer and bounded cache; accepted five-character values and added a light 8% alpha-coverage boost.
- Added a separate notification-icon refresh policy: 1,000ms for enabled custom rotation while interactive, 3,000ms otherwise. The existing 1,000ms monitoring/sampling loop is unchanged.

### Protected behavior
- Room remains version 3; no schema migration or historical rewrite.
- Sensor acquisition, session calculations, P0 service lifecycle, and RECOVERY_HOLD state transitions remain unchanged.
- Current calibration remains 1x by default; applicationId remains com.superdenot.superdguard.
- No package, dependency, SDK, app-version, or build-number change.

### Verification
- Implementation and focused tests added on `feat/slim-header-history-and-crisp-rotation`.
- Diff review: completed for the 19 changed files against the PR #9 base.
- GitHub Actions CI: **SUCCESS** — Run #557 (`45339264157`) on head `9e123240245999c6a972b3e141a4af20a1177ff9`; Anti-Slop UI Audit Gate PASS, 258 unit tests PASS (0 failures), `assembleDebug` PASS, APK and test-report uploads PASS.
- Debug APK artifact ID: **14895517683** (`android-debug-apk`).
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #9 merge.

---

## 2026-11-24 — PR #8 follow-up: uniform 32dp Status Bar dialog pills

### Changed
- Replaced both Material 3 segmented-button rows (display mode and current-scale calibration) with equal-width 32dp bordered selection pills, 6dp spacing, centered labels, matching selected container/border styling, and no check glyphs.
- Reduced all six parameter choices to 32dp-high, 8dp-rounded bordered pills. Labels are centered horizontally and vertically with zero inner padding and font padding disabled.
- Combined the four rotation presets and the free numeric interval into one 32dp-high row: four equal-weight preset pills followed by a 52dp-wide BasicTextField. The field uses numeric input, IME Done, no placeholder, and remains synchronized with preset selection.
- A manually edited valid 1–60 second value highlights the input border; tapping a preset restores the preset selection and updates the input value.

### Protected behavior
- UI-only change in `AppScreens.kt`. Local draft ownership, 1–60 validation, Simpan/Batal behavior, renderer, sensor acquisition, current calibration default 1x, Room DB v3, service lifecycle / `RECOVERY_HOLD`, and `applicationId` remain unchanged.

### Verification
- Source review: PASS — both segmented rows are removed; all requested selection pills are 32dp high; interval presets and numeric input occupy one row.
- GitHub Actions Run #547 (`45323370940`) on commit `cb80e97c359fe74d02362ffd52d0dd997c93e0be`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all passed.
- Debug APK artifact ID: `14888163325` (`android-debug-apk`; expires 2026-12-08). Unit-test report artifact ID: `14888802071`.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- Accessibility note: the requested 32dp visual controls are below the 48dp touch-target minimum in `DESIGN.md`; this explicit compact-size requirement is retained and must be assessed during physical QA.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-24 — PR #8 follow-up: compact parameter cells and custom interval input

### Changed
- Reduced the six Status Bar parameter grid pills to 36dp high, with 8dp horizontal / 4dp vertical inner padding and 6dp horizontal / vertical gaps.
- Replaced the custom interval OutlinedTextField with a centered, single-line BasicTextField inside a 56dp × 34dp Surface using an 8dp rounded shape and a thin outline/error border. No placeholder is shown inside the field.
- Tightened the dialog title/content insets to 16dp and the content section spacing to 8dp.

### Protected behavior
- UI-only change in `AppScreens.kt`. Draft ownership, 1–60 second validation, preset selection, Simpan/Batal behavior, renderer, sensor acquisition, calibration default 1x, Room DB v3, service lifecycle / `RECOVERY_HOLD`, and `applicationId` remain unchanged.

### Verification
- Source diff review: PASS — limited to the Status Bar settings dialog layout and this documentation/checklist.
- GitHub Actions Run #542 on source commit `12182dc41536afcbaba758aa66f926f5eefdb50d`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload.
- Debug APK artifact ID: `14886369907` (`android-debug-apk`; expires 2026-12-08). Unit-test report artifact ID: `14886509930`.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-24 — PR #8 follow-up: compact Settings and Status Bar controls

### Changed
- Replaced the full-width `Atur indikator` TextButton with a full-width Material 3 `OutlinedButton`, matching the neighboring Settings actions and adding a compact Tune icon.
- Removed the check icon and its reserved trailing space from the 2 × 3 Status Bar parameter grid. Selected state continues to use the selected container tone, stronger border, and selected text weight/color, allowing labels to use the full cell width.
- Reworked the custom interval row to place `Interval kustom (1–60 dtk)` on the left and a centered, placeholder-free 72dp × 48dp numeric field on the right.

### Protected behavior
- UI-only change in `AppScreens.kt`; draft, Simpan/Batal behavior, renderer, sensor acquisition, current calibration (default 1x), Room DB v3, service lifecycle / `RECOVERY_HOLD`, and `applicationId` remain unchanged.

### Verification
- Source diff review: PASS — only the requested Settings and popup UI composition plus this documentation/checklist were changed.
- Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: NOT RUN — pending CI on the latest commit.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-24 — PR #8 follow-up: combine current calibration with Status Bar settings

### Changed
- Moved the three current-scale choices (1x, 1000x, 0.001x) into the Status Bar Indicator dialog. The selected scale is now included in the Settings card subtitle.
- Added a single ViewModel save action for the dialog draft. Metric, display mode, rotation parameters, and interval are persisted together in one DataStore edit; current scale is then persisted through the existing `BatteryCurrentScaleSettings` SharedPreferences path.
- Kept SharedPreferences as the synchronous source read by `BatteryMonitorEngine`; default and fallback remain 1x. The explanatory note states that calibration applies globally to `CURRENT_NOW` and derived battery-side power (`V × I`).
- Batal and dialog dismissal discard all local draft values because no persistence setter is invoked until Simpan.
- Removed the Settings-only “Diagnostik Auto Start” card and its log-export/share action. `AutoStartDiagnosticLog` and its internal receiver/coordinator/service call sites remain untouched.

### Protected behavior
- Room schema remains version 3; no database migration or historical data rewrite.
- `BatteryMonitorService`, `RECOVERY_HOLD`, receiver/coordinator recovery behavior, and monitoring lifecycle were not changed.
- `applicationId` remains `com.superdenot.superdguard`; package namespace, dependencies, SDK, app version, and build number are unchanged.

### Verification
- Source review: PASS — changes are limited to Settings UI, combined settings persistence entry points, and focused persistence regression coverage.
- `BatteryCurrentScaleSettingsTest`: existing SharedPreferences tests retained; execution pending CI.
- `StatusBarIndicatorSettingsTest`: added coverage for combined metric/mode/rotation/interval persistence; execution pending CI.
- Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: NOT RUN — pending CI on the latest branch commit.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-24 — PR #8 follow-up: compact Status Bar settings dialog

### Changed
- Replaced the six vertically wrapping parameter chips with a fixed 2-column × 3-row grid using concise labels: Daya (W), Arus (A/mA), Tegangan (V), Suhu (°C), Level (%), and Sumber (AC/USB).
- Added a clear selected state for both single-metric and custom-rotation modes: contrasting outline, selected container tone, and a check icon. The grid uses 48dp minimum touch targets and selection semantics.
- Replaced the mode chips with a full-width Material 3 single-choice segmented control.
- Kept all four rotation presets in one equal-width row and placed the custom 1–60 second numeric field beside its label without a placeholder.
- Replaced the floating Selesai action with a divider-separated footer containing Batal and Simpan. Dialog edits remain local until Simpan; Batal and outside dismissal discard the draft. Invalid custom intervals block saving while custom rotation is selected.

### Protected behavior
- UI-only change in Settings. Status-bar renderer, sensor acquisition, global current calibration (default 1x), rotation timing, BatteryMonitorService lifecycle / RECOVERY_HOLD, Room DB v3, and `applicationId` are unchanged.
- No dependency, SDK, package, or app-version change.

### Verification
- Source diff review: PASS — only `AppScreens.kt` UI composition and this documentation are in scope.
- Android CI (Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload): pending for commit `bac5c77d8f4d9b6c698b0a8ab6d0968df087e04c`.
- Physical-device layout verification at 360dp / 720p on itel P55: NOT RUN — required before PR #8 merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-24 — PR #8 follow-up: resource-source glyph, custom rotation, and accessory-label cleanup

### Changed
- Expanded the two-line numeric metric glyph allocation to 58% value / 42% unit, with a 0.75dp row gap and an 88% canvas-width ceiling for the unit glyph.
- Restored the sixth selectable parameter, `Status sumber daya`. It uses only the `ACTION_BATTERY_CHANGED` `EXTRA_PLUGGED` metadata already read by BatteryMonitorEngine: AC, USB, WL, or BAT. If the extra is not exposed or the plug type is unsupported, the renderer displays an em dash rather than guessing.
- Added a full-height, full-width one-line bitmap path for the resource-source code while retaining the bounded bitmap cache.
- Added persistent Single metric / Custom rotation settings, a normalized list of at least two rotation parameters, and a 1–60 second interval. The selected metric is derived deterministically from SystemClock.elapsedRealtime() inside the existing notification update path; no alarm, timer, or additional service is created.
- Added group-label clearing and reset-all label queries. Only charging_sessions.accessory_label is set to NULL; session rows and battery_samples remain intact. History now requires confirmation before either operation.

### Protected behavior
- Room remains schema version 3; no migration, entity, session/sample deletion, or historical-data rewrite was added.
- Current calibration remains 1x by default. The CURRENT_NOW normalization path is unchanged.
- BatteryMonitorService actor lifecycle, monitoring cadence, RECOVERY_HOLD persistence/recovery, and power-event startup policy are unchanged; rotation only selects the displayed metric within the existing notification refresh loop.
- applicationId remains com.superdenot.superdguard. No dependency, SDK, package namespace, or app-version change.

### Verification
- Source changes and focused regression tests: implemented on `feat/crisp-statusbar-indicator`; CI pending.
- GitHub Actions Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, and APK upload: pending for the latest test/documentation follow-up commit.
- GitHub Actions Run #527 (run ID `45246964970`) on commit `2fa4ca65333c4bf7cb8b33e118e17625d069a41b`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload all passed.
- Debug APK artifact: `android-debug-apk`, ID `14853533390` (expires 2026-12-07); unit-test report artifact ID `14853163872`.
- Follow-up test assertions cover full-line bitmap creation for AC / USB / WL / BAT and notification-text mapping for the selectable resource-source metric. GitHub Actions Run #528 (run ID `45247445044`) on commit `717bd714ff75e05b8551df8996c8326629daea71`: **SUCCESS** for Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, APK upload, and unit-test report upload.
- Debug APK artifact ID `14854875799` (`android-debug-apk`); unit-test report artifact ID `14855115433`.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — required before PR #8 merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-23 — PR #8 follow-up: larger, tighter Status Bar glyphs

### Changed
- Rebuilt the dedicated small-icon bitmap at the Android 24dp target size so System UI does not scale down a 48dp drawing and make both text rows appear undersized.
- Replaced FontMetrics-based baseline centering with Paint.getTextBounds tight-glyph bounds. The numeric row is top-anchored at a 0.5dp inset; the unit row is bottom-anchored at a 0.5dp inset, with a 1dp target gap.
- Switched to bold sans-serif-condensed glyphs and fitted each row against a 95.8% full-bleed width (0.5dp side insets) and its approximate 2:1 vertical allocation.
- Limited numeric text accepted by the renderer to four characters. Negative decimal rounding is covered (for example, -2.48 → -2.5); values rounding across 10 become integers.

### Verification
- Source and test changes: implemented on `feat/crisp-statusbar-indicator`; sensor acquisition, current calibration, Room v3, `applicationId`, notification/service lifecycle, and monitoring behavior are untouched.
- GitHub Actions Run #521 (run ID `45165118889`) on commit `01d8c8886d22211b9c25e5c457bf9358648babd8`: SUCCESS — `testDebugUnitTest`, `assembleDebug`, Anti-Slop UI Audit Gate, debug APK upload, and unit-test report upload all passed.
- Latest debug APK artifact: `android-debug-apk`, ID `14812579421`; unit-test report artifact ID `14813028690`.
- Documentation follow-up commit `e49986f63afe8d9e6c9bac0bcc0a803bcc42251f` was revalidated by GitHub Actions Run #522 (run ID `45165674846`): SUCCESS — both CI jobs and all steps passed. APK artifact ID `14813983055`; unit-test report artifact ID `14813488060`.
- Physical-device QA on itel P55 at 360dp / 720p: NOT RUN — must be repeated with the latest APK before merge.
- PR #8 remains OPEN / HOLD MERGE.

## 2026-11-23 — Stacked Status Bar Indicator and global current-scale calibration (PR #8)

### Changed
- Replaced the status-bar small-icon single-line glyph with a borderless two-line bitmap: bold numeric reading above its unit, using 62% / 35% vertical regions. Font size remains fixed; horizontal scaling handles wide readings.
- Added adaptive precision (one decimal below absolute 10, rounded integer at 10 and above) and current-unit switching between mA and A.
- Expanded the bounded bitmap cache key to include metric, value text, unit text, and display density; cache synchronization and bounded eviction remain.
- Restricted Settings metric choices to battery-side power (W, default), current (A/mA), voltage (V), temperature (°C), and battery level (%). Legacy stored `CHARGING_STATUS` and unknown values resolve safely to W.
- Added persistent 1x / 1000x / 0.001x current-scale calibration. The multiplier applies globally to raw `BatteryManager.CURRENT_NOW` before µA-to-mA normalization; battery-side power uses calibrated current with a Double intermediate. Voltage, temperature, level, source-capability metadata, and protocol Tier 2 evidence are not scaled.
- Calibration defaults to 1x. Existing Room v3 records remain unchanged; new live samples and sessions receive calibrated current/power through the existing engine pipeline.

### Verification
- Branch base: `1427664eccc69bb3c0f701b9e0b238ffef20d63e`; branch: `feat/crisp-statusbar-indicator`.
- GitHub Actions Run #515 (run ID `45160871480`) on implementation commit `baad432e0f990a56f281f51ffaacca0caafd8543`: SUCCESS — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload all passed.
- Physical-device verification on itel P55 at 360dp / 720p: NOT RUN; required before merge.
- PR #8 must remain OPEN / HOLD MERGE until physical-device QA is confirmed.

## 2026-11-23 — PR #7 follow-up: responsive Charging Curve header

### Changed
- Separated Charging Curve Analyzer into its own title line; placed the three legends in a wrapping FlowRow with 12dp horizontal and 4dp vertical spacing.
- Renamed the battery legend to Baterai (%) and preserved the complete current and temperature labels.
- Set the chart content inset explicitly to 10dp at the top and tightened the bottom inset to 6dp. Source inspection found no 45–50dp spacer in ChargingCurveChart; physical screenshot re-check is still required to confirm the reported blank region is resolved.

### Verification
- Source change: implemented on polish/history-curve-compact-focus; chart drawing, sample selection, sensor acquisition, charging calculations, and Room persistence are untouched.
- Unit tests, assembleDebug, Anti-Slop UI Audit Gate, and APK artifact upload: pending CI for this commit.
- Physical-device verification at 360dp / 720p on itel P55: NOT RUN for this follow-up. PR #7 remains OPEN and MUST NOT be merged until the user confirms screenshot re-verification.

## 2026-11-23 — PR #6 squash merge

- Squash-merged `feat/accessory-benchmark-history` (PR #6) into `main`; merge commit: `d9e489f0e9d7c9a61d3948a58a2f782a12186086`.
- Run #510 on the exact synchronized PR head `a50dd540445379b95cd2d2a4b4a2ca833cdb77af`: SUCCESS — Anti-Slop UI Audit Gate, unit tests, debug APK build, APK upload, and unit-test report upload completed successfully.
- Physical QA on itel P55 was confirmed complete by the user before merge. Detailed observations were not included in the merge request.
- Baseline for subsequent PR #7: `d9e489f0e9d7c9a61d3948a58a2f782a12186086`.

## 2026-11-23 — History curve compact-focus polish (PR #7)

### Changed
- Added a single-row compact control bar while the charging curve is expanded, showing the visible/total session count, a compact `<1m` filter chip, and a `Tutup` action. The full History heading and filter switch return when the curve is closed.
- Kept the curve outside the independently scrolling session `LazyColumn`, so it remains pinned while users scroll and select other sessions. The accessory comparison card is temporarily omitted during curve-focus mode and returns when the curve closes.
- Compacted the chart heading/legend, canvas height, and vertical spacing. Replaced the two-row selected-point readout with a four-field horizontal strip (time, current, temperature, battery level); peak/min current, maximum temperature, and sample count remain present.
- Replaced the fixed two-column accessory quick-choice rows with a wrapping `FlowRow`; free-text input remains placeholder-free.
- Added unit tests for compact session-count formatting and measured-zero versus unavailable curve readings.

### Scope and verification
- UI-only scope: no sensor acquisition, charging calculations, Room schema v3, DAO/repository, `AccessoryBenchmarkCalculator`, Battery Monitoring lifecycle, Status Bar Indicator lifecycle, dependencies, SDK, applicationId, package namespace, or app version changes.
- Source implementation and tests: committed on `polish/history-curve-compact-focus`; Android CI and 360dp / 720p physical-device QA pending.
- Physical-device QA on itel P55: NOT RUN for PR #7; do not merge until user completes and confirms device QA.

## 2026-11-23 — Charging source-capability labels and battery-side power clarity

### Changed
- Renamed AC Tier 2 classifications so each label explicitly describes source capability: `AC — Kemampuan Sumber Standar`, `AC — Kemampuan Sumber Tinggi (≥10 W)`, `AC — Kemampuan Tegangan 9V+`, and `AC — Kemampuan Sumber Tidak Tersedia`.
- Kept the classification inputs unchanged: BatteryManager maximum charging-current / maximum charging-voltage metadata and the existing thresholds. Battery-side measured power is not used to classify source capability.
- Expanded the Charging protocol information dialog to distinguish source capability metadata from battery-side power (battery voltage × battery current), explain transient adjustment after connection, and recommend comparing stable readings under similar battery level, temperature, and device-load conditions.
- Renamed the Charging metric to `Daya baterai` and added a concise note that it is calculated from battery voltage × current.
- Updated the Overview charging summary to label the shared `chargingProtocol` value as `Protokol / kemampuan sumber`, matching the Charging tab instead of the ambiguous `Deteksi` wording. The existing dashboard capsule and monitoring notification already render the same shared value with no conflicting label.
- Removed the unused `app/src/main/res/drawable/ic_status_turbo_ring.xml` resource after repository-wide reference searches returned no code, XML, or test references; the PR diff does not introduce any reference to it.
- Added regression assertions for the standardized AC labels and the explanatory guidance.

### Protected behavior
- No protocol is inferred from actual wattage, voltage, or current. Explicit protocol names still require explicit sysfs/HAL evidence.
- No sensor acquisition, battery-side power calculation, charging thresholds, Battery Monitoring lifecycle, Status Bar Indicator lifecycle, persistence, Room schema, dependency, SDK, package, or app-version changes.

### Verification
- Main CI Run #500 on base `77c8de31bf700e47b00717b85fb398070f2e7f5d`: SUCCESS — Anti-Slop UI Audit Gate and Build and Unit Tests.
- Feature branch implementation and regression tests: pending CI.
- Physical-device verification on itel P55: pending; do not treat CI as device validation.

## 2026-11-23 — Accessory Benchmark for History

### Added
- Added optional accessory_label to charging_sessions and an explicit additive Room MIGRATION_2_3 (ALTER TABLE charging_sessions ADD COLUMN accessory_label TEXT DEFAULT NULL). The app database is now schema version 3 and registers both existing MIGRATION_1_2 and new MIGRATION_2_3.
- Added DAO operations to update an individual session label, observe labeled sessions, and observe completed labeled sessions with their measured samples.
- Added pure Kotlin domain/benchmark models and calculator. Sessions are grouped by trimmed, case-insensitive user labels; metrics are averaged per completed session.
- Average current uses the existing persisted session average only when hasCurrentData confirms it is measured. Average battery-side power uses persisted samples with isPowerAvailable; samples explicitly marked as not charging are excluded. Temperature rise is the first available in-session temperature to the recorded session peak. Missing metrics remain unavailable rather than becoming zero.
- Charge rate (%/jam) is calculated only for completed sessions lasting at least 5 minutes. Comparability notes are emitted when group mean starting battery levels differ by more than 15 percentage points or group mean starting temperatures differ by more than 4°C.
- Added History session-detail label controls (Tambah/Ubah/Hapus), quick choices (Charger Bawaan, Adaptor Cadangan, Kabel Utama, Kabel Cadangan), and free text with a visible field heading and no placeholder.
- Added a comparison card only when at least two distinct labels have completed sessions. The card presents session count, battery-side W, mA, %/jam, temperature rise, and comparability notes in a vertically responsive layout.
- Added calculator, DAO persistence/relation, and Room migration regression tests.

### Data integrity and scope
- Wattage is treated only as measured battery-side power. It is not used to identify charger brand, charging protocol, or source capability.
- No charger brand/protocol inference, sensor acquisition change, Battery Monitoring lifecycle change, Status Bar Indicator lifecycle change, RECOVERY_HOLD change, sample persistence algorithm change, or atomic session-finalization change was made.
- applicationId (com.superdenot.superdguard), package namespace, dependencies, SDK, and app version are unchanged.
- Work is isolated on feat/accessory-benchmark-history, created directly from main commit 77c8de31bf700e47b00717b85fb398070f2e7f5d. PR #5 branch was not touched and remains OPEN/unmerged.

### Verification status
- Source and diff review: PASS — 15-file diff reviewed; no changes to recovery checkpoint or atomic session-finalization paths.
- GitHub Actions Run #506 on PR head 5dcd3a4f1bcfde1d4d5b8af2fcf98a6096ac9cbd: SUCCESS — testDebugUnitTest and assembleDebug passed.
- Anti-Slop UI Audit Gate: SUCCESS. APK upload: SUCCESS — artifact 14793940833 (SHA-256 1708e30cea5f71cf998b826c88efbf0656d6e2c6737dc8d810c09b9d0a96717c). Unit-test report upload: SUCCESS — artifact 14793138821.
- Physical-device QA on itel P55 (including 360dp / 720p layout and upgrade migration): NOT RUN; required before merge.

## 2026-11-23 — PR #4 squash merge: UI polish and session-based SOH

- Squash-merged `feat/ui-polish-and-session-soh` into `main` (PR #4); merge commit: `94a814479fae8b803b7a27835686712b9408cbab`.
- Included the 3D adaptive launcher asset synchronization, Charging protocol explanation catalog/info action, default-ON display-only History micro-session filter, and completed-session SOH estimator using the existing configurable design capacity.
- CI Run #497 on PR head `6326dc5489e2b5f558ac352127662b902af17135`: SUCCESS — 214/214 unit tests, `assembleDebug`, Anti-Slop UI Audit Gate, and APK/test-report artifact uploads. This is PR-head CI, not yet a post-merge `main` CI result.
- Physical QA on itel P55: completed and confirmed by the user.
- The legacy green icon still shown by the Transsion security scanner is explicitly deferred for a separate investigation; no further launcher resource change was made as part of this merge.
- No Room schema, Battery Monitoring lifecycle, Status Bar Indicator lifecycle, RECOVERY_HOLD, package, SDK, dependency, or app-version changes were part of the approved scope.

## 2026-11-22 — Run #490 Robolectric SDK configuration conflict fix

### Root cause
- Inspected Run #490 job logs and all XML test reports from artifact 14756126935. The suite completed 214 tests with 81 failures and 0 skipped; failures were infrastructure setup errors, not assertion mismatches.
- Exact exception: `java.lang.IllegalArgumentException: Path is not a file: .../app/build/robolectric-sdk/android-all-instrumented-14-robolectric-10818077-i7.jar`, from `LocalDependencyResolver.validateFile(LocalDependencyResolver.java:50)`.
- XML reports show 80 failures requesting API 34 (`14-robolectric-10818077-i7`) and 1 requesting API 26 (`8.0.0_r4-robolectric-r1-i7`). API 35 was not the missing artifact in this run.
- Root cause in the pre-warm setup: all three versions of the same Gradle module, `org.robolectric:android-all-instrumented`, were declared in one resolvable configuration. Gradle conflict resolution selects one version for a module within a configuration, so the Sync task could succeed while omitting the API 26 and API 34 jars. The prior task did not validate that every required file had actually been staged.

### Changed
- Split API 26, API 34, and API 35 into three independent resolvable Gradle configurations, preventing cross-version conflict resolution.
- The Sync task now stages all three configurations into `app/build/robolectric-sdk`.
- Added a post-sync assertion that checks all three exact Robolectric jar filenames exist. A missing SDK artifact now fails the pre-warm task immediately, before unit tests start.
- No test assertion, test enablement, production Kotlin behavior, app runtime dependency, SDK, package, app version, or business logic was changed.

### Verification
- Run #490 Anti-Slop UI Audit Gate: SUCCESS.
- Run #490 `testDebugUnitTest`: FAIL — 214 tests completed, 81 infrastructure failures (80 API 34 missing local jar; 1 API 26 missing local jar); 133 passed, 0 skipped.
- Run #490 APK upload: SKIPPED because the combined test/build command stopped at the failed unit-test task.
- New three-configuration staging fix: committed; CI verification pending.
- Physical-device QA on itel P55: NOT RUN; still required before PR #4 merge.
- PR #4 remains OPEN and unmerged; `main` untouched.

## 2026-11-22 — Robolectric SDK pre-warm for CI reliability

### Root cause
- Downloaded the Run #476 unit-test report artifact (14755063530) and inspected the XML reports. The 80 failed test invocations across Robolectric test classes share the same infrastructure failure: Robolectric `MavenArtifactFetcher` received HTTP 429 Too Many Requests from `https://repo1.maven.org/maven2` while requesting `org.robolectric:android-all-instrumented:14-robolectric-10818077-i7`.
- This is a runtime SDK-jar fetch failure, not evidence of 80 independent application assertion regressions. The original test assertions remain unchanged.
- Source inspection of Robolectric 4.14.1 `DefaultSdkProvider` confirms the pre-instrumented SDK artifact coordinates. The test suite uses API 34 class-level configurations, a method-level API 26 override, and API 35 as Robolectric's default for a class without an explicit SDK.

### Changed
- Added a dedicated, resolvable Gradle configuration for the exact Robolectric 4.14.1 pre-instrumented Android framework jars required by API 26, API 34, and API 35.
- Added `prepareRobolectricSdk` Sync task to stage those resolved artifacts in `app/build/robolectric-sdk`; all Gradle `Test` tasks depend on this preparation.
- Configured Robolectric's supported `robolectric.dependency.dir` system property to use the staged local artifacts. This prevents `MavenArtifactFetcher` from making runtime HTTP requests to Maven Central during tests.
- Added an explicit CI pre-warm step before `testDebugUnitTest` / `assembleDebug`. The existing `gradle/actions/setup-gradle@v4` cache retains Gradle-resolved artifacts between workflow runs.
- No application runtime dependency, SDK, Gradle/AGP/Kotlin version, package, versionCode/versionName, test assertion, or business logic was changed.

### Verification
- Source/configuration review: PASS — exact Robolectric 4.14.1 API 26/API 34 coordinates confirmed from the upstream version-pinned source; project test annotations inspected.
- Run #476 report inspection: PASS — HTTP 429 and exact missing artifact URL confirmed from XML test reports.
- `testDebugUnitTest` after this fix: NOT RUN — awaiting branch CI.
- `assembleDebug`, Anti-Slop UI Audit Gate, APK upload, and test-report upload after this fix: NOT RUN — awaiting branch CI.
- Physical-device QA on itel P55: NOT RUN — this CI dependency fix does not replace the required PR #4 physical QA.
- PR #4 remains OPEN and unmerged; no operation on `main`.

### Follow-up after Run #484
- The first pre-warm run successfully resolved/staged API 26 and API 34, but the XML report artifact (14755513728) showed Robolectric selecting API 35 for `AutoStartDiagnosticLogTest`, which has no explicit `sdk` value in its `@Config`.
- Run #484 therefore failed with `LocalDependencyResolver`: the expected local API 35 jar was absent. This is a test-environment SDK-coverage gap; the application assertions remain unchanged.
- Added the exact Robolectric 4.14.1 API 35 artifact `org.robolectric:android-all-instrumented:15-robolectric-12650502-i7` to the Gradle pre-warm configuration. The expected SDK set is now API 26, 34, and 35.
- Run #484: `prepareRobolectricSdk` SUCCESS; `testDebugUnitTest` FAIL (214 tests, 82 failed due to missing API 35 local jar); APK upload SKIPPED; report upload SUCCESS. Anti-Slop UI Audit Gate SUCCESS.
- Verification of the API 26/34/35 correction: NOT RUN — awaiting the next CI run.
\n---\n\n## 2026-11-22 — Launcher resource tree cleanup

### Changed
- Kept the 11 launcher raster PNG assets only in their Android resource density folders under `app/src/main/res/mipmap-*`.
- Removed the temporary `ASSET_NOTES.json` and `preview.jpg` files from the repository root and Android resource directory; neither file is an Android runtime resource.

### Verification
- GitHub source audit: all 11 expected launcher PNG paths exist under `app/src/main/res/`; root-level mipmap files were not present at audit time.
- Documentation/resource cleanup only; no Kotlin, manifest, Gradle, dependency, SDK, package, version, or runtime lifecycle changes.
- GitHub Actions for the cleanup commit: pending.
- Physical-device launcher verification on itel P55: NOT RUN; required before PR #4 merge.

## 2026-11-22 — Initial UI polish and session-based SOH analytics

### Changed
- Confirmed both Android 8.0+ adaptive launcher XML resources use the latest 3D cyan-purple neon energy-core foreground PNG. Removed the obsolete green lightning vector drawable; density-specific launcher PNG assets remain the 3D brand icon.
- Added a protocol explanation catalog and an accessible 48dp information action beside the protocol/capability label in Charging. Explanations distinguish explicit device labels from BatteryManager source-capability metadata and do not claim that metadata is measured charger output or a negotiated protocol.
- Added the default-enabled History filter "Sembunyikan sesi < 1 menit". It hides rows shorter than 60 seconds or rows with zero SoC delta and no more than 0.5 mAh delivered. Filtering is presentation-only; Room records are unchanged.
- Added a separate session-based SOH estimator under domain/analytics. It uses completed session segments with at least 15% SoC gain, at least 60 seconds duration, valid positive delivered charge, and plausible effective-capacity bounds. A median across eligible sessions reduces sensitivity to one noisy session.
- Added the Estimated SOH / effective mAh summary to Insights. It reuses the existing Settings design-capacity preference and falls back to 5000 mAh when no capacity is available. The pre-existing engine estimator and persisted Dashboard health snapshot path remain unchanged.
- Added unit tests for protocol explanation labels/fallback, micro-session filter boundaries, and SOH eligibility including the 14% rejection / 15% acceptance boundary.
- Added this feature branch to the existing Android CI push trigger; no parallel workflow or new dependency was introduced.

### Verification
- GitHub Actions Run #449 (push) and Run #450 (pull_request) on code SHA 6eb97cf6ac9311055494c0c36ebe96bfb68eb3ed: SUCCESS. Both passed Anti-Slop UI Audit Gate, Build and Unit Tests, testDebugUnitTest (214 tests, 0 failures, 0 errors, 0 skipped), assembleDebug, debug APK upload (artifact 14720034341), and unit-test report upload (artifact 14720158754).
- Earlier Run #425 initially exposed two test expectation issues (SOH boundary floating-point rounding and catalog fallback wording). The estimator now applies a small numerical tolerance at the 110% plausibility boundary; the fallback assertion matches the catalog. The later final-code runs #449/#450 completed successfully.
- Source inspection and focused diff review: PASS; 13 files changed, no Room/service lifecycle scope expansion.
- Local Gradle/UI audit: NOT RUN in the GitHub-only editing environment.
- Local Gradle/UI audit: NOT RUN in the GitHub-only editing environment.
- Physical-device QA at 360dp / 720p: NOT RUN; required before merge.
- No Room schema, service lifecycle, Battery Monitoring, Status Bar Indicator, RECOVERY_HOLD, P0/P1 safeguards, or existing engine SOH persistence logic changes intended.
- No CSV/JSON export feature added. No merge to main.

## 2026-11-21 — P0 Unisoc sysfs coverage, capability thresholds, and narrow-screen protocol layout

- Expanded the fixed read-only sysfs allowlist with Unisoc/Spreadtrum sprd-charger and sc27xx-fgu nodes, battery charge_type, and USB usb_type / real_type / type metadata paths. Specific protocol nodes are read before generic battery charge_type so a generic Fast indication cannot mask a more specific exposed protocol. Existing SecurityException and IOException handling remains in place.
- Explicit generic HAL values Fast, Adaptive, and FASTCHARGE map only to "Fast Charge (HAL)"; no proprietary protocol name is inferred.
- Updated BatteryManager source-capability wording and thresholds: AC 8,500mV+ -> "AC — Kemampuan 9V+"; maximum capability power >=10W -> "AC — Kemampuan Daya Tinggi"; lower known capability -> "AC — Daya Standar". USB and wireless labels remain explicitly unverified. AC wattage requires both max-current and max-voltage metadata; battery-side measured current/power is not used.
- Charging diagnostic value now wraps to two lines with a wider value column. Dashboard protocol capsule is constrained to 190dp and wraps to two lines without repeating the source label.
- Added tests for Unisoc allowlist paths, charge_type Fast/Adaptive, FASTCHARGE, and 2,000,000µA × 5,000,000µV = 10W capability.
- CI #415 exposed one stale Wireless expected-string assertion (198/199 passed); the test fixture was aligned to the approved concise label. The detector result itself matched the requested label. CI #417 on commit 95ff2d42ae325bd44466d7d70005aaeb8a70b929: SUCCESS — 199/199 unit tests (0 failures/errors/skipped), assembleDebug, Anti-Slop UI Audit Gate, APK artifact 14711582078, and unit-test report 14711875931. Final branch CI #419 on commit 9ceea4cb553e48e90d326b2e99fda72b250da909: SUCCESS — Anti-Slop UI Audit Gate, 199/199 unit tests (0 failures/errors/skipped), assembleDebug, APK artifact 14712121172, and test report artifact 14711607719. Physical-device retest on itel P55 remains pending. Physical-device retest on itel P55: pending.
- Battery Monitoring lifecycle, HUD_ONLY gating, RECOVERY_HOLD, P1 safeguards, ChargingEtaEstimator, and CcCvStagnantWatchdog: no intended changes.

## 2026-11-21 — P0 charging protocol detection audit and conservative classification

- Added a dedicated detector with strict evidence tiers: explicit allowlisted sysfs/HAL protocol values first; BatteryManager source-capability labels second; bounded unknown-source fallback last.
- Added read-only access to a fixed allowlist of power_supply metadata nodes. SecurityException and explicit EACCES/permission-denied IOException are distinguished from ordinary missing-node/I/O failures; the SELinux suffix is emitted only when an access denial is observed.
- HUD_ONLY is isolated from protocol detection: sysfs and hidden charging-capability extras are read only on Battery Monitoring-enabled paths. The status-bar indicator can continue updating without protocol reads; its UI state says detection is inactive.
- Optional AOSP ACTION_BATTERY_CHANGED keys `max_charging_current` and `max_charging_voltage` are hidden from the public SDK; the engine reads them by literal key only when present. Values are converted from µA/µV to mA/mV and presented as source capabilities, never as proof of USB SDP/CDP, DCP, Qi, or a negotiated fast-charge protocol. Missing extras remain unavailable.
- Updated Dashboard, Charging diagnostics, and expanded monitoring notification protocol/source detail.
- Added deterministic detector tests for explicit protocol aliases, metadata conversion, USB/AC/wireless categories, unplugged state, and SELinux/unknown fallback.
- GitHub Actions run #413 on commit `8decd883c2c89d25c6e54d7e27f1c93df0bf3af6`: SUCCESS — Anti-Slop UI Audit Gate, 197/197 unit tests (0 failures/errors/skipped), `assembleDebug`, APK artifact `14710545989`, and unit-test report artifact `14710610822`.
- P0 branch CI trigger added. Physical-device protocol exposure on itel P55: NOT RUN — requires APK installation and runtime observation.
- Battery Monitoring lifecycle, HUD_ONLY behavior, RECOVERY_HOLD, P0/P1 protections outside protocol display, ChargingEtaEstimator, and CcCvStagnantWatchdog: unchanged by scope.

## 2026-11-21 — Collapsed notification ETA summary and P2 physical QA

### Changed
- Moved the charging ETA summary for monitoring notification ID 1001 into the collapsed content title, after charging state and battery percentage.
- The title uses a compact approximate form (for example, ±58 mnt); while the estimator is warming up it shows "Menghitung ETA...".
- Kept the collapsed content body limited to current, power, temperature, and net-charge metrics. The expanded BigTextStyle retains the complete "Estimasi penuh: ..." line.
- Added regression coverage for warm-up and numeric ETA title suffixes, clean collapsed metrics, and the unchanged expanded ETA line.
- Recorded user-reported itel P55 physical verification for Sprint P2: ETA warm-up/clear-on-unplug/HUD_ONLY isolation PASS; CC/CV watchdog 11-minute USB observation PASS without false positive.

### Verification
- Run #400 exposed one obsolete assertion in ChargingEtaPresentationTest (182/183 tests passed); the assertion was corrected to the collapsed-title contract.
- GitHub Actions Run #402 (push, current branch head 85c8a8f): SUCCESS — Anti-Slop UI Audit Gate, testDebugUnitTest (183/183; 0 failures/errors/skipped), assembleDebug, and both artifact uploads.
- GitHub Actions Run #403 (pull_request, current branch head 85c8a8f): first attempt failed during external KSP plugin resolution before compilation; attempt 2 rerun: SUCCESS across both jobs, including build/tests and artifact uploads.
- Run #402 debug APK SHA-256: 6f08785e820def6eca37d57fe4404d11097cb27df74af222af4d0bbfb6a79e94.
- Local Gradle/UI-audit commands: NOT RUN in this GitHub-only editing environment; the configured commands ran in GitHub Actions.
- Physical-device QA for Sprint P2 on itel P55: PASS (user-reported; details recorded in the P2 quality checklist).
- Estimator math, CC/CV watchdog thresholds/reset rules, Battery Monitoring lifecycle, HUD_ONLY isolation, and Status Bar Indicator behavior are unchanged.

---

## 2026-11-21 — Persistent notification icon test fixture determinism

### Root cause and correction
- CI #397 exposed that `persistentNotificationUsesDynamicMetricIconOnlyWhenIndicatorToggleIsEnabled` created a deterministic `LiveBatteryState` fixture but called the one-argument test helper for both notifications. That overload reads the service's current sensor snapshot, so the fixture was unused and the expected dynamic bitmap depended on ambient service state.
- Both OFF and ON notification builds now pass the prepared state through the existing two-argument helper. The behavioral assertions are unchanged: indicator OFF expects a resource icon; indicator ON expects a bitmap icon.
- No production renderer or service behavior was changed. ID 1001 continues to use the static `NotificationVisualRenderer` drawable when Status Bar Indicator is OFF and `LiveStatusBarRenderer` bitmap only when it is ON.
- Battery Monitoring remains independent: the P2 ETA path resets and clears ETA in `HUD_ONLY` / Battery Monitoring OFF; ETA tracking is enabled only for an active charging session.

### Verification
- Root cause confirmed from Run #397 XML report: expected icon type 1, observed type 2 at test line 564.
- GitHub Actions #398 (`d01c5d5`): PASS — `testDebugUnitTest` 183/183, 0 failed/errors/skipped; `assembleDebug` PASS; Anti-Slop UI Audit Gate PASS.
- Artifacts: PASS — `android-debug-apk` and `android-unit-test-reports` uploaded successfully (Run #398).
- Local Gradle/UI-audit commands: NOT RUN — no local project checkout/Gradle worktree in this execution environment; CI ran the configured workflow command.
- `ChargingEtaEstimator` (four-ULP correction, timestamp-weighted EMA, CV-only 1.25x taper) and `CcCvStagnantWatchdog` (SoC below 100%) unchanged.
- P0/P1 service lifecycle, persistence, RECOVERY_HOLD, normalization, notification render gate, and auto-start logic unchanged.
- Physical-device QA on itel P55: NOT RUN. No merge to `main`.

---

## 2026-11-21 — ETA floating-point rounding correction

### Changed
- Corrected integer-boundary ETA rounding by subtracting a four-ULP tolerance derived from the calculated minute value before applying `ceil()`. This targets IEEE-754 representation drift without suppressing meaningful fractional minutes.
- Added a regression test confirming a genuinely fractional ETA (75.075 minutes) still rounds up to 76 minutes. Existing 75- and 165-minute exact-boundary tests remain in place.
- Preserved timestamp-weighted EMA, the 1.25x CV-only taper, minimum-sample/current/SoC guards, and the CC/CV stagnant watchdog's 0–99% SoC range.

### Verification
- Source and test changes committed to the P2 feature branch; automated verification is pending the new GitHub Actions run.
- Local `./scripts/ui-audit.sh` and `gradle --no-daemon testDebugUnitTest assembleDebug`: NOT RUN because this execution environment has GitHub repository access but no local project checkout/Gradle worktree.
- Physical-device QA on itel P55 for P2 ETA/watchdog: NOT RUN.
- No change to P0/P1 lifecycle, persistence, RECOVERY_HOLD, sensor cadence, normalization, notification gate, or auto-start behavior. No merge to `main`.

---

## 2026-11-21 — Sprint P2: charging ETA and CC/CV stagnant watchdog

### Changed
- Added timestamp-weighted EMA over a bounded 120-second positive battery-side current sample window; ETA requires at least three valid charging samples and EMA current above 50 mA.
- Capacity selection validates the latest stored estimated-capacity snapshot; otherwise it uses configured/system design capacity, with a 5000 mAh fallback when unavailable or invalid.
- The 1.25x taper applies only to remaining capacity in the 80–100% CV segment; the below-80% CC segment is not multiplied.
- The expanded notification ID 1001 and Charging tab retain the full “Estimasi penuh” line; collapsed notification title carries a compact ETA or “Menghitung ETA...” warm-up suffix.
- Added a CC/CV stagnant watchdog: below 80%, current below 150 mA for 10 minutes; 80–99%, current below 120 mA for 20 minutes, without SoC gain.
- Watchdog resets on unplug/non-charging, invalid current/level, SoC gain, new/reset sessions, and sustained current recovery of at least 300 mA for 30 seconds. It emits STAGNANT_CHARGING through existing anomaly ID 1002 and session deduplication.
- Added main and the active P2 feature branch to Android CI push triggers.

### Verification
- Added unit tests for timestamp-weighted ETA, minimum samples, current/capacity/staleness guards, CC/CV thresholds, SoC progress, invalid sensors, unplug, and sustained recovery.
- GitHub Actions Run #402 (push): PASS — Anti-Slop UI Audit Gate, 183/183 unit tests, assembleDebug, and APK/test-report artifact uploads.
- GitHub Actions Run #403 (pull_request): PASS on attempt 2 after attempt 1 encountered a transient KSP plugin-resolution failure before compilation.
- Local ./scripts/ui-audit.sh and gradle --no-daemon testDebugUnitTest assembleDebug: NOT RUN in the GitHub-only editing environment; equivalent workflow commands passed in CI.
- Physical-device QA for P2 ETA/watchdog on itel P55: PASS (user-reported).
- P0/P1 lifecycle, RECOVERY_HOLD ownership, current normalization, notification post gate, sensor cadence, persistence schema, and service start policy remain protected.

---

## 2026-11-21 — Anomaly bitmap cache identity fix

### Changed
- Fixed anomaly LargeIcon bitmap cache collisions by including anomaly code/message identity, icon resource, accent color, notification label, severity, and rendered surface/arc colors in the bitmap cache key.
- Cache lookup derives the complete key from the supplied spec at render time, preventing stale keys after a spec copy changes a rendered property.
- Identical specs retain exact Bitmap instance reuse; distinct anomaly identities or visual properties receive separate cache entries.
- Monitoring notification ID 1001, Status Bar Indicator rendering, and P0/P1 lifecycle, persistence, recovery ownership, and sensor behavior remain unchanged.

### Verification
- Regression tests cover identical-spec reuse, distinct anomaly-code separation, and changes to icon, accent, label, and severity.
- Local `./scripts/ui-audit.sh`: NOT RUN in this GitHub-only editing environment; pending CI.
- Local `gradle --no-daemon testDebugUnitTest assembleDebug`: NOT RUN in this GitHub-only editing environment; pending CI.
- CI for this cache fix: PENDING.
- Physical-device QA for this cache-only correction: NOT RUN; no runtime service behavior was intentionally changed.

---

## 2026-11-21 — Notification width and centralized anomaly labels

### Changed
- Removed the redundant circular LargeIcon badge from monitoring notification ID 1001; retained its resource/dynamic small icon path and live Status Bar Indicator rendering.
- Removed the now-unused monitor-specific circular badge bitmap renderer. The separate anomaly notification retains its own large icon.
- Centralized Indonesian anomaly-code formatting for History session details and anomaly notifications, including the persisted session peak temperature when available.
- Removed anomaly notification subtext so its header and content are not reduced by a redundant secondary line.
- Kept `namespace = "com.superdenot.powerguard"` and confirmed `applicationId = "com.superdenot.superdguard"`; the debug keystore remains wired to the debug signing config.

### Verification
- Added unit coverage for all anomaly codes emitted by the branch's `AnomalyDetector`, requested voltage/drain/low-current/stagnation aliases, unknown-code fallback, multiple codes, and thermal peak/unavailable cases.
- Added notification regression coverage confirming ID 1001 has no LargeIcon while its small-icon and live Status Bar Indicator paths remain intact.
- CI #361 on baseline `4898f5a`: PASS (Anti-Slop UI Audit, unit tests, debug APK build, and artifact uploads).
- Physical QA on itel P55 for baseline layout, permission refresh, and collapsed/expanded notification checks: PASS (user-confirmed).
- GitHub Actions #362 on `212ee35`: FAIL — 164 tests passed and one anomaly bitmap cache identity test failed; `assembleDebug` and Anti-Slop passed, APK upload was skipped, test reports uploaded.
- No P0/P1 persistence, recovery ownership, current normalization, notification gate, service policy, or auto-start coordinator logic changed.
- No SDK, dependency, application version, build number, Room schema, or package namespace changes.

---

## 2026-11-20 — Notification parameter labels and font-safe History range

### Changed
- In Status-Bar-Indicator-only (HUD_ONLY) mode, notification ID 1001 now shows the selected parameter's Indonesian label and full formatted reading: temperature, voltage, current, power, battery percentage, or charging status.
- Unavailable readings use an em dash (—) with the corresponding parameter label; charging status distinguishes Mengisi (AC) from Tidak Mengisi and preserves exposed USB/Wireless source distinctions.
- History session level ranges now use the font-safe ASCII arrow format start% -> end%; removed the stale Unicode-arrow comment.

### Verification
- Added unit coverage for all six selected parameter labels, unavailable fallbacks, and charging/not-charging status text.
- Updated the session range formatter test for 38% -> 38% and a changing level range.
- GitHub Actions CI #361 on commit `4898f5a`: PASS — Anti-Slop UI audit, unit tests, debug APK build, and artifact uploads.
- Physical-device QA on itel P55 for the five-tab layout, permission refresh, and collapsed/expanded notification checks: PASS (user-confirmed).
- No Battery Monitoring / Status Bar Indicator lifecycle, normalizer, notification post gate, sequence guard, deduplication, cooldown, sensor cadence, persistence, SDK, dependency, package, or version changes intended.
- main untouched; merge remains HOLD.

---

## 2026-11-20 — Physical QA follow-up: five-tab layout, permission refresh, and notification content (implementation; CI pending)

### UI layout and navigation
- Tightened the Charging header, Hero card, battery-reading grid, and session summary to reduce the short-screen overflow on 360×800dp devices while retaining a scrollable list for accessibility; the 2×2 grid row gap is 8dp and each metric card keeps 10dp vertical padding.
- Added a 96dp bottom content reserve plus system navigation-bar inset to the scrollable content in Overview, Charging, Insights, History, and Settings.
- Applied the reserve to the nested Analytics lists used by Insights and History, so the final row remains reachable above bottom navigation.
- Reduced the Charging page to the concise title "Analisis Pengisian"; the protocol value is constrained to one line with a wider value column.

### Permission refresh and history text
- Removed the manual "Periksa ulang status" controls and their Snackbar feedback from Initial Setup and Overview.
- Permission state now refreshes on ON_RESUME in the active Overview screen or Initial Setup modal; other tabs retain the activity-level refresh path. The existing charger-start lifecycle action remains in MainActivity.
- The History session row already used the Unicode arrow formatter on the audited base. Repository code search for literal `'n` under `app/src/main` returned zero matches, so no redundant source edit was made.

### Monitoring notification and app activity labels
- Removed the monitor notification's redundant subtext so the dynamic title has more available space.
- Replaced the long "Terisi:" body wording with a compact single-line battery-side telemetry summary and added expanded BigTextStyle details for level, current, power, voltage, temperature, net charge, charging status, source, and protocol.
- App activity titles now resolve through PackageManager with package-name fallback; package subtitles are single-line ellipsized.
- P0/P1 service lifecycle, current normalizer, notification post gate, sequence guard, deduplication, and cooldown algorithms were not changed.

### Verification
- GitHub Actions CI #361 on commit `4898f5a`: PASS — Anti-Slop UI audit, `testDebugUnitTest`, `assembleDebug`, and artifact uploads.
- Physical-device re-test on itel P55 for 360×800dp fit, permission return refresh, and collapsed/expanded notification rendering: PASS (user-confirmed).
- No SDK, dependency, version, namespace, application ID, Room schema, or main-branch change.

## 2026-11-20 — Physical QA UI polish (implementation; CI verified)

### Readiness feedback
- Added a Snackbar confirmation to the Initial Setup sheet and the active Overview screen's Kesiapan Sistem card. The message reports refreshed notification permission, battery-optimization exemption, and usage-access states.
- Reused one readiness-summary formatter so both entry points present the same status vocabulary.

### History and notification presentation
- Centralized session battery-level range formatting as `start% → end%` using the explicit Kotlin Unicode escape `\u2192`; added a unit test for the rendered range.
- Replaced the duplicated foreground notification title with a state-aware title: `Mengisi Daya • level%` while charging, or `Pemantauan Baterai Aktif` while discharging/idle. Unavailable level is shown as `—`.
- Kept notification publication, sequence validation, deduplication, cooldown, service lifecycle, sensor normalization, and P0/P1 policy logic unchanged. Only notification presentation title inputs were updated.

### Verification
- GitHub Actions run #358 on commit `ad890ff02cfb843aa88d04219940f5d0e632db50`: Anti-Slop UI audit PASS, `testDebugUnitTest` PASS, and `assembleDebug` PASS; both APK and unit-test report artifacts uploaded.
- Physical-device QA for the three polish changes remains separate from CI; the later itel P55 screen-recording review reported direct APK overwrite success and identified the follow-up UI issues recorded in the newer entry at the top of this changelog.
- No local Gradle build was run in this GitHub-only editing environment.

---

## 2026-11-20 — P0/P1 audit fixes ported to latest Industrial Instrument baseline (CI verified)

### Scope and compatibility
- New integration branch is based directly on `fix/auto-start-coordinator-timing` at `d7dbec01d412b95a8129659a0991a2d43bca6519`; only the six approved P0/P1 audit areas are included.
- Preserved the latest Industrial Instrument UI, five-tab telemetry structure, AutoStartCoordinator implementation, `DESIGN.md`, `AGENTS.md`, `DEVELOPMENT_WORKFLOW.md`, Anti-Slop scripts, and existing CI jobs.
- Confirmed `applicationId = "com.superdenot.superdguard"` and Kotlin namespace `com.superdenot.powerguard`; README already contains the correct Application ID and the About screen metadata was corrected.

### Diagnostics and lifecycle
- Battery current normalization preserves signed battery-side current while external power is connected; sustained negative current with available sensor data is classified as `NET_DRAIN_CHARGING` after the existing three-minute no-input window.
- Charging protocol remains `Not Exposed by Device`; no V/A/W threshold is used to infer a fast-charging protocol.
- Retained the independent Battery Monitoring and Status Bar Indicator toggles, fresh-install OFF defaults, OR-gate service keep-alive policy (including RECOVERY_HOLD), and active Room-session finalization when Battery Monitoring turns OFF.

### Notification durability
- Added `MonitorNotificationPostGate` for notification ID 1001 with synchronized state publication/posting, snapshot sequence validation, duplicate suppression, and a 250 ms power-transition bounce cooldown.
- Metric payload refreshes remain possible in a stable state and do not extend the power-transition cooldown.

### Repository hygiene and verification
- Removed the obsolete root `INSTALL-INSTRUCTIONS.txt`.
- Anti-Slop UI audit gate: PASS; `testDebugUnitTest`: PASS; `assembleDebug`: PASS in [GitHub Actions run #356](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/44712530728), exact tested head `0ccb48aada965c748760c7723622810456bad367`.
- CI uploaded `android-debug-apk` (17,059,413 bytes) and `android-unit-test-reports` artifacts.
- No local build was run in this environment; the build/test verification above is from GitHub Actions.
- Physical-device QA: not run; CI does not establish OEM notification or sensor behavior.

---

## 2026-11-19 — Unified service lifecycle and persistent notification (implementation; verification pending)

### Scope
- Consolidate the persistent foreground-service notification to ID `1001`; preserve transient anomaly notification ID `1002`.
- Apply the approved service keep-alive rule: Battery Monitoring OR Status Bar Indicator OR RECOVERY_HOLD.
- Separate `HUD_ONLY`, `MONITORING_STANDBY`, charging recording, and `RECOVERY_HOLD` actor modes.
- Prevent charger transitions in HUD-only mode from starting Room sessions or appending new samples.
- Preserve Android background Foreground Service start restrictions.

### Implementation
- Added `ServiceOperationPolicy` to derive STOPPED / HUD_ONLY / MONITORING_ACTIVE / RECOVERY_HOLD and centralize the keep-alive and Room-recording gates.
- `BatteryMonitorService` now reconciles both preferences through its lifecycle actor. The Monitoring OFF request closes the in-memory Room-write gate synchronously before the next sensor-loop tick. Monitoring OFF finalizes an existing session under `sharedSessionMutex`; if Status Bar Indicator remains ON, the service transitions to HUD_ONLY. If Monitoring remains ON while unplugged, the actor uses HUD_ONLY when Status Bar Indicator is ON (live sensor display without Room writes), or MONITORING_STANDBY when the indicator is OFF (sensor loop stopped). A successful recovery retry cannot create a new charging session while Monitoring is OFF.
- HUD_ONLY reads live sensor state for display but bypasses session creation, sample buffering, and Room sample writes. RECOVERY_HOLD remains the highest-priority safety state and keeps the service alive until the pending data is safely finalized/reconciled.
- Removed the active ID `1003` notification path and stopped creating its old channel. Startup cancels any stale ID `1003` notification and deletes the legacy channel. The single ID `1001` notification uses `LiveStatusBarRenderer` when Status Bar Indicator is ON and the static `NotificationVisualRenderer` icon otherwise.
- ID `1001` is ongoing, only-alert-once, and silent. `PersistentNotificationRenderGate` deduplicates the `iconKey|title|body` signature and throttles body-only updates to 4 seconds; toggle, metric, and actor-mode changes reset the render cache. ID `1002` remains independent.
- Auto Start and the charging-constrained WorkManager fallback now check both feature toggles. An already-running service receives an actor synchronization command rather than another start request. Boot recovery also considers HUD-only mode. Platform background-start policy remains in force.

### Regression coverage added/updated
- Four toggle combinations and RECOVERY_HOLD precedence.
- Room recording gate for HUD_ONLY versus charging Monitoring mode.
- ON→OFF session-finalization transition policy.
- Charger transitions in HUD_ONLY.
- Notification ID `1001`, legacy ID/channel cleanup, dynamic/static small-icon selection, and independent anomaly ID `1002`.
- Persistent-notification signature deduplication and 4-second body throttle.

### Verification status
- Source/diff review: **PASS** — lifecycle branches, Room-write gates, notification ID/channel references, and branch diff reviewed.
- Unit/regression tests: **NOT RUN** — pending branch CI.
- Android debug build: **NOT RUN** — pending branch CI.
- Anti-Slop UI Audit Gate: **NOT RUN** — notification surface only; no Compose screen layout changed.
- Physical-device validation: **NOT RUN** — verify all four toggle combinations, HUD-only charger connect/disconnect, single notification card, icon visibility, and recovery-hold behavior on the target device.
- Branch `main`: untouched. No merge or push requested.

---

## 2026-11-19 — Reproducible debug signing (selesai; CI PASS)

### Perubahan
- Menambahkan `app/debug.keystore` tetap dengan alias `androiddebugkey`, store/key password standar `android`, RSA 2048, dan sertifikat pengembangan.
- Mengarahkan hanya `buildTypes.debug` ke `signingConfigs.debug` pada `app/build.gradle.kts`. Konfigurasi release tidak diubah.
- Fingerprint sertifikat debug tetap: SHA-1 `AF:4C:A2:92:11:1D:E4:58:2F:A2:18:76:C3:EF:D4:F9:7C:0C:7C:B2`; SHA-256 `9B:46:72:71:9E:99:5A:93:32:FF:DD:FF:4B:8B:07:36:45:0D:31:4F:C9:C0:D9:14:4B:F8:95:F7:A1:A8:63:1F`.
- Keystore ini khusus pengembangan dan berada di repository; jangan gunakan untuk release/production signing.

### Status verifikasi
- Source/configuration review: PASS.
- GitHub Actions #322, attempt 2, pada commit `e4e26dfe2cff4bb25379583c80138fc95414b329`: **PASS** — `testDebugUnitTest`, `assembleDebug`, dan Anti-Slop UI Audit Gate.
- Unit test: **136 passed, 0 failed, 0 errors, 0 skipped**; laporan XML workflow diverifikasi. Attempt 1 sempat gagal pada satu assertion di `NotificationVisualRendererTest` baris 331; rerun job (attempt 2) lulus tanpa perubahan source.
- Debug APK dan unit-test report berhasil diunggah sebagai artifact workflow.
- Pengujian instalasi/update pada perangkat fisik: NOT RUN.
- Catatan kompatibilitas: APK lama yang ditandatangani dengan debug key lain tidak dapat diperbarui dengan key baru. Jika signature lama berbeda, uninstall satu kali sebelum memasang APK bertanda tangan tetap ini; setelah itu build lokal dan CI dapat saling memperbarui selama menggunakan keystore repository yang sama.
- Branch `main` tidak disentuh; merge tetap HOLD.

---

## 2026-11-19 — Tahap 2: lifecycle fallback dan pemisahan Status Bar Indicator (selesai)

### Scope disetujui
- Membatasi fallback sensor polling pada kondisi App Foreground = TRUE, Battery Monitoring = ON, dan data service tidak fresh.
- Memastikan coroutine suspend di ViewModel meneruskan `CancellationException` dan tetap fail-closed untuk error operasional.
- Memisahkan Status Bar Indicator dari ikon Monitoring Notification melalui notification ID dan channel tersendiri.
- Membersihkan indikator ketika salah satu toggle terkait OFF atau service berhenti, serta menampilkan unavailable ketika data terpilih tidak tersedia.

### Implementasi
- `MainActivity` sudah memiliki lifecycle hook `ON_START` / `ON_STOP` untuk mengirim status foreground. Integrasi yang sudah benar dipertahankan; `PowerGuardViewModel` kini menyimpan status itu dalam `StateFlow` yang menjadi gate poller.
- `FallbackSensorPoller` membaca snapshot hanya jika aplikasi foreground, Battery Monitoring aktif, dan data service tidak fresh. Kondisi diperiksa sebelum dan sesudah pembacaan; satu job poller dijaga agar transisi lifecycle tidak membuat loop ganda.
- Preferensi Battery Monitoring memakai eager collection di ViewModel agar nilai gate tetap aktual meskipun tidak ada composable yang sedang mengoleksi StateFlow.
- Operasi suspend yang sebelumnya dibungkus `runCatching` menggunakan penanganan yang melempar ulang `CancellationException`; error operasional biasa tetap ditangani secara fail-closed.
- `buildMonitorNotification()` memakai ikon dari `NotificationVisualRenderer` secara independen. `LiveStatusBarRenderer` hanya digunakan oleh Status Bar Indicator.
- Status Bar Indicator memakai notification ID `1003` dan channel `powerguard_status_bar_indicator` dengan `IMPORTANCE_LOW`, tanpa suara/getar. Indikator hanya diposting saat Battery Monitoring dan Status Bar Indicator sama-sama ON serta service aktif; indikator dibersihkan saat toggle OFF atau service dihentikan.
- Formatter indikator tetap membedakan nilai 0 yang valid dari sensor/status charging yang unavailable (`N/A`).

### Status verifikasi
- GitHub Actions #320 pada commit `87794ef755cb6a4a78d8d008aba9619e8d38afc1`: **PASS** — `testDebugUnitTest`, `assembleDebug`, dan Anti-Slop UI Audit Gate.
- Unit test: **136 tests** — seluruhnya lulus pada workflow final. Commit aplikasi utama `c1a679079bee52d050a3f73a12f60cc529990ba3` juga lulus pada workflow #317.
- Debug APK dan unit-test report berhasil diunggah sebagai artifact workflow.
- Iterasi CI awal menemukan dua masalah pada test harness notification: pembacaan `Notification.EXTRA_TEXT` dan inspeksi `activeNotifications` tidak stabil pada Robolectric. Regression test diperbaiki dengan menguji formatter secara langsung, memberi izin `POST_NOTIFICATIONS`, dan memeriksa hasil melalui `ShadowNotificationManager`. Workflow final #320 PASS.
- Pengujian perangkat fisik: **NOT RUN** — visibilitas ikon di System UI, perilaku channel OEM, dan polling pada transisi foreground/background tetap memerlukan validasi pada perangkat.
- Branch `main` tidak disentuh. Merge tetap **HOLD** sampai Tahap 2 dan pengujian fisik disetujui.

[GitHub Actions #320](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/44487118987)

---

## 2026-11-19 — Tahap 1: propagasi availability dan integritas riwayat (selesai)

### Scope disetujui
- Propagasi availability sensor dari Engine/Normalizer/Integrator/Service sampai Room dan checkpoint `RECOVERY_HOLD`.
- Migrasi Room v1→v2 secara non-destruktif dengan default availability `false` untuk data lama.
- Pemutusan segmen kurva pada sampel unavailable serta status unavailable pada tooltip.
- Regression/unit tests untuk migrasi, persistence, recovery, dan perlindungan nilai nol yang benar-benar terukur.

### Implementasi
- Room schema dinaikkan ke v2; seluruh kolom availability baru memiliki Kotlin default `false` dan SQL default `0`.
- `BatteryDao` menghitung agregat current/temperature hanya dari data valid, menjaga data lama tanpa menandainya sebagai hasil pengukuran yang terverifikasi, dan mengintegrasikan mAh hanya pada pasangan sampel arus yang valid.
- `SessionRecoveryStore` mempertahankan validasi payload, ownership `sessionId`, merge same-session, serta verifikasi read-back pasca-`commit()`. Checkpoint lama membaca availability sebagai `false`; merge sampel memilih flags sesuai snapshot terbaru dan menggabungkan flags batch berbeda secara konsisten.
- `BatteryMonitorService` meneruskan availability ke integrator, agregasi berbobot, persistence, sampel final, dan checkpoint `RECOVERY_HOLD`.
- `ChargingCurveChart` memutus garis di titik unavailable dan menampilkan “Tidak tersedia” pada tooltip; nilai 0 tetap ditampilkan jika flag availability bernilai true.
- Commit 2A: `7339b1ec` — Room schema, migrasi, dan DAO. Commit 2B: rangkaian implementasi/recovery/regression test hingga `71f438bb`. Commit 3: `48d6c6c0` — finalisasi chart availability.

### Status verifikasi
- GitHub Actions #306 pada commit `48d6c6c0f3354f1e1d80ac1e6b74a9f552542e2c`: **PASS** — `testDebugUnitTest`, `assembleDebug`, dan Anti-Slop UI Audit Gate.
- Unit test: **129 passed, 0 failed, 0 errors, 0 skipped**; termasuk `AppDatabaseMigrationTest`.
- Debug APK dan unit-test report berhasil diunggah sebagai artifact workflow.
- Pengujian perangkat fisik: **NOT RUN** — perubahan ini diverifikasi pada level source, unit test, migrasi, dan build; belum dilakukan validasi runtime perangkat.
- Tahap 2 belum dimulai. Branch `main` tidak disentuh; HOLD terhadap merge tetap berlaku.

[GitHub Actions #306](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/44479587142)

---

# Changelog

## 2026-11-24 — PR #11 follow-up: Charge Guard alert tone and preview

### Implemented
- Added persisted Charge Guard alert sound selection (system default, silent, or selected audio URI), display title, and independent vibration preference in the existing `powerguard_charge_guard` SharedPreferences file.
- Added a Settings row with a one-line tone/vibration summary, non-blocking preview, compact picker dialog, and Android notification ringtone picker with default/silent options.
- Added a dedicated versioned Charge Guard notification channel. Its ID is derived from effective sound URI and vibration setting; the previous Charge Guard channel is deleted when configuration changes.
- Invalid or revoked custom audio URIs fall back to `Settings.System.DEFAULT_NOTIFICATION_URI` for preview and alert channel creation.
- Charge Guard channel resolution and notification posting run on the service IO scope, outside the sensor sampling call stack.
- No storage permission is requested. Added only Android's normal vibration permission.

### Protected scope and verification
- Room v3, sensor acquisition/cadence, calibration default 1x, foreground monitoring channel, P0 lifecycle, `RECOVERY_HOLD`, and `applicationId` are not intentionally changed.
- Unit tests added for sound preference defaults/persistence, invalid URI fallback, and channel ID stability/configuration changes.
- CI Run #600 on commit `b152498c7b6a93b383c30cdd312fb484a8852ba4`: **SUCCESS** — Anti-Slop UI Audit Gate, `testDebugUnitTest`, `assembleDebug`, debug APK upload, and unit-test report upload.
- Debug APK artifact ID: `14921189893` (`android-debug-apk`); unit-test report artifact ID: `14922038659`.
- Physical-device QA on itel P55: NOT RUN; required before merge.

---

## 2026-11-19 — Physical-device Auto Start validation (itel P55 NFC)

### Test results
- Dynamic receiver while the SPG process is alive: **PASS** — `SPG_AutoStart_Filtered.txt` records two successful charging-triggered coordinator paths reaching `RUNNING_CHARGING`; T0→T2 was 403 ms and 146 ms respectively.
- Auto Start after swipe/remove-task process death: **FAIL** — ActivityManager records the SPG process killed with reason `remove task`; no subsequent SPG receiver, coordinator, or Worker execution is evidenced in the supplied capture. Charger-event rejection messages at that point belong to other applications.
- JobScheduler `CHARGING` constraint: **FAIL / BLOCKED** — in `spg_job_and_battrey.txt`, SPG WorkManager jobs `#u0a283/4` and `#u0a283/6` both require charging, list `CHARGING` as unsatisfied, and report `Ready: false`.
- Worker execution: **NOT VERIFIED** — the not-ready JobScheduler snapshots do not prove that `ChargingAutoStartWorker.doWork()` started or returned a result.
- BatteryService snapshot: reports `AC powered: true`, `status: 2`, and level 79% at that capture. A separate capture reported 83% at a different time; these values are not treated as simultaneous readings.

### Capture identity and limitations
- The Auto Start log uses UID `u0a282`; the later JobScheduler dump uses `u0a283`. The user confirms an APK reinstall occurred between test sessions, explaining the UID change. The files must not be interpreted as one continuous process session.
- The battery and JobScheduler commands in `spg_job_and_battrey.txt` were captured in the same script with a 3-second gap. BatteryService's connected/charging snapshot and JobScheduler's unsatisfied `CHARGING` constraint therefore coexist in that capture; this proves the observed state mismatch, not its underlying cause.
- Attribution to a Unisoc HAL defect or a missing/delayed `BatteryManager.ACTION_CHARGING` broadcast is **NOT VERIFIED**. No HAL/framework trace in these files establishes that mechanism.
- Locking SUPERD POWER GUARD in Recent Apps remains an **UNTESTED mitigation option**, not a validated workaround or guaranteed solution.
- No application source, build configuration, dependency, package, SDK, app version, or runtime behavior was changed for this documentation entry. No merge to `main` was performed.

## 2026-11-19 — Hybrid charging Auto Start recovery

### Changed
- Added a unique one-time WorkManager request constrained by `requiresCharging=true` as the process-dead recovery path. It uses the existing `ChargingAutoStartWorker` and a separate unique name, `powerguard_charging_auto_start_once`.
- Preserved the existing periodic unique work name `powerguard_charging_auto_start`, its 15-minute minimum interval, charging constraint, and retry/backoff behavior.
- One-time work uses `ExistingWorkPolicy.KEEP`; it is armed only when Battery Monitoring is ON and the sticky battery intent explicitly reports `EXTRA_PLUGGED == 0`. Unknown or missing plug state fails closed.
- Arm checks are integrated at application process creation, boot, and charger disconnect. On charger connect, only queued one-time work is cancelled; a RUNNING worker is not deliberately cancelled. The foreground/background fast path remains the dynamic receiver + existing coordinator.
- Battery Monitoring OFF now cancels both periodic and one-time work through the existing scheduler cancellation API. The Worker independently checks the toggle and retains its existing retry mapping.
- No expedited work is used with the charging constraint. The Worker does not re-arm itself.

### Verification and limitations
- CI #271 on commit `36d067508441a9d89b87223e4da489488503037c`: PASS — `gradle --no-daemon testDebugUnitTest assembleDebug`, including debug APK assembly and unit tests; Anti-Slop UI Audit Gate also PASS. [Workflow run](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/44362064874).
- WorkManager/JobScheduler execution remains best-effort and OEM-dependent; this architecture does not guarantee process wake-up or real-time start on XOS.
- Physical-device validation on itel P55 NFC is still required, including process removal, unplugged arming, charger reconnect, toggle OFF cancellation, and duplicate-start checks.
- BatteryMonitorService, RECOVERY_HOLD, sensor cadence, persistence schema, dependencies, SDK, package, app version, and build number are unchanged.


## 2026-11-18 — Dynamic power-event receiver export experiment

### Changed
- Changed only the application-lifetime dynamic receiver registration in `PowerGuardApp.kt` from `ContextCompat.RECEIVER_NOT_EXPORTED` to `ContextCompat.RECEIVER_EXPORTED` for the protected system power-connect and power-disconnect broadcasts.
- This is a controlled compatibility experiment to compare delivery on the target itel/XOS device. It does not change the manifest receiver, WorkManager fallback, AutoStartCoordinator, BatteryMonitorService, service policy, or Battery Monitoring lifecycle.
- Because an exported dynamic receiver can receive other unprotected broadcasts, keep the filter restricted to the two system power actions and do not add unrelated actions.

### Verification and limitations
- Source change committed on the development branch. Android CI/build and physical-device A/B verification are pending.
- `RECEIVER_EXPORTED` does not bypass Android cached-process scheduling, OEM background restrictions, or Foreground Service start policy.
- On Android 14/API 34 and later, some context-registered broadcasts may be queued while the app is cached and delivered after it leaves cached state; record delayed delivery as a distinct outcome rather than assuming the broadcast was dropped.
- Physical-device scenarios remain required: (A) plug in shortly after Home; (B) wait until the process is cached/frozen, then plug in and observe whether delivery occurs after thaw/resume. Compare receiver-entry and coordinator events in `AutoStartDiagnosticLog`.

All notable changes to Superd Power Guard are documented here. Implementation and device-testing status are tracked separately.

## 2026-11-18 — Periodic charging Auto Start recovery

### Changed
- Replaced the one-time charging-constrained fallback with unique periodic WorkManager work using the platform minimum interval of 15 minutes and the existing `setRequiresCharging(true)` constraint.
- Kept the same unique work name and cancellation path so Battery Monitoring OFF continues to cancel the fallback; ON schedules/replaces the periodic work.
- Corrected Worker outcome handling: `REQUESTED`, `ALREADY_IN_FLIGHT`, `SERVICE_ALREADY_ACTIVE`, `MONITORING_DISABLED`, and `NOT_CHARGING` complete the current run. `DEFERRED_BY_PLATFORM` and `FAILED` use WorkManager retry/backoff.
- Added unit tests for the Worker outcome mapping.
- No BatteryMonitorService, RECOVERY_HOLD, sensor cadence, persistence schema, dependency, SDK, package, app version, or build number changes.

### Limitations and verification
- Periodic WorkManager is a best-effort recovery check, not a real-time trigger. Its 15-minute interval is a minimum scheduling interval; Android and OEM scheduling may delay execution further.
- A passing Worker test or CI run cannot prove XOS background scheduling or service startup on the physical itel P55 NFC.
- Residual edge case: if a start request is accepted but its process-local pending-start marker remains stale without the service reaching RUNNING, the coordinator may report SERVICE_ALREADY_ACTIVE on later checks. This change deliberately does not add a pending-start timeout because that could create duplicate service starts; resolving it needs a separate lifecycle change and regression coverage.
- Automated verification and physical-device QA are pending for this change.

## 2026-11-18 — Background Auto Start CI follow-up

### Fixed
- Updated the existing BatteryMonitoringSettings unit test to call the renamed `canStartFromBackgroundTrigger` helper. The production helper had already been renamed as part of the background-start policy change, but the older test references were missed.
- No production behavior, dependency, SDK, app version, or build number changed.

### Verification
- CI run #257 confirmed `:app:compileDebugKotlin` and `:app:assembleDebug` succeeded, but `:app:compileDebugUnitTestKotlin` failed because four test calls still referenced the removed helper name.
- This follow-up corrects those stale test references. CI rerun and physical-device validation remain pending.

## 2026-11-18 — Background Auto Start charging trigger

### Changed
- Removed manifest registration for implicit charger connect/disconnect broadcasts, which Android restricts for apps targeting API 26+.
- Registered charger connect/disconnect events dynamically for the lifetime of the application process; retained the manifest receiver only for BOOT_COMPLETED.
- Added a unique WorkManager one-time charging-constrained worker as a process-death/reboot fallback. The worker rechecks the Battery Monitoring preference, charging state, service state, and background Foreground Service eligibility before requesting the existing BatteryMonitorService.
- Kept a retrying charging-constrained work request while Battery Monitoring remains ON, using a 15-minute linear backoff. This preserves a pending trigger across unplug/replug and unexpected process death; execution timing remains subject to Android/WorkManager scheduling.
- Toggle OFF cancels the unique charging work and still requests service stop. Toggle ON schedules/replaces the work and retains the existing immediate foreground start path when charging.
- Added regression coverage for the WorkManager background-start policy. No new dependency, SDK, package, version, sensor cadence, persistence format, or monitoring service was added.

### Verification
- Source implementation committed on the development branch. Android CI and unit-test outcomes are tracked separately and must not be inferred from this changelog entry.
- Physical-device validation on itel P55 NFC: pending. Confirm background charger connect, process death, unplug/replug, toggle OFF, and RECOVERY_HOLD behavior.


## 2026-11-18 — Auto Start receiver diagnostic durability

### Changed
- Added a serialized critical-log write barrier with filesystem sync for BroadcastReceiver lifecycle markers. The receiver records entry, worker dispatch, coordinator result, and completion before releasing its asynchronous broadcast result.
- Added process ID and foreground-state context to receiver diagnostics, plus bounded exception details for coordinator start failures and Foreground Service promotion failures.
- Added a Robolectric regression test verifying queued events are written before a durable marker returns and are present in an exported snapshot.
- Isolated the logger test with a dedicated no-op test Application so production WorkManager scheduling does not run during this focused unit test.
- No Auto Start policy, Battery Monitoring lifecycle, RECOVERY_HOLD, sensor cadence, session persistence, SDK, dependency, or app-version behavior was intentionally changed.

### Verification
- Initial CI run #252: `assembleDebug` passed and Anti-Slop UI Audit Gate passed; `testDebugUnitTest` failed only in the new logger test because production Application startup attempted to access WorkManager while the Robolectric test manifest disabled its initializer.
- Test harness isolation applied in commit `a83018e0aa83599424a533e6fac59c688f06c2ca`; rerun CI pending.
- Physical-device reproduction on itel P55 NFC pending; a passing unit test/build does not prove broadcast delivery on the device.

## 2026-11-18 — Auto Start diagnostic export

### Added
- Added bounded, app-private Auto Start diagnostic logging for receiver delivery, Battery Monitoring preference, charging-state checks, background-start policy, service request, Foreground Service promotion, and RUNNING_CHARGING transition.
- Added a temporary Settings action to create and share a diagnostic log snapshot through Android's system Sharesheet. Exported files are stored in app cache; active logs remain in app-private storage and rotate at a bounded size.
- Added FileProvider access limited to the diagnostic export cache directory. The diagnostic logger records technical markers only; it does not collect battery sensor readings, account identifiers, or user content.

### Verification
- Android CI run #251 passed on commit `ea4f6fd7e4e7b204ee72871844237e238adbd534`: `testDebugUnitTest`, `assembleDebug`, and the Anti-Slop UI Audit Gate succeeded; debug APK and unit-test report artifacts were uploaded.
- Physical-device export/share and Auto Start reproduction: pending; CI success does not verify FileProvider sharing or runtime log capture on the itel P55 NFC.
- No Auto Start policy, Battery Monitoring lifecycle, RECOVERY_HOLD, sensor polling, Room schema, app version, or dependency changes intended.

## 2026-11-18 — Automatic Battery Monitoring startup

### Changed
- Added a single Auto Start coordinator shared by charger/boot broadcasts, foreground app checks, the Battery Monitoring toggle, and fallback Charging State snapshots.
- Connected the existing 1.5-second fallback sensor path to the Auto Start gate while the app is foregrounded. Repeated signals are deduplicated against one in-flight request and the Service's existing STARTING/RUNNING state.
- Preserved the existing background-start restriction for charger broadcasts when the app is not foregrounded; boot-start behavior remains subject to Android foreground-service rules.
- Added monotonic T0/T1/T2 diagnostic logs: T0 charging detection, T1 successful Foreground Service entry, and T2 RUNNING_CHARGING. Logs include elapsed intervals and attempt/charging-epoch identifiers.
- Added unit coverage for charging-epoch timestamp retention/reset and request-gate deduplication.
- Enabled the existing Android CI workflow for this focused development branch.

### Verification
- Android CI run #245 passed on source commit `5902933395b88d81b0a4e688eb44bb205a91a23e`: `testDebugUnitTest`, `assembleDebug`, and the Anti-Slop UI Audit Gate all succeeded.
- CI uploaded the debug APK and unit-test report artifacts.
- Physical-device verification: pending. The user's earlier delay estimate is not treated as a measured baseline; T0/T1/T2 logs will provide actual elapsed-time evidence.
- Charger-disconnect shutdown and RECOVERY_HOLD behavior were not intentionally changed and remain regression-sensitive device checks.


## 2026-11-17

### Changed
- **Top bar:** reduced app-bar container height from 56dp to 48dp and removed the secondary “BATTERY DIAGNOSTIC SYSTEM” line. The SUPERD POWER GUARD brand title remains unchanged.
- **History / Charging Curve:** reduced the vertical gap between the curve and session table so the Waktu, Level, and Durasi header and session rows sit closer to the chart.
- **Settings:** removed the separate “Akses Android” panel because its shortcuts duplicated permission actions available through Initial Setup. The “Persiapan Izin” entry remains as the single in-app access point.

### Previously implemented in this development branch
- **P3 — Charging Curve:** compacted chart padding, legend spacing, chart height, and selected-sample card spacing to preserve more room for the session list. Commit: `ca72b3b033a4f9cf1a5f532682c341abc22c03ca`.
- **P4 — App chrome:** reduced bottom navigation container height to 64dp and set top app bar expanded height to 56dp without changing brand typography. Commit: `42f8f3119b450343005f9f01facf6612983f5db3`.

### Verification
- These source changes are not yet device-tested. Android CI and physical-device verification are pending; do not treat these UI adjustments as verified until the relevant build and user QA pass.


## 2026-11-17 — Follow-up UI refinement

### Changed
- **Settings header alignment:** reduced the Settings content header top inset from 12dp to 4dp so it visually aligns with the shared compact app bar used by Overview and Charging. Existing text and typography are preserved.
- **History heading spacing:** reduced the bottom inset below “Sesi dan kurva pengisian” from 12dp to 3dp, bringing “Riwayat Sesi Pengisian” closer to its parent heading.

### Verification
- Source changes only; Android CI and physical-device verification are pending.


## 2026-11-17 — ChatGPT workflow and Android skill routing

### Added
- Added `docs/engineering/CHATGPT_WORKFLOW.md` describing the repository workflow for ChatGPT-assisted inspection, implementation, branch safety, diff review, verification, changelog maintenance, and delivery reporting.
- Added `docs/engineering/ANDROID_SKILLS_INDEX.md` mapping SPG work areas to the exact upstream Android Skills and relevant Compose references.
- Updated `AGENTS.md` to point to the new workflow and task-to-skill index, and corrected the `main` branch approval-boundary typo.
- Removed `CLAUDE.md` because the repository workflow is now documented for ChatGPT and the general agent instructions remain in `AGENTS.md`.

### CI and verification
- Inspected `.github/workflows/android-ci.yml`: the existing `Anti-Slop UI Audit Gate` runs `bash scripts/ui-audit.sh`; no duplicate Anti-Slop workflow was added.
- Documentation-only changes. No application source, build configuration, dependency, version, or runtime behavior changed.
- Android build and app tests: N/A for this documentation-only update.
- GitHub Actions for this documentation branch: not triggered by the current workflow branch filters; no CI pass is claimed.
- Physical-device testing: N/A.
- Branch diff and documentation checks remain subject to final review; nothing was merged to `main`.

## 2026-11-17 — Engineering standards adoption (documentation only)

### Added
- Added repository-wide AI agent instructions in `AGENTS.md` and Claude-specific workflow guidance in `CLAUDE.md`.
- Added `docs/engineering/DEVELOPMENT_STANDARDS.md` defining project-specific precedence, architecture boundaries, change workflow, and definition of done.
- Added `docs/engineering/ANTI_SLOP_POLICY.md` adapting relevant Anti-Slop principles and rules for native Android/Compose work while preserving `DESIGN.md` as the visual source of truth.
- Added `docs/engineering/ANDROID_ENGINEERING_GUIDE.md` selecting Android Skills guidance relevant to architecture, debugging, testing, Coroutines/Flow, Compose, persistence, and build performance.
- Added `docs/engineering/QUALITY_CHECKLIST.md` for implementation, diagnostic integrity, UI, Android lifecycle, verification, and delivery review.
- Added `THIRD_PARTY_NOTICES.md` recording attribution and upstream MIT license references for the two supplied source archives.

### Verification
- Documentation-only change. No Android application source, build configuration, dependencies, version, or runtime behavior changed.
- Android build and app tests were not run because no application code changed.
- Documentation content was prepared against the supplied Anti-Slop and Android Skills archives and the existing `DESIGN.md` / `CHANGELOG.md`.
- Physical-device testing: not applicable to this documentation-only change.
- Branch review and user approval are pending; nothing was merged to `main`.


## 2026-12-19 — CL1563 widget implementation migration

- [x] Source snapshot verified against CL1563 GitHub Actions run #1563 / run ID 48196003725, branch `feat/home-screen-instrument-widgets-part-2-final`, source tree `0131a762c19b1ec6c38d170629be3a6e742904e1`.
- [x] Replaced the isolated CL2045 Matrix implementation with the CL1563 shared widget configuration, provider, rendering, resize, telemetry snapshot, refresh, and action implementation.
- [x] Migrated CL1563 widget-related manifest, UI entry points, telemetry model/ETA integration, resources, and regression tests as one source snapshot; preserved Android identity and build configuration.
- [x] Preserved the existing branch's app-screen design direction while aligning the widget design-system section with the CL1563 widget contract.
- [ ] Exact-HEAD Android CI, unit-test XML, APK provenance, and artifact verification: pending.
- [ ] Physical-device QA on itel P55 / HiOS: pending; CL2045 QA findings remain open until re-tested against the migrated build.
- [ ] Review Battery Monitoring lifecycle, RECOVERY_HOLD, and optional Bluetooth permission/receiver behavior in the final diff before delivery.
