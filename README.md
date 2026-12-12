# Fundaza customer app (Android and iOS)

One Kotlin Multiplatform codebase for both phones.

| Module | What it is |
| --- | --- |
| `shared/` | Everything the apps share: the screens (Compose Multiplatform), view models, the API client (Ktor), the session, and the domain model. |
| `app/` | The Android app: Firebase push, the Android Keystore, Sumsub's Android SDK, and `MainActivity`. |
| `iosApp/` | The iOS app: a SwiftUI shell around the shared UI, Firebase push over APNs, the Keychain, and Sumsub's iOS SDK. |

Each platform supplies only what it does differently. The interfaces are in
`shared/src/commonMain/.../core/platform/`, Android's implementations in `app/` and
`shared/src/androidMain/`, and iOS's in `shared/src/iosMain/` and `iosApp/`.

## Android

```sh
./gradlew :app:assembleDebug          # staging build
./gradlew :shared:testDebugUnitTest   # unit tests
```

The API origin is set per build type in `gradle.properties` (`fundaza.apiBaseUrl.*`).
Push needs `app/google-services.json`. Without it the app still builds and runs.

## iOS (needs a Mac with Xcode 16+)

```sh
brew install xcodegen cocoapods
cd iosApp
xcodegen          # writes iosApp.xcodeproj from project.yml
pod install       # Sumsub and Firebase Messaging
open iosApp.xcworkspace
```

Xcode builds the shared Kotlin framework itself (a build phase runs
`./gradlew :shared:embedAndSignAppleFrameworkForXcode`).

- The API origin is set per configuration in `iosApp/Configuration/*.xcconfig`: Debug is staging, Release is production.
- For push, add the Firebase project's `GoogleService-Info.plist` to `iosApp/iosApp/` (it is git-ignored). Then upload an APNs key in the Firebase console, so the server's FCM pushes reach iPhones.
- Before submitting to the App Store, add a 1024×1024 app icon to `Assets.xcassets/AppIcon.appiconset`.

On Linux you can still type-check the iOS code with `./gradlew :shared:compileKotlinIosSimulatorArm64`. Linking and running need a Mac.
