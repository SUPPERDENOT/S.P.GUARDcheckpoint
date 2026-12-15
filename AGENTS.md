# AI Agent Instructions — SuperD Power Guard

These six guardrails are mandatory for every coding agent and every report:

1. **Inspect actual evidence first.** Read current code, XML, resources, tests, GitHub files, and exact diff before reporting. Never copy an old summary or claim a file/resource was deleted without current Git status and diff evidence.
2. **Verify CI at the latest HEAD.** Never claim CI is green until every required GitHub Actions job on the latest branch HEAD is completed/success, and uploaded JUnit XML results have been inspected.
3. **Keep Android identity separate and unchanged.** Preserve applicationId com.superdenot.superdguard, namespace com.superdenot.powerguard, versionName 1.0.0, and versionCode 1. Never conflate application ID and namespace.
4. **Protect P0 behavior.** No diff without explicit authorization in BatteryMonitorService.kt, PowerConnectionReceiver.kt, Room entities/schema/DAOs/migrations, or RECOVERY_HOLD. Apply additional task-specific protected paths exactly as stated.
5. **Enforce UI audit constraints.** Follow scripts/ui-audit.sh: zero raw <View tags in widget layout XML and zero literal hex colors in Compose screen files. Follow DESIGN.md and ANTI_SLOP_POLICY.md.
6. **Preserve review state.** Feature PRs remain OPEN / UNMERGED after CI passes unless the user explicitly instructs that specific PR to be merged.

## Required reading

Before changing source or project documentation, inspect DEVELOPMENT_STANDARDS.md, QUALITY_CHECKLIST.md, DESIGN.md for UI work, ANTI_SLOP_POLICY.md for UI/quality work, ANDROID_ENGINEERING_GUIDE.md and relevant upstream Android Skills, ANDROID_SKILLS_INDEX.md, CHATGPT_WORKFLOW.md for connected GitHub work, and BUILD_PROVENANCE.md for APK work.

## Project safeguards

- Preserve Kotlin, Jetpack Compose, Material 3, MVVM, Clean Architecture, Room, DataStore, WorkManager, and existing Android service boundaries.
- Do not change dependencies, SDK, package identity, version, or architecture without explicit approval.
- Preserve the approved Battery Monitoring lifecycle, sensor sampling, persistence, charging calculations, and RECOVERY_HOLD.
- Keep Battery Monitoring and Status Bar Indicator as the only two main feature toggles. Monitoring Notification and Status Bar Indicator remain separate.
- Never infer charging protocol or fast charging from voltage, current, wattage, or thresholds. Unknown/unexposed remains unknown.
- Distinguish sensor readings, Android API values, calculations, estimates, and interpretation.
- Prefer the smallest verified fix; do not add duplicate state, controls, sources of truth, or unsupported metrics.

## Required workflow

1. Confirm repository, branch, HEAD, PR state, and working tree.
2. Inspect actual implementation, related tests, design contract, workflow, and changelog.
3. Trace the relevant data/control flow and establish the root cause.
4. State scope, affected files, risks, and verification plan before editing.
5. Implement only the authorized scope.
6. Review the complete diff, including protected paths.
7. Run relevant tests/build/CI; inspect exact-HEAD Actions jobs and JUnit XML.
8. Update CHANGELOG.md and docs/engineering/QUALITY_CHECKLIST.md.
9. Report source changes, tests, build, CI, artifacts, device QA, risks, and remaining work separately.

## Git and delivery

- Never commit, push, merge, or open a PR targeting main without explicit user approval.
- Never force-push or discard unrelated work.
- Do not overwrite user changes.
- Every APK must be traceable to its exact source SHA, application ID, namespace, version, CL/run ID, changelog, test result, artifact ID, and SHA-256.
- A green CI run is not physical-device verification.

## Completion report

Include branch and commit SHA, changed files, diff review, test/build/CI results, JUnit totals, artifact/provenance evidence, physical-device status, checklist status, risks, and PR merge state. Never mark unexecuted checks as PASS.
