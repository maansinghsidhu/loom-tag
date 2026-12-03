# LoomTag

> **Pemindai simbol perawatan cucian offline, pembaca campuran serat, triase kimia noda & pemeriksa muatan cucian — nol iklan, nol pelacak, nol wajib daftar.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**ID Paket:** `io.appfactory.loomtag` · **Versi:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Identitas Visual & Kerajinan

LoomTag dibangun dengan bahasa desain **Tekstil Tenun Taktil & Laboratorium Utilitas Bersih** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Permukaan Linen & Denim Indigo**: Linen alami (`#F4F1EA`) pada mode terang dan denim indigo gelap (`#121722`) pada mode gelap, dipertegas aksen Kobalt Deterjen (`#1D4ED8`), Mint Segar (`#0D9488`), dan Merah Peringatan Setrika (`#E11D48`).
- **Lencana Perawatan Berjahit**: Setiap simbol ISO 3758 / ASTM D5489 tampil di dalam ubin label tenun bertepi jahitan putus-putus dengan tipografi tabular `Bricolage Grotesque` + `Figtree`.
- **Koreksi Slot Tumbler**: Ketuk ubin simbol mana saja untuk membuka dial tumbler haptik dan menyempurnakan simbol yang meragukan dalam satu usapan.

---

## Fitur Gratis & Pro

LoomTag menyediakan fitur inti lengkap secara gratis, paket opsional LoomTag Pro (dapat diuji kapan saja lewat Pengembang & Pratinjau di Pengaturan), serta sinkronisasi cloud yang sepenuhnya opsional pada edisi Play.

### Gratis
- **CameraX Makro Live + CLAHE + Senter**: Pemindaian makro real-time CameraX dengan tombol senter, impor foto, Meja Demo Tag Perawatan, dan peningkatan kontras CLAHE untuk label yang pudar.
- **Dekoder Simbol ISO 3758 / ASTM Offline**: Segmentasi baris glif klasik + fusi teks OCR dengan **koreksi slot tumbler 1-ketuk** untuk Cuci, Pemutih, Pengering Mesin, Pengeringan Alami, Setrika, dan Perawatan Profesional.
- **Glosarium Simbol & Kain yang Dapat Dicari**: Katalog terfilter untuk simbol ISO 3758 / ASTM D5489 dan profil pencucian kain.
- **Triase Interaktif Noda × Kain + Aksi Timer Notifikasi**: 11 protokol noda × 6 keluarga kain dengan pengganti bahan terlarang, batas suhu, peringatan "Jangan lakukan", serta notifikasi timer persisten (`LaundryNotificationActionReceiver`).
- **Hingga 15 Kartu Lemari Digital**: Penyimpanan lokal Room untuk tag pakaian yang terbaca, catatan, dan lencana bahan halus yang disematkan.
- **Widget Glance Muatan Cuci & Noda SOS (`LoomTagWidgetReceiver`)**: Widget layar utama yang menampilkan status muatan tersemat dan pintasan Noda SOS 1-ketuk.
- **Target Berbagi Android (`ACTION_SEND`) & Pintasan Aplikasi Statis**: Menerima foto `image/*` dan cuplikan `text/plain` yang dibagikan, plus pintasan tekan-lama untuk *Pindai tag*, *Noda SOS*, dan *Cek cucian*.

### Pro (Pratinjau 100% di Perangkat)
- **Pengurai Multi-Tag & Campuran Serat + Peringatan Khusus**: Ekstraksi persentase serat multibahasa (Katun, Linen, Viskosa/Modal/Lyocell, Wol, Kasmir, Sutra, Poliester, Poliamida/Nilon, Elastana, Akrilik, Asetat) serta deteksi peringatan perawatan khusus.
- **Pemeriksa Muatan Cuci Cerdas + Pengelompokan Otomatis + Sematkan ke Widget**: Deteksi konflik suhu cuci, agitasi, pemutih, dan pengeringan, bagi pakaian yang tidak cocok ke sub-muatan aman, dan sematkan ringkasannya ke widget Glance.
- **Kartu Lemari Tanpa Batas + Daftar Penyimpanan Musiman + Ekspor/Cadangan Markdown (`.md`) & JSON (`.json`)**: Simpan pakaian tanpa batas, pantau daftar persiapan musiman, serta ekspor/impor sebagai `.md` atau `.json`.
- **Penasihat Noda Kompleks & Pakaian Vintage**: Triase 100% offline untuk serat campuran dan aksen rapuh (renda, payet, kulit, manik-manik, vintage), plus bantuan opsional BYOK Gemini di varian `play`.

---

## Jaminan Privasi & Cadangan Cloud

| Jaminan | Perilaku LoomTag |
| :--- | :--- |
| **Akses Jaringan (`foss`)** | **Nol izin `INTERNET`** pada varian sumber terbuka `foss` — offline berdasarkan manifes |
| **Akses Jaringan (`play`)** | Firebase Auth terisolasi & cadangan Firestore `loom-tag` (sepenuhnya opsional di Pengaturan dengan penghapusan akun dalam aplikasi) |
| **Eksekusi Offline** | Pipeline visi CLAHE, OCR, dekode ISO, pengurai serat, dan triase noda **100% di perangkat** |
| **Iklan & Pelacak** | **Nol iklan, nol SDK iklan, nol analitik, nol telemetri** |
| **Dinding Akun & Masuk** | **Nol wajib daftar** — terbuka langsung ke meja pindai |
| **Kepemilikan Data** | Lemari, riwayat pindai, dan preferensi tetap di Room / DataStore pada `foss` (Masuk Google & BYOK Gemini opsional hanya di Pengaturan `play`) |

---

## Build Reproduksibel & Asal Model OCR

Untuk peninjau build reproduksibel F-Droid / IzzyOnDroid:

- **Model OCR (`app/src/foss/assets/tessdata/eng.traineddata`)**: Model bahasa Inggris tanpa modifikasi dari repositori resmi [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) Tesseract, dilisensikan di bawah **Apache License 2.0**, ukuran file tepat **4.113.088 byte**.
- **Kebersihan Build**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) dinonaktifkan, dan `traineddata` tercantum di `androidResources.noCompress`.

---

## Bangun dari Sumber & Lisensi

Dilisensikan di bawah **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Font bawaan (`Bricolage Grotesque`, `Figtree`) berada di bawah SIL OFL 1.1. Membutuhkan **JDK 17** dan **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Untuk membangun APK rilis sumber terbuka yang reproduksibel:

```bash
./gradlew assembleFossRelease
```
