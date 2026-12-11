## 2026-12-11 — PR #24 six-frame water wave and Bento state/action correction

### Implemented
- Replaced the former two-stage wave with six hollow 200dp vector-ring frames. The four designated runtime layouts use one centered, non-clickable ImageView overlay above telemetry content; header controls remain at a higher elevation.
- Manual refresh verifies the saved CARD TAP ACTION before scheduling any frame callback. A main-thread Handler sends partial RemoteViews updates at 80, 160, 240, 320, and 400ms, then hides the overlay at 480ms. No frame callback is queued while idle or when the configured action is not REFRESH_WIDGET.
- Per-widget generation tokens cancel stale double-tap callbacks. Full provider renders derive the active frame from the per-widget monotonic start timestamp, so a periodic update during the 480ms wave does not reset it. Footer confirmation remains ✓ HH:mm for two seconds on Precision Telemetry, Telemetry Matrix, and Bento Deck; Tactical HUD remains footerless.
- The existing calibrated BatteryCurrentScaleSettings sensor read and latest Bluetooth accessory snapshot remain the manual-refresh sources. The locked two-metric Matrix layout remains unchanged and keeps its existing native ripple interaction; the six-frame overlay is used by the four requested main runtime layouts.
- Bento empty states now use a vertical container. Bluetooth-off and no-accessory states show only their status text; the permission-denied state shows “Izin Perangkat Terdekat diperlukan” with a separate “Izinkan” action. In REFRESH_WIDGET mode the permission action is hidden and has no Guard PendingIntent; the card body remains the manual-refresh target.

### Verification
- Added regression coverage for all six vector resources, overlay layout/idle state, 80ms frame timing, 480ms restoration, two-second confirmation expiry, double-tap generation invalidation, Bento state exclusivity, and refresh click routing.
- Final-head GitHub Actions verification: PENDING.
- Physical HiOS / itel P55 launcher QA: NOT RUN.

---

