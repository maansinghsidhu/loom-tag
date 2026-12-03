# LoomTag

> **Çevrimdışı çamaşır bakım sembolü tarayıcı, lif karışımı okuyucu, leke kimyası rehberi & çamaşır yükü denetleyici — sıfır reklam, sıfır izleyici, sıfır zorunlu üyelik.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**Paket Kimliği:** `io.appfactory.loomtag` · **Sürüm:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Teknoloji:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Görsel Kimlik & İşçilik

LoomTag, **Dokunsal Dokuma Tekstil & Temiz Yardımcı Laboratuvar** tasarım dili üzerine kuruludur ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Keten & İndigo Denim Yüzeyler**: Açık temada ham keten (`#F4F1EA`) ve koyu temada derin indigo denim (`#121722`); Deterjan Kobaltı (`#1D4ED8`), Taze Nane (`#0D9488`) ve Ütü Uyarı Mercan Kırmızısı (`#E11D48`) vurgularıyla tamamlanır.
- **Dikişli Bakım Rozetleri**: Her ISO 3758 / ASTM D5489 sembolü kesik dikiş çerçeveli dokuma etiket kutucuğunda ve tablosal `Bricolage Grotesque` + `Figtree` tipografisiyle sunulur.
- **Döner Yuva Düzeltmesi**: Kararsız sembolleri tek kaydırmada düzeltmek için çözülen herhangi bir sembol kutucuğuna dokunarak dokunsal döner kadranı açın.

---

## Ücretsiz & Pro Özellikler

LoomTag temel özelliklerin tamamını ücretsiz sunar; isteğe bağlı LoomTag Pro planları (Ayarlar > Geliştirici ve Önizleme üzerinden dilediğiniz zaman test edilebilir) ve Play sürümünde isteğe bağlı bulut gardırop eşitlemesi içerir.

### Ücretsiz
- **Canlı Makro CameraX + CLAHE + Flaş**: Flaş düğmesi, fotoğraf içe aktarma, Demo Bakım Etiketi Tezgâhı ve solmuş etiketler için CLAHE kontrast güçlendirme ile gerçek zamanlı CameraX makro tarama.
- **Çevrimdışı ISO 3758 / ASTM Sembol Çözücü**: Klasik glif satırı bölümleme + OCR metin birleştirme ve Yıkama, Ağartıcı, Kurutma, Doğal Kurutma, Ütü ve Profesyonel Bakım için **tek dokunuşla döner kadran düzeltmesi**.
- **Aranabilir Sembol & Kumaş Sözlüğü**: ISO 3758 / ASTM D5489 sembolleri ve kumaş yıkama profilleri için filtrelenebilir katalog.
- **Etkileşimli Leke × Kumaş Rehberi + Bildirim Adım Eylemleri**: 11 leke protokolü × 6 kumaş ailesi; yasaklı madde alternatifleri, sıcaklık sınırları, "Asla yapmayın" uyarıları ve kalıcı lavabo zamanlayıcı bildirimleri (`LaundryNotificationActionReceiver`).
- **15 Adede Kadar Dijital Gardırop Bakım Kartı**: Çözülen giysi etiketleri, notlar ve sabitlenmiş hassas rozetler için yerel Room depolama.
- **Glance Yıkama Yükü & Leke SOS Widget'ı (`LoomTagWidgetReceiver`)**: Sabitlenmiş yük durumunu ve tek dokunuşla Leke SOS kısayollarını gösteren ana ekran widget'ı.
- **Android Paylaşım Hedefi (`ACTION_SEND`) & Statik Uygulama Kısayolları**: Paylaşılan `image/*` fotoğraflarını ve `text/plain` bakım metinlerini kabul eder; *Etiket tara*, *Leke SOS* ve *Yük kontrolü* için uzun basma kısayolları sunar.

### Pro (%100 Cihaz İçi Önizleme)
- **Çoklu Etiket & Lif Karışımı Çözümleyici + Özel Uyarılar**: Çok dilli lif yüzdesi çıkarımı (Pamuk, Keten, Viskoz/Modal/Lyocell, Yün, Kaşmir, İpek, Polyester, Poliamid/Naylon, Elastan, Akrilik, Asetat) ve özel bakım uyarısı algılama.
- **Akıllı Çamaşır Yük Denetleyici + Otomatik Alt Yük Gruplama + Widget'a Sabitleme**: Yıkama sıcaklığı, devir, ağartıcı ve kurutma çakışmalarını yakalayın, uyumsuz giysileri güvenli gruplara ayırın ve özeti Glance widget'ına sabitleyin.
- **Sınırsız Dijital Gardırop Kartı + Mevsimlik Saklama Listeleri + Markdown (`.md`) & JSON (`.json`) Dışa Aktarma/Yedekleme**: Sınırsız giysi saklayın, mevsimlik saklama listelerini takip edin ve `.md` veya `.json` olarak dışa/içe aktarın.
- **Karmaşık Leke & Vintage Giysi Danışmanı**: Karışık lifler ve hassas süsler (dantel, payet, deri, boncuk, vintage) için %100 çevrimdışı rehberlik ve `play` sürümünde isteğe bağlı BYOK Gemini desteği.

---

## Gizlilik Garantisi & Bulut Yedekleme

| Garanti | LoomTag Davranışı |
| :--- | :--- |
| **Ağ Erişimi (`foss`)** | Açık kaynaklı `foss` sürümünde **sıfır `INTERNET` izni** — manifest düzeyinde çevrimdışı |
| **Ağ Erişimi (`play`)** | İzole Firebase Auth ve adlandırılmış Firestore `loom-tag` yedeği (Ayarlar'da tamamen isteğe bağlı, uygulama içi hesap silme ile) |
| **Çevrimdışı Çalışma** | CLAHE görüntü hattı, OCR, ISO sembol çözme, lif çözümleme ve leke rehberi **%100 cihaz üzerinde** |
| **Reklam & İzleyiciler** | **Sıfır reklam, sıfır reklam SDK'sı, sıfır analitik, sıfır telemetri** |
| **Hesap & Giriş Duvarı** | **Sıfır zorunlu kayıt** — doğrudan Tarama tezgâhında açılır |
| **Veri Sahipliği** | Gardırop, tarama geçmişi ve tercihler `foss` sürümünde Room / DataStore'da yerel kalır (Google Girişi & BYOK Gemini yalnızca `play` Ayarları'nda isteğe bağlıdır) |

---

## Tekrarlanabilir Derleme & OCR Modeli Kaynağı

F-Droid / IzzyOnDroid tekrarlanabilir derleme denetçileri için:

- **OCR Modeli (`app/src/foss/assets/tessdata/eng.traineddata`)**: Tesseract'ın resmi [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) deposundan değiştirilmemiş İngilizce traineddata modeli, **Apache License 2.0** lisanslı, tam dosya boyutu **4.113.088 bayt**.
- **Derleme Hijyeni**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) devre dışıdır ve `traineddata` dosyası `androidResources.noCompress` içinde listelenmiştir.

---

## Kaynaktan Derleme & Lisans

**Apache License 2.0** ([`LICENSE`](../../LICENSE)) ile lisanslanmıştır. Dahili yazı tipleri (`Bricolage Grotesque`, `Figtree`) SIL OFL 1.1 lisanslıdır. **JDK 17** ve **Android SDK 35** gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Tekrarlanabilir açık kaynak sürüm APK'sını derlemek için:

```bash
./gradlew assembleFossRelease
```
