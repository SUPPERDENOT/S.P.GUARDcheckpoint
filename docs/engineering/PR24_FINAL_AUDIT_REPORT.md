# Addendum — 2026-12-15: P0 Manual Refresh IPC, Tactical HUD & Matrix Resize

## Status and exact-head CI evidence

- PR: [#24](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/24) — **OPEN / UNMERGED**.
- Branch: `feat/home-screen-instrument-widgets-part-2-final`.
- Verified source HEAD: `78a6efa524f2243631dfc610289c12769f9e4154`.
- CI: **CL1986**, Run ID `49558474471` — all required jobs completed **SUCCESS**:
  - `Changelog Validation`: SUCCESS.
  - `Anti-Slop UI Audit Gate`: SUCCESS.
  - `Build, Unit Tests & APK Provenance`: SUCCESS, including `Embedded Provenance Gate`.
- JUnit XML: **95 suites / 793 tests / 793 passed / 0 failures / 0 errors / 0 skipped**.
- Build artifact: `android-debug-build-set-CL1986`, GitHub Artifact ID `16887774379`.
- Run-level provenance index: `android-build-provenance-index-CL1986`, Artifact ID `16888865077`.
- APK: `app-debug.apk`, 18,968,489 bytes.
- APK SHA-256: `9d7a1c3eeb5fbd24c2ea37f66ced82d7b24a8310ccd54370cd7dcbe42f8d6f1d`. The sidecar `app-debug.sha256` and run-level index agree with this digest.
- Android identity is unchanged: applicationId `com.superdenot.superdguard`, namespace `com.superdenot.powerguard`, versionName `1.0.0`, versionCode `1`.
- The APK's embedded `build-provenance.json` intentionally retains pre-build placeholders (`size_bytes: 0`, `sha256: EMBEDDED_PRE_BUILD`, and pending-at-generation verification fields); final APK integrity is supplied and verified by the external SHA-256 sidecar and run-level provenance index.
- Physical QA on itel P55 / Peluncur OS itel 13.0.0.113 remains **NOT RUN**. CI success does not substitute for the requested device interaction/resize test.

## Implemented corrections

### P0 — Manual refresh broadcast IPC

- Added app-owned action `com.superdenot.powerguard.action.MANUAL_WIDGET_REFRESH`.
- `createWidgetTapRefreshIntent()` now creates an explicit provider Intent, scopes it with `setPackage(context.packageName)`, sets data to null, and supplies both `EXTRA_APPWIDGET_ID` and `EXTRA_APPWIDGET_IDS` plus `EXTRA_MANUAL_REFRESH=true`.
- Manual refresh PendingIntents use `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`.
- `InstrumentWidgetProvider.onReceive()` recognizes the custom action or manual-refresh extra before calling `super.onReceive()`.
- The cached widget snapshot is rendered immediately after progress starts, so the determinate scan bar visibly begins at 25% before sensor/Bluetooth reads.
- `goAsync()` completion is protected by a `finally` block and an atomic finish guard.
- The custom action was added to exactly the four widget receiver intent-filters. No receiver attributes, component permissions, services, or unrelated manifest declarations changed.
- App-originated config/snapshot refreshes now dispatch directly to provider instances in-process. This also removes remaining app-sent `ACTION_APPWIDGET_UPDATE` protected broadcasts; the standard action remains registered for launcher/system updates. Bento Deck's Bluetooth refresh remains on its separate app-owned `BluetoothWidgetEventReceiver.ACTION_REFRESH` action.

Actual source excerpt:

```kotlin
internal const val ACTION_MANUAL_WIDGET_REFRESH =
    "com.superdenot.powerguard.action.MANUAL_WIDGET_REFRESH"

return Intent(context, providerClass)
    .setAction(ACTION_MANUAL_WIDGET_REFRESH)
    .setPackage(context.packageName)
    .setData(null)
    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
    .putExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, true)
```

Receiver dispatch begins before the superclass handler:

```kotlin
val manualRefresh = intent.action == ACTION_MANUAL_WIDGET_REFRESH ||
    intent.getBooleanExtra(EXTRA_MANUAL_REFRESH, false)
if (!manualRefresh && !legacyManualRefresh) {
    super.onReceive(context, intent)
    return
}
```

### P0 — Determinate scan bar height

Both `widget_refresh_progress` and `widget_refresh_progress_light` now declare `layout_height="3dp"`, `minHeight="3dp"`, `maxHeight="3dp"`, `indeterminate="false"`, and `max="100"` in:
- `widget_precision_telemetry.xml`
- `widget_telemetry_matrix.xml`
- `widget_bento_deck.xml`
- `widget_tactical_hud.xml`
- `widget_refresh_progress_overlay.xml`

The nine provider/runtime/preview `widget_*.xml` layouts contain zero raw `<View>` tags; the separate refresh overlay was also checked and contains zero.

### P1 — Tactical HUD width tiers

- Below 185dp (2×1): Gear is `GONE`; the content uses 10dp horizontal padding and 11.5dp text.
- 185–259dp (3×1): Gear is `VISIBLE` at 48×48dp; text is 12dp. Compact metric values omit internal unit spaces to preserve fit, while separators remain `" • "`.
- At least 260dp (4×1): Gear remains `VISIBLE` at 48×48dp; text is 12dp and the full formatted metric values are restored.
- The API 31+ runtime Gear width/height actions remain guarded by `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`.
- Regression tests measure all three width tiers and assert no line ellipsis for the tested 2×1, 3×1, and 4×1 sample layouts.

Actual visibility rule:

```kotlin
setViewVisibility(
    R.id.widget_settings_button,
    if (small) View.GONE else View.VISIBLE
)
```

### P1 — Telemetry Matrix 3×2

- The main grid's two metric columns use `layout_width="0dp"` and `layout_weight="1"`, preserving a 50:50 split.
- The four-metric grid uses its compact tier below 255dp: 10dp card padding, 6dp total inter-column gap, 10.5dp labels, and 13.5–14.5dp values.
- Metric labels, values, and sub-labels are single-line with end ellipsis. The separate two-metric layout remains unchanged and retains its previous compact-width threshold.
- Added explicit 210dp coverage in `WidgetResizeScaleTest.kt`.

Actual responsive threshold:

```kotlin
val two = metrics.size == 2
val compact = if (two) activeWidth in 1 until 220 else activeWidth in 1 until 255
```

## Locked-area and execution guardrails

A comparison from task starting HEAD `4d91423e478918442a6d9960ecf86f8b5b131aac` to verified HEAD `78a6efa524f2243631dfc610289c12769f9e4154` confirms **zero changed paths** in the locked P0 area:
- `BatteryMonitorService.kt`
- `PowerConnectionReceiver.kt`
- Room entities, schema, DAOs, and migrations
- `RECOVERY_HOLD`
- `WidgetStyleResolver.kt`
- `WidgetFrameRenderer.kt`
- `widget_telemetry_matrix_two.xml`

No local `./gradlew` execution, force-push, or PR merge was performed. PR #24 remains OPEN / UNMERGED so the owner can perform physical testing on the itel P55.

---

# PR #24 — Final synchronization update (2026-12-15 20:00 WIB)

> This addendum supersedes earlier HEAD/CI figures below wherever they conflict. Historical CI evidence is retained as historical evidence and is not a final pass for the current HEAD.

## Current synchronization and verification

- Branch: `feat/home-screen-instrument-widgets-part-2-final`
- PR: [#24](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/24) — OPEN / UNMERGED.
- PR head: `7a29d88caa98446ddc3c4cbd938831dc7e6953eb`.
- Main target: `072802846b4746fb75bac0056bfe97c2923867bd`.
- Ancestry comparison: main is already an ancestor of the supplied PR HEAD (merge-base equals main; behind_by=0). No additional `git merge main` is needed or performed.
- The main changes, including the existing in-app `Version` button, are retained; this synchronization pass does not modify widget implementation.
- Physical launcher/widget-picker QA on itel P55 / HiOS: READY TO RUN, but NOT RUN. CI/Robolectric is not physical-device evidence.

## Current exact-HEAD CI — CL1894

[Android CI CL1894 / Run ID 49483263330](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49483263330) was triggered for PR head `7a29d88caa98446ddc3c4cbd938831dc7e6953eb` (workflow merge ref `cf94ffb76291006809cb3a1e49bdf50cce0c0b01`).

| Required job | Result |
|---|---|
| Changelog Validation | COMPLETED / SUCCESS |
| Anti-Slop UI Audit Gate | COMPLETED / SUCCESS |
| Build, Unit Tests & APK Provenance | COMPLETED / FAILURE |
| Embedded Provenance Gate | SKIPPED because the build/test job failed |

JUnit summary from the CI log: **790 tests completed; 787 passed; 3 failed; 0 skipped**. Failures:
- `WidgetProviderRemoteViewsTest.tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers` — line 1013.
- `WidgetProviderRemoteViewsTest.gearVisibilityMatchesMinimumFootprintContracts` — line 1067.
- `WidgetResizeScaleTest.tacticalHudDeclaresFourByOneAndUsesTheRequiredContentGeometry` — line 74.

`assembleDebug` completed successfully inside the combined Gradle invocation, but the invocation failed at `testDebugUnitTest`. The workflow stopped before provenance validation and artifact upload. Therefore no CL1894 `android-debug-build-set` artifact ID or final APK SHA-256 exists to report. Do not reuse the older CL1906/CL1914 artifact/checksum as evidence for this HEAD.

## Gate status

- Synchronization: PASS (main ancestor already present).
- PR description and report: updated to identify HEAD `7a29d88`, widget scope, main's Version button, and physical-device QA state.
- Final CI: BLOCKED by the three unit-test failures above. PR must remain OPEN / UNMERGED.
- Next technical action: inspect and fix the three failing Tactical HUD assertions on this branch, then rerun GitHub Actions on the resulting new HEAD. No local Gradle run is authorized by this task.

---

# PR #24 — Final P1 Widget Audit & Verification

## 1. Identitas dan status

| Item | Nilai |
|---|---|
| Repository | SUPPERDENOT/S.P.GUARDcheckpoint |
| PR | [#24](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/24) |
| Branch | feat/home-screen-instrument-widgets-part-2-final |
| Base branch | main |
| Main SHA yang disinkronkan | 072802846b4746fb75bac0056bfe97c2923867bd |
| Merge commit sinkronisasi main → PR #24 | 6d0a7ca0037e2a9112ba1c1ebe1394bcd247e828 |
| Final PR head/source SHA terverifikasi | ccb82409110f6eefbabd030d91ed1597448cd7b7 |
| PR merge-ref commit yang diuji CI | 3f9bcc67d8e4e55f6e2faf60b115278e832e12d8 |
| Status PR | OPEN / UNMERGED |
| Merge / force-push | Tidak dilakukan |
| Physical HiOS / itel P55 QA | NOT RUN |

Merge commit `6d0a7ca` memiliki main SHA `0728028` sebagai parent. Karena main sudah menjadi ancestor branch, tidak dibuat merge kedua yang tidak diperlukan. PR #24 tetap terbuka dan belum digabung.

## 2. P1-1 — Gear Tactical HUD 48×48dp pada 2×1

### Implementasi aktual

`TacticalHudWidgetProvider.kt` menentukan tier kecil di bawah 185dp, menghilangkan gauge dan persentase baterai pada tier tersebut, tetapi mempertahankan dua baris teks telemetri. Gear selalu dipaksa terlihat dan targetnya 48×48dp:

```kotlin
setViewVisibility(R.id.widget_settings_button, View.VISIBLE)
setTextViewTextSize(
    R.id.widget_settings_button,
    TypedValue.COMPLEX_UNIT_DIP,
    if (small || medium) 16f else 20f
)
setViewPadding(R.id.widget_settings_button, 0, 0, 0, 0)
setViewPadding(R.id.hud_content_row, if (small) 0 else px(8), 0, px(48), 0)
setFloat(R.id.hud_battery_status, "setTextScaleX", if (small) 0.85f else 1f)
setFloat(R.id.hud_metric_line, "setTextScaleX", if (small) 0.85f else 1f)
```

Runtime sizing memakai API RemoteViews yang tersedia mulai Android 12/API 31. Untuk API lebih lama, ukuran 48dp tetap berasal dari XML:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    setViewLayoutWidth(
        R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP
    )
    setViewLayoutHeight(
        R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP
    )
}
```

XML `widget_tactical_hud.xml`:

```xml
<TextView
    android:id="@+id/widget_settings_button"
    android:layout_width="48dp"
    android:layout_height="48dp"
    android:elevation="2dp"
    android:layout_gravity="end|center_vertical"
    android:gravity="center"
    android:contentDescription="Pengaturan widget"
    android:text="⚙"
    android:textSize="20dp"
    android:maxLines="1"
    android:ellipsize="end" />
```

Regression coverage diperbarui untuk:
- Gear tetap `View.VISIBLE` pada lebar 160dp / 2×1.
- Lebar dan tinggi Gear 48dp pada semua tier.
- Padding area konten menyediakan ruang 48dp untuk Gear.
- Label status dan metrik memakai bentuk compact pada tier sempit.
- Fallback XML 48dp diverifikasi pada API 26; RemoteViews resize API hanya dipanggil pada API 31+.

### Hasil P1-1

<badge color="success">SOURCE + REGRESSION TEST PASS</badge>

CI CL1906 lulus seluruh unit test, termasuk regresi Tactical HUD.

## 3. P1-2 — DESIGN.md dan kontrak resize metadata

Metadata provider dipertahankan sesuai kontrak yang diuji:

| Widget | Metadata resize | Kontrak DESIGN.md |
|---|---|---|
| Tactical HUD | `resizeMode="horizontal"`; default 4×1; `minResizeWidth=140dp`; maksimum 360dp | 2×1–4×1, horizontal-only |
| Telemetry Matrix | `resizeMode="horizontal"`; default 3×2; rentang lebar 180–360dp | 3×2–4×2, horizontal-only |
| Precision Telemetry | `resizeMode="none"`; target 2×2; footprint 104×110dp | Fixed 2×2 |
| Bento Deck | `resizeMode="none"`; target 2×3; footprint 126×185dp | Fixed 2×3 |

`DESIGN.md` telah diperbarui agar konsisten dengan empat file metadata XML tersebut. Regression test `manifestRegistersExactlyFourResizableProviders` memeriksa target cell dan mode resize provider.

### Hasil P1-2

<badge color="success">DESIGN / XML CONTRACT ALIGNED</badge>

Tidak ada perubahan pada metadata provider untuk mengubah kontrak yang sudah lulus pengujian.

## 4. Audit refresh, scan bar, dan layout

- Scan bar tetap determinate, horizontal, di tepi atas, tinggi 3dp, maksimum 100.
- Tahapan progres tetap 25% → 55% → 85% → 100% pada 0ms, 220ms, 440ms, dan 660ms; progress window 900ms.
- Matrix dua-metrik tetap menggunakan `widget_refresh_progress_overlay.xml`; `widget_telemetry_matrix_two.xml` tidak diubah.
- `createWidgetTapRefreshIntent()` tidak menetapkan data URI. Test `cardTapRefreshUsesExplicitProviderIntentAndUniqueWidgetRequestCodes` dan `refreshWidgetRoutesRootAndMainContentToProviderBroadcastOnly` memverifikasi `Intent.data == null`.
- Test `allWidgetLayoutsAvoidRawViewElements` memeriksa sembilan layout: Precision runtime/preview, Tactical runtime/preview, Bento runtime/preview, Matrix runtime/preview, dan Matrix two-metric. Tidak ada tag mentah `<View>`.
- Git tree HEAD tidak memiliki `widget_scan_bar_vector_dark.xml`, `widget_scan_bar_vector_light.xml`, `widget_scan_bar_translate.xml`, atau path `widget_water_wave_overlay`.
- `widget_refresh_progress_overlay.xml` adalah layout overlay tambahan di luar sembilan layout yang diperiksa oleh test raw-`<View>`; layout tersebut juga memakai ProgressBar determinate 3dp.

## 5. Guardrail P0 dan identitas aplikasi

Compare incremental dari merge commit sinkronisasi `6d0a7ca0037e2a9112ba1c1ebe1394bcd247e828` ke final source HEAD `ccb82409110f6eefbabd030d91ed1597448cd7b7` hanya menunjukkan perubahan pada CHANGELOG, DESIGN, Tactical HUD provider/layout/preview, widget regression tests, dan QUALITY_CHECKLIST.

**0 diff incremental** pada area P0 berikut:
- `BatteryMonitorService.kt`, `PowerConnectionReceiver.kt`.
- Room entities, schema, DAOs, migrations.
- `RECOVERY_HOLD`.
- `AndroidManifest.xml`.
- `WidgetStyleResolver.kt`, `WidgetFrameRenderer.kt`.
- `widget_telemetry_matrix_two.xml`.
- `app/build.gradle.kts` / identitas aplikasi.

Identitas yang diperiksa pada `app/build.gradle.kts`:
- `applicationId = "com.superdenot.superdguard"`
- `namespace = "com.superdenot.powerguard"`
- `versionName = "1.0.0"`
- `versionCode = 1`

Pengecualian Bluetooth pada `BatteryMonitorService.kt` adalah bagian dari baseline PR #24 yang sudah ada sebelum P1 follow-up ini; tidak ada perubahan incremental terhadap file tersebut pada rangkaian perbaikan ini.

## 6. Verifikasi GitHub Actions final

[Android CI CL1906 / Run ID 49527479544](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49527479544)

| Pemeriksaan | Status |
|---|---|
| Changelog Validation | COMPLETED / SUCCESS |
| Anti-Slop UI Audit Gate | COMPLETED / SUCCESS |
| Build, Unit Tests & APK Provenance | COMPLETED / SUCCESS |
| Embedded Provenance Gate | COMPLETED / SUCCESS |
| `testDebugUnitTest` | SUCCESS |
| `assembleDebug` | SUCCESS |

JUnit XML di dalam artifact diekstrak dan dijumlahkan dari 95 file suite:
- Total: **791**
- Lulus: **791**
- Gagal: **0**
- Error: **0**
- Skipped: **0**

Artifact:
| Nama | ID | Ukuran |
|---|---:|---:|
| `android-debug-build-set-CL1906` | `16871113621` | 18,362,808 bytes |
| `android-build-provenance-index-CL1906` | `16872905396` | 519 bytes |

APK:
- File: `app-debug.apk`
- Ukuran: 18,968,197 bytes
- SHA-256: `5afef67c55a2e3655982bd60f93f522ae0f2628be9fc46b4230a02e736ce8993`

Checksum dihitung ulang dari APK di artifact dan cocok dengan `app-debug.sha256` serta `apk_sha256` pada run-level artifact index.

## 7. Isi aktual assets/build-provenance.json di dalam APK

Embedded Provenance Gate menjalankan `unzip -p app-debug.apk assets/build-provenance.json`, lalu memvalidasi CL dan source SHA terhadap event PR. JSON berikut diekstrak langsung dari APK CL1906, bukan dari file sidecar pasca-build:

```json
{
  "schema_version": 1,
  "artifact": {
    "file_name": "app-debug.apk",
    "size_bytes": 0,
    "sha256": "EMBEDDED_PRE_BUILD",
    "github_artifact_name": "android-debug-build-set-CL1906",
    "github_artifact_id": null,
    "github_artifact_id_note": "GitHub assigns the artifact ID after upload; see the run-level provenance index."
  },
  "application": {
    "label": "Superd Guard",
    "application_id": "com.superdenot.superdguard",
    "gradle_namespace": "com.superdenot.powerguard",
    "version_name": "1.0.0",
    "version_code": 1,
    "build_variant": "debug"
  },
  "source": {
    "repository": "SUPPERDENOT/S.P.GUARDcheckpoint",
    "branch": "feat/home-screen-instrument-widgets-part-2-final",
    "git_ref": "refs/pull/24/merge",
    "build_commit_sha": "3f9bcc67d8e4e55f6e2faf60b115278e832e12d8",
    "pull_request_head_sha": "ccb82409110f6eefbabd030d91ed1597448cd7b7",
    "event": "pull_request",
    "workflow": "Android CI"
  },
  "ci": {
    "cl": "CL1906",
    "run_number": 1906,
    "run_id": 49527479544,
    "run_attempt": 1,
    "run_url": "https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49527479544",
    "build_timestamp_utc": "2026-12-15T11:17:18Z"
  },
  "changelog": {
    "file": "CHANGELOG.md",
    "latest_heading": "2026-12-15 — PR #24 P1 Tactical HUD Gear & Resize Contract"
  },
  "verification": {
    "unit_tests": "PENDING_PRE_BUILD",
    "assemble_debug": "PENDING_PRE_BUILD",
    "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
    "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
    "physical_device_qa": "NOT_RUN_BY_CI"
  },
  "build_details": {
    "build_time_wib": "15 Dec 2026, 18:16 WIB",
    "git_sha_short": "ccb8240",
    "last_commit_subject": "Merge ccb82409110f6eefbabd030d91ed1597448cd7b7 into 072802846b4746fb75bac0056bfe97c2923867bd",
    "recent_commits": [
      "3f9bcc6 Merge ccb82409110f6eefbabd030d91ed1597448cd7b7 into 072802846b4746fb75bac0056bfe97c2923867bd",
      "ccb8240 test: verify 48dp Tactical HUD XML fallback on API 26",
      "a2a781a test: use prewarmed API 26 for legacy widget target coverage",
      "654ad85 test: verify Tactical HUD Gear target on pre-Android 12",
      "7c4d52e fix(widget): guard RemoteViews gear sizing on API 31+"
    ],
    "changelog_highlight": "Kept the Tactical HUD Gear visible at the minimum 2×1 footprint with a 48×48dp touch target; compact status/telemetry text is abbreviated and scaled to fit beside it. • Aligned DESIGN.md widget footprint and resize statements with the tested widget provider metadata: Tactical HUD and Telemetry Matrix horizontal-only; Precision Telemetry fixed 2×2; Bento Deck fixed 2×3. • Preserved the determinate 3dp top-edge scan bars, refresh feedback phases, two-metric Matrix overlay, and opaque true-black default OLED surface."
  }
}
```

**Interpretasi penting:** embedded JSON memang dibuat sebelum APK final selesai. Karena itu `size_bytes=0`, `sha256=EMBEDDED_PRE_BUILD`, dan status test/build di dalam embedded JSON masih `PENDING_PRE_BUILD`. SHA-256 final APK dan artifact ID setelah upload dicatat pada sidecar `app-debug.provenance.json`, `app-debug.sha256`, dan run-level artifact index. Embedded Provenance Gate membuktikan identitas CL dan source SHA di dalam APK cocok dengan workflow PR.

## 8. Pekerjaan tersisa dan keputusan

- Physical QA pada launcher HiOS / itel P55, widget picker, dan tampilan perangkat nyata: **NOT RUN**. CI/Robolectric bukan pengganti pengujian perangkat.
- PR #24 harus tetap **OPEN / UNMERGED**.
- Tidak ada merge ke main, force-push, atau perubahan P0 pada follow-up P1 ini.


---

## 9. Latest verification after documentation sync — CL1912

Bagian ini memperbarui bukti CI setelah CHANGELOG, QUALITY_CHECKLIST, dan laporan audit disinkronkan. Data CL1906 di atas merupakan run verifikasi source code sebelumnya; **CL1912 adalah run PR terakhir pada HEAD `8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed`**.

| Item | Nilai |
|---|---|
| PR head/source SHA | `8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed` |
| PR merge-ref build SHA | `8eecfe84520d3b225980a970c8779b8be3a01900` |
| CI | CL1912 |
| Run ID | `49528531003` |
| Run conclusion | COMPLETED / SUCCESS |
| Changelog Validation | SUCCESS |
| Anti-Slop UI Audit Gate | SUCCESS |
| Build, Unit Tests & APK Provenance | SUCCESS |
| Embedded Provenance Gate | SUCCESS |
| JUnit XML | 791 passed / 0 failed / 0 errors / 0 skipped; 95 suites |
| assembleDebug | SUCCESS |

[GitHub Actions CL1912](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49528531003)

Artifact final pada run CL1912:
- `android-debug-build-set-CL1912` — ID `16872002363`, 18,364,115 bytes.
- `android-build-provenance-index-CL1912` — ID `16872037476`.
- APK size: 18,968,193 bytes.
- APK SHA-256: `cddcc808d8fcb94a6db7af3548c1c2a74b1143fdabd5938c7b9733fe7323d533`.
- Hash dihitung ulang dari APK dan cocok dengan sidecar `app-debug.sha256` serta run-level index.

Embedded asset pada APK CL1912 diverifikasi dengan `unzip -p app-debug.apk assets/build-provenance.json`. Nilai pentingnya:
- `ci.cl = CL1912`
- `ci.run_id = 49528531003`
- `source.pull_request_head_sha = 8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed`
- `source.build_commit_sha = 8eecfe84520d3b225980a970c8779b8be3a01900`
- `artifact.sha256 = EMBEDDED_PRE_BUILD` dan `artifact.size_bytes = 0` sesuai desain pre-build; hash final APK berada di sidecar dan artifact index.

JSON embedded aktual CL1912:

```json
{
  "schema_version": 1,
  "artifact": {
    "file_name": "app-debug.apk",
    "size_bytes": 0,
    "sha256": "EMBEDDED_PRE_BUILD",
    "github_artifact_name": "android-debug-build-set-CL1912",
    "github_artifact_id": null,
    "github_artifact_id_note": "GitHub assigns the artifact ID after upload; see the run-level provenance index."
  },
  "application": {
    "label": "Superd Guard",
    "application_id": "com.superdenot.superdguard",
    "gradle_namespace": "com.superdenot.powerguard",
    "version_name": "1.0.0",
    "version_code": 1,
    "build_variant": "debug"
  },
  "source": {
    "repository": "SUPPERDENOT/S.P.GUARDcheckpoint",
    "branch": "feat/home-screen-instrument-widgets-part-2-final",
    "git_ref": "refs/pull/24/merge",
    "build_commit_sha": "8eecfe84520d3b225980a970c8779b8be3a01900",
    "pull_request_head_sha": "8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed",
    "event": "pull_request",
    "workflow": "Android CI"
  },
  "ci": {
    "cl": "CL1912",
    "run_number": 1912,
    "run_id": 49528531003,
    "run_attempt": 1,
    "run_url": "https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49528531003",
    "build_timestamp_utc": "2026-12-15T11:23:10Z"
  },
  "changelog": {
    "file": "CHANGELOG.md",
    "latest_heading": "2026-12-15 — PR #24 P1 Tactical HUD Gear & Resize Contract"
  },
  "verification": {
    "unit_tests": "PENDING_PRE_BUILD",
    "assemble_debug": "PENDING_PRE_BUILD",
    "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
    "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
    "physical_device_qa": "NOT_RUN_BY_CI"
  },
  "build_details": {
    "build_time_wib": "15 Dec 2026, 18:22 WIB",
    "git_sha_short": "8ee43c8",
    "last_commit_subject": "Merge 8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed into 072802846b4746fb75bac0056bfe97c2923867bd",
    "recent_commits": [
      "8eecfe8 Merge 8ee43c87c17b0be4d8f1cff8afc9a3b3fe77e1ed into 072802846b4746fb75bac0056bfe97c2923867bd",
      "8ee43c8 docs: replace PR24 audit report with final P1 and CL1906 evidence",
      "87867e0 docs: close PR24 P1 checklist with CL1906 evidence",
      "2b4999b docs: record successful PR24 P1 widget verification",
      "ccb8240 test: verify 48dp Tactical HUD XML fallback on API 26"
    ],
    "changelog_highlight": "Kept the Tactical HUD Gear visible at the minimum 2×1 footprint with a 48×48dp touch target; compact status/telemetry text is abbreviated and scaled to fit beside it. • Aligned DESIGN.md widget footprint and resize statements with the tested widget provider metadata: Tactical HUD and Telemetry Matrix horizontal-only; Precision Telemetry fixed 2×2; Bento Deck fixed 2×3. • Preserved the determinate 3dp top-edge scan bars, refresh feedback phases, two-metric Matrix overlay, and opaque true-black default OLED surface."
  }
}
```

CL1912 menguji branch setelah perubahan dokumen; perubahan source widget tidak terjadi setelah source HEAD `ccb8240`. Report ini kemudian menerima addendum dokumentasi untuk mencatat CL1912. PR tetap OPEN / UNMERGED.


---

# PR #24 — Tactical HUD 48dp regression verification (CL1916)

> This section supersedes prior statements about the unresolved three-test Tactical HUD failure. CL1916 completed successfully on the exact PR HEAD recorded below. No additional test-source edit was necessary after that green run; the archive contains passing JUnit XML for the affected regression tests.

## Run identity and outcome

- PR: [#24](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/24) — **OPEN / UNMERGED**.
- Branch: `feat/home-screen-instrument-widgets-part-2-final`.
- PR HEAD tested: `9f1096fc571ee1420d96cbd69c3ffa577608ae63`.
- CI: **CL1916**, Run ID **49546043795** ([GitHub Actions](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49546043795)).
- Changelog Validation: COMPLETED / SUCCESS.
- Anti-Slop UI Audit Gate: COMPLETED / SUCCESS.
- Build, Unit Tests & APK Provenance: COMPLETED / SUCCESS.
- Embedded Provenance Gate: COMPLETED / SUCCESS.
- APK checksum verification and both artifact uploads: SUCCESS.

## JUnit XML — direct artifact inspection

The `android-debug-build-set-CL1916` artifact contains 95 JUnit XML suite files. Aggregating their root counters gives:

| Counter | Result |
|---|---:|
| Total tests | **791** |
| Passed | **791** |
| Failed | **0** |
| Errors | **0** |
| Skipped | **0** |

This is **791/791**, not 790/790. The count above is taken from the archived XML files rather than inferred from the Gradle job conclusion.

The previously failing Tactical HUD regression cases are green in the archived XML:
- `WidgetProviderRemoteViewsTest.tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers` — passed.
- `WidgetProviderRemoteViewsTest.gearVisibilityMatchesMinimumFootprintContracts` — passed.
- `WidgetResizeScaleTest.tacticalHudDeclaresFourByOneAndUsesTheRequiredContentGeometry` — passed.

Additional Gear/compact-footprint coverage also passed:
- `tacticalHudTwoByOneKeepsGear48DpAndAllSixMetricsWithoutTextClipping`.
- `tacticalHudGearKeepsXml48DpTargetBeforeRemoteViewsResizeApi`.

## APK artifact, checksum and provenance index

- Build-set artifact: `android-debug-build-set-CL1916`.
- GitHub artifact ID: **16881992995**.
- Artifact ZIP size: 18,362,707 bytes.
- Provenance-index artifact: `android-build-provenance-index-CL1916`, ID **16881858114**.
- APK: `app-debug.apk`, size **18,968,185 bytes**.
- APK SHA-256: `e62a643588ca9c6117743c6cac16a80a7d1176c5426c313f5e76151b1bcdb88b`.
- The APK hash was independently recomputed from the APK bytes in the downloaded build-set archive and matches both `app-debug.provenance.json` and `build-set-index.json`.
- Artifact ZIP SHA-256 (different object from the APK): `a3ba080abbd66f003dda4bab8ff5d5417c04b87a5572471756ea81d432206ca7`.

## Exact embedded `assets/build-provenance.json`

Extracted directly from `app-debug.apk` inside `android-debug-build-set-CL1916`:

```json
{
  "schema_version": 1,
  "artifact": {
    "file_name": "app-debug.apk",
    "size_bytes": 0,
    "sha256": "EMBEDDED_PRE_BUILD",
    "github_artifact_name": "android-debug-build-set-CL1916",
    "github_artifact_id": null,
    "github_artifact_id_note": "GitHub assigns the artifact ID after upload; see the run-level provenance index."
  },
  "application": {
    "label": "Superd Guard",
    "application_id": "com.superdenot.superdguard",
    "gradle_namespace": "com.superdenot.powerguard",
    "version_name": "1.0.0",
    "version_code": 1,
    "build_variant": "debug"
  },
  "source": {
    "repository": "SUPPERDENOT/S.P.GUARDcheckpoint",
    "branch": "feat/home-screen-instrument-widgets-part-2-final",
    "git_ref": "refs/pull/24/merge",
    "build_commit_sha": "26d3408009bfcb52fb4100330a528984a19c5d17",
    "pull_request_head_sha": "9f1096fc571ee1420d96cbd69c3ffa577608ae63",
    "event": "pull_request",
    "workflow": "Android CI"
  },
  "ci": {
    "cl": "CL1916",
    "run_number": 1916,
    "run_id": 49546043795,
    "run_attempt": 1,
    "run_url": "https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49546043795",
    "build_timestamp_utc": "2026-12-15T13:02:09Z"
  },
  "changelog": {
    "file": "CHANGELOG.md",
    "latest_heading": "2026-12-15 — PR #24 P1 Tactical HUD Gear & Resize Contract"
  },
  "verification": {
    "unit_tests": "PENDING_PRE_BUILD",
    "assemble_debug": "PENDING_PRE_BUILD",
    "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
    "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
    "physical_device_qa": "NOT_RUN_BY_CI"
  },
  "build_details": {
    "build_time_wib": "15 Dec 2026, 20:01 WIB",
    "git_sha_short": "9f1096f",
    "last_commit_subject": "Merge 9f1096fc571ee1420d96cbd69c3ffa577608ae63 into 072802846b4746fb75bac0056bfe97c2923867bd",
    "recent_commits": [
      "26d3408 Merge 9f1096fc571ee1420d96cbd69c3ffa577608ae63 into 072802846b4746fb75bac0056bfe97c2923867bd",
      "9f1096f docs: refresh PR24 final audit status for current head",
      "2ddfe76 docs: add latest PR24 CL1912 verification evidence",
      "8ee43c8 docs: replace PR24 audit report with final P1 and CL1906 evidence",
      "87867e0 docs: close PR24 P1 checklist with CL1906 evidence"
    ],
    "changelog_highlight": "Kept the Tactical HUD Gear visible at the minimum 2×1 footprint with a 48×48dp touch target; compact status/telemetry text is abbreviated and scaled to fit beside it. • Aligned DESIGN.md widget footprint and resize statements with the tested widget provider metadata: Tactical HUD and Telemetry Matrix horizontal-only; Precision Telemetry fixed 2×2; Bento Deck fixed 2×3. • Preserved the determinate 3dp top-edge scan bars, refresh feedback phases, two-metric Matrix overlay, and opaque true-black default OLED surface."
  }
}
```

The embedded asset is intentionally generated before final APK packaging, so its `size_bytes: 0`, `sha256: EMBEDDED_PRE_BUILD`, and pre-build verification placeholders are expected. The final APK SHA-256 is recorded in the external `app-debug.provenance.json`, `app-debug.sha256`, and run-level `build-set-index.json`; the Embedded Provenance Gate verified the embedded CL and PR-head SHA against this workflow event.

## Device QA and PR state

- itel P55 / HiOS physical launcher, widget-picker, add, resize, and Gear interaction checks: **READY TO RUN — NOT RUN**.
- CI/Robolectric evidence does not replace physical-device QA.
- PR #24 remains **OPEN / UNMERGED**.
- No local `./gradlew`, force-push, or merge was performed.

---


---

# Latest exact-HEAD verification — CL1918

This is the latest CI evidence after the CL1916 report addendum. CL1918 tested the report-updated PR HEAD `7e280302090d7557bef41c5394a55e92cdcf492b`; the only source change since the CL1916 widget code test was documentation.

- PR: #24, **OPEN / UNMERGED**.
- Branch: `feat/home-screen-instrument-widgets-part-2-final`.
- PR HEAD tested: `7e280302090d7557bef41c5394a55e92cdcf492b`.
- Workflow: [Android CI CL1918 / Run ID 49546761502](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49546761502) — **COMPLETED / SUCCESS**.
- Changelog Validation: SUCCESS.
- Anti-Slop UI Audit Gate: SUCCESS.
- Build, Unit Tests & APK Provenance: SUCCESS.
- Embedded Provenance Gate: SUCCESS.
- JUnit XML: **791 total; 791 passed; 0 failed; 0 errors; 0 skipped**, aggregated from 95 XML suites in the downloaded build-set.

## CL1918 traceable APK

- Build-set artifact: `android-debug-build-set-CL1918` — GitHub artifact ID **16882802729**.
- Provenance index: `android-build-provenance-index-CL1918` — artifact ID **16882587848**.
- APK size: **18,968,193 bytes**.
- APK SHA-256: `39f79cb5a98211ced10645b0811950ddd2eaf7dcef6dad902a1e18af32b2b5c3`.
- Independently recomputed from APK bytes; matches `app-debug.sha256` and `app-debug.provenance.json`.
- Build-set ZIP digest (not the APK digest): `bec48b78b72c5227ebb21042d909a297d86388a1527be31b84ddd7e950dd0da2`.

## Exact embedded `assets/build-provenance.json` from CL1918 APK

```json
{
  "schema_version": 1,
  "artifact": {
    "file_name": "app-debug.apk",
    "size_bytes": 0,
    "sha256": "EMBEDDED_PRE_BUILD",
    "github_artifact_name": "android-debug-build-set-CL1918",
    "github_artifact_id": null,
    "github_artifact_id_note": "GitHub assigns the artifact ID after upload; see the run-level provenance index."
  },
  "application": {
    "label": "Superd Guard",
    "application_id": "com.superdenot.superdguard",
    "gradle_namespace": "com.superdenot.powerguard",
    "version_name": "1.0.0",
    "version_code": 1,
    "build_variant": "debug"
  },
  "source": {
    "repository": "SUPPERDENOT/S.P.GUARDcheckpoint",
    "branch": "feat/home-screen-instrument-widgets-part-2-final",
    "git_ref": "refs/pull/24/merge",
    "build_commit_sha": "7bc870d08ed99bd55918323ff6e9744b329842b3",
    "pull_request_head_sha": "7e280302090d7557bef41c5394a55e92cdcf492b",
    "event": "pull_request",
    "workflow": "Android CI"
  },
  "ci": {
    "cl": "CL1918",
    "run_number": 1918,
    "run_id": 49546761502,
    "run_attempt": 1,
    "run_url": "https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49546761502",
    "build_timestamp_utc": "2026-12-15T13:05:51Z"
  },
  "changelog": {
    "file": "CHANGELOG.md",
    "latest_heading": "2026-12-15 — PR #24 P1 Tactical HUD Gear & Resize Contract"
  },
  "verification": {
    "unit_tests": "PENDING_PRE_BUILD",
    "assemble_debug": "PENDING_PRE_BUILD",
    "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
    "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
    "physical_device_qa": "NOT_RUN_BY_CI"
  },
  "build_details": {
    "build_time_wib": "15 Dec 2026, 20:05 WIB",
    "git_sha_short": "7e28030",
    "last_commit_subject": "Merge 7e280302090d7557bef41c5394a55e92cdcf492b into 072802846b4746fb75bac0056bfe97c2923867bd",
    "recent_commits": [
      "7bc870d Merge 7e280302090d7557bef41c5394a55e92cdcf492b into 072802846b4746fb75bac0056bfe97c2923867bd",
      "7e28030 docs: record CL1916 green Tactical HUD and APK provenance evidence",
      "9f1096f docs: refresh PR24 final audit status for current head",
      "2ddfe76 docs: add latest PR24 CL1912 verification evidence",
      "8ee43c8 docs: replace PR24 audit report with final P1 and CL1906 evidence"
    ],
    "changelog_highlight": "Kept the Tactical HUD Gear visible at the minimum 2×1 footprint with a 48×48dp touch target; compact status/telemetry text is abbreviated and scaled to fit beside it. • Aligned DESIGN.md widget footprint and resize statements with the tested widget provider metadata: Tactical HUD and Telemetry Matrix horizontal-only; Precision Telemetry fixed 2×2; Bento Deck fixed 2×3. • Preserved the determinate 3dp top-edge scan bars, refresh feedback phases, two-metric Matrix overlay, and opaque true-black default OLED surface."
  }
}
```

The embedded object is a pre-build provenance record by design: `size_bytes=0`, `sha256=EMBEDDED_PRE_BUILD`, and the `PENDING_PRE_BUILD` markers are expected. The final APK checksum is independently recorded in the external sidecar and provenance index. The Embedded Provenance Gate checked CL1918 and the exact PR head against the workflow event.

Physical QA on itel P55 / HiOS remains **READY TO RUN — NOT RUN**. PR #24 remains **OPEN / UNMERGED**.


---

# Final report snapshot — CL1920 exact-HEAD green verification

- PR #24 state at verification: **OPEN / UNMERGED**.
- Branch: `feat/home-screen-instrument-widgets-part-2-final`.
- PR HEAD tested by this run: `0944e6580fb4f533ca9b95078dbba9e0da990866`.
- CI: **CL1920**, Run ID **49547366541** ([GitHub Actions](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49547366541)) — **COMPLETED / SUCCESS**.
- Changelog Validation: SUCCESS.
- Anti-Slop UI Audit Gate: SUCCESS.
- Build, Unit Tests & APK Provenance: SUCCESS.
- Embedded Provenance Gate: SUCCESS.
- JUnit XML (95 suite files): **791 total / 791 passed / 0 failed / 0 errors / 0 skipped**.

## CL1920 build-set

- Artifact name: `android-debug-build-set-CL1920`.
- GitHub artifact ID: **16881614556**.
- Provenance index artifact ID: **16881219878**.
- APK file: `app-debug.apk`.
- APK size: **18,968,185 bytes**.
- APK SHA-256 (recomputed from downloaded APK bytes and matching `app-debug.sha256` + `app-debug.provenance.json`):
  `cc83c95f73badfde34194e56c0fa85024a55f549deab20a55215238062f3797b`.
- Artifact ZIP SHA-256 (not the APK hash): `b365cbaf621fd197f5720280d1957ab6f63d73f178b7c432e55171db5d5f3d5f`.

The embedded asset in the CL1920 APK confirms `ci.cl=CL1920`, `ci.run_id=49547366541`, `source.pull_request_head_sha=0944e6580fb4f533ca9b95078dbba9e0da990866`, and `source.build_commit_sha=3ca64e971f4cfea37143f1e6d9a05ae01a2eed4b`. Its embedded `size_bytes=0` and `sha256=EMBEDDED_PRE_BUILD` are intentional pre-build placeholders; final APK integrity is verified by the external sidecar and artifact index.

The report-only commit containing this snapshot is a documentation update; the subsequent workflow run on that new HEAD is the final CI check. Physical itel P55 / HiOS QA remains **READY TO RUN — NOT RUN**. PR #24 remains **OPEN / UNMERGED**.
