# 🐱 냥냥 계산기 (Cat Calculator)

하얀 고양이가 숫자 위에 살고 있는 안드로이드 계산기입니다.
고양이는 결과 숫자 위를 돌아다니고, 새로 입력한 숫자로 점프합니다. 쓰다듬으면 골골거리고, 오래 두면 잠이 듭니다.

<p align="center">
  <img src="docs/screenshots/02-typing.png" width="240" alt="숫자 입력 화면">
  <img src="docs/screenshots/04-egg-1004.png" width="240" alt="1004 이스터에그">
  <img src="docs/screenshots/08-sleep.png" width="240" alt="잠든 고양이">
</p>

## 설치

1. [Releases](../../releases/latest)에서 `cat-calculator.apk`를 받습니다.
2. 안드로이드 폰에서 파일을 열고 설치합니다. 처음이라면 **"출처를 알 수 없는 앱 설치"**를 허용해야 합니다.
3. 앱 목록에서 **계산기** 아이콘(고양이 얼굴)을 누릅니다.

> Android 8.0 (API 26) 이상에서 동작합니다. 디버그 키로 서명된 빌드입니다.

## 사용법

### 1. 기본 계산

<img src="docs/screenshots/03-precedence.png" width="220" align="right" alt="연산자 우선순위">

| 키 | 동작 |
|---|---|
| `0`–`9`, `.` | 숫자 입력 (최대 15자리) |
| `+ − × ÷` | 연산자. 연달아 누르면 마지막 연산자로 바뀝니다 |
| `=` | 계산. **× ÷ 를 + − 보다 먼저** 계산합니다 (`12 + 3 × 4 = 24`) |
| `AC` | 모두 지우기 |
| `⌫` | 한 글자 지우기 (**길게 누르면** 모두 지우기) |
| `±` | 부호 바꾸기 |
| `%` | 100으로 나누기 |

- 위쪽 작은 글씨는 입력 중인 수식, 큰 글씨는 현재 숫자/결과입니다.
- 소수 계산이 정확합니다: `0.1 + 0.2 = 0.3`.
- 숫자에는 천 단위 쉼표가 붙고, 길어지면 글자가 자동으로 작아집니다.

<br clear="right">

### 2. 한글로 읽어주기

<img src="docs/screenshots/05-rich.png" width="220" align="right" alt="한글 읽기와 부자 이스터에그">

결과 아래에 숫자를 한글로 읽은 글이 나옵니다.

| 숫자 | 읽기 |
|---|---|
| 12,345 | 만 이천삼백사십오 |
| 123,450,000 | 일억 이천삼백사십오만 |
| -1.23 | 마이너스 일 점 이삼 |

<br clear="right">

### 3. 고양이와 놀기

| 하는 일 | 고양이 반응 | 화면 |
|---|---|---|
| 그냥 두기 | 숫자 위를 어슬렁거리고, 앉아서 꼬리를 흔들고, 눈을 깜빡이고, 가끔 "냥", "숫자 맛있다냥" 같은 말을 합니다 | <img src="docs/screenshots/01-home.png" width="150"> |
| 숫자 입력 | 새로 생긴 숫자 쪽으로 **폴짝** 뛰어갑니다 | <img src="docs/screenshots/02-typing.png" width="150"> |
| **고양이를 탭** | 눈을 `^^` 하고 웃으며 하트가 나오고 "골골골…", "더 쓰다듬어라냥" 같은 말을 합니다 | <img src="docs/screenshots/07-pet.png" width="150"> |
| 12초 동안 가만히 두기 | 몸을 말고 **잠들고** Zzz가 올라갑니다 | <img src="docs/screenshots/08-sleep.png" width="150"> |
| 자는 동안 키 누르기 | "냥?!" 하고 깜짝 놀라 깹니다 | <img src="docs/screenshots/09-wake.png" width="150"> |
| 0으로 나누기 | 털을 부풀리고 놀라서 뛰어오릅니다 ("냥?! 💦") | <img src="docs/screenshots/06-divide-by-zero.png" width="150"> |

### 4. 이스터에그

`=`를 눌렀을 때 결과가 아래와 같으면 특별한 반응이 나옵니다. 🎉 표시가 있는 결과에서는 색종이가 터지고 고양이가 신나서 점프합니다.

| 결과 | 메시지 |
|---|---|
| 1004 | 천사 😇 🎉 |
| 777 | 🎰 잭팟! 🎰 🎉 |
| 2027 | 새해 복 많이 받으세요 🎍 🎉 |
| 1억 이상 | 부자다! 💰💰💰 🎉 |
| 42 | 삶, 우주, 그리고 모든 것에 대한 해답 🌌 |
| 8282 | 빨리빨리! 🏃💨 |
| 3.14… | π 냄새가 나요 🥧 |
| 0 | 텅… 🫥 |
| 0으로 나누기 | 0으로 나누면 우주가 멸망해요 💥 |

## 직접 빌드하기

Gradle 없이 Android SDK의 build-tools(aapt2 → javac → d8 → apksigner)로 바로 빌드합니다.

```powershell
.\build.ps1                       # → build\calculator.apk
```

필요한 것: Android SDK (platforms, build-tools), JDK 17 이상 (Android Studio의 `jbr`이 있으면 자동으로 씁니다).

### 에뮬레이터 테스트 (Orca)

```powershell
orca emulator attach Medium_Phone_API_37.0
orca emulator install ./build/calculator.apk --reinstall
orca emulator launch com.example.calculator
powershell -File tools\emulator-test.ps1   # 시나리오 실행 + docs\screenshots 에 스크린샷 저장
```

테스트 결과는 [docs/TEST_REPORT.md](docs/TEST_REPORT.md)에 있습니다.

## 구조

| 파일 | 역할 |
|---|---|
| `Calculator.java` | 계산 엔진 (BigDecimal, 연산자 우선순위) |
| `KoreanNumber.java` | 숫자 → 한글 읽기 |
| `EasterEggs.java` | 특별한 결과와 메시지 |
| `CatView.java` | 고양이 (Canvas로 직접 그림, 상태: 걷기/앉기/점프/잠/기쁨) |
| `ConfettiView.java` | 색종이 효과 |
| `StarryBackground.java` | 밤하늘 배경 (그라데이션, 달, 별) |
| `MainActivity.java` | 화면 구성과 키 처리 |
