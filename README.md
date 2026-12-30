<p align="center"><img src="docs/logo.svg" width="140" alt="KARE Samaya logo"></p>

<h1 align="center">KARE Samaya</h1>
<p align="center"><b>Your Campus. Your Schedule.</b><br>
Your class timetable and attendance in one Android app, made for KARE students.</p>

<p align="center"><a href="https://github.com/chida9347/KARE-Samaya/releases/latest"><b>⬇ Download the latest app</b></a></p>

> This is a student project. It is **not** an official app of Kalasalingam Academy of Research and Education.

## What it looks like

| Your week | Mark attendance |
|:---:|:---:|
| <img src="docs/week.jpg" width="260" alt="Weekly timetable screen"> | <img src="docs/attendance.jpg" width="260" alt="Attendance marking screen"> |

*These pictures are from an earlier version. The newest version shows course names as well.*

## Install it in 4 steps

You need an Android phone with Android 8 or newer.

1. Open the [download page](https://github.com/chida9347/KARE-Samaya/releases/latest).
2. Under **Assets**, tap `app-release.apk`.
3. Open the downloaded file. If your phone asks, allow your browser to install apps.
4. Tap **Install** and open the app.

**First time:** choose your department, year and section.

## What you can do

**📅 See your classes**
- Know your current and next class, with the lecturer, room and time.
- Follow the college Day Order (Day 1 to Day 5), including after holidays.
- Pick your Design Build Operate faculty under **Profile** to see your room.

**✅ Track attendance**
- Tap **Present**, **Absent** or **Cancelled** for each class.
- See each subject's percentage.
- Find out how many classes you must attend, or can miss, to stay at 75%.

**✏️ Fix your own timetable**
- Seeing a class you don't have? Delete it for one day or every week.
- Missing a class? Tap **Add class**.
- Restore a deleted class under **Week → Your changes**.

**📱 Use the home-screen widget**
- See your classes without opening the app.
- Play Quick Maths on holidays and long breaks.

To add the widget, press and hold an empty space on your home screen, tap **Widgets**, then choose **KARE Samaya**.

## Common questions

**Do I need the internet?** No for timetable and attendance. It is used only to check for updates.

**Where is my data?** Your attendance stays on your phone. There is no account.

**How do I update?** The app shows an update window when a new version is ready. Install it over the old one.

**Will I lose my attendance?** Uninstalling the app erases it, so update without uninstalling.

**My timetable is wrong. What should I do?** Fix it in the app, then [report it here](https://github.com/chida9347/KARE-Samaya/issues) with your department, year and section.

## For developers

Built with Kotlin, Jetpack Compose and Glance.

```bash
git clone https://github.com/chida9347/KARE-Samaya.git
cd KARE-Samaya
gradle testDebugUnitTest assembleDebug   # needs JDK 17, Android SDK 34, Gradle 8.7+
```

Timetables are in `app/src/main/assets/timetables/`. GitHub Actions builds the signed APK, and pushing a tag such as `v1.6` publishes a release. The signing secrets it needs are `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

There is no license file yet, so no reuse permission is granted.

---

Developed by nimma geleya, mee snehithudu · [@chida9347](https://github.com/chida9347)
