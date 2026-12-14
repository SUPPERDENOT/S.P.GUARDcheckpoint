# Laporan Audit Akhir PR #24 — Refresh Widget Determinate

## Identitas
- Repository: SUPPERDENOT/S.P.GUARDcheckpoint
- PR #24: harus tetap OPEN / UNMERGED.
- Branch: feat/home-screen-instrument-widgets-part-2-final
- Base audit SHA: 44d86849d7c5cf8d5819e372c44e10dff3722223
- Package: com.superdenot.powerguard
- Path aktual: app/src/main/java/com/superdenot/powerguard/ui/widget/.
- CI/JUnit XML: akan dilengkapi setelah workflow implementasi selesai.
- Pengujian perangkat HiOS / itel P55: NOT RUN.

## Audit sumber awal

### IPC refresh
Pada base SHA, manualRefreshRequestCode() memakai appWidgetId * 31 + 17. createWidgetTapRefreshIntent() membuat Intent eksplisit ke provider, ACTION_APPWIDGET_UPDATE, EXTRA_APPWIDGET_IDS, dan EXTRA_MANUAL_REFRESH=true, tetapi juga menetapkan setData(Uri.parse("powerguard://widget/manual-refresh/$appWidgetId")). EXTRA_APPWIDGET_ID belum dikirim. Akar masalah yang terverifikasi adalah data URI non-null pada intent manual refresh. onReceive() sudah mengintersep aksi manual sebelum super.onReceive(); goAsync() sudah memakai AtomicBoolean dan finally; keduanya dipertahankan.

### MainActivity routing
Audit tidak menemukan PendingIntent.getActivity(MainActivity) pada cabang WidgetCardTapAction.REFRESH_WIDGET. Cabang tersebut memakai PendingIntent.getBroadcast() ke provider. WidgetDeepLinkContract dipakai pada cabang aksi non-refresh. Bento menyembunyikan tombol izin saat mode refresh. Jadi laporan ini tidak menyatakan MainActivity memang terpasang pada jalur refresh. Enum aktual adalah OVERVIEW, CHARGING, ANALYSIS, POPUP_CHECK, CHARGER_30D, REFRESH_WIDGET, OFF; tidak ada OPEN_APP/NONE. Skema preferensi tidak diubah.

### Aset lama
- widget_scan_bar_dark/light.xml masih animated-vector.
- widget_scan_bar_vector_dark/light.xml dan widget_scan_bar_translate.xml (objectAnimator infinite 650ms) masih ada.
- Empat layout runtime memiliki widget_water_wave_overlay.
- Lima layout progress masih indeterminate=true.
- Tidak ada file terpisah widget_refresh_sweep_ring_* atau widget_water_wave* di tree base SHA.

## Implementasi
- Manual refresh Intent kini mengirim EXTRA_APPWIDGET_ID + EXTRA_APPWIDGET_IDS + EXTRA_MANUAL_REFRESH=true; Intent.data tetap null.
- Request code memakai REFRESH_REQUEST_CODE_BASE + appWidgetId * 31.
- REFRESH_WIDGET memasang broadcast ke root dan main content container untuk setiap provider; Gear dan tombol Bluetooth Bento tetap independen.
- Progress determinate: 25% @ 0ms, 55% @ 220ms, 85% @ 440ms, 100% @ 660ms. Bar disembunyikan pada 900ms. Footer widget menampilkan ✓ HH:mm sampai 2000ms lalu HH:mm; Tactical HUD tetap tanpa footer dan idle pada 900ms.
- Drawable dark/light menjadi layer-list dengan clip progress.
- Dihapus: dua vector scan bar, animator translation, view water-wave dari empat layout runtime.
- Setiap fase memakai full RemoteViews builder. TRUE BLACK OLED tetap melalui resolver yang ada sebagai #000000 / 100% opacity.
- WidgetStyleResolver.kt dan WidgetFrameRenderer.kt tidak diubah.

## File boundary
| File/path | Hasil terhadap base SHA |
|---|---|
| WidgetStyleResolver.kt | 0 diff — locked |
| WidgetFrameRenderer.kt | 0 diff — locked |
| MainActivity.kt, WidgetConfigActivity.kt | 0 diff — locked |
| AndroidManifest.xml, PowerGuardApp.kt | 0 diff — locked |
| BatteryMonitorService.kt, PowerConnectionReceiver.kt | 0 diff — locked |
| AccessoryBenchmarkCalculator.kt, Room schema/entities/DAOs/migrations | 0 diff — locked |
| RECOVERY_HOLD, WidgetCanvasRenderer.kt, Gradle dependencies | 0 diff — locked |
| Widget metadata res/xml/widget_*_info.xml | 0 diff — locked |
| widget_telemetry_matrix_two.xml | 0 diff — locked |
| Semua widget_*_preview.xml | 0 diff — locked |

Sembilan layout widget tetap diperiksa oleh allWidgetLayoutsAvoidRawViewElements; target raw <View> = 0. Unit test, assembleDebug, dan Anti-Slop UI Audit Gate: pending GitHub Actions. PR wajib tetap OPEN / UNMERGED.

## Batas validasi
CI membuktikan compile, unit tests, build APK, dan UI audit otomatis; tidak membuktikan rendering OLED fisik atau perilaku launcher OEM. Pengujian HiOS / itel P55 tetap NOT RUN.
