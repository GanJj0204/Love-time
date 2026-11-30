# LOVE TIMER — Galaxy Edition (v0.2.0)

삼성 갤럭시 S 시리즈 · One UI 9.0 · Android 17을 대상으로 하는 네이티브 기념일 위젯 앱입니다.
이번 버전의 목표는 **"표준 AppWidget이 홈 화면과 LockStar 위젯 목록에 노출되고 실제로 동작하는가"**를 검증하는 것입니다.

---

## 진행 현황 (정직한 상태표)

| 단계 | 상태 | 검증 수준 |
|---|---|---|
| PHASE 1 프로젝트 구성 | 완료 | ✅ GitHub Actions에서 debug·release APK 빌드 성공 |
| PHASE 2 기념일 DB · 시간 계산 | 완료 | ✅ 단위 테스트 14개 + 에뮬레이터에서 실제 SQLite 저장 확인 |
| PHASE 3 기본 위젯 | 완료 | ✅ 에뮬레이터(Android 14)에서 모든 디자인 × 기본/미니 × 과거/미래 날짜 × 이미지/텍스트 방식으로 위젯 화면 펼치기 성공 · ⚠️ 실제 홈 화면 배치는 갤럭시 실기기 미검증 |
| PHASE 4 LockStar 연동 | 검증 도구 포함 | ❌ 갤럭시 실기기 테스트 필요 (에뮬레이터에는 LockStar가 없음) |
| PHASE 5 디자인 갤러리 | 완료 (22종 + 테스트 1종) | ✅ 단위 테스트 9개 + 에뮬레이터에서 모든 테마 렌더링 확인 |
| PHASE 6 자유 편집기 | 완료 | ✅ 에뮬레이터에서 갤러리 → 상세 → 복제 편집 → 편집 탭 5개 → 저장 흐름 통과 |
| PHASE 7~8 | 미착수 | — |

**자동 검증 (push마다 GitHub Actions)**
- 단위 테스트 23개 (JVM)
- 에뮬레이터 실기 테스트 6개 (Android 14): 테마 DB 저장, JSON 왕복, 테마 렌더링, 위젯 펼치기, 기념일 없음 상태, 전체 화면 순회
- 빌드할 때마다 APK를 **Releases**에 자동 게시 → 폰에서 바로 받아 설치

## 빌드 방법

### A. Android Studio (권장)
1. Android Studio(Narwhal 2025.1 이상)에서 `LOVE-TIMER` 폴더 열기 → Gradle Sync
2. `Build > Build App Bundle(s) / APK(s) > Build APK(s)`
3. 결과: `app/build/outputs/apk/debug/app-debug.apk`
4. 명령줄: `./gradlew testDebugUnitTest assembleRelease` → `app/build/outputs/apk/release/app-release.apk`
   (release도 테스트 배포용으로 디버그 키로 서명되어 바로 설치 가능)

Studio가 AGP·Kotlin 업그레이드를 제안하면 받아도 됩니다. Android 17 SDK(API 37)가 설치돼 있으면 `app/build.gradle.kts`의 `compileSdk`/`targetSdk`를 37로 올리세요.

### B. GitHub Actions (설정 완료)
push하면 단위 테스트 → APK 빌드 → 에뮬레이터 테스트를 실행하고, APK를 **Releases**(`build-N`)에 올립니다.

### 설치
APK를 폰으로 옮기고 → '출처를 알 수 없는 앱 설치' 허용 → 설치. 또는 `adb install -r app-release.apk`.

---

## 실기기 테스트 절차 (PHASE 4 사전 검증)

앱 하단 **🔒 LockStar** 탭에 진단 화면이 있습니다.

1. **기념일** 탭에서 기념일 1개 이상 등록
2. **홈 화면 위젯**: 진단 화면의 '기본/미니 위젯 핀' 버튼, 또는 홈 화면 길게 누르기 → 위젯 → LOVE TIMER
3. **LockStar**: Good Lock → LockStar → 잠금화면 편집 → 위젯 추가 → 목록에서 `LOVE TIMER`, `LOVE TIMER 미니` 찾기
4. 진단 화면으로 돌아오면 **배치된 위젯**에 새 `#ID`가 생기고, **이벤트 로그**에 `onUpdate id=… host=… size=…`가 찍힘
5. 잠금화면 확인: D+ 숫자 / **초가 흐르는지** / 색·투명도 / 탭하면 앱이 열리는지
6. AOD 확인: 위젯 표시 여부 · 초 갱신 여부
7. 재부팅 후 5번 반복 (`Test · Chronometer` 디자인 위젯도 1개 놓고 비교)
8. **로그 복사** → 결과 공유

### 결과 기록표 (채워서 보내 주세요)

| 항목 | 기본 위젯 | 미니 위젯 |
|---|---|---|
| LockStar 목록에 노출 | | |
| LockStar에 추가 성공 | | |
| 추가 시 설정 화면이 떴나 | | |
| 잠금화면 D+ 숫자 표시 | | |
| 초 단위 — TextClock 디자인 | | |
| 초 단위 — Chronometer 디자인 | | |
| 배경 투명도 반영 | | |
| AOD 표시 / 초 갱신 | | |
| 재부팅 후 정상 | | |
| 로그의 host 값 | | |

---

## PHASE 5·6 — 디자인 시스템

### 핵심 설계: 미리보기 = 위젯
편집기와 갤러리의 미리보기, 홈 화면·LockStar 위젯이 모두 **같은 렌더러(`DesignRenderer`)로 그린 같은 이미지**를 씁니다.
- RemoteViews는 글꼴·그림자·이모지·사진을 자유롭게 쓸 수 없습니다. 그래서 배경과 내용(장식·제목·큰 숫자·시작일)을 Canvas로 직접 그려 이미지로 보냅니다.
- 위젯은 호스트가 알려준 **실제 크기**로 다시 렌더링합니다. 크기가 바뀌면 다시 그립니다.
- **초 단위 줄만** 시스템의 TextClock/Chronometer가 그립니다(기기 기본 글꼴). 매초 이미지를 보내면 배터리와 시스템 제한에 걸리기 때문입니다.
- 미리보기는 위젯 실제 크기(dp)로 그린 뒤 화면에 맞게 축소합니다. 그래서 글자 크기와 자동 축소 결과가 위젯과 같습니다.
- 안전장치: 이미지 위젯 전송이 실패하면 자동으로 **텍스트 방식**으로 바꾸고 로그에 남깁니다. 설정의 **호환 모드**로 직접 바꿀 수도 있습니다.

### 디자인 갤러리 (22종 + 테스트 1종)
| 분류 | 테마 |
|---|---|
| 글래스 | Frosted Glass, Smoke Glass, Ocean Glass |
| 로맨틱 | Blush Rose, Love Letter, Cherry Blossom, Lavender Dream, Couple Heart |
| 다크 | Midnight, Neon Night, Starry Night, Noir |
| 미니멀 | Pure Type, Mint Cream, Pastel Peach, Latte |
| 비비드 | Sunset, Bold Poster, Aurora |
| 클래식 | Forest, Kraft Paper, Typewriter |
| 테스트 | Test · Chronometer |

- 테마마다 배경(단색·그라데이션)·투명도·숫자 글꼴·색·표기 방식·정렬·장식·테두리가 다릅니다. "모두 서로 다르다"는 조건도 테스트로 검사합니다.
- 필터: 전체 / 즐겨찾기 / 내 디자인 / 분류별
- 상세 화면: 기본·미니 크기 미리보기, 배경화면 5종(노을·밝은·핑크·바다·AOD 검정) 전환, 즐겨찾기, 위젯에 적용(위젯 1개 또는 전체), 복제, 복제해서 편집, 삭제(내 디자인만)
- 갤러리 테마는 읽기 전용입니다. 편집하면 항상 '내 디자인'으로 저장되고, 앱이 업데이트되면 테마 정의가 갱신됩니다(즐겨찾기는 유지).

### 자유 편집기
상단에 실시간 미리보기가 고정돼 있고, 탭 5개로 나뉩니다.
- **배경:** 색, 그라데이션, 불투명도, 사진(갤러리에서 선택 → 1080px로 줄여 앱 내부에 보관), 사진 어둡게, 모서리, 테두리
- **숫자:** 글꼴, 크기, 색(+불투명도), 표기(D+1,234 / 1,234일 / 1,234 DAYS / 1234 / 1,234 ♥), 자간, 그림자
- **제목·정보:** 제목 표시·글꼴·크기·색·자간·대문자·숫자 아래 배치, 시작일 표시, 초 단위 타이머(크기, TextClock/Chronometer 선택)
- **배치:** 정렬(왼쪽·가운데·오른쪽), 안쪽 여백, 줄 간격. 넘치면 전체가 같은 비율로 축소됩니다.
- **장식:** 이모지·기호(빠른 선택 18종), 위치(제목 옆·숫자 옆·맨 위·맨 아래·모서리), 크기, 색
- **글꼴:** 기기 내장 9종 + 포함 글꼴 10종. **내 글꼴(.ttf/.otf) 가져오기**도 됩니다.
- 저장 / 복제 저장 / 되돌리기 / 나가기 전 확인. 저장하면 그 디자인을 쓰는 위젯이 즉시 갱신됩니다.

### 포함 글꼴 (SIL Open Font License 1.1 — `licenses/OFL.txt`)
Playfair Display, Dancing Script, Great Vibes, Italiana, Bebas Neue, Abril Fatface, Pacifico, Josefin Sans, 고운돋움, 고운바탕.
한글 글꼴은 APK 크기를 줄이려고 **KS X 1001 완성형 2,350자 + 영문·숫자·기호**로 줄였습니다(7~8MB → 1.2~1.4MB). 그 밖의 드문 글자는 기기 기본 글꼴로 자동 대체됩니다.

### DB 변경
디자인 저장 방식이 열 단위에서 `DesignSpec` JSON으로 바뀌었습니다(DB v2). v1에서 올라오면 디자인 테이블을 다시 만들고 테마를 다시 넣습니다. v1에는 사용자 디자인이 없었으므로 잃는 데이터는 없습니다.

## 구현된 기능 (PHASE 1~3)

- **기념일**: 추가·수정·삭제, 대표 기념일, 시작일=1일(한국식)/0일, 시각 지정(선택), 미래 날짜는 D-N 카운트다운, 시간대 고정 저장
- **시간 계산** (`TimeCalculator`): D+N, 년·월·일, 정확한 경과 시간, 100일 단위·N주년 예정일(윤일 처리), 다음 갱신 시각
- **위젯 2종** (`home_screen|keyguard`, `configuration_optional`, `reconfigurable`)
  - 기본 4x2: Android 12+에서 호스트 크기에 따라 소형 레이아웃으로 자동 전환
  - 미니 2x1: 잠금화면 작은 칸·AOD용
- **인스턴스별 독립 설정**: `appWidgetId`마다 기념일·디자인·메모를 따로 저장. 홈·LockStar 위젯이 같은 DB를 사용
- **기본 디자인 4종**: Frosted Glass / Blush Rose / Midnight / Test·Chronometer (색·투명도·숫자 글꼴 3종)
- **화면**: 홈, 기념일 관리, 내 위젯, LockStar 테스트, 설정, 위젯 설정(Config)

### 초 단위 표시 — 두 가지 방식을 모두 넣고 실기기에서 비교

| | TextClock 시간대 트릭 (기본) | Chronometer |
|---|---|---|
| 원리 | TextClock 시간대를 `기념일 오프셋 − 시작 시각`으로 설정 → "오늘 기준 시각 이후 경과"가 HH:mm:ss로 표시 | `elapsedRealtime` 기준 카운트업/다운 |
| 매초 앱 실행 | 없음 (시스템이 그림) | 없음 (시스템이 그림) |
| 재부팅 | 영향 없음 | 기준값 초기화 → BOOT_COMPLETED에서 다시 그림 |
| 표기 | 항상 `05:12:33` | 1시간 미만이면 `12:33` (MM:SS) |
| 카운트다운 | 불가 → 미래 날짜는 자동으로 Chronometer 사용 | 가능 |

앱이 직접 깨어나는 때는 **자정(D+ 변경)**과 **기준 시각 경계**뿐입니다(하루 1~2회 알람). 그 밖에는 시간·시간대 변경, 재부팅, 데이터 변경 때만 다시 그립니다.

---

## 기술적 한계와 대체 방법 (보고)

### 1. LockStar의 서드파티 위젯 노출 — **확인되지 않음**
- LockStar는 개발자용 공개 문서나 SDK가 없습니다. 서드파티 위젯을 어떤 기준으로 목록에 넣는지 알 수 없습니다.
- One UI 7~8의 LockStar에서는 일반 앱 위젯을 잠금화면에 추가할 수 있었다는 보고가 있습니다. One UI 9 지원 업데이트(2026년 7월) 뒤에도 같은지는 **실기기에서만 확인할 수 있습니다**.
- 우리 쪽에서 할 수 있는 것은 모두 했습니다: 표준 AppWidget, `keyguard` 카테고리, `initialKeyguardLayout`, 설정 화면을 건너뛰어도 되는 구성(`configuration_optional`), 소형 크기 대응.
- **노출되지 않을 경우의 대체안**
  - (a) **잠금화면 배경 이미지 방식**: 사용자 디자인을 이미지로 그려 `WallpaperManager`(FLAG_LOCK)로 매일 자정에 교체합니다. 디자인은 100% 동일하게 나오지만 초 단위는 불가능합니다.
  - (b) **알림 방식**: 잠금화면에 표시되는 상시 알림입니다. 디자인 자유도가 낮습니다. One UI Now Bar 노출은 삼성 허용 앱만 가능해 별도 확인이 필요합니다.
  - (c) 홈 화면 위젯은 표준 기능이므로 그대로 지원합니다.

### 2. 사용자 디자인을 잠금화면에 "동일하게" 그리기
- 위젯은 RemoteViews라 글꼴을 실행 중에 바꿀 수 없습니다. → **해결:** 렌더러가 그린 이미지로 보냅니다(PHASE 5·6 구현).
- 남은 차이: **초 단위 숫자는 기기 기본 글꼴**입니다. 매초 이미지를 다시 보낼 수 없기 때문입니다.
- 위젯 이미지에는 시스템 전송 크기 한도가 있습니다. 이미지당 약 38만 픽셀 이하로 해상도를 자동으로 낮추고, 실패하면 텍스트 방식으로 대체합니다. 큰 위젯은 미리보기보다 약간 덜 선명할 수 있습니다.
- 진짜 배경 블러(뒤 배경화면을 흐리게)는 위젯이 할 수 없습니다. 반투명 배경이나 사진+어둡게로 대체합니다.
- LockStar가 위젯 칸의 여백·모서리·크기를 바꿀 수 있으므로 실기기 결과에 따라 레이아웃을 조정해야 합니다.

### 3. AOD
- AOD는 화면 갱신이 시스템에 의해 크게 제한됩니다(보통 분 단위 이하). **초 단위는 멈춰 보일 가능성이 높습니다.**
- 위젯 쪽에서는 "지금 AOD 상태인지"를 알 방법이 없어서 AOD 전용 표시로 자동 전환할 수 없습니다.
- 대체: PHASE 7에서 **초를 숨긴 AOD용 디자인 옵션**과 고대비·저밝기 프리셋을 제공합니다. 미니 위젯을 AOD용으로 권장할 예정입니다.

### 4. 갱신·배터리
- 매초 앱을 깨우는 방식(1초 알람·서비스)은 Android 정책상 불가능하고 배터리도 소모하므로 쓰지 않습니다.
- 정확한 알람 권한이 없으면 자정 D+ 변경이 몇 분 늦을 수 있습니다. 설정 화면에서 허용할 수 있습니다.
- 삼성 '절전 앱'으로 지정되면 알람이 늦어질 수 있습니다. 설정 화면에서 안내합니다.
- 재부팅 직후 첫 잠금 해제 전에는 데이터가 암호화돼 있어 갱신할 수 없습니다. 마지막 표시가 유지됩니다.

---

## 프로젝트 구조

```
app/src/main/java/com/lovetimer/
├── MainActivity.kt
├── navigation/AppNavigation.kt        하단 탭 5개
├── home/HomeScreen.kt                 실시간 카운터, 다가오는 기념일, 위젯 핀
├── data/
│   ├── AnniversaryEntity.kt
│   ├── WidgetDesignEntity.kt          + WidgetInstanceEntity (위젯별 설정)
│   ├── AnniversaryDao.kt              기념일·디자인·인스턴스 CRUD
│   ├── DesignJson.kt                  DesignSpec ↔ JSON
│   └── AppDatabase.kt                 SQLiteOpenHelper
├── anniversary/
│   ├── TimeCalculator.kt              순수 Kotlin (단위 테스트 대상)
│   ├── AnniversaryManager.kt          저장 시 모든 위젯 갱신
│   └── AnniversaryScreen.kt
├── design/
│   ├── DesignSpec.kt                  디자인 모델 (순수 Kotlin, 테스트 대상)
│   ├── DesignText.kt                  표기 방식 문자열
│   ├── DesignPresets.kt               갤러리 테마 22+1종
│   ├── DesignRenderer.kt              Canvas 렌더러 (미리보기·위젯 공용)
│   ├── DesignPreview.kt               Compose 미리보기
│   ├── DesignRepository.kt            저장·복제·적용·사진 가져오기
│   ├── FontCatalog.kt                 글꼴 목록·로딩·가져오기
│   ├── ThemeGallery.kt                갤러리 + 상세 화면
│   ├── WidgetEditor.kt                자유 편집기
│   └── EditorControls.kt              색·글꼴·슬라이더 컨트롤
├── widget/
│   ├── WidgetProvider.kt              기본·미니 AppWidgetProvider
│   ├── LoveTimerWidget.kt             RemoteViews 생성
│   ├── WidgetUpdater.kt               갱신·알람·시스템 이벤트 수신
│   ├── WidgetConfigActivity.kt
│   ├── WidgetSettingsForm.kt
│   ├── MyWidgetsScreen.kt
│   └── WidgetEventLog.kt              실기기 진단 로그
├── settings/ (SettingsScreen, DiagnosticsScreen, DeviceInfo)
└── ui/Components.kt                   테마, 미리보기 카드, 기념일 입력
```

Room 대신 SQLiteOpenHelper를 쓴 이유: 위젯 수신기에서 동기적으로 빨리 읽어야 하고, KSP 버전 의존성으로 빌드가 실패할 가능성을 줄이기 위해서입니다. 화면이 커지는 PHASE 5 이후 Room으로 옮길 수 있습니다.
