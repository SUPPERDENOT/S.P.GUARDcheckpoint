# PR #24 — Laporan Audit dan Verifikasi Akhir Refresh Widget

## 1. Identitas dan status

| Item | Nilai |
|---|---|
| Repository | SUPPERDENOT/S.P.GUARDcheckpoint |
| PR | [#24](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/pull/24) |
| Branch | feat/home-screen-instrument-widgets-part-2-final |
| Base audit SHA | 44d86849d7c5cf8d5819e372c44e10dff3722223 |
| Implementation/source-test SHA | 5eba12af05849113f3cbfb5ab4ee2cb9975a9b1c |
| Package | com.superdenot.powerguard |
| PR state at implementation verification | OPEN / UNMERGED |
| Merge / force-push / main operation | Tidak dilakukan |
| Physical HiOS / itel P55 QA | NOT RUN |

Path aktual source widget adalah app/src/main/java/com/superdenot/powerguard/ui/widget/. Path widget/ tanpa ui/ pada brief tidak cocok dengan struktur repository.

## 2. Ringkasan audit awal

### 2.1 IPC refresh — akar masalah terverifikasi

Pada base SHA:
- manualRefreshRequestCode(appWidgetId) menggunakan appWidgetId * 31 + 17.
- createWidgetTapRefreshIntent() membuat Intent eksplisit ke provider dengan ACTION_APPWIDGET_UPDATE, EXTRA_APPWIDGET_IDS, dan EXTRA_MANUAL_REFRESH=true.
- Intent tersebut juga menetapkan setData(Uri.parse("powerguard://widget/manual-refresh/$appWidgetId")).
- EXTRA_APPWIDGET_ID belum dikirim.

Akar masalah yang terbukti adalah Intent.data non-null pada broadcast manual refresh. Request code per widget dan EXTRA_APPWIDGET_IDS sudah mengidentifikasi target; URI tambahan tidak diperlukan. Implementasi sekarang mempertahankan explicit provider broadcast, menambah EXTRA_APPWIDGET_ID, dan tidak mengatur Intent.data sehingga null.

onReceive() sudah mengintersep ACTION_APPWIDGET_UPDATE + EXTRA_MANUAL_REFRESH sebelum super.onReceive(); bagian ini dipertahankan. goAsync() tetap diselesaikan melalui AtomicBoolean guard di finally.

### 2.2 Isolasi MainActivity — koreksi berdasarkan source

Audit tidak menemukan PendingIntent.getActivity(MainActivity) pada cabang WidgetCardTapAction.REFRESH_WIDGET di InstrumentWidgetProvider.baseViews(). Cabang refresh memakai PendingIntent.getBroadcast() ke provider. WidgetDeepLinkContract dipakai untuk aksi kartu non-refresh. Pada Bento, tombol permission action disembunyikan saat card action adalah REFRESH_WIDGET.

Jadi tidak ada bukti bahwa MainActivity memang dipasang pada jalur refresh di base SHA. Perbaikan mempertahankan jalur broadcast dan menambah click target root serta main content container. Aksi OFF tetap tanpa body click PendingIntent.

Enum yang benar-benar tersimpan saat ini adalah OVERVIEW, CHARGING, ANALYSIS, POPUP_CHECK, CHARGER_30D, REFRESH_WIDGET, dan OFF. Repository tidak memiliki enum OPEN_APP atau NONE. Tidak ada enum atau skema preferensi yang diubah.

### 2.3 Aset animasi lama

Ditemukan pada base SHA:
- widget_scan_bar_dark.xml dan widget_scan_bar_light.xml masih berupa animated-vector.
- widget_scan_bar_vector_dark.xml dan widget_scan_bar_vector_light.xml adalah vector target.
- widget_scan_bar_translate.xml berisi objectAnimator repeatCount=infinite dengan durasi 650ms.
- widget_water_wave_overlay masih menjadi child pada empat layout runtime: Precision, Matrix, Bento, dan Tactical HUD.
- Empat layout runtime dan widget_refresh_progress_overlay.xml mendeklarasikan progress bar indeterminate.

Tidak ditemukan file terpisah bernama widget_refresh_sweep_ring_* atau widget_water_wave* pada tree base SHA; water-wave merupakan view child di empat layout runtime.

## 3. Implementasi

### 3.1 Top-Edge Luminous Scan Bar

Lima layout yang dapat diubah (empat runtime + widget_refresh_progress_overlay.xml) sekarang menggunakan dua ProgressBar horizontal dark/light:
- height 3dp dan layout_gravity top;
- android:indeterminate=false;
- max 100, progress awal 0;
- progressDrawable menggunakan clipped layer-list dark/light.

Drawable dark:
- gradient #38BDF8 → #7DD3FC → #E0F2FE;
- background #1A38BDF8.

Drawable light:
- gradient #0284C7 → #0369A1;
- background #1A0284C7.

Tahapan elapsed-time:
| Waktu target | Progress |
|---:|---:|
| 0ms | 25% |
| 220ms | 55% |
| 440ms | 85% |
| 660ms | 100% |
| 900ms | Bar disembunyikan |

Setiap tahap mengirim RemoteViews penuh melalui builder yang sama. Footer widgets menampilkan ✓ HH:mm setelah scan sampai 2000ms, kemudian kembali ke HH:mm. Tactical HUD tidak memiliki footer dan kembali ke IDLE pada 900ms.

Matrix dua-metrik memakai widget_refresh_progress_overlay.xml melalui RemoteViews. Overlay tersebut juga menerima nilai progress determinate; XML widget_telemetry_matrix_two.xml tetap 0 diff.

### 3.2 Refresh broadcast dan click routing

Intent manual refresh:
- explicit component: provider class;
- action: AppWidgetManager.ACTION_APPWIDGET_UPDATE;
- extras: EXTRA_APPWIDGET_ID, EXTRA_APPWIDGET_IDS, EXTRA_MANUAL_REFRESH=true;
- data: null;
- request code: REFRESH_REQUEST_CODE_BASE + appWidgetId * 31.

REFRESH_WIDGET dipasang ke root dan kontainer konten utama:
- Precision Telemetry: precision content stack/row;
- Telemetry Matrix: grid rows atau metric cells untuk layout dua-metrik;
- Bento Deck: body/empty-state container;
- Tactical HUD: hud content row.

Gear dan tombol Bluetooth Refresh Bento tetap terpisah. Aksi OFF tidak memasang body PendingIntent. Refresh tidak diarahkan ke MainActivity.

### 3.3 TRUE BLACK OLED dan render lifecycle

TRUE BLACK OLED tetap menggunakan WidgetStyleResolver yang ada: background #000000 dan opacity 100%. Tidak ada perubahan pada WidgetStyleResolver.kt atau WidgetFrameRenderer.kt. Regression test memeriksa color filter, imageAlpha 255, dan warna background hitam pada keempat provider dalam fase SCANNING, CONFIRMED, dan IDLE.

Periodic update tetap melewati full RemoteViews builder dan membaca konfigurasi per widget. Tidak ada partial update path baru.

### 3.4 Aset yang dihapus

- app/src/main/res/drawable/widget_scan_bar_vector_dark.xml
- app/src/main/res/drawable/widget_scan_bar_vector_light.xml
- app/src/main/res/animator/widget_scan_bar_translate.xml
- View widget_water_wave_overlay dari empat layout runtime.

widget_card_ripple dipertahankan karena merupakan feedback tap umum, bukan animasi refresh. widget_action_overlay tetap sebagai target navigasi transparan.

## 4. Unit tests dan CI

[Android CI Run #1854](https://github.com/SUPPERDENOT/S.P.GUARDcheckpoint/actions/runs/49283250330)

| Job / pemeriksaan | Status |
|---|---|
| Anti-Slop UI Audit Gate | COMPLETED / SUCCESS |
| Build and Unit Tests | COMPLETED / SUCCESS |
| assembleDebug | SUCCESS |
| testDebugUnitTest | SUCCESS |

JUnit XML artifact berisi 94 suite:
- 786 tests;
- 0 failures;
- 0 errors;
- 0 skipped.

Artifact:
| Artifact | ID | Ukuran |
|---|---:|---:|
| android-debug-apk | 16750755613 | 18,053,896 bytes |
| android-unit-test-reports | 16750490775 | 280,583 bytes |

SHA-256 APK: dcccaa6f0c6e9bc8ee0cee67652a732ff60b6e68006db99b373917586f56082e.

Tidak ada local Gradle invocation; verifikasi build/test menggunakan GitHub Actions sesuai workflow branch.

## 5. Diff boundary

### File implementasi yang berubah
- app/src/main/java/com/superdenot/powerguard/ui/widget/InstrumentWidgetProvider.kt
- app/src/main/java/com/superdenot/powerguard/ui/widget/TelemetryMatrixWidgetProvider.kt
- app/src/main/res/layout/widget_precision_telemetry.xml
- app/src/main/res/layout/widget_telemetry_matrix.xml
- app/src/main/res/layout/widget_bento_deck.xml
- app/src/main/res/layout/widget_tactical_hud.xml
- app/src/main/res/layout/widget_refresh_progress_overlay.xml
- app/src/main/res/drawable/widget_scan_bar_dark.xml
- app/src/main/res/drawable/widget_scan_bar_light.xml
- app/src/test/java/com/superdenot/powerguard/ui/widget/WidgetProviderRemoteViewsTest.kt

### File dokumentasi
- CHANGELOG.md
- docs/engineering/QUALITY_CHECKLIST.md
- docs/engineering/PR24_FINAL_AUDIT_REPORT.md

### File dihapus
- widget_scan_bar_vector_dark.xml
- widget_scan_bar_vector_light.xml
- widget_scan_bar_translate.xml

### File yang diaudit dan tetap tidak berubah
- WidgetConfigStore.kt: key tap_action dan enum name konsisten; tidak perlu perubahan.
- WidgetRefreshDispatcher.kt: dispatch tetap memakai ACTION_APPWIDGET_UPDATE; fase aktif dipertahankan oleh full provider builder.
- WidgetResizeScaleTest.kt: tidak diubah karena resize geometry/scale contract tidak berubah.
- WidgetSnapshotAndFormatterTest.kt: tidak diubah karena snapshot/formatter tidak berubah; progress stage dan RemoteViews regression ditambahkan pada WidgetProviderRemoteViewsTest.kt.
- WidgetStyleResolver.kt, WidgetFrameRenderer.kt, MainActivity.kt, WidgetConfigActivity.kt.
- AndroidManifest.xml, PowerGuardApp.kt, BatteryMonitorService.kt, PowerConnectionReceiver.kt.
- AccessoryBenchmarkCalculator.kt, Room schema/entities/DAOs/migrations, RECOVERY_HOLD.
- WidgetCanvasRenderer.kt, dependencies, SDK, package/version/build number.
- widget_telemetry_matrix_two.xml, seluruh widget metadata, seluruh preview layouts.

Compare base SHA → implementation SHA tidak menunjukkan perubahan pada protected path di atas. Sembilan layout widget tetap memiliki regression guard untuk nol raw <View> tag.

## 6. Risiko dan pekerjaan tersisa

- Physical HiOS / itel P55 launcher QA: NOT RUN. Robolectric dan CI tidak membuktikan tampilan launcher OEM, penerimaan klik di home screen, atau rendering OLED pada panel fisik.
- RemoteViews progress timing mengikuti scheduler Android; CI membuktikan tahapan nilai dan render contract, bukan cadence frame visual pada launcher.
- Final dokumentasi-only commit akan menjalankan workflow PR lagi; hasil exact final HEAD akan dicatat pada delivery message setelah polling selesai.

## 7. Keputusan akhir

- Implementasi source/test SHA 5eba12af05849113f3cbfb5ab4ee2cb9975a9b1c: CI PASS.
- Tidak ada perubahan package, versi aplikasi, dependency, SDK, arsitektur, lifecycle Battery Monitoring, sensor cadence, Room, atau RECOVERY_HOLD.
- PR #24 harus tetap OPEN / UNMERGED.
- Tidak ada merge ke main, force-push, atau operasi main-branch.
