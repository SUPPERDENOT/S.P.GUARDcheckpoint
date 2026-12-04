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
- Use the deterministic widget text polarity contract: primary and secondary text are both `#F8FAFC` on dark surfaces (including dark `Follow App`) and both `#0F172A` on light surfaces (including light `Follow App`). Opacity must not change text polarity.
- Telemetry labels and values are passive. The widget root has one configured Card Tap Action; the separate 14dp gear icon remains a 48dp touch target and reopens settings for the exact `appWidgetId`. Do not add inline action pills or duplicate destination controls.
- Keep `updatePeriodMillis=0`. Refresh only from existing observed snapshot changes or explicit Bluetooth connection events. Do not add a polling service, periodic worker, AlarmManager schedule, or wake lock.
- **2×2 / 3×2 Precision Telemetry — Tank Gauge Split Card:** SOH tank gauge and live telemetry/sparkline are shown together. Missing values remain unavailable; SOH is never derived from charge-counter ratio.
- **4×1 Tactical HUD — Compact Status Strip:** render only the concise two-line telemetry strip and gear/card actions; no inline action buttons.
- **4×2 Bento — Device & TWS Battery Hub:** show the Android battery percentage/status and connected Bluetooth accessories discovered through public `BluetoothManager` / `BluetoothProfile` APIs. Require `BLUETOOTH_CONNECT` where Android requires it. Accessory battery is shown as `Baterai tidak diekspos` unless a public API actually provides a valid level; do not use hidden APIs or reflection.
- **2×2 Telemetry Matrix:** show two to four user-selected metrics and the timestamp of the persisted telemetry snapshot. Do not display raw `chargeCounter` values or substitute zero for unavailable data.
- Launcher resize callbacks must derive bounded text scaling from the reported widget dimensions. Preserve the provider-specific minimum footprint and keep the gear target at 48dp.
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
