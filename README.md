# KARE Samaya

An Android timetable and attendance companion for students at Kalasalingam Academy of Research and Education (KARE). Built with Kotlin, Jetpack Compose and Glance.

KARE Samaya is a student-developed project and is not an official university app.

## Features

- Select a department, year and section during setup.
- View today's classes, the next class and the weekly timetable.
- Follow the published Day Order schedule. Declare a holiday or undo it to adjust subsequent Day Orders.
- Mark classes attended, absent or cancelled. Correct previous marks and undo the latest change.
- View subject-wise attendance and the classes needed to reach 75%. Edit attended and completed counts when needed.
- Browse upcoming classes in Attendance and edit a timetable slot's venue or lecturer.
- Use the home-screen widget for class details, attendance actions and timed messages.

## Included timetables

| Department | Year | Sections |
|---|---|---|
| CSE | 2 | 25S01–25S15, SHIP |
| CSE | 3 | Bundled CSE sections |
| ECE | 2 | A–D |
| ECE | 3 | A–H, with elective slot selection |
| IT | 3 | A–B |

The bundled Day Order calendar covers 21 December 2026 through 23 April 2027. Dates outside the published calendar show no Day Order. Day 1 through Day 5 select the Monday through Friday timetable respectively.

Some CSE elective cells list alternatives. Their slot labels are retained until the student's actual choice is known.

## Widget schedule

| Local time | Display |
|---|---|
| Midnight–9 am | Good morning and the next published class |
| 9 am–5 pm | Current and next classes, attendance controls and break messages |
| 12–2 pm, during a break | Chicken on Monday and Wednesday, eggs on Tuesday and Thursday, and a reminder to eat on other days |
| 5–6 pm | Scrollable attendance percentages for all subjects |
| 6 pm–midnight | A different sticker and caption each hour |

Android may delay background widget refreshes, especially in battery-saving mode.

## Run locally

Install JDK 17, Gradle 8.7 and Android SDK Platform 34 with Build Tools 34.0.0. Set `ANDROID_HOME` to your SDK directory and ensure `java` and `gradle` are on your PATH.

From the repository root, run

```powershell
gradle testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Android 8.0 or newer is required.

## Build a signed release

Open **Actions → Build KARE Samaya Release APK → Run workflow** and select the desired branch. The workflow also runs when a `v*` tag is pushed.

Download `KARE-Samaya-release-apk` from the successful run's artifacts. The workflow verifies the APK signature before upload. A tag run also publishes a GitHub Release.

The workflow expects the repository secrets `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Keep the original signing key private and use it for every update. Never commit `kare.jks` or share secret values. A debug APK cannot update an installation signed with the release key.

## Project layout

- `app/src/main/java/in_/kare/` — Compose screens, schedule and attendance logic, storage and widget
- `app/src/main/assets/timetables/` — bundled section timetables
- `app/src/main/assets/dayorder.json` — published Day Order calendar
- `app/src/test/` — unit tests
- `tools/import_schedules.py` — importer for the supplied CSE II XLSX and IT III XLS
- `.github/workflows/build.yml` — signed release build

The importer requires Python packages `openpyxl` and `xlrd`. Run it from the repository root with the CSE workbook followed by the IT workbook.

```powershell
python tools/import_schedules.py "2nd_Year.xlsx" "Classwise Time Table.xls"
```

Attendance and personal corrections are stored on the device per section. Count edits are saved as adjustments to recorded marks. Venue and lecturer edits apply to the selected weekly slot and can be restored to the bundled details.
