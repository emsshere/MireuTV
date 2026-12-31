# MireuTV 0.7.10-tv.auto20 • Beta 50

Build the Android TV preview with JDK 17, Gradle 8.11.1 and Android SDK 35 using `gradle assembleDebug`. Preview mode omits Discord connectivity.

For Discord support, obtain the Android Discord Social SDK separately and put `discord_partner_sdk.aar` in the project root. Install NDK 28.2.13676358 and CMake 3.22.1. Run `gradle assembleDebug -Pdiscord` for ARM64. Add `-PtvArm32` for 32-bit ARM support with a compatible SDK.

Keep SDK binaries, local configuration and signing credentials private. Forks should configure their own Discord application and redirect URI.
