# KARE Samaya

> A student-focused timetable and attendance companion for students of Kalasalingam Academy of Research and Education (KARE).

KARE Samaya brings a student's class schedule, current and upcoming classes, attendance records, and a home-screen widget together in one Android app. Students select their department, year, and section to load the corresponding timetable.

**This is an independent student project and is not an official KARE university application.**

<p align="center">
  <a href="https://github.com/chida9347/KARE-Samaya/releases/latest">
    <img src="https://img.shields.io/github/v/release/chida9347/KARE-Samaya?label=Latest%20release" alt="Latest release">
  </a>
  <img src="https://img.shields.io/badge/Platform-Android-brightgreen" alt="Platform Android">
  <img src="https://img.shields.io/badge/Language-Kotlin-purple" alt="Kotlin">
  <img src="https://img.shields.io/badge/Minimum%20SDK-26-orange" alt="Minimum SDK 26">
</p>

## Download

**Latest version: [KARE Samaya v1.5](https://github.com/chida9347/KARE-Samaya/releases/tag/v1.5)**

1. Open the [Latest Releases](https://github.com/chida9347/KARE-Samaya/releases/latest) page.
2. Open the latest release.
3. Download `app-release.apk` from the Assets section.
4. Open the downloaded APK on your Android device.
5. If Android asks, allow your browser or file manager to install apps from that source.
6. Complete installation and open KARE Samaya.

The app is built for Android 8.0 (API 26) and later. Install updates over the existing app to preserve app data. Android may reject an update if it was signed with a different signing key.

## Features

### Timetable
- Personalized timetable based on department, year, and section.
- Home screen shows the current class or campus status and the next scheduled class.
- Weekly timetable organized by the university's Day Order.
- Displays class times and available room and faculty details.
- Edit a class's venue or lecturer locally and restore the bundled timetable details when needed.
- Supports configured CSE, ECE, and IT timetable datasets included in the app.

### Attendance
- Mark a scheduled class as Present, Absent, or Cancelled.
- Mark eligible current or previous classes.
- Mark multiple unmarked classes as attended.
- Undo the most recent attendance change.
- View subject-wise and overall attendance percentages.
- See how many classes are needed to reach the 75% attendance target, or how many can be missed while maintaining it.
- Manually adjust subject attendance counts when necessary.

### Day Order and holidays
- Uses the bundled Day Order calendar to select the correct weekday timetable.
- Declare a published working day as a holiday.
- Recalculate subsequent Day Orders after a declared holiday.
- Undo a declared holiday.

### Home-screen widget
- Shows current class or break information and the next class.
- Refreshes around timetable boundaries and relevant time changes.
- Provides attendance information and other time-dependent widget views.
- Includes quick attendance actions where supported.

### Profile
- Change the selected department, year, and section.
- Select an elective slot for supported ECE third-year schedules.

## Screenshots

Screenshots and a demonstration video can be added here as the project UI is documented.

## Tech stack

| Component | Technology |
|---|---|
| Programming language | Kotlin |
| UI | Jetpack Compose |
| UI components | Material 3 |
| Home-screen widget | AndroidX Glance AppWidget |
| Build system | Gradle Kotlin DSL |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 2.0.21 |
| Compile SDK | 34 |
| Target SDK | 34 |
| Minimum SDK | 26 |
| Unit testing | JUnit 4 |

## Project structure

```text
KARE-Samaya/
├── .github/
│   └── workflows/
│       └── build.yml              # CI build and release workflow
├── app/
│   ├── build.gradle.kts           # Android app configuration and dependencies
│   └── src/
│       ├── main/
│       │   ├── assets/
│       │   │   ├── dayorder.json  # Published Day Order data
│       │   │   └── timetables/    # Bundled section timetable JSON files
│       │   ├── java/in_/kare/
│       │   │   ├── Core.kt
│       │   │   ├── DayOrder.kt
│       │   │   ├── Extras.kt
│       │   │   ├── Glass.kt
│       │   │   ├── HourState.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── Screens.kt
│       │   │   ├── Store.kt
│       │   │   ├── Update.kt
│       │   │   ├── Widget.kt
│       │   │   └── WidgetMessages.kt
│       │   └── res/               # Android resources and widget configuration
│       └── test/                  # Unit tests
├── tools/
│   ├── extract.py
│   └── import_schedules.py
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Getting started (development)

### Requirements

- Android Studio with Android SDK 34 installed.
- JDK 17.
- Gradle 8.7.
- An Android device or emulator running Android 8.0 (API 26) or later.

> The repository currently does not include the Gradle Wrapper. The commands below therefore use an installed Gradle 8.7 executable.

### Clone the repository

```bash
git clone https://github.com/chida9347/KARE-Samaya.git
cd KARE-Samaya
```

### Run unit tests

```bash
gradle testDebugUnitTest
```

### Build a debug APK

```bash
gradle assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

You can install it on a connected device with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Building a signed release

The release build uses a signing keystore. Do not commit your keystore or passwords to the repository.

The Android Gradle configuration reads these environment variables:

- `KEY_STORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

The keystore is expected at the project root as `kare.jks`.

To build locally, provide the keystore and the three environment variables, then run:

```bash
gradle testDebugUnitTest assembleRelease
```

The release APK is generated at:

```text
app/build/outputs/apk/release/app-release.apk
```

## Continuous integration and releases

The GitHub Actions workflow in `.github/workflows/build.yml`:

1. Checks out the repository.
2. Sets up JDK 17, Gradle 8.7, and the Android SDK.
3. Restores the release keystore from GitHub Actions secrets.
4. Runs unit tests and builds the signed release APK.
5. Verifies the APK signature.
6. Uploads the APK as a workflow artifact.
7. Publishes the APK as a GitHub Release when a version tag is pushed.

The workflow expects these GitHub Actions secrets:

- `SIGNING_KEY` — Base64-encoded keystore file.
- `KEY_STORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

To publish a release, create and push a version tag, for example:

```bash
git tag v1.6
git push origin v1.6
```

Check the [Actions tab](https://github.com/chida9347/KARE-Samaya/actions) for build results and the [Releases page](https://github.com/chida9347/KARE-Samaya/releases) for published APKs.

## Timetable data

Timetable files are bundled as JSON resources under:

```text
app/src/main/assets/timetables/
```

The Day Order calendar is stored at:

```text
app/src/main/assets/dayorder.json
```

The repository also contains helper scripts under `tools/` for timetable extraction and importing schedules. When adding or correcting a timetable, keep the JSON data consistent with the format expected by the app's timetable parser and verify the relevant tests before releasing an update.

## Data and permissions

- Timetable and Day Order data are bundled with the application.
- Attendance, profile choices, local timetable edits, and declared holidays are stored on the device.
- The app does not currently provide account-based cloud synchronization.
- Internet permission is used by the app's release-update check.
- Boot and time-change receivers help refresh the home-screen widget.

## Testing

Unit tests are located in `app/src/test/`. They cover timetable and schedule handling, Day Order behavior, attendance-related logic, screen helpers, update-version comparison, and widget messages.

Run the test suite with:

```bash
gradle testDebugUnitTest
```

## Contributing

Contributions and timetable corrections are welcome.

1. Fork the repository.
2. Create a branch for your change.
3. Make the change and add or update tests where appropriate.
4. Run `gradle testDebugUnitTest`.
5. Open a pull request with a clear description of the change.

For timetable contributions, include the department, year, section, and source or confirmation for the schedule correction.

## Maintainer

**N Chidananda**

- GitHub: [@chida9347](https://github.com/chida9347)
- Repository: [KARE-Samaya](https://github.com/chida9347/KARE-Samaya)

## License

No license file is currently present in this repository. Unless a license is added, the project should be treated as having **no explicitly granted open-source reuse permissions**.
