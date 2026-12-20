# SUPERD POWER GUARD — UI Design System

Version: 1.1
Direction: Industrial Instrument (In-App Screens) + Adaptive Telemetry Surface (Home-Screen Widgets)
Scope: Android app screens and Home-Screen Instrument Widgets: Tactical HUD `2×1`–`4×1` horizontal-resizable; Telemetry Matrix `3×2`–`4×2` horizontal-resizable; Precision Telemetry fixed `2×2`; Bento Deck fixed `2×3`. Notification visuals and the Status Bar Indicator renderer remain separate surfaces.

## Product character
A precise, calm battery diagnostic instrument. The interface should feel engineered and trustworthy, not like a generic fintech dashboard or a decorative gaming HUD. Show measured facts first; label estimates and unavailable values honestly.

## Visual language
- **In-App Screens (Industrial Instrument Paper Palette):**
  - Canvas: warm ivory `#F4F0E7`; Primary surface: paper `#FFFCF6`; Secondary surface: mineral `#E9E3D8`.
  - Main text: graphite `#252923`; Secondary text: slate `#62665F`.
  - Primary action / instrument accent: safety orange `#D96B2B`; Positive state: restrained deep green `#39765B`; Caution: ochre `#A87524`; Anomaly: brick red `#B8473D`.
  - Avoid decorative gradients, glowing borders, and color as the only status cue.
- **Home-Screen Instrument Widgets (Adaptive OLED/Light Surface Tokens):**
  - Support user-configured Dark / True Black OLED and Light surfaces with configurable background opacity (`0–100%`).
  - Battery tank & ring outline stroke: `1.5dp` using `#94A3B8` on dark surfaces and `#64748B` on light surfaces so gauge silhouettes remain crisp on `#000000` OLED backgrounds.
  - Semantic gauge fill accents: `#10B981` (charging), `#38BDF8` (discharging), and `#F59E0B` (thermal caution when battery temperature exceeds `40.0°C`).

## Home-Screen Instrument Widgets

Home-screen widgets are bounded Industrial Instrument surfaces with four distinct roles and strict HiOS-calibrated resize envelopes (`360dp` portrait 4-column grid):

- **Surface, Rim & Contrast Rules:**
  - Use one `20dp` outer surface with an `8dp` content inset; do not stack an independently filled inner tile. The optional `List Tema` is a crisp `1.5dp` vector rim tinted from the selected accent palette; `Tanpa List` removes it. No raster corner brackets, top handle, shadow blobs, or decorative glyph-shadow layer. At `0%` opacity the fill alpha is exactly zero; only the explicitly selected vector rim may remain.
  - Use deterministic widget text polarity: primary `#F8FAFC` and secondary `#CBD5E1` on dark surfaces (including dark `Follow App`); primary `#0F172A` and secondary `#334155` on light surfaces (including light `Follow App`). Below `45%` opacity (`1–44%`), apply a deterministic background scrim and high-contrast accent variant without adding black glyph shadows to text.
- **Interaction & Refresh Lifecycle:**
  - Telemetry labels and values are passive. The widget root has one configured Card Tap Action, including `Nonaktif`; when Off is selected the root has no click `PendingIntent`. Gear remains visible on all widgets except Tactical HUD at the minimum `2×1` tier. Bento Refresh and Gear use compact `24×36dp` visual controls within its fixed 2×3 header; Tactical HUD hides Gear below `185dp` and restores its `48×48dp` touch target from `3×1` upward. The gear reopens settings for the exact `appWidgetId`.
  - Manual card refresh uses the explicit app-owned action `com.superdenot.powerguard.action.MANUAL_WIDGET_REFRESH`, never the protected `ACTION_APPWIDGET_UPDATE` action for click PendingIntents. App-originated snapshot/config refreshes dispatch directly to provider instances in-process rather than sending protected system broadcasts. Keep the determinate scan bars fixed at `3dp` with matching `minHeight` and `maxHeight`.
  - Keep `updatePeriodMillis=0`. Refresh only from observed snapshot changes, explicit Bluetooth connection/battery events, app resume, widget configuration open, or the Hub's explicit Refresh action. Clean up per-widget state in `onDeleted`.
- **1. Tactical HUD — Capsule Status Strip (`2×1` to `4×1`, Horizontal Resize Only):**
  - Metadata bounds: `resizeMode="horizontal"`, default `4×1` (`minWidth="260dp"`, `minHeight="40dp"`, `targetCellWidth="4"`, `targetCellHeight="1"`), resize limits `minResizeWidth="140dp"`, `minResizeHeight="40dp"`, `maxResizeWidth="360dp"`, `maxResizeHeight="56dp"`.
  - Outer capsule geometry: transparent `match_parent` frame with a centered `48dp` visible capsule.
  - **4×1:** show battery tank, battery percentage, and Gear. Keep SOH completely absent. Center each telemetry line as one visual group; line 2 shows power/voltage, separator, and ETA only while actively charging.
  - **3×1:** show battery percentage and Gear; hide the tank. Keep SOH completely absent. Use larger compact line-1 typography for status/current/temperature, centered as one group. Line 2 follows the same charging-only ETA rule.
  - **2×1:** hide tank, percentage, and Gear. Keep SOH completely absent. Center both telemetry lines, maximize readable type, and preserve `12–16dp` horizontal insets so text does not collide with the capsule radius.
  - Status, current, and temperature remain grouped and centered on line 1. Always use the full canonical `Discharging`, `Charging`, and `Not Charging` status labels at every width. Never replace a status with an abbreviated alias; retain bounded end ellipsis only for genuine overflow.
  - Build line 2 as a centered horizontal group: power/voltage, separator, ETA. When not actively charging, hide both separator and ETA so power/voltage centers naturally. `FULL`, `NOT_CHARGING`, `DISCHARGING`, and unknown/unavailable charging status must not display charging ETA.
  - SOH is removed from this widget surface at every width, including all fallback and placeholder paths. Never replace unavailable ETA with SOH.
  - Preserve selected diagnostic telemetry, bounded single-line text, end ellipsis for genuine overflow, and the existing widget refresh lifecycle.
- **2. Precision Telemetry — Tank Gauge Split Card (Fixed `2×2` Footprint):**
  - Metadata bounds: `resizeMode="none"`, `targetCellWidth="2"`, `targetCellHeight="2"`, fixed footprint `minWidth="104dp"`, `minHeight="110dp"` (metadata maximum envelope `122×135dp`; user resizing is disabled).
  - Strict two-column horizontal layout at the fixed `2×2` footprint: the left column (`layout_weight="1"`, vertically centered) carries the `SPG BATERAI` header, dominant battery percentage, charge status, valid ETA (or `Menghitung...` when calibrating, never a bare `~`), up to two selected companion metrics, and snapshot timestamp (`HH:mm`); the right column carries an upright proportional vertical battery tank (`34×64dp` at `2×2`, scaling up to `52×96dp` at `4×2`). The tank represents battery level, not SOH.
- **3. Telemetry Matrix — Configurable Metric Grid (`3×2` to `4×2`, Horizontal Resize Only):**
  - Metadata bounds: `resizeMode="horizontal"`, `targetCellWidth="3"`, `targetCellHeight="2"`, `minWidth="180dp"`, `minHeight="110dp"`, `minResizeWidth="180dp"`, `minResizeHeight="110dp"`, `maxResizeWidth="360dp"`, `maxResizeHeight="134dp".
  - Show 100% of the 2–4 user-selected metrics from `WidgetConfigStore` at every supported width (`3×2` and `4×2`) without dropping or replacing chosen slots. Two selections use the two-metric layout; three or four selections use the `2×2` grid.
  - Keep the two metric columns equal-width (`layout_width="0dp"`, `layout_weight="1"`) so neither column can push the right column beyond the card. At `resolvedWidth < 255dp` (including the `210dp` 3×2 tier), use `10dp` horizontal card padding, a `6dp` inter-column gap, `9dp` metric labels, and `9.5dp` for values whose trimmed text is at least nine characters; other compact values retain their existing metric-specific `13.5–14.5dp` sizing. Right-column labels, values, and sub-labels remain single-line with end ellipsis inside the card.
  - Keep ETA labels fully expanded at every supported width: `Estimasi Penuh` while charging and `Estimasi Pakai` while discharging. Do not use abbreviated aliases. The two-metric layout preserves its pre-compaction behavior and its existing compact threshold (`resolvedWidth < 220dp`). Keep the synchronized snapshot update stamp (`HH:mm`) in the header beside the settings gear.
- **4. Bento — Device & TWS Battery Hub (Fixed `2×3` Footprint):**
  - Metadata bounds: `resizeMode="none"`, `targetCellWidth="2"`, `targetCellHeight="3"`, fixed footprint `minWidth="126dp"`, `minHeight="185dp"`, `minResizeWidth="126dp"`, `minResizeHeight="185dp"`, metadata maximum envelope `168×225dp`.
  - At the fixed footprint, render the compact `AKSESORIS` header and snapshot timestamp (`HH:mm`) beside the compact `24×36dp` Refresh and Gear controls.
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
  - Adaptive labels, status lines, and multi-word descriptions on narrow footprints (`2×2`, `3×2`) allow up to two lines (`android:maxLines="2"`, `android:ellipsize="end"`, `android:lineSpacingMultiplier="0.92"`) with calibrated `COMPLEX_UNIT_DIP` sizing on compact slots so system accessibility `fontScale` does not overflow widget bounds.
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
| Tactical HUD | 4×1 default; 2×1 min | Horizontal only, 140–360dp; 48dp capsule root | Three width tiers; Gear GONE below 185dp, 48×48dp from 3×1; spaced metric separators |
| Telemetry Matrix | 3×2 min; 4×2 max | Horizontal only, two rows fixed | 2–4 selected metrics, separate Est. Penuh / Est. Pakai, HH:mm lower-left |
| Precision Telemetry | Fixed 2×2 | Resize disabled; 104×110dp footprint (metadata envelope 122×135dp) | Left telemetry column, centered right tank, HH:mm lower-left |
| Bento Deck | Fixed 2×3 | Resize disabled; 126×185dp footprint (metadata envelope 168×225dp) | Bluetooth accessories only; 54dp focus ring or three linear capsule rows, HH:mm lower-left |

Bento Deck never renders host-phone battery, SOH or DRAIN data. Bluetooth levels are valid only in 0..100; unknown levels show connected without a percentage. Connected devices are deduplicated and sorted by known battery level ascending, then unknown levels. Permission, adapter-off, previous-accessory and never-connected states remain distinct. Last accessory history uses widget SharedPreferences, not Room.

All runtime text remains bounded with end ellipsis. Gear controls remain visible at supported sizes, with the deliberate Tactical HUD 2×1 exception (<185dp) to protect metric readability. Widget timestamps use the persisted snapshot update time; saving widget settings refreshes the timestamp without fabricating sensor data.
