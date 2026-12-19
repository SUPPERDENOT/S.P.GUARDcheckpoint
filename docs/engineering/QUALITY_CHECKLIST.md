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

