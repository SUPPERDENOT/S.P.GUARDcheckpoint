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

