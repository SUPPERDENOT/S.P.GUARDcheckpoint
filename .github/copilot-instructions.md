# Copilot Instructions — SuperD Power Guard

Read and obey AGENTS.md before every task. Its safeguards and required workflow are authoritative.

1. Inspect actual current code, XML, resources, tests, and Git diff before reporting. Never reuse stale summaries or claim an asset was deleted without current Git status / Git diff evidence.
2. Never claim CI is green until all required GitHub Actions jobs on the latest HEAD are completed / success and JUnit XML totals/results have been inspected.
3. Preserve distinct Android identities: applicationId = com.superdenot.superdguard; namespace = com.superdenot.powerguard. Never substitute one for the other.
4. P0 is locked with zero diff unless explicitly authorized: BatteryMonitorService.kt, PowerConnectionReceiver.kt, Room entities/schema/DAOs/migrations, and RECOVERY_HOLD.
5. Follow scripts/ui-audit.sh: zero raw <View tags in widget layout XML and zero literal hex colors in Compose screen files. Follow DESIGN.md.
6. Keep feature PRs OPEN / UNMERGED after CI passes unless the user explicitly authorizes merging that PR.

Do not invent test results, CI state, file changes, sensor data, protocol identity, or device verification. Separate source review, automated tests, CI, APK artifact inspection, and physical-device QA in every report.


For widget work, read both `AGENTS.md` and `WIDGET_CONTRACTS.md` first; the latter defines the frozen Status Strip paths and shared-resource contracts.
