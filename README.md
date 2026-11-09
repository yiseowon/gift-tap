# 선물 탭

갤럭시 S23에서 쿠키런 선물뽑기를 반복하는 안드로이드 앱입니다. 원 메뉴에서 두 지점을 직접 저장하고, 결과 화면에서 자동 뽑기를 시작합니다.

1. [설치용 ZIP](dist/GiftTap-install.zip)을 다운로드하고 압축을 푼 뒤 APK를 설치합니다. [APK 직접 다운로드](dist/GiftTap.apk)
2. 앱에서 접근성 설정을 열고 **선물 탭** 서비스를 켭니다.
3. 쿠키런의 결과 화면에서 원 메뉴로 **계속 뽑기 위치**를 지정합니다. 직접 계속 뽑기를 눌러 상자 화면으로 이동하고 **상자 위치**도 지정합니다.
4. 직접 한 번 뽑아 결과 화면으로 돌아온 다음 **자동 뽑기**를 누릅니다. 기본은 3회입니다. 앱에서 추가로 뽑을 횟수를 바꿀 수 있습니다.

계속 뽑기를 누른 뒤 1초, 상자를 누른 뒤 3초 기다립니다. 원 메뉴에서 멈추거나 재개할 수 있습니다. 원이 떠 있는 동안 화면을 켜 두며, **종료하기**를 누르면 원을 닫습니다. 남은 선물 개수는 읽지 않으므로 횟수는 보유량 이하로 설정하세요.

## 빌드

JDK 17과 Android SDK Platform 35 및 Build Tools 35.0.0이 필요합니다. macOS에서 다음 환경 변수를 설정하고 빌드합니다.

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_SDK_ROOT="$HOME/Library/Android/sdk"
export ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
export BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/35.0.0"
./build.sh
```

빌드 스크립트는 반복 순서를 테스트하고 서명된 `build/GiftTap.apk`를 만듭니다. 로컬 서명 키는 저장소에 포함되지 않습니다.
