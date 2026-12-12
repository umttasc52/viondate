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

## Admin-managed languages
- Android API base: `https://mobilprof.store/viondate/api/v1/`.
- The app requests `?action=languages` to load active languages from the admin panel.
- It requests `?action=translations&lang=<code>` for the selected language and merges English translations as fallback.
- The language list and downloaded translations are cached in app-private SharedPreferences for offline use.
- New languages become selectable after they are added and activated in Admin → System → Language Management. Add matching translation keys such as `welcome.title`, `welcome.description`, `welcome.start`, `welcome.login`, and `welcome.legal`.
- If the API is unreachable, the app keeps the last cached language list/translations; on a fresh install it falls back to English and Turkish.
- The website database migration must be applied and the updated web files deployed before the Android app can retrieve server-managed languages.

## Terms of Use and Privacy Policy links
- Configure public HTTPS URLs in Admin → Application Settings → Legal page links.
- Android fetches `?action=legal` from the Viondate API and caches the returned links locally.
- The welcome screen displays branded Terms of Use and Privacy Policy text links; tapping opens the configured HTTPS page in the device browser.
- If a URL is blank or invalid, its link is hidden or a localized unavailable message is shown.
