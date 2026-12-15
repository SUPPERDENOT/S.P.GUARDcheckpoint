# Build Provenance & Release Traceability — SuperD Power Guard

Status: Adopted policy; CI provenance generation and changelog validation are implemented in `.github/workflows/android-ci.yml` and the scripts listed below. Enforcement remains subject to the exact-commit CI verification.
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

The current CI implementation fails closed when provenance is incomplete or inconsistent. It:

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

`.github/workflows/android-ci.yml` runs `scripts/validate-changelog.sh` for pushes, pull requests to `main`, and manual dispatch. It compares the pushed commit range, PR base-to-head range, or branch divergence from `main`; any tracked project change must include a newly added dated `CHANGELOG.md` heading. The gate never generates changelog text. If this rule is too strict for a specific generated-only change, add a narrowly documented exemption through a reviewed change rather than silently bypassing the gate.

The build job runs `scripts/create-apk-provenance.py` only after `testDebugUnitTest` and `assembleDebug` succeed. It extracts package/version metadata from the final APK using Android `aapt`, compares it against `app/build.gradle.kts`, verifies the checkout SHA against `GITHUB_SHA`, computes SHA-256 from the copied final APK, and writes `app-debug.provenance.json` plus `app-debug.sha256`. APK, sidecars, and test reports are uploaded together as `android-debug-build-set-CL<run_number>`.

GitHub assigns an artifact ID only after upload. To avoid a self-referential artifact, the workflow writes a separate `android-build-provenance-index-CL<run_number>` artifact containing the primary build-set artifact ID, run ID/number/attempt, source SHA, application identity, and APK checksum. The workflow summary repeats the primary artifact ID and checksum. The primary provenance JSON explicitly points to this run-level index.

The provenance record marks the overall workflow conclusion as pending at generation time because the Anti-Slop job and final workflow conclusion are not yet known. Device QA is always `NOT_RUN_BY_CI`; do not interpret CI as OEM/device validation.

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

## 9. Enforcement and verification boundary

The automation is implemented, but it is not considered verified until the workflow passes on this exact branch commit. The CI run must demonstrate all three jobs: Changelog Validation, Anti-Slop UI Audit Gate, and Build, Unit Tests & APK Provenance.

A delivery report must still inspect the resulting artifact set and cross-check the APK SHA-256 against the index JSON. The overall workflow result is read from GitHub Actions after all jobs finish; it is not guessed from the APK-generation step. Physical-device QA remains a separate manual status.

If a workflow run predates this implementation, it does not retroactively gain provenance metadata. Rebuild the exact source commit using the updated workflow.


## 7. Embedded in-app build identity

The pre-build asset at app/src/main/assets/build-provenance.json and post-build sidecar app-debug.provenance.json are generated by the same Python record builder and share one JSON schema. Before assembly, the embedded artifact fields intentionally use size_bytes: 0 and sha256: "EMBEDDED_PRE_BUILD"; the sidecar records the final APK byte size and SHA-256.

The build_details object records build_time_wib (Asia/Jakarta), git_sha_short, last_commit_subject, recent_commits, and changelog_highlight. The Settings Version dialog reads the embedded asset offline and falls back to generated BuildConfig fields if the asset is missing or invalid.

The Embedded Provenance Gate extracts assets/build-provenance.json from the actual APK and fails CI if the CL or event-specific source SHA does not match the GitHub run. It also requires recent_commits to remain an array. The embedded record is build metadata, not a cryptographic attestation; the post-build SHA-256 sidecar and run-level artifact index remain authoritative for APK byte identity.


The changelog highlight deliberately summarizes the first non-verification change section (Added, Changed, or Fixed). Verification-status bullets are excluded so an earlier PENDING statement is not surfaced as a current feature summary after a later CI run succeeds.
