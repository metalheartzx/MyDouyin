# MyDouyin Android phone app

Independent touch-first Android application. UI lives under `phone/android`; it does not compile or modify the desktop `internal/app` package. The app starts the shared pure-Go `internal/core` in-process through `cmd/phonecore` JNI and presents a minimal Compose Douyin feed shell.

Build from a Linux host with Go 1.27.3+, Android SDK, NDK 27.3.13750724 and Gradle 9.9.2+:

```sh
ANDROID_HOME="$HOME/Android/Sdk" ANDROID_NDK_HOME="$HOME/Android/Sdk/ndk/27.3.13750724" ./scripts/build-android-phone.sh
```
