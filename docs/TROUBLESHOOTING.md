# Troubleshooting Guide

## 1. Gradle complains about missing Android SDK
Create a `local.properties` file in the repository root (gitignored) pointing to your Android SDK:
```properties
sdk.dir=/path/to/Android/Sdk
```

## 2. Permission button does not open a dialog
On Android 11+, if a user denies a runtime permission twice ("Don't ask again"), Android stops showing the in-app permission prompt. Use the **"App Settings"** button in the Onboarding Wizard or Settings Dashboard to grant it manually in Android System Settings.

## 3. JDK Version Mismatch
Ensure Gradle uses JDK 17 or JDK 21 (`compileOptions` and `jvmToolchain` target Java 17).
