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


## Widget Contracts — Status Strip Frozen Baseline

The authoritative widget ownership and file map is `WIDGET_CONTRACTS.md`. Read it before any widget task.

- **Status Strip (Tactical HUD) is READ-ONLY / FORBIDDEN ZONE** at baseline `2107bc53c24742a5ac7994a4b00e84d5a184ae7a` (CL2297). This includes 2×1, 3×1, and 4×1 tiers. Do not change its behavior unless the repository owner explicitly names **Status Strip** in the prompt for that task.
- While working on any other widget, require **zero diff** across every Status Strip-exclusive file listed in `WIDGET_CONTRACTS.md`. Do not add untracked files under those paths.
- For shared/mixed files (including `AndroidManifest.xml`, shared Kotlin helpers, `strings.xml`, and other shared resources), do not change any Status Strip-owned value, name, visibility, or default behavior. For other widgets, add a separate helper/resource/entry or isolate the new behavior; never repurpose a Status Strip function or resource.
- **Status Strip 2×1 invariant:** no visible battery percentage (`%`), no battery gauge/tank, and no Gear icon. If a view is retained in the shared layout, its runtime visibility must be `View.GONE`; `INVISIBLE` is not an acceptable substitute.
- Before committing or pushing any widget task, inspect the full exclusive-path diff against CL2297. With a local clone, run `git diff --stat 2107bc5 -- <all Status Strip-exclusive paths>` and require empty output. For GitHub API-only work, use Compare API and require that none of those paths appears in `files[]`. Also inspect `git status --short` locally or the equivalent changed/untracked path inventory; no untracked Status Strip path is allowed.
- Never delete, disable with `@Ignore` / `@Suppress`, weaken assertions, or replace the original rendering path in any unit/Robolectric test present at CL2297. Add isolated tests for new widget behavior instead.
- Preserve the baseline Android identity and version exactly: `applicationId=com.superdenot.superdguard`, `namespace=com.superdenot.powerguard`, `versionName=1.0.0`, `versionCode=1`. Do not modify them without explicit owner approval.
- Do not merge to `main`, force-push, or delete branches. Do not invent or infer commit SHAs, file paths, CI run IDs, test totals, artifact IDs, or verification results. Report only values read from repository or CI evidence.
- Only repository owner `SUPPERDENOT` may change a widget's `TERKUNCI` / `DRAFT` ownership status. A task prompt must explicitly name Status Strip before its frozen status can be opened.
