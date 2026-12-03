# لوم تاغ (LoomTag)

> **ماسح رموز العناية بالغسيل دون إنترنت، قارئ مزيج الألياف، معالجة البقع الكيميائية وفاحص حمولة الغسيل — صفر إعلانات، صفر متتبعات، وصفر تسجيل إجباري.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**معرّف الحزمة:** `io.appfactory.loomtag` · **الإصدار:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **التقنيات:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## الهوية البصرية والحِرفية

يعتمد LoomTag لغة تصميم **النسيج المنسوج اللمسي ومختبر الأدوات النظيف** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **أسطح الكتان والدنيم النيلي**: كتان غير مبيّض (`#F4F1EA`) في الوضع الفاتح ودنيم نيلي عميق (`#121722`) في الوضع الداكن، مع ألوان الكوبالت المنظف (`#1D4ED8`) والنعناع المنعش (`#0D9488`) وأحمر تحذير المكواة (`#E11D48`).
- **شارات العناية المطرّزة**: يظهر كل رمز ISO 3758 / ASTM D5489 داخل بطاقة نسيج مطرّزة بإطار غرز متقطع وخطوط جدولية `Bricolage Grotesque` و `Figtree`.
- **قرص التصحيح الدوّار**: اضغط على أي بطاقة رمز مُحلّلة لفتح قرص دوّار لمسي وتصحيح الرموز غير المؤكدة بسحبة واحدة.

---

## الميزات المجانية و Pro

يوفر LoomTag جميع الميزات الأساسية مجاناً، وخطط LoomTag Pro الاختيارية (قابلة للتجربة في أي وقت عبر المطوّر والمعاينة في الإعدادات)، ومزامنة سحابية اختيارية تماماً في إصدار Play.

### المجاني
- **كاميرا ماكرو حية + CLAHE + فلاش**: مسح ماكرو فوري بـ CameraX مع زر الفلاش واستيراد الصور ومنصة تجريبية للبطاقات وتحسين التباين CLAHE للبطاقات الباهتة.
- **محلل رموز ISO 3758 / ASTM دون إنترنت**: تجزئة صفوف الرموز الكلاسيكية + دمج OCR مع **تصحيح بقرص دوّار بلمسة واحدة** للغسيل والتبييض والتجفيف الآلي والطبيعي والكيّ والعناية الاحترافية.
- **دليل رموز وأقمشة قابل للبحث**: كتالوج قابل للتصفية لرموز ISO 3758 / ASTM D5489 وملفات غسيل الأقمشة.
- **معالجة البقع × الأقمشة التفاعلية + إجراءات مؤقت الإشعارات**: 11 بروتوكول بقع × 6 عائلات أقمشة مع بدائل المواد الممنوعة وحدود الحرارة وتحذيرات «تجنّب تماماً» وإشعارات مؤقت مستمرة (`LaundryNotificationActionReceiver`).
- **حتى 15 بطاقة في الخزانة الرقمية**: تخزين محلي عبر Room لبطاقات الملابس المحلّلة والملاحظات وشارات القطع الحساسة المثبتة.
- **ويدجت Glance لحمولة الغسيل وإسعاف البقع (`LoomTagWidgetReceiver`)**: ويدجت شاشة رئيسية يعرض حالة الحمولة المثبتة واختصارات إسعاف البقع بلمسة واحدة.
- **هدف مشاركة Android (`ACTION_SEND`) واختصارات التطبيق الثابتة**: يقبل صور `image/*` ونصوص `text/plain` المشاركة، إضافة لاختصارات الضغط المطوّل *مسح البطاقة* و *إسعاف البقع* و *فحص الغسيل*.

### Pro (معاينة 100% على الجهاز)
- **محلل البطاقات المتعددة ومزيج الألياف + تحذيرات خاصة**: استخراج نسب الألياف متعدد اللغات (قطن، كتان، فيسكوز/مودال/ليوسيل، صوف، كشمير، حرير، بوليستر، بولي أميد/نايلون، إيلاستين، أكريليك، أسيتات) واكتشاف التحذيرات الخاصة.
- **فاحص حمولة الغسيل الذكي + تقسيم تلقائي + تثبيت بالويدجت**: كشف تعارضات الحرارة والعصر والتبييض والتجفيف، وتقسيم القطع غير المتوافقة إلى دفعات آمنة، وتثبيت الملخص في ويدجت Glance.
- **بطاقات غير محدودة + قوائم التخزين الموسمي + تصدير/نسخ احتياطي Markdown (`.md`) و JSON (`.json`)**: احفظ ملابس بلا حد، وتابع قوائم التخزين الموسمي، وصدّر/استورد بصيغة `.md` أو `.json`.
- **مستشار البقع المعقدة والقطع العتيقة**: معالجة 100% دون إنترنت للألياف المختلطة والزخارف الهشة (الدانتيل، الترتر، الجلد، الخرز، القطع العتيقة)، مع دعم اختياري عبر BYOK Gemini في نكهة `play`.

---

## ضمان الخصوصية والنسخ الاحتياطي السحابي

| الضمان | سلوك LoomTag |
| :--- | :--- |
| **الوصول للشبكة (`foss`)** | **صفر إذن `INTERNET`** في نكهة `foss` مفتوحة المصدر — دون إنترنت بموجب البيان |
| **الوصول للشبكة (`play`)** | مصادقة Firebase معزولة ونسخ Firestore المسمّى `loom-tag` (اختياري تماماً من الإعدادات مع حذف الحساب داخل التطبيق) |
| **التنفيذ دون إنترنت** | مسار الرؤية CLAHE، OCR، فك رموز ISO، تحليل الألياف، وإسعاف البقع **100% على الجهاز** |
| **الإعلانات والمتتبعات** | **صفر إعلانات، صفر حزم إعلانية، صفر تحليلات، صفر قياسات تتبع** |
| **جدار الحساب والتسجيل** | **صفر تسجيل إجباري** — يفتح مباشرة على منصة المسح |
| **ملكية البيانات** | تبقى الخزانة وسجل المسح والتفضيلات محلياً في Room / DataStore في `foss` (تسجيل Google و BYOK Gemini اختياريان فقط في إعدادات `play`) |

---

## البناء القابل للتكرار ومصدر نموذج OCR

لمراجعي البناء القابل للتكرار على F-Droid / IzzyOnDroid:

- **نموذج OCR (`app/src/foss/assets/tessdata/eng.traineddata`)**: بيانات تدريب إنجليزية غير معدّلة من مستودع Tesseract الرسمي [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast)، مرخّص بموجب **Apache License 2.0**، بحجم ملف دقيق **4,113,088 بايت**.
- **نظافة البناء**: تم تعطيل `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) وإدراج `traineddata` ضمن `androidResources.noCompress`.

---

## البناء من المصدر والترخيص

مرخّص بموجب **Apache License 2.0** ([`LICENSE`](../../LICENSE)). الخطوط المضمّنة (`Bricolage Grotesque`, `Figtree`) مرخّصة بموجب SIL OFL 1.1. يتطلب **JDK 17** و **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

لبناء حزمة APK مفتوحة المصدر القابلة للتكرار:

```bash
./gradlew assembleFossRelease
```
