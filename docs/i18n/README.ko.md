# 룸태그(LoomTag)

> **오프라인 세탁 기호 스캐너, 혼방 섬유 리더, 얼룩 화학 트리아지 및 세탁물 호환성 체커 — 광고 제로, 추적기 제로, 강제 가입 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**패키지 ID:** `io.appfactory.loomtag` · **버전:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **스택:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## 시각 정체성 및 디테일

LoomTag는 **촉각적 직물 태그 & 클린 유틸리티 랩** 디자인 언어를 기반으로 제작되었습니다([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **리넨 & 인디고 데님 표면**: 라이트 모드의 표백하지 않은 리넨(`#F4F1EA`)과 다크 모드의 깊은 인디고 데님(`#121722`) 위에 세제 코발트(`#1D4ED8`), 프레시 민트(`#0D9488`), 다림질 경고 코랄 레드(`#E11D48`)를 강조 색으로 사용합니다.
- **스티치 세탁 배지**: 모든 ISO 3758 / ASTM D5489 기호가 점선 박음질 테두리와 표 형식 `Bricolage Grotesque` + `Figtree` 타이포그래피를 갖춘 직물 라벨 타일에 렌더링됩니다.
- **텀블러 슬롯 보정**: 해독된 기호 타일을 탭하면 햅틱 텀블러 다이얼이 열려 불확실한 기호를 한 번의 스와이프로 정교하게 보정할 수 있습니다.

---

## 무료 및 Pro 기능

LoomTag는 모든 핵심 기능을 무료로 제공하며, 선택적 LoomTag Pro 플랜(설정 > 개발자 및 미리보기에서 언제든 테스트 가능)과 `play` 에디션의 선택적 클라우드 옷장 동기화를 지원합니다.

### 무료
- **실시간 매크로 CameraX + CLAHE + 손전등**: 실시간 CameraX 매크로 스캔, 플래시 전환, 사진 가져오기, 데모 케어태그 벤치, 바랜 라벨을 위한 CLAHE 대비 보정.
- **오프라인 ISO 3758 / ASTM 기호 디코더**: 고전적 글리프 행 분할 + OCR 텍스트 융합 및 물세탁·표백·기계건조·자연건조·다림질·전문 케어를 아우르는 **원탭 텀블러 슬롯 보정**.
- **검색 가능한 기호 & 섬유 사전**: ISO 3758 / ASTM D5489 기호 및 소재별 세탁 가이드 필터링 카탈로그.
- **대화형 얼룩 × 소재 트리아지 + 알림 단계 액션**: 11가지 얼룩 × 6가지 소재군, 금지 약품 대체재, 온도 상한, '절대 금지' 경고 및 지속 알림 타이머(`LaundryNotificationActionReceiver`).
- **최대 15장 디지털 옷장 케어 카드**: 해독된 의류 태그, 메모, 고정된 섬세 의류 배지를 Room에 로컬 저장.
- **Glance 세탁량 & 얼룩 SOS 위젯(`LoomTagWidgetReceiver`)**: 고정된 세탁 계획 상태와 원탭 얼룩 SOS 단축 실행을 홈 화면에서 바로 확인.
- **Android 공유 대상(`ACTION_SEND`) & 정적 앱 단축키**: 공유된 `image/*` 사진 및 `text/plain` 케어 문구 수신, 앱 아이콘 길게 누르기 단축키(*태그 스캔*, *얼룩 SOS*, *세탁 체크*).

### Pro (100% 온디바이스 미리보기)
- **멀티 태그 & 섬유 혼방률 파서 + 특수 경고**: 다국어 섬유 비율 추출(면, 린넨, 비스코스/모달/리오셀, 울, 캐시미어, 실크, 폴리에스터, 폴리아미드/나일론, 엘라스테인, 아크릴, 아세테이트) 및 특수 취급 경고 감지.
- **스마트 세탁물 호환성 체커 + 자동 분류 + 위젯 고정**: 세탁 온도·교반·표백·건조 충돌을 감지하고 안전한 묶음으로 나눈 뒤 요약을 Glance 위젯에 고정.
- **무제한 디지털 옷장 카드 + 계절 보관 체크리스트 + Markdown(`.md`) & JSON(`.json`) 내보내기/백업**: 무제한 의류 저장, 계절별 보관 준비 체크리스트 추적, `.md` 또는 `.json` 내보내기·가져오기.
- **복합 얼룩 & 빈티지 의류 어드바이저**: 혼방 섬유 및 연약한 장식(레이스, 스팽글, 가죽, 비즈, 빈티지)에 대한 100% 오프라인 트리아지 및 `play` 버전 선택적 BYOK Gemini 지원.

---

## 개인정보 보호 보장 및 클라우드 백업

| 보장 항목 | LoomTag 동작 방식 |
| :--- | :--- |
| **네트워크 접근 (`foss`)** | 오픈소스 `foss` 플레이버에서 **`INTERNET` 권한 제로** — 매니페스트 수준 완전 오프라인 |
| **네트워크 접근 (`play`)** | 격리된 Firebase Auth & 전용 Firestore `loom-tag` 백업(설정에서 완전 선택적이며 앱 내 계정 삭제 지원) |
| **오프라인 실행** | CLAHE 비전 파이프라인, OCR, ISO 기호 해독, 섬유 파싱, 얼룩 트리아지 **100% 기기 내 실행** |
| **광고 및 추적기** | **광고 제로, 광고 SDK 제로, 분석 도구 제로, 원격 측정 제로** |
| **계정 및 로그인 장벽** | **강제 회원가입 제로** — 실행 즉시 스캔 벤치로 이동 |
| **데이터 소유권** | 옷장·스캔 기록·환경설정은 `foss`에서 Room / DataStore에 로컬 유지(Google 로그인 및 BYOK Gemini는 `play` 설정에서만 선택 가능) |

---

## 재현 가능한 빌드 및 OCR 모델 출처

F-Droid / IzzyOnDroid 재현 가능 빌드 검토자용:

- **OCR 모델 (`app/src/foss/assets/tessdata/eng.traineddata`)**: Tesseract 공식 [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) 저장소의 무수정 영어 모델, **Apache License 2.0** 라이선스, 정확한 파일 크기 **4,113,088바이트**.
- **빌드 위생**: `dependenciesInfo`(`includeInApk = false`, `includeInBundle = false`) 비활성화 및 `androidResources.noCompress`에 `traineddata` 등록.

---

## 소스에서 빌드 및 라이선스

**Apache License 2.0**([`LICENSE`](../../LICENSE)) 라이선스를 따릅니다. 포함된 글꼴(`Bricolage Grotesque`, `Figtree`)은 SIL OFL 1.1 라이선스입니다. **JDK 17** 및 **Android SDK 35**가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

재현 가능한 오픈소스 릴리스 APK 빌드:

```bash
./gradlew assembleFossRelease
```
