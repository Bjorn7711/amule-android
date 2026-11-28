# aMule for Android

This project provides a native Android app for [aMule](https://github.com/amule-org/amule). It runs the bundled `amuled` daemon and `amuleapi` service on the phone by default, and can optionally connect to a remote aMule core using encrypted EC.

See the [application overview](ANDROID-APP-OVERVIEW-v0.1.10.md) for the work completed, local and remote operation, and the Android WebView removal.

The interface offers **English, Spanish, Simplified Chinese and Hindi** and is designed for a phone screen. Core-provided names, logs and user-authored text remain in their original language.

| Item | Current status |
|---|---|
| Android app | Version 0.1.10 |
| Bundled native binaries | ARM64 (`arm64-v8a`) `amuled` and `amuleapi` |
| Minimum Android version | Android 13 / API 33 |
| Target Android version | Android 16 / API 36 |
| Android release package | Dedicated release key with a signing lineage for existing installations |

## App features

- **Networks:** eD2k and Kad connection controls, server management, Kad details and graphs, and aMule and server logs.
- **Search:** Global, Kad and Local searches, filters, result sorting and per-search state.
- **Downloads:** filters, categories, sorting, selection, pause and resume, priority changes, cancellation and file details.
- **Shared files:** filters, upload priority, metadata refresh, verification and file details.
- **Clients and messages:** connected and known client views, client details, friends and conversations.
- **Statistics:** transfer, connection and Kad graphs, session totals and a statistics tree.
- **Preferences and About:** editable settings exposed by the API, appearance and language choices, version information and update checks.
- **Local and remote modes:** the app opens in local mode; users can choose a remote core from the navigation menu and switch between hosts.

The native screens refresh from the API's event stream, with polling for reconciliation. A refresh skips unchanged screen data and keeps the current scroll position. Downloads, Search results and Shared files use recycled lists so the app creates file cards only as they come into view. Downloads updates changed rows in place when the visible order stays the same; a structural list change redraws the page after text editing finishes. Page, search, filter, sort, selection and scroll state survive Android activity recreation. Appearance choices are stored on the Android device. The other editable preferences are sent to the running aMule daemon. See the [native interface review record](NATIVE-UI-EXPERIMENT.md) for the controls exercised and current feature differences.

## Screenshots

These are screenshots of the **native Android interface**, captured in English on the Android 16 emulator. Search and Downloads show their empty states after temporary test downloads were removed.

| Networks and Kad | Statistics |
|---|---|
| ![Native Networks screen showing eD2k and Kad status and a Kad graph](screenshots/native/networks.png) | ![Native Statistics screen showing transfer and connection graphs](screenshots/native/statistics.png) |

| Search | Downloads |
|---|---|
| ![Native Search screen with search type and optional filters](screenshots/native/search.png) | ![Native Downloads screen showing filters and download actions with an empty queue](screenshots/native/downloads.png) |

| Appearance | Connection preferences |
|---|---|
| ![Native Appearance preferences showing the English interface option](screenshots/native/appearance.png) | ![Native Connection preferences showing editable daemon settings](screenshots/native/preferences-connection.png) |

## How it works

In local mode, the Android foreground service starts `amuled` for eD2k/Kad and `amuleapi` for the REST API. The native screens connect to the local API on `127.0.0.1:4713`. In remote mode, the app uses encrypted EC to control the selected remote core. The service keeps a notification visible while local aMule runs, reports network and low-storage status, and can recover either local child process if it exits unexpectedly.

aMule's configuration and incomplete files live in the app's private storage. Completed downloads are published to `Downloads/aMule/Complete/`, added to aMule's shared directories, and removed from the private Incoming directory after the published copy is verified.

The bundled aMule core includes local-router UPnP port mapping. It is off by default in aMule preferences and requires a compatible router. The core build currently leaves IPv6, IP geolocation, experimental uTP, QUIC and native gettext catalogs disabled; the native Android interface has its own English, Spanish, Simplified Chinese and Hindi strings.

## Build and install

Download the latest **[aMule for Android release APK](https://github.com/XG-DL/amule-android-preview/releases)** and install it on an ARM64 Android 13 or newer device. Android may ask you to allow installs from the app you used to open the APK. The APK packages the included ARM64 executables; it does not recompile the aMule core.

Completed-download history import/export requires matching history API support in the bundled aMule core; that support is not included in this release.

The release APK is signed with the project's dedicated release key. Its signing lineage allows Android to update installations signed with the earlier native-app key without uninstalling the app. The release page includes the APK checksum and source commit.

To build the app from source, install JDK 17 or newer, Android SDK Platform 36, Android Build Tools 36.0.0 and NDK `28.2.13676358`. Make the SDK available through `ANDROID_HOME` or `local.properties`, then run:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To install and launch it on a connected ARM64 Android device with USB debugging enabled:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p uk.xgdl.amuleprobe 1
```

Project maintainers can prepare the signed release APK with `python3 scripts/build-release-apk.py` after setting `AMULE_RELEASE_SIGNING_PROPERTIES` to the protected signing-properties file. Keep the release keystore and properties outside the repository, back them up securely, and never share them. The checked-in signing lineage contains public certificate history only.

## Support and feedback

Please report bugs and request features through the [GitHub issue tracker](https://github.com/XG-DL/amule-android-preview/issues). Include the app version, Android version and device model, plus steps to reproduce. Do not include passwords or private connection details.

The included native binaries were built from [aMule commit `f1d4b19`](https://github.com/amule-org/amule/commit/f1d4b19ed01d07c6509d2d751219e4a1405c661c) plus [the Android core patch](native-core/android-core.patch). The separate [native-core build guide](native-core/README.md) and [dependency build script](native-core/build-android-deps.sh) document how to reproduce those binaries.

## Review status

The native interface was built and manually exercised on an Android 16 / API 36 x86_64 emulator, where Android translated the bundled ARM64 binaries. The review covered live network status, an active test download, shared-file details, client views, graphs, representative preference edits, navigation and the English and Spanish interfaces. Temporary test files and edits were removed or restored. The [detailed review record](NATIVE-UI-EXPERIMENT.md#review-state) lists what was checked.

CI opens the packaged native app on that emulator, visits every main screen through its menu in English, switches Preferences through all four languages, and checks the translated navigation labels and Preferences title. The hands-on emulator walkthrough covered English and Spanish; Chinese and Hindi are checked by CI. This is a navigation and language smoke check; it does not submit network actions or change daemon preferences.

The app has been exercised on an Android 16 emulator and a physical Pixel device. Device models, Android versions, networks and remote-core configurations vary; please report reproducible problems through the issue tracker.

## Licence

The Android wrapper and Android-specific aMule changes are released under GPL-2.0-or-later; see [LICENSE.md](LICENSE.md). [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) lists bundled dependencies and their licences.
