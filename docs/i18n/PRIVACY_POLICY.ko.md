# 룸태그(LoomTag) — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.loomtag`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 기기 내 온디바이스 해독 우선
카메라 전처리(CLAHE), OCR, ISO 3758 / ASTM D5489 세탁 기호 해독, 섬유 혼방률 파싱, 얼룩 화학 트리아지 및 세탁물 호환성 검사는 **100% 사용자 기기 내부에서 실행** 됩니다. 카메라 프레임과 의류 라벨 사진은 절대 휴대전화 밖으로 전송되지 않습니다.

## 2. 광고 제로 · 추적기 제로
LoomTag에는 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
F-Droid, IzzyOnDroid, GitHub Releases에 배포되는 오픈소스 `foss` 빌드는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 저장된 디지털 옷장 카드, 얼룩 타이머 상태, JSON/Markdown 내보내기 파일은 기기 로컬 저장소에만 보관됩니다.

## 4. 선택적 클라우드 동기화 및 BYOK Gemini (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일로 로그인할 경우 옷장 케어 카드와 표시 설정만 격리된 LoomTag 클라우드 작업 공간(`loom-tag` Firestore 데이터베이스)에 동기화됩니다. 개인 Gemini API 키(BYOK)를 입력하더라도 기기에만 저장되며 LoomTag 클라우드 백업에는 절대 업로드되지 않습니다. **설정**에서 언제든 한 번의 탭으로 로그아웃하거나 클라우드 계정과 동기화된 데이터를 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든지 데이터를 완전히 제어할 수 있습니다:
- **옷장** 또는 **설정**에서 디지털 옷장을 JSON으로 내보내기/가져오기하거나 Markdown 케어 시트로 내보낼 수 있습니다.
- 한 번의 탭으로 임시 내보내기 캐시 파일을 지울 수 있습니다.
- 앱 내부에서 로컬 또는 클라우드 계정을 영구 삭제할 수 있습니다.

## 6. 세탁 관리 및 얼룩 안내 면책
LoomTag는 의류 관리 및 얼룩 대처를 돕는 정보 참고 도구이며 제조사 취급 주의사항이나 전문 드라이클리닝을 **대신하지 않습니다**. 낡은 라벨은 반드시 확인하고 섬세·염색·빈티지 원단은 눈에 띄지 않는 안쪽 솔기에서 사전 테스트한 뒤 처리하세요.
