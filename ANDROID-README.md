# Viondate Android

Native Android client in the repository root. The PHP backend and admin panel are in `web/` and are deployed separately.

## Open in CodeAssist
1. Open/import the repository root (the folder containing `settings.gradle`).
2. Allow Gradle sync to complete.
3. Select the `app` run configuration and launch it on a device or emulator.

## Project
- Language: Java
- UI: Android XML layouts with custom Viondate overlays
- Package: `com.viondate.app`
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- Compile SDK: 35
- Minimum Android: 6.0 (API 23)
- Target SDK: 35

## Implemented flows
- English-only welcome, registration and login screens.
- Email verification and resend flow.
- Password reset by email code.
- Authenticated home/session validation.
- Profile details editing.
- Private profile photo upload, listing and deletion.
- Account logout, password change and permanent account deletion.
- Audio-first random matching through the `match-queue` API.
- Agora voice calls with a timed video upgrade and server-side peer status checks.

The profile's Likes and Messages navigation entries are placeholders. Legacy `match-next` and `match-action` PHP endpoints remain from an older like/pass discovery flow, but are not used by the current random matching screen. Messaging and in-app reporting are not implemented.

## Language
The Android app's default resources are English; the admin panel remains Turkish. A small `values-tr` resource directory still exists for call labels. The current Android client does not provide full dynamic language switching.

## Backend and legal links
- API base: `https://mobilprof.store/viondate/api/v1/`.
- The app fetches Terms of Use and Privacy Policy HTTPS links from the `legal` API action and caches them locally.
- Configure those links in Admin → Application Settings.
- Android source changes do not trigger the cPanel website deployment; the web workflow only watches `web/**`.

## Verification limits
Android builds and device tests are performed by the project owner in CodeAssist. PHP syntax is checked by the web deployment workflow before its FTP deployment step. A successful syntax check does not confirm live database, SMTP, or device behavior.
