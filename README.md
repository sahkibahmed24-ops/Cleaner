# Phone Cleaner — Android Studio / GitHub APK project

A lightweight native Kotlin Android starter project using the supplied koi-fish shield artwork as its launcher icon.

## Build an APK with GitHub Actions
1. Create a new GitHub repository.
2. Upload **all files and folders inside this ZIP** to the repository root.
3. Open the **Actions** tab and run **Build Phone Cleaner APK** (or push to `main`).
4. Download `PhoneCleaner-debug-apk` from the completed workflow's Artifacts section.
5. Install the APK on your Android device. Android may ask you to allow installation from that source.

## Build locally
Open this folder in Android Studio (Giraffe or newer), allow Gradle sync, then run:
`gradle assembleDebug`
APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Implemented in this starter
- Dashboard with internal storage, RAM and battery information.
- Smart scan summary and cleaning entry point.
- SAF folder access, folder listing, file details, rename and confirmed delete.
- Shared image/video indexing and confirmed individual deletion (permission-dependent).
- Storage overview.
- Installed launchable apps list and system app settings/uninstall handoff.
- Device model, Android version, ABI, RAM, battery and display information.
- Local action history.
- Dark/light theme switch, Bengali/English setting switch, offline-first behavior.
- User-provided icon artwork.

## Android platform limitations — read before publishing
Android does not allow ordinary apps to silently clear other apps' private cache, RAM, or protected system data. This project does not fake RAM boosting or claim to optimize performance. All-files access is a special permission and Google Play restricts its use. Media access differs by Android version and may require user selection/confirmation. App size, unused-app detection, APK backup, ZIP operations, duplicate/similar/blurry detection, full recycle-bin restore, notification preferences and SD-card-wide analysis are not fully implemented in this starter and need additional work/testing. The recycle-bin screen explicitly explains its current limitation. Do not advertise these as working until implemented.

## Permissions and privacy
- Uses Android's Storage Access Framework for user-selected folders.
- Requests media permissions only when the user opens the media workflow.
- No account, ads, analytics SDK, network permission, or background service.
- Deletion actions show a confirmation prompt.

## Technical
- Kotlin, Android Gradle Plugin 8.7.3, Kotlin 2.0.21
- compileSdk 35, minSdk 26, targetSdk 35
- Package: `com.phonecleaner.app`
