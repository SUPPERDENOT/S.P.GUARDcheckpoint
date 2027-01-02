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

Tactical HUD Status Strip contract: both telemetry rows fill the complete available text slot and are center-aligned on 2×1, 3×1, and 4×1. The slot is full-width on 2×1 with symmetric 8dp insets, and uses 0dp + weight=1 between the left battery group and the fixed 48dp Gear target on 3×1/4×1. Row 1 carries canonical status, signed current, and temperature; unavailable current/temperature collapse to one em dash. Row 2 carries signed power and voltage, plus charging ETA only while a valid charging estimate is available. ETA text and its separator are both GONE otherwise. Telemetry font sizes increase monotonically (9.5sp / 10.5sp / 13sp); percent sizes remain 14sp / 15sp / 21sp, with 2×1 percent hidden. 3×1 percent keeps its 6dp left inset while Tank is hidden; both wider tiers reserve exactly 48dp at the right for Gear.

# SUPERD POWER GUARD — UI Design System

Version: 1.0
Direction: Industrial Instrument
Scope: Android app screens and Home-Screen Instrument Widgets (2×2, 4×1, 4×2). Notification visuals and the Status Bar Indicator renderer remain separate surfaces.

## Product character
A precise, calm battery diagnostic instrument. The interface should feel engineered and trustworthy, not like a generic fintech dashboard or a decorative gaming HUD. Show measured facts first; label estimates and unavailable values honestly.

## Visual language
- Canvas: warm ivory `#F4F0E7`.
- Primary surface: paper `#FFFCF6`.
- Secondary surface: mineral `#E9E3D8`.
- Main text: graphite `#252923`.
- Secondary text: slate `#62665F`.
- Primary action / instrument accent: safety orange `#D96B2B`.
- Positive state: restrained deep green `#39765B`.
- Caution: ochre `#A87524`.
- Anomaly: brick red `#B8473D`.
- Avoid neon cyan/green, pure-black panels, decorative gradients, glowing borders, and color as the only status cue.

## Layout and hierarchy
1. Each screen has one clear page title and one concise purpose statement.
2. The most decision-relevant battery value is the visual anchor.
3. Related measurements are grouped by diagnostic meaning, not placed in equally weighted generic cards.
4. Use consistent 8dp spacing increments, 16–20dp screen gutters, and 12–16dp component radii.
5. Prefer flat paper surfaces, thin neutral dividers, and selective borders over nested cards.
6. Avoid horizontal layouts that force small labels or clipped values on narrow phones.
7. Touch targets must be at least 48dp; body copy should remain comfortably readable.

## Home-Screen Instrument Widgets

Home-screen widgets are bounded Industrial Instrument surfaces with four distinct roles and strict HiOS-calibrated resize envelopes (`360dp` portrait 4-column grid):

- **Surface, Rim & Contrast Rules:**
  - Use one `20dp` outer surface with an `8dp` content inset; do not stack an independently filled inner tile. The optional `List Tema` is a crisp `1.5dp` vector rim tinted from the selected accent palette; `Tanpa List` removes it. No raster corner brackets, top handle, shadow blobs, or decorative glyph-shadow layer. At `0%` opacity the fill alpha is exactly zero; only the explicitly selected vector rim may remain.
  - Use deterministic widget text polarity: primary `#F8FAFC` and secondary `#CBD5E1` on dark surfaces (including dark `Follow App`); primary `#0F172A` and secondary `#334155` on light surfaces (including light `Follow App`). Below `45%` opacity (`1–44%`), apply a deterministic background scrim and high-contrast accent variant without adding black glyph shadows to text.
- **Interaction & Refresh Lifecycle:**
  - Telemetry labels and values are passive. The widget root has one configured Card Tap Action, including `Nonaktif`; when Off is selected the root has no click `PendingIntent`. Tactical HUD Gear is hidden at compact 2×1; at 3×1 and 4×1 it retains its `48×48dp` target and dedicated right-side reservation. Bento Refresh and Gear retain compact `24×36dp` targets within its fixed 2×3 header. The Gear reopens settings for the exact `appWidgetId`.
  - Keep `updatePeriodMillis=0`. Refresh only from observed snapshot changes, explicit Bluetooth connection/battery events, app resume, widget configuration open, or the Hub's explicit Refresh action. Clean up per-widget state in `onDeleted`.

- **1. Tactical HUD — Capsule Status Strip (2×1 to 4×1, adaptive two-row metrics):**
  - Metadata remains `resizeMode="horizontal"`, `widgetFeatures="reconfigurable"` (API 28+), and `configure="com.superdenot.powerguard.ui.widget.WidgetConfigActivity"`. Default remains 4×1 with a 48dp capsule root.
  - Width tier candidates: 2×1 below 200dp, 3×1 from 200–294dp, and 4×1 at 295dp or wider. These thresholds are initial candidates and explicitly await physical launcher calibration on itel P55.
  - API 31+ resolves the current orientation from `OPTION_APPWIDGET_SIZES`; a single valid size is used directly, multiple entries select the best orientation match deterministically, and null/empty lists fall back safely. Before API 31, use `MIN_WIDTH` in portrait and `MAX_WIDTH` in landscape.
  - At 2×1, the tank, battery percentage, and Gear are all `View.GONE` in both runtime `RemoteViews` and configuration preview. Reclaim the Gear reservation and retain only an `8dp` trailing inset alongside the `8dp` leading inset. Use full canonical status labels (`Charging`, `Discharging`, `Full`, `Not Charging`, `Unknown`) at every tier; never shorten a status label. Keep ETA as a complete compact value (`~1j20m`) without clipping; shared ETA calculation remains unchanged.
  - At 3×1, tank remains hidden while percentage and Gear remain visible; both metric rows use weighted slots and Gear is the fixed right boundary. At 4×1, tank, percentage, and Gear remain visible. Electrical unit labels use one spaced convention (`mA`, `W`, `V`, `°C`).
  - OEM launcher support for the reconfiguration feature flag and configure flow is not guaranteed; verify resize, reconfigure, and exact-widget settings reopening on the physical itel P55 / itel OS launcher.

- **2. Precision Telemetry — Tank Gauge Split Card (fixed 2×2):**
  - Contract: `resizeMode="none"` remains locked; no vertical resize or 2×3/2×4 adaptive behavior is claimed. The 2×2 layout uses a 34dp header, 14dp timestamp footer, and a host-aware tank bounded to 42×76dp through 60×112dp (ratio 0.50–0.60). The gauge targets 82% of body height, clamped to the bounded envelope; width reservation preserves at least 46dp for the left telemetry slot at the 104dp basis.
  - Runtime XML keeps the gauge container at `match_parent` body height with 4dp top/bottom margins; the bitmap ImageView uses `wrap_content`, `adjustViewBounds`, `fitCenter`, and 60×112dp maximum bounds. API 30 uses intrinsic bitmap sizing; API 31+ additionally applies RemoteViews layout dimensions behind an S-version guard.
  - Preserve the strict two-column composition: the left telemetry stack carries SPG BATERAI, the sole primary battery percentage, charge status, signed current, temperature, voltage, power, charging ETA when a valid estimate exists, and SOH; the right column carries only the upright battery-level tank. The header uses a 34dp height, 10dp start inset, 6dp top padding, and a 28×28dp Gear target; the lower telemetry column retains its 5dp start inset. The timestamp remains centered in a 14dp footer and is translated upward 3dp. The left telemetry column uses two weighted FrameLayout spacers (middle 0.8, bottom 1.2): percentage and canonical charge status at the top, a dedicated 1dp divider immediately below status with a 3dp top gap, then four RemoteViews-safe horizontal LinearLayout rows with a fixed 6dp sign cell and a wrap-content number-plus-unit TextView (the GridLayout attempt was rejected by preview-tree and native measurement tests), optional ETA immediately below the rows, and SOH at the lower edge. Numeric signs/values use 9dp bold at host heights ≥180dp and 8.5dp bold below; units/labels use sans-serif-medium with 0.89× / 0.94× secondary text and tabular numerals. When current is non-numeric/unavailable, the 6dp sign/value row is GONE and a separate full-width 8dp regular “Menghitung...” line starts at the left-column origin; the preview keeps this line GONE. Temperature numeric spans use four theme-aware levels (<39°C normal, 39–<41°C warm, 41–<45°C hot, ≥45°C extreme), while the °C unit stays muted; null/invalid values remain an em dash in the normal color. Charging hero numerals use fixed soft green independent of thermal/bottle overrides; the percent glyph retains its separate 0.56× pale span. ETA is visible only for Charging with a positive snapshot estimate and is formatted locally as ETA ~Xm or ETA ~XjYm (whole hours omit 0m). The divider remains accessibility-hidden and passive; at temperature ≥41.0°C its color changes to the theme's thermal amber without changing electrical-status text color. The main text column retains 4dp top and bottom padding. Root-relative SOH/footer measurements include the footer's -3dp translation. Runtime and preview keep matching row order and spacing. Battery percentage uses a SpannableString hero: 18dp / 0.56× on the 104×110dp fallback, 24dp / 0.56× below 180dp host height, 30dp / 0.56× at 145×185dp, and 34dp / 0.56× at 160×185dp; the percentage span is bold and uses explicit dark/light contrast colors. The compact status prefix uses a measured bullet • only when it fits the actual left telemetry slot on one line. List Ganda adds 3dp start only inset to Precision BATERAI content only; top/bottom content padding and shared frame rendering remain unchanged.

- **3. Telemetry Matrix — Configurable Metric Grid (`2×2` to `4×2`, Locked Two Rows):**
  - Metadata bounds: `resizeMode="horizontal"`, `minResizeWidth="180dp"`, `minResizeHeight="110dp"`, `maxResizeWidth="360dp"`, `maxResizeHeight="134dp"`, `targetCellWidth="3"`, and `targetCellHeight="2"`.
  - Show all 2–4 user-selected metrics in saved ^ / v order at 2×2, 3×2, and 4×2. Two metrics use Hero mode: stacked in one column at 2×2, two columns at 3×2/4×2. Three metrics use a vertical divider across the upper pair plus a horizontal divider above the full-width lower metric; four metrics use a cross divider.
  - Keep the header plain (~ DIAGNOSTIK left, 48×48dp Gear right), with no status pill, percentage, or ETA. The HH:mm snapshot stamp is centered at the bottom. Do not add rounded sub-tiles inside the widget.
  - Non-Hero 2×2 only: use `Hitung…` for the active ETA calibration placeholder, retain full `Menghitung...` on 3×2 / 4×2 and 2×2 Hero, and use value candidates `13/12/11/10sp` (10sp floor). Apply 3dp horizontal padding per metric cell side (6dp total); 3×2 / 4×2 remain 5dp per side and Hero retains its dedicated 8dp padding.
  - Resolve fill and border from one DIAGNOSTIK-only 20dp outer-radius token and current widget bounds. List Tipis and List Gradasi use a 1.5dp outer stroke; List Ganda uses a 1.5dp outer stroke, 2.75dp clear gap, and 1dp inner stroke at 60% alpha. Tanpa List has no border and keeps the same fill clipping radius.
  - Render a 0.75–1dp solid-accent divider using the same theme accent as the Gear/frame; its slot remains INVISIBLE in RemoteViews and alpha-zero in the Compose preview when Tanpa List is selected. Background opacity affects fill only.
  - Hero values use deterministic SP candidates measured with TextPaint against the actual column width and system fontScale; paired Hero values differ by at most 2sp. Labels avoid duplicated units (Tegangan, Suhu, SOH, Daya). ETA slots remain separate and always show the appropriate active/fallback subtitle.
- **4. Bento — Device & TWS Battery Hub (`3×2` to `4×2`, Locked Two Rows):**
  - Metadata bounds: `resizeMode="horizontal|vertical"`, `minResizeWidth="180dp"`, `minResizeHeight="110dp"`, `maxResizeWidth="360dp"`, `maxResizeHeight="148dp"`.
  - Header title adapts to width: `PERANGKAT & TWS` below 4 columns (`3×2`) and `PERANGKAT & AKSESORIS` at 4+ columns (`4×2`). Display the snapshot timestamp (`HH:mm`) beside the `48dp` Refresh target and `48dp` gear target.
  - Show phone battery percentage/status in a `56–64dp` ring and up to two configured companion metrics (omitting `SOH --%` when SOH is unavailable), plus connected Bluetooth accessories with `40–44dp` rings, category icons, and names. Require `BLUETOOTH_CONNECT` on Android 12+ and show `Izinkan Bluetooth untuk memantau TWS` when permission is missing.
- **ETA & Bluetooth Provenance:**
  - Charging ETA consumes the resolved service ETA or a positive OS-provided estimate; battery ETA uses design capacity × level and the most recent valid average discharge current from the standby-audit window. Never substitute instantaneous current for a calibrated average or render standalone `~` / `—` characters.
  - Reflective reads of `BluetoothDevice.getBatteryLevel()` and `isConnected()` are best-effort only (`runCatching`), falling through to cached system battery-level broadcasts and BLE Battery Service (`0x180F` / `0x2A19`) with an 8-second timeout and per-device cooldown. Display `Baterai tidak diekspos` when unexposed; never fabricate an accessory percentage.
- **Settings Preview & Picker Parity:**
  - `WidgetConfigActivity` renders its sticky wallpaper preview above the scrollable settings list on an opaque solid surface so scrolling controls never bleed through. Static picker previews remain separate from runtime `RemoteViews` layouts (`previewLayout` declared on every provider).

## Typography
- Use Material typography roles consistently for in-app screens.
- **Runtime `RemoteViews` Anti-Clipping Rules:**
  - Primary numeric readouts (`85%`, `+6.6 W`, `+1623 mA`) use single-line tabular alignment (`android:maxLines="1"`, `android:ellipsize="end"`).
  - Widget text uses `COMPLEX_UNIT_SP` / `sp`; `COMPLEX_UNIT_DIP` / `dp` remains reserved for fixed geometry (container height, padding, tank size, and fixed Gear chrome). Tactical HUD applies bounded SP scaling for the fixed 48dp capsule at large system `fontScale`; all telemetry strings remain single-line with end ellipsis only as a final fallback.
- Use Indonesian consistently for user-facing copy, retaining standard technical units (`W`, `V`, `mA`, `°C`, `TWS`) where useful.

## Anti-Slop review gate
A UI change is not ready unless all are true:
- [ ] The screen or widget has a clear information hierarchy and one primary focal point.
- [ ] Components are justified by content; no card grid added merely for visual symmetry.
- [ ] Color has semantic purpose and follows either the In-App Industrial Instrument palette or the Adaptive Widget Surface tokens.
- [ ] Labels are concise, specific, and consistent in Indonesian without duplicate status phrasing or raw `--%` / trailing `~` artifacts.
- [ ] Small-screen layout (`2×1`, `2×2`, `3×2`), long worst-case values, empty states, and unavailable data are verified without character clipping.
- [ ] Controls are functional and have clear interaction feedback.
- [ ] No unsupported claims, fake metrics, or invented protocol labels.
- [ ] No unrelated feature, service, database, or monitoring behavior changed.
- [ ] Android CI build and unit tests pass.
- [ ] Device visual review is recorded separately from CI; CI is not device validation.

## Out of scope
- Notification/status-bar icon renderer and notification layout.
- Future widget skins beyond the initial Home-Screen Instrument Widget contract.
- Charger cutoff / charge limiting.
- Battery monitoring engine, service lifecycle, sensor polling, repository, and database behavior.


## PR #24 — Home-screen Instrument Widgets (2026-12-07)

This contract supersedes earlier widget footprint notes for the four providers, calibrated for portrait 360dp / four-column HiOS launchers.

| Widget | Footprint | Resize | Contract |
|---|---|---|---|
| Tactical HUD | 4×1 default; 2×1 min | Horizontal only, 140–360dp; 48dp capsule root | Candidate width tiers <200 / 200–294 / ≥295dp; 2×1 hides tank, percentage, and Gear; 4×1 retains all three |
| Telemetry Matrix / DIAGNOSTIK | 2×2 min; 4×2 max | Horizontal only, two rows fixed | 2–4 selected metrics, responsive Hero, theme-synced frame/dividers, HH:mm center-bottom |
| Precision Telemetry | Fixed 2×2 | Resize disabled (`resizeMode="none"`) | CL2436 host-aware tank 42×76dp–60×112dp; 34dp header; 14dp footer |
| Bento Deck | Fixed 2×3 | Resize disabled | Bluetooth accessories only; 54dp focus ring or three linear capsule rows, HH:mm lower-left |

Bento Deck never renders host-phone battery, SOH or DRAIN data. Bluetooth levels are valid only in 0..100; unknown levels show connected without a percentage. Connected devices are deduplicated and sorted by known battery level ascending, then unknown levels. Permission, adapter-off, previous-accessory and never-connected states remain distinct. Last accessory history uses widget SharedPreferences, not Room.

All runtime text remains bounded with end ellipsis. Gear controls remain visible at supported sizes except Tactical HUD 2×1, where Gear is intentionally hidden. Widget timestamps use the persisted snapshot update time; saving widget settings refreshes the timestamp without fabricating sensor data.
