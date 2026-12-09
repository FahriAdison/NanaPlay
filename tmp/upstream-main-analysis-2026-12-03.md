# Analisa Upstream OpenNOW main (25 commit terakhir) untuk NanaPlay
Tanggal: 2026-12-03 · Repo lokal: /root/NanaPlay · Patch tersimpan: /root/NanaPlay/tmp/patch_*.diff

## Temuan struktural penting
Upstream main kini **tidak lagi memuat folder Electron (opennow-stable)**. Client utama upstream sudah pindah ke **Qt/QML (opennow-qt/) + native Rust (native/opennow-core)** — 25 commit terakhir semuanya menyentuh opennow-qt/native. NanaPlay fork Electron dari snapshot sebelum migrasi, jadi **port langsung diff hampir selalu tidak mungkin**; yang bisa diambil adalah pola/logika/protokol (core-protocol.md adalah kontrak yang sama antara client dan GFN backend).

## Commit per-commit (hanya yang relevan core streaming/signaling/queue/UI-significant)

### 1. 6e76bd60 — "Reconnect signaling when retrying a WebRTC seat" (PR #1464)
- **Perubahan:** Saat recovery seat WebRTC, claim kini mengirim `signalingReconnect: true`; core menyimpan flag itu melalui polling dan koneksi signaling berikutnya memakai `reconnect=1`. Fix bug: sebelumnya recovery reconnect ke signaling tanpa flag reconnect → handshake fresh, bisa bikin seat dianggap peer baru / gagal resume.
- **Di NanaPlay:**
  - **Android Streaming.kt SUDAH punya pola setara** — `GfnSignalingClient(reconnect = reconnectAttempts > 0)` → URL `&reconnect=1` (baris ~600, ~5172). Android lebih maju dari versi Electron lama; tidak ada bug ini di Android.
  - **Electron (opennow-stable) TIDAK mengirim `signalingReconnect`** saat claim recovery (grep kosong di cloudmatch.ts/sessionLifecycle.ts). signalingCoordinator.ts hanya reset native streamer, tidak flag reconnect di URL signaling. Jika Electron client masih dipakai/dikembangkan, bug pola ini **ada** di NanaPlay Electron.
  - **Nilai ambil: TINGGI (protokol-level, kecil).** Effort port Electron: S (tambah field `signalingReconnect: true` pada claim recovery + `&reconnect=1` di URL WSS). Android: tidak perlu.

### 2. 42514e31 — "Recover from incompatible remote session conflicts" (PR #1463)
- **Perubahan:** Refactor konsolidasi di ShellStore.qml: fungsi `claimConflictingSession()`, `showConflictClaimFailure(code)`, `stopConflictingSession()`, `showSessionStopFailure()`; guard `streamStopRequestId`/ganda; menangani kode error `session_transport_not_enabled` dengan pesan khusus ("aktifkan WebRTC compatibility mode"); konflik session bisa di-end tanpa ada pendingLaunchParams; teks dialog konflik memakai error server bila ada. Ada sedikit bug baru: `showConflictClaimFailure("")` membuat `conflictSessionNeedsRefresh = true` untuk semua kode selain transport_not_enabled — sesuai intent.
- **Di NanaPlay:**
  - **Electron:** dialog konfliknya masih native `dialog.showMessageBox` sederhana (sessionConflict.ts) tanpa state machine recovery per-status; tidak menangani `session_transport_not_enabled`. Pola "end conflicting session ketika claim gagal" perlu dicek di sessionHandlers.ts — konsolidasi/guard idempotensi (tidak double-stop, tidak double-claim) sesuai gaya NOTES-retry-race di repo NanaPlay (file `NOTES-retry-race-1.0.105.patch` menandakan race retry sudah jadi perhatian).
  - **Android:** OpenNowViewModel/LaunchDiscoveryFallback punya conflict-handling sendiri dan sadar Qt-guard (`conflictSessionNeedsRefresh` disebut eksplisit); namun **tidak ada penanganan `session_transport_not_enabled`** (grep kosong di semua .kt) — jika backend mengirim kode ini saat resume, Android jatuh ke jalur generik.
  - **Nilai ambil: MEDIUM-TINGGI.** Effort: Android M (peta kode ke pesan/action khusus), Electron M-L (jika mau angkat dialog ke overlay renderer).

### 3. 3a8d4e1d (PR #1306, merge 2026-11-18) — split-encode 4K di RTSP ANNOUNCE
- **Perubahan:** Streaming host (opennow-streamer) kini meneruskan `video[0].videoSplitEncodeStripsPerFrame` dari bagian `;;` yang di-HMAC-sign dalam DESCRIBE ke ANNOUNCE. Live A/B: 4K120 dari ~96 fps → 119–120 fps. Hanya satu key allowlisted; tidak mengarang nilai; validasi unsigned-int.
- **Di NanaPlay:** relevan hanya untuk mode "host streamer" (native streamer di NanaPlay: main/nativeStreamer/). Klien GFN biasa tidak berpartisipasi di negosiasi RTSP ini. Dokumentasi upstream `docs/streamer-comparison/rtsp-negotiation.md` berharga sebagai referensi protokol NVST.
- **Nilai ambil: LOW kecuali NanaPlay memakai path streamer host; jika ya, MEDIUM (kecepatan 4K +20%).** Effort: M (Rust, cukup kopi patch).

### 4. a81e7e52 / 07895bd2 / 6a49d1cf — keyboard layout Spanyol (Linux)
- **Perubahan:** Untuk layout Spanyol (es-ES, es-MX, es-ES_tradnl), client memetakan virtual key ke posisi fisik **en-US** — sesuai perilaku GFN yang menerapkan layout negosiasi ke virtual key posisi US. Tabel es-ES/es-MX dihapus dari PhysicalKeyMapData.h.
- **Di NanaPlay Android:** Streaming.kt punya jalur key-code sendiri (logical keycodes Android); jika Android mengirim virtual keys berdasarkan locale, pengguna keyboard Spanyol bisa alami karakter salah. Belum ada map per-layout di Android (perlu verifikasi lebih lanjut).
- **Nilai ambil: LOW-MEDIUM (hanya jika ada pengguna Spanyol).** Effort: S-M.

### 5. 14151b27 — Wayland HDR multi-monitor
- Perubahan 3 baris: HDR Wayland diizinkan bila window fully contained di satu output (bukan lagi "satu monitor total"). Linux-desktop-only, tidak relevan Android/Electron.
- **Nilai ambil: NONE untuk NanaPlay.**

### 6. cdf0b64a + 7cafa266 — A/B controller swap
- **Perubahan:** Setting opt-in menukar mapping tombol A/B controller (ControllerInput.cpp + setting).
- **Di NanaPlay:** Android punya RapidTapTracker/input sendiri; swap A/B adalah fitur UX nyata yang banyak diminta pemain platformer. Mudah diimplementasikan di Android (swap di layer input mapping).
- **Nilai ambil: MEDIUM (fitur).** Effort Android: S.

### 7. 2b21b2ac (PR #1443, v1.0.5) — campuran
- cloudmatch.rs/gfn.rs perbaikan routing + `GraphicsDeviceSelection.cpp` (pemilihan GPU saat startup), StreamVideoItem input polish, ikon/packaging macOS, poster skeleton UI. Pola `preserve_session_profile` (menyalin transportMode/negotiated profile saat resume) relevan sebagai referensi resume-state.
- **Nilai ambil: LOW-MEDIUM** (GraphicsDeviceSelection tidak ada padanan Android; profile-preservation mungkin sudah ditiru di NanaPlay).

### 8. 0c994b18 — "Treat missing desktop auth state as signed out"
- Guard kecil: missing auth state → signed-out, bukan crash/loop. Pola defensif yang bagus; NanaPlay Android punya AndroidAuthRefresh — pastikan missing-state → logout bersih.
- **Nilai ambil: LOW (audit). Effort: S.**

### 9. 99046e87, 9e03e26f, 7c45f158, 51b33f69 — polish UI Qt (store chips, catalog artwork cache, queue selector 496 lines, DLSS panel removal, diagnostics konsolidasi)
- Qt-only; tidak portable langsung. Yang layak dicermati sebagai **tren**: upstream sedang **menghapus panel DLSS** dan konsolidasi diagnostics — sinyal fitur DLSS dibatalkan; NanaPlay tidak perlu investasi di sana. Diagnostics terkonsolidasi (diagnostics.rs) adalah arah: satu diagnostics payload untuk semua komponen — NanaPlay Android punya Diagnostics.kt/RuntimeDiagnostics terpisah; konsolidasi bermanfaat untuk bug report.

## Tren besar upstream
1. **Migrasi total ke Qt/Rust** — Electron tidak lagi di-maintain upstream. Implikasi: NanaPlay Electron akan makin terisolasi; Android (NanaPlay's own) tetap jalur berbeda. Untuk fitur protokol, ikuti `docs/core-protocol.md` + native/opennow-core sebagai sumber kebenaran, bukan opennow-stable.
2. **Robustness recovery/anti-race** — 3 dari 25 commit adalah recovery signaling & session-conflict hardening; upstream jelas sedang mengejar kelas bug "retry race" yang NanaPlay juga sudah dokumentasikan (NOTES-retry-race).
3. **Protokol signaling mendapat flag `reconnect`/`signalingReconnect` first-class** — pastikan semua client NanaPlay (Electron & Android) konsisten menggunakannya.
4. **Perf 4K**: split-encode strips (bukti A/B 96→120 fps) di sisi streamer host.
5. **Penghapusan fitur**: DLSS panel dihapus; sederhanakan sebelum meniru.

## Rekomendasi prioritas
| # | Item | Target | Nilai | Effort | Rekomendasi |
|---|------|--------|-------|--------|-------------|
| 1 | `signalingReconnect: true` saat claim recovery + `reconnect=1` di URL signaling | Electron (opennow-stable) | Tinggi (fix resume WebRTC yang sering gagal) | S | **Ambil sekarang** — Android sudah punya; port 1:1 dari pola 6e76bd60 |
| 2 | Penanganan `session_transport_not_enabled` pada resume/conflict + guard idempotensi stop/claim | Android (Streaming.kt/ViewModel) + Electron | Medium-Tinggi (UX conflict saat kompat mode off) | M | **Ambil** — Android: petakan kode → pesan khusus; ikuti fungsi showConflictClaimFailure |
| 3 | Dialog konflik menampilkan pesan error server asli, bukan teks generik | Android | Medium | S | **Ambil** (bagian dari #2) |
| 4 | A/B controller swap (opt-in) | Android | Medium (fitur permintaan umum) | S | Ambil, sprint fitur |
| 5 | Split-encode strips `;;` forward di RTSP ANNOUNCE | host streamer (jika dipakai) | High utk 4K120, none kalau tidak pakai streamer host | M | Ambil hanya jika NanaPlay host-streamer aktif |
| 6 | Keyboard fisik posisi-US untuk layout Spanyol | Android | Low-Medium | S-M | Audit dulu; ambil bila ada pengguna ES |
| 7 | Konsolidasi diagnostics payload | Android | Medium (bug report lebih actionable) | M | Ambil bertahap |
| 8 | Audit "missing auth state → signed out" | Android | Low | S | Audit cepat |
| 9 | DLSS UI | — | — | — | Jangan tiru (upstream menghapusnya) |

Tidak ada commit di 25 terakhir yang menyentuh queue klien secara fungsional (hanya polish DesktopQueueSelector Qt).
