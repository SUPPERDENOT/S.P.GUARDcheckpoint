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

Home-screen widgets are supported Industrial Instrument surfaces with four distinct roles: 2×2 Precision Telemetry, 4×1 Tactical HUD, 4×2 Device & TWS Battery Hub, and 2×2 Telemetry Matrix.

- Preserve a single 20dp outer instrument shell with a 12dp recessed inner surface. Keep the 8dp inset consistent across runtime layouts.
- Use deterministic widget text polarity: primary `#F8FAFC` and secondary `#CBD5E1` on dark surfaces (including dark `Follow App`); primary `#0F172A` and secondary `#334155` on light surfaces (including light `Follow App`). Opacity must not change polarity. The dark-wallpaper preview for Stealth Glass/light mode resolves its text against the dark backdrop. Widget text uses a subtle glyph shadow; the contrast scrim is additionally shown below 40% opacity.
- Telemetry labels and values are passive. The widget root has one configured Card Tap Action; the separate 14dp gear icon remains a 48dp touch target and reopens settings for the exact `appWidgetId`. Do not add inline action pills or duplicate destination controls.
- Keep `updatePeriodMillis=0`. Refresh only from observed snapshot changes, explicit Bluetooth connection/battery events, app resume, widget configuration open, or the Hub's explicit Refresh action. Do not add a polling service, periodic worker, AlarmManager schedule, or wake lock.
- **2×2 / 3×2 Precision Telemetry — Tank Gauge Split Card:** show the phone battery percentage as the dominant left value and a vertical battery tank at right. The left column carries charge status, up to two selected measured metrics, and the snapshot update time. The tank is battery level, not SOH; SOH remains an optional companion metric and is never derived from charge-counter ratio.
- **4×1 Tactical HUD — Compact Status Strip:** use three proportional columns: vertical battery tank, dominant battery percentage, and at most two concise status/metric lines. Do not imply an ETA when no supported estimate is available.
- **4×2 Bento — Device & TWS Battery Hub:** show phone battery percentage/status in a 56–64dp ring, up to two configured companion metrics (default SOH and temperature), and connected Bluetooth accessories with 40–44dp rings, category icons, and names. The Refresh target and gear target are each 48dp. The compact 4×2 surface preserves its 164dp minimum height, renders two accessory slots, and reports any additional connected-device count. Require `BLUETOOTH_CONNECT` on Android 12+ and show `Izinkan Bluetooth untuk memantau TWS` when permission is missing.
- **Bluetooth battery provenance:** a reflective read of the non-SDK `BluetoothDevice.getBatteryLevel()` method and bonded-device `isConnected()` is best-effort only, wrapped in `runCatching`, and must never be treated as a guaranteed API. A blocked/missing method falls through to cached system battery-level broadcasts and the BLE Battery Service (`0x180F` / `0x2A19`) for connected devices, with an 8-second connection timeout and per-device retry cooldown. If none yields a validated 0–100 value, display `Baterai tidak diekspos`; never estimate an accessory percentage.
- **2×2 Telemetry Matrix:** show exactly two to four selected metrics from the seven supported telemetry choices. The default is temperature, voltage, current, and SOH. Two selections use the larger vertical two-card layout; three/four use the 2×2 grid. Never auto-backfill an unchecked metric, display raw `chargeCounter`, or substitute zero for unavailable data.
- `WidgetConfigActivity` hides unconnected future metrics, enforces 1–2 companion metrics for the three non-Matrix providers and 2–4 metrics for Matrix, and reserves 84dp bottom content padding for the floating Save action. No provider currently exposes a primary-sparkline selector.
- Launcher resize callbacks derive bounded text scaling from reported widget dimensions. Preserve provider-specific minimum footprints and keep the gear target at 48dp.
- Static picker previews remain separate from runtime `RemoteViews` layouts. Every provider declares `previewLayout`, keeps `updatePeriodMillis=0`, and has a valid configuration activity.
- Widget snapshots are passive cached state. Preserve sensor provenance and source availability. A CI pass is not physical launcher validation; HiOS/itel P55 picker behavior remains open until device QA is performed.

## Typography
- Use Material typography roles consistently.
- Numeric readings may use headline styles and tabular-friendly alignment.
- Section labels are sentence case; avoid excessive all-caps micro-labels.
- Use Indonesian consistently for user-facing copy, retaining standard technical units and terms where useful.

## Interaction and states
- Every interactive row/button has a clear affordance and accessible description.
- Provide loading, empty, unavailable, normal, caution, and anomaly states where applicable.
- Never use color alone to communicate charging or anomaly state.
- Do not render fake disabled/coming-soon controls as if they were functional features.
- Settings are grouped by user intent: Monitoring, Status Bar, Battery Calibration, Android Access, About.

## Data integrity
- Distinguish source, protocol, measured battery-side values, and charging progress.
- Unknown protocol remains explicitly unknown; never infer a protocol from current, voltage, or wattage thresholds.
- Missing sensor values display as unavailable, not zero.
- Anomaly copy must describe an indication, not claim hardware failure.
- UI-only work must not alter monitoring cadence, sensor acquisition, persistence, alert logic, or charging calculations.

## Anti-Slop review gate
A UI change is not ready unless all are true:
- [ ] The screen has a clear information hierarchy and one primary focal point.
- [ ] Components are justified by content; no card grid added merely for visual symmetry.
- [ ] Color has semantic purpose and remains restrained.
- [ ] Labels are concise, specific, and consistent in Indonesian.
- [ ] Small-screen layout, long values, empty states, and unavailable data are considered.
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
