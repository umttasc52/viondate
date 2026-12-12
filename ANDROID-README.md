# Viondate Android

Native Android client in the repository root. The existing `web/` directory remains the website and is deployed separately.

## Open in CodeAssist
1. Open/import the repository root (the folder containing `settings.gradle`).
2. Allow Gradle sync to complete.
3. Select the `app` run configuration and launch it on a device or emulator.

## Project
- Language: Java
- UI: Android XML layouts
- Package: `com.viondate.app`
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- Compile SDK: 35
- Minimum Android: 6.0 (API 23)

The first screen is the Viondate welcome screen. Registration and login are placeholders at this stage; authentication and API integration will be added in later steps.

Android changes do not trigger the cPanel website deployment. The web workflow only watches `web/**`.
