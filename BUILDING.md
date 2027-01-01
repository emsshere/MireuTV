# MireuTV 0.7.11-tv.1 • Build 58

Build the Android TV preview with JDK 17, Gradle 8.11.1 and Android SDK 35 using `gradle assembleDebug`. Preview mode omits Discord connectivity.

For Discord support, obtain the Android Discord Social SDK separately and put `discord_partner_sdk.aar` in the project root. Install NDK 28.2.13676358 and CMake 3.22.1. Run `gradle assembleDebug -Pdiscord` for ARM64. Add `-PtvArm32` for 32-bit ARM support with a compatible SDK.

Keep SDK binaries, local configuration and signing credentials private. Forks should configure their own Discord application and redirect URI.

## Versioning

Match the APK version name to the GitHub tag without its leading `v`. Increase the Android version code for every published build. For example, publish `v0.7.10-tv.2-beta.1` as a prerelease before `v0.7.10-tv.2`. Attach the signed `MireuTV.apk` and `SHA256SUMS`. The app checks GitHub’s asset digest and verifies the package, version and signing certificate.
