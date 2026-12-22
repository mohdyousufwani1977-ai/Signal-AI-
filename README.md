# Debugh

Debugh is a native Android device-diagnostics app. Its dashboard shows device and Android version details, memory use, data-partition storage, active network status, and battery level/charging state. The readings refresh automatically while the app is open and can be refreshed manually.

The app only reads local Android system information; it does not send diagnostics anywhere. Network status requires the `ACCESS_NETWORK_STATE` permission. No runtime permissions are needed.

## Build

Open this repository in Android Studio, or run:

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
GitHub Actions also publishes the APK as a downloadable `debugh-debug-apk` artifact for each successful build. Open the [Android CI workflow](https://github.com/mohdyousufwani1977-ai/Signal-AI-/actions/workflows/android.yml), select a successful run, then download its artifact.

The original Google AI Studio prototype is available at [Signal AI](https://ai.studio/apps/4a27dd20-e468-48de-8235-9a8f9265dae0?fullscreenApplet=true).
