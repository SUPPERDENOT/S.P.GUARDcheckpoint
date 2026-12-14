# Build Provenance & Release Traceability — SuperD Power Guard

Status: Adopted engineering policy; CI enforcement is a follow-up implementation task.
Scope: Every debug APK, candidate APK, and release APK produced for SuperD Power Guard.

## 1. Non-negotiable principle

Every distributed APK must be traceable through this chain:

**APK file → application identity → product version → CI build → Git commit → changelog entry → verification evidence.**

A filename, screenshot, version label, successful upload, or green CI badge alone is not sufficient proof of provenance.

Do not describe an APK as *verified* or *release-ready* when any required identity link is missing or inconsistent.

## 2. Identity fields

Every build record must capture the following values from the actual build inputs and produced APK. Do not hand-type values that can be extracted from Git, Gradle, GitHub Actions, or the APK.

| Field | Required meaning |
|---|---|
| Application label | User-visible app label from the built artifact |
| Application ID | Installed package/application ID extracted from the APK |
| Gradle namespace | Code/resource namespace; record separately from application ID |
| Version Name | Product-facing version from the APK |
| Version Code | Android package version code from the APK |
| Build variant | For example, `debug` or `release` |
| CL / CI run number | Human-readable build sequence, displayed as `CL<run_number>` when the project uses that convention |
| Workflow run ID | Unique GitHub Actions run ID; do not confuse it with the run number |
| Git commit SHA | Full 40-character source commit SHA used by the build |
| Git branch / ref | Exact source ref |
| Workflow | Workflow file and triggering event |
| Build timestamp | UTC timestamp |
| Artifact identity | Artifact name, GitHub artifact ID, file size, and SHA-256 |
| Changelog reference | Version/heading that describes the included changes |
| Verification reference | Exact CI run, test report, build result, and device-QA status |

The `namespace` and `applicationId` are different Android concepts. Never label one as the other. Extract the installed package ID from the produced APK rather than inferring it from the Kotlin package or namespace.

## 3. Required artifact outputs

For each APK uploaded by CI, upload a matching provenance sidecar, for example:

- `app-debug.apk`
- `app-debug.provenance.json`
- `app-debug.sha256`

The provenance JSON must include the identity fields above and a verification section. It must refer to the exact APK SHA-256, not merely the workflow source SHA.

The checksum file must be generated from the final APK bytes after the build completes. If the APK is rebuilt, copied, signed, or otherwise modified, regenerate the checksum and provenance record from the final distributed file.

Do not put credentials, signing secrets, keystore passwords, tokens, or private environment values in provenance metadata.

## 4. Versioning and CL rules

- `versionName` is the product version and follows the project's approved SemVer policy.
- `versionCode` is Android's monotonically increasing installation/update code.
- CL is a build identity, not a replacement for `versionName` or `versionCode`.
- GitHub Actions run number and run ID are separate values and both must be recorded.
- Re-running a workflow may retain the same run number while having a different run attempt; record the attempt when available.
- Never change `versionName`, `versionCode`, package/application ID, namespace, SDK, or dependency versions as part of an unrelated task.
- Version/build-number changes require explicit user approval under `AGENTS.md`.
- Never reuse a CL label for a different source SHA or a different APK checksum.

## 5. Changelog contract

Every meaningful application, behavior, diagnostic, UI, build, or release-process change must have a dated `CHANGELOG.md` entry.

Each entry must separate:

1. **Changed / Added / Fixed** — what source behavior or documentation actually changed.
2. **Build identity** — source SHA, branch, version name/code, and CL/run number when a build exists.
3. **Automated verification** — exact CI run URL/ID, test count and outcome, build task outcome, and artifact ID/checksum when available.
4. **Physical-device QA** — device/model, OS/API, scenario, observed result, and date; or explicitly `NOT RUN` / `PENDING`.
5. **Limitations** — known unverified behavior and environmental/OEM constraints.

Do not backdate entries, rewrite historical outcomes, copy results from an earlier commit onto a later commit, or mark a pending check as passed. A documentation-only change must say that Android build/tests are N/A when appropriate.

## 6. CI provenance validation requirements

The CI implementation must eventually fail closed when provenance is incomplete or inconsistent. At minimum it must:

1. Check out the exact event SHA and record the full SHA/ref.
2. Confirm the checked-out HEAD equals the expected GitHub event SHA.
3. Extract application ID, version name, and version code from the produced APK.
4. Record Gradle namespace separately from the APK application ID.
5. Record workflow run number, run ID, attempt, event, and UTC build time.
6. Generate SHA-256 from the final APK bytes.
7. Generate a machine-readable provenance sidecar tied to that checksum.
8. Upload the APK, provenance JSON, checksum, and test reports as one traceable build set.
9. Fail if required values are missing, if APK metadata conflicts with expected Gradle metadata, or if the provenance SHA does not match the artifact.
10. Preserve test/build outcomes as separate fields; artifact upload success must not turn a failed test or build into a pass.

A future changelog validation gate should verify that meaningful code changes have a corresponding changelog entry. It must avoid false positives for explicitly exempt changes such as generated files and must not silently fabricate changelog text.

## 7. Verification status vocabulary

Use only precise statuses:

- **IMPLEMENTED** — source/configuration change exists.
- **UNIT TEST PASS / FAIL / NOT RUN** — unit-test result.
- **BUILD PASS / FAIL / NOT RUN** — APK/build task result.
- **CI PASS / FAIL / NOT RUN** — workflow result for the exact commit.
- **DEVICE QA PASS / FAIL / NOT RUN** — physical-device result for named hardware and scenario.
- **PENDING** — required work has not yet been completed.
- **N/A** — check does not apply, with a reason.

A successful `assembleDebug` proves APK assembly, not correct runtime behavior. Unit tests and Robolectric tests do not prove OEM launcher behavior. A green CI run does not replace physical-device QA.

## 8. Required delivery report

Every APK delivery report must include:

- repository, branch, and full Git SHA;
- product version name and version code;
- CL/run number, workflow run ID, and run URL;
- APK filename, size, SHA-256, and artifact ID;
- application ID and namespace as separate values;
- changelog heading/reference;
- exact unit-test and build results;
- device-QA status and tested device/OS/scenarios;
- unresolved risks and known limitations.

If an APK is supplied without its provenance sidecar, treat it as **UNVERIFIED** until its metadata and checksum are independently recovered and matched.

## 9. Current enforcement boundary

This document establishes the required policy. Documentation adoption alone does not mean the CI pipeline already generates or validates every field above.

Until the CI provenance implementation is completed and verified:
- manually record the identity fields in the delivery report;
- inspect the APK metadata and calculate its checksum;
- keep the APK and test report artifacts linked to the exact workflow run;
- explicitly mark missing metadata or unavailable verification as `PENDING` / `NOT RUN`;
- do not claim automated provenance enforcement.

The CI implementation is a separate engineering task and must be reviewed and tested before this policy can be considered automatically enforced.
