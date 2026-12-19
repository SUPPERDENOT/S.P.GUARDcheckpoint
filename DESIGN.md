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

Home-screen widgets are supported surfaces within the Industrial Instrument design system. The first supported skin is `MINIMAL_PRECISION`, with three launcher footprints: `2×2`, `4×1`, and `4×2`.

- Resolve widget colors from the active `ThemePreferences` / `ThemePack` configuration. Follow all shipped dark ThemePack variants and the Basic Light appearance; Basic System follows the current system appearance. Reuse semantic theme colors rather than hard-coded widget palettes.
- Telemetry readouts are silent, passive, and non-clickable. Values must preserve sensor availability and provenance; unavailable values remain unavailable and must never be rendered as zero or inferred.
- Only explicit action buttons are interactive: `Cek Pop-Up`, `Uji 30d`, and `Uji Charger`. Each button must have a real destination and an immutable explicit PendingIntent. Do not make metric labels, charts, tiles, or decorative regions clickable.
- Widget snapshots are passive cached state. Refresh only when foreground UI telemetry, benchmark leaderboard, standby audit, or active theme state changes. Do not introduce a widget polling service, periodic worker, AlarmManager schedule, receiver-driven polling, or wake lock.
- Bitmap drawing and caching must be bounded; each cached bitmap must remain below 1 MiB so widget updates stay within Binder transaction limits. Keep the cache LRU-bounded and avoid rendering work when its key is unchanged.
- Widgets are compact instrument readouts, not miniature app screens. Preserve clear numeric hierarchy, restrained surfaces, readable units, and the same semantic status colors as the active app theme.
- 2×2 Precision Telemetry: place the SOH arc at left, current / sparkline / power-temperature readouts at right, and a centered Cek Pop-Up action dock below.
- 4×1 Tactical HUD: keep the two-line telemetry block at left and the Cek Pop-Up / Uji 30d action dock at right.
- 4×2 Bento Diagnostic Deck: use four purpose-led tiles for live telemetry, the top charger benchmark, SOH / Sleep, and the two stacked Cek Pop-Up / Uji Charger actions.
- Keep each widget action's full clickable container at least 48dp high. The widget root, tile surfaces, telemetry text, and chart images must have no click PendingIntent; attach immutable explicit PendingIntents only to the named action containers.
- Launcher provider metadata must omit a configuration activity and set updatePeriodMillis=0. The app requests ACTION_APPWIDGET_UPDATE only after an observed foreground-UI snapshot write; providers must not poll or schedule their own refresh.
- Charger leaderboard ranking is based on the existing sustained-power ordering. The current ChargerProfile model exposes stabilityPercent, not a measured efficiency field; label that value as stability and never rename it to efficiency without a verified source.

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


## Telemetry Matrix Widget — Tahap 1

- Footprint launcher: 3×2 hingga 4×2, horizontal resize saja, tanpa refresh periodik.
- Preset konfigurasi: dua metrik atau tiga–empat metrik. Status Baterai dan Arus Baterai adalah dua metrik minimum yang selalu terkunci.
- Permukaan: System mengikuti palet aplikasi; Dark, Light, dan OLED mengubah permukaan tanpa mengubah tema aplikasi.
- Label metrik menggunakan 9dp. Nilai sepanjang minimal sembilan karakter menggunakan 9.5dp ketika lebar widget kurang dari 255dp.
- Timestamp snapshot yang tidak valid atau belum tersedia (`updatedAtMillis <= 0`) ditampilkan sebagai `--:--`.
- Estimasi Pakai ditampilkan sebagai `Tidak tersedia` selama tidak ada sumber estimasi discharge yang tervalidasi; sublabel disembunyikan. Tidak ada asumsi kapasitas 5000 mAh.
- Deep Sleep yang null, non-finite, atau di luar 0–100% ditampilkan sebagai `—`.
- Pengaturan hanya mengubah konfigurasi widget Matrix per widget ID. Tidak ada akses Bluetooth, perubahan lifecycle monitoring, atau perubahan pada widget lain.
- Tombol Batal dan Simpan pada aktivitas konfigurasi memiliki tinggi minimum 48dp.
