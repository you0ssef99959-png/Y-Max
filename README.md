# Y Max Android starter

A fresh native Android project for the Y Max dark login screen.

## Build
Run with JDK 17 and Gradle 8.9:
`gradle :app:assembleDebug`

The APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

A GitHub Actions workflow is included at `.github/workflows/build-apk.yml`.

## Important
This first version is a UI shell only. The login button is intentionally not connected to fake credentials.
The next stage must connect it to a private backend API and implement secure authentication, admin roles,
password hashing, account creation, revocation, and HTTPS. Do not distribute it as a working login system yet.
