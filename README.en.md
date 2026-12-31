# GymFiik

A personal Android app for logging and tracking strength workouts:
routines, session execution, loads, history, body metrics and progress —
everything stored **on the device itself**, with no account, ads or
own server.

> **Current version:** 0.1.29 (`versionCode 30`) · **Android:** 8.0+ (API 26) ·
> **Stack:** Kotlin, Jetpack Compose, Room/SQLCipher, DataStore, WorkManager

Read in: [English](README.en.md) · [Português](README.md)

> Note: the app interface is currently in Portuguese. This file is the
> English translation of the README for orientation; UI labels quoted
> below keep their original Portuguese wording.

## Contents

- [Overview](#overview)
- [Features](#features)
- [Privacy and security](#privacy-and-security)
- [Installation](#installation)
- [Backup and restore](#backup-and-restore)
- [App updates](#app-updates)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Version history](#version-history)
- [Known limitations](#known-limitations)
- [Frequently asked questions](#frequently-asked-questions)
- [Contributing](#contributing)
- [License](#license)

## Overview

GymFiik replaces paper workout notes: you build your routines, log
every set while training, finish the session and follow your history
and body measurements over time.

It is designed to be **offline-first**:

- no workout data ever leaves the device because of the app;
- no login, no sign-up, no ads and no analytics;
- the only network use is **checking/downloading updates** published
  in GitHub releases (see [App updates](#app-updates)), and even then
  nothing is installed without your confirmation;
- distribution is via a **signed APK** published in the repository's
  releases — there is no Play Store version.

## Features

### Workouts

- Home screen with the **workout of the day**: pick the weekday and the
  routine (arrows cycle through active routines); routines can have
  fixed repeat days set when editing them. Quick areas (Stopwatch,
  1RM Load, History, Exercises), the latest metric and active routines.
- Starting a session shows a **stopwatch** with the elapsed time
  (`MM:SS`, or `HH:MM:SS` from 1 hour on), updated every second.
- Mid-workout, you can **add and remove exercises** from the session;
  on finish, the app asks whether to keep the original routine or
  update it with today's workout.
- The routine can also be started for a **previous day**: when you
  finish, you choose whether the workout counts for the **missed day**
  or for **today** in the history and the comparison metric.
- Log sets with **reps, load (kg), RPE and notes**, with **undo**
  right after logging and a **repeat last set** button to prefill the
  next field with the previous numbers.
- **Timed rest** pinned to the bottom of the screen while you scroll
  the exercise list. When rest ends the app vibrates and plays a short
  beep (respecting the device's silent and vibrate modes), and the
  screen stays on for the whole session.
- On finish, the app shows the session's **total time**; in history,
  the duration is recorded with start, end and precise duration.
- **Swiping sideways** on the home (Workouts) tab switches between
  **Workout**, **Water** and **Tasks**: log your water for the day
  (2,000 ml goal) and create daily tasks (e.g. take whey, creatine)
  with chosen weekdays — completing one pays a **small XP** into the
  ranking.

### Routines and exercise catalog

- Create reusable routines (“fichas”) with exercises in order.
- Built-in default catalog, organized by muscle group and equipment.
- Exercises without a photo show an **animated icon colored by muscle
  group**, so you can quickly tell which is which.
- You can add your own exercises and attach photos (gallery or
  camera). Photos are copied into the app's internal storage so they
  do not depend on the original gallery file.

### Progress, history and body metrics

- Full session history: start/end date and time, duration, exercises,
  sets and loads.
- **History CSV and per-exercise progress:** export finished workouts
  to CSV (date, routine, exercise, set, type, reps, load, RPE and
  notes) and follow, per exercise, max load, estimated 1RM (Epley) and
  a personal-record badge for the session.
- Body metrics: **weight, body-fat %, chest, waist, hips, left/right
  arm and left/right thigh**, plus notes, with a progress chart.
- **Body figure** with **male and female** versions, following the sex
  chosen in the profile: each measured part is highlighted and compared
  with the previous measurement (e.g. `32 cm ↑ +1.5`). A ring summarizes
  how many of the 7 parts have been measured.
- Training volume by period (day, week, month, year) and a personal
  ranking with a long curve (months of consistency); tapping the card
  opens the **rewards pass** with all 25 levels, medals and status.
  Earned medals also appear in the **profile medal showcase**, with
  unlockable frames, a shown title and a pinned favorite medal.
- **Friendly weekly streak:** counts weeks hitting the goal (with
  earned freezes — a hard week never wipes everything) and an
  **evolving companion** that grows with your consistency.
- **Personal challenges** of 7, 14 or 28 days (sessions, water,
  tasks or volume) with paid milestones at 25/50/75/100%, and a
  **weekly chest** when you hit the week's goal.
- **Your journey:** personal timeline (first workout, new levels,
  returns) and a shareable **monthly recap** on the Profile.
- Export metrics to **CSV** (file generated on the device).

### Profile and initial setup

On first launch (exactly once — updating the app never reopens it), an
animated onboarding asks, **optionally and skippably**:

1. name;
2. age;
3. sex (Male / Female / prefer not to say — defines the metrics figure);
4. profile photo;
5. banner;
6. app theme (Light, Dark or Device);
7. app color.

Everything can be changed later in **Settings → Profile**
(“Configurações → Perfil”: name, age and sex) and in the appearance
sections of the app. The name appears in the home greeting
(“Olá, \<nome\>”).

### Appearance and privacy in settings

- **Theme:** Light, Dark or follow the device (default: Light).
- **Version log:** in About, the animated history of every change
  since 0.1.0.
- **App color:** the chosen color recolors the whole theme; the
  default is graphite gray.
- **Device privacy:** option to block screenshots and option to
  require the device credential when opening the app.
- **Local reminders (0.1.29+):** in Settings → Reminders, get a
  reminder on routine days when you have not worked out yet and an
  overdue-backup notice. Everything is generated on the device, works
  offline, and the Android 13+ notification permission is requested
  only when you turn it on.

### Backup and restore

- **Manual:** a single `.gfk` file encrypted with a password you
  choose, containing routines, workouts, metrics, photos, profile and
  app color. The password is **not saved** in manual backups — without
  it, the file opens on no device.
- **Automatic (Drive):** pick a folder once (for example a Google
  Drive folder in the system picker) and the app writes backups by
  itself, daily, every 3 days or weekly. Files follow the
  `gymfiik-backup-YYYY-MM-DD.gfk` pattern, and the app keeps the
  **7 newest** — other files in the folder are never deleted. The
  automatic-backup password is kept **encrypted with an Android
  Keystore key** on this device, only to allow automatic writing; the
  file still opens on another device with that password.
- **Overdue-backup notice (0.1.29+):** optional local notification
  when you go 7 days without a new backup, enabled in
  Settings → Reminders (offline).

### App updates (0.1.8+)

- On open, the app checks whether a newer version exists in the
  latest GitHub release — by default **on every launch** (in Settings
  you can cap it to 1, 2, 4 or 8 times a day, or go back to every
  launch); you can also check manually in **Settings → Check now**
  (“Configurações → Verificar agora”).
- When a newer version exists, a **mini notice inside the app** (not a
  system notification) shows the available version and the release
  notes; tapping **Not now** (“Agora não”) dismisses that version.
- **Update** downloads the release APK showing progress, verifies
  package, version and signature against the installed app and opens
  the **Android installer** — which always asks for your confirmation.
- Checking can be **turned off** in Settings → Update checking
  (“Configurações → Verificação de atualizações”).

## Privacy and security

### Where data lives

| Data | Where it lives |
| --- | --- |
| Routines, sessions, sets, metrics, exercises | Local Room + SQLCipher database (encrypted) |
| Preferences (theme, color, profile, updates, reminders) | Private app DataStore |
| Automatic-backup password | Vault encrypted by an Android Keystore key (on this device) |
| Exercise/profile/banner photos | App-managed internal storage |
| Downloaded update APK | Temporary cache, removed on error/cancellation |

The database key is generated on the device and wrapped by a
non-exportable AES-256-GCM Android Keystore key. Android's own
automatic backup is **off on purpose** (`allowBackup=false`), because
that key does not travel with a system backup: restoring only the
database file would produce an unreadable database.

### What leaves the device — and when

| Situation | What happens |
| --- | --- |
| Using workouts, routines and metrics | Nothing leaves: everything stays on the device |
| Manual backup | Only the `.gfk` you save/share through the system picker |
| Automatic backup | The app writes to the chosen folder via SAF; the provider (e.g. Google Drive) syncs it |
| Checking/downloading an update | One HTTPS request to GitHub (GitHub sees IP, user-agent with the version, and time); no workout data is sent |
| Local reminders and backup notice | Nothing leaves: notifications are generated on the device itself |

### Permissions

| Permission | Why |
| --- | --- |
| `INTERNET` | Only to check and download release updates |
| `REQUEST_INSTALL_PACKAGES` | Open the Android installer when updating (installation always asks for confirmation) |
| `VIBRATE` | Vibrate when rest ends and on local reminders |
| `POST_NOTIFICATIONS` | Optional local notifications (Android 13+), requested only when enabling reminders |

No broad storage, contacts or location permissions are declared.
Photos and folders are chosen through system pickers; exercise photo
capture uses the external camera app. Allowed network traffic is
HTTPS only (no cleartext).

### Backup format (`.gfk`)

- `GFK1` header + version, 16-byte random salt and 12-byte IV.
- Key derived from the password with PBKDF2-HMAC-SHA256 (310,000
  iterations) and AES-256-GCM encryption; new passwords must be 8 to
  128 characters.
- Restore validates the complete file and only replaces current data
  **after your explicit confirmation** in a dialog.

For the full threat model and current controls, see
[SECURITY.md](SECURITY.md).


## Installation

### Downloading the APK

1. Open the **latest release** of the repository on GitHub and download
   the `GymFiik-<version>-release.apk` asset.
2. Open the downloaded file. On Android 8 or newer, the system may ask
   to **allow installation from this app** (per-app unknown sources) —
   that is the standard APK install screen.
3. Confirm the installation. On first launch, the initial setup
   appears (it can be skipped).

Requirements: Android 8.0 (API 26) or newer.

### Compatibility

- **Android:** from 8.0 (API 26) to the newest releases — the app is
  compiled against and targets API 37 (compileSdk 37.2).
- **Architectures (32-bit and 64-bit ARM):** the release APK ships
  native libraries (incl. SQLCipher) only for `armeabi-v7a` (ARM
  32-bit) and `arm64-v8a` (ARM 64-bit — current devices), making the
  APK about 4.2 MB smaller. `x86`/`x86_64` emulators use the debug and
  test builds, which keep all four ABIs.
- **16 KB pages:** native libraries are packaged uncompressed and
  aligned to 16 KB, as required by recent devices with 16 KB memory
  pages.

### First launch

Initial setup collects name, age, sex, photo, banner, theme and app
color — **all optional**. If you skip it, the app opens with the
defaults (light theme, graphite color, male figure in metrics) and
you adjust everything later in Settings → Profile and Appearance.

## Backup and restore

### Manual backup

1. **Settings → Backup and restore → Export** (“Configurações →
   Backup e restauração → Exportar”).
2. Set and confirm the backup password.
3. Save the `.gfk` file to the chosen location (it can be a Google
   Drive folder) or use **Share backup**.

Keep the password: it is not recoverable. Without it, the file does
not open.

### Restore

1. **Settings → Backup and restore → Import** (“Configurações →
   Backup e restauração → Importar”).
2. Open the `.gfk` file and type its password.
3. Confirm the replacement. **Warning:** restoring erases this
   device's current data and replaces it with the file's data — there
   is no undo.

### Automatic backup (Drive)

1. **Settings → Automatic backup (Drive)** (“Configurações → Backup
   automático (Drive)”).
2. Choose the folder (it can be a folder in your Google Drive), the
   frequency (daily, every 3 days or weekly) and set the password.
3. Turn on **Save automatically** — or use **Save now** to write one
   immediately.

The app keeps the 7 newest `gymfiik-backup-YYYY-MM-DD.gfk` files in
the folder. If the provider revokes access to the folder, the app
turns automatic backup off and records the reason on screen so you
can pick another folder. Not every system-picker provider accepts
document creation by the app — in those cases setup already fails
honestly, without writing a broken backup.

## App updates

- The app queries `GET /repos/fiik-br/GymFiik/releases/latest` on
  GitHub and compares the release tag with the installed version.
  Automatic frequency is configurable in Settings → Update checking
  (default: every launch; optional: 1, 2, 4 or 8 times a day).
- An update is offered only when the tag is newer (e.g. installed
  0.1.8 → release 0.1.9), and the button uses the `*-release.apk`
  asset.
- On download, package, version and signature are verified against
  the installed app before opening the installer; incomplete downloads
  are deleted.
- Nothing updates by itself: without your tap on **Update** — and
  without confirmation on the Android installer screen — nothing
  changes.
- To never be notified again, turn off **Settings → Update checking**.
  To check right away, use **Check now**.

### Publishing a release (maintainer)

Every GitHub release **must carry notes in both languages**: first in
Portuguese, then the same list in English after a `---`. The
installed app shows the notes exactly as written here. Body format:

```markdown
- Primeira novidade em português.
- Outra correção em português.

---

## English
- First change in English.
- Another fix in English.
```

Every release **must end** with the notice below (a Play Protect
false positive when installing APKs outside the Play Store):

> **Aviso — Google Play Protect:** se o Play Protect detectar este APK
> como nocivo, é um falso positivo. O app usa apenas a biblioteca
> padrão do Android (`HttpURLConnection`) para verificar e baixar a
> atualização da release no GitHub e, logo depois, abre a tela de
> atualização do sistema. A instalação **nunca** acontece sozinha:
> ela só atualiza com a sua permissão, na tela do instalador do
> Android.
>
> **Note — Google Play Protect:** if Play Protect flags this APK as
> harmful, it is a false positive. The app only uses Android's
> built-in `HttpURLConnection` to check for and download the update
> from the GitHub release, then opens the system installer screen.
> Installation **never** happens on its own: it only updates with
> your permission, on Android's installer screen.

Publish manually from the maintainer's machine (signed APK):

```bash
./gradlew :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk ~/Downloads/GymFiik-<version>-release.apk
gh release create v<VERSION> ~/Downloads/GymFiik-<VERSION>-release.apk \
  --title "GymFiik <VERSION>" --notes-file <notes-file>
```

## Building from source

### Prerequisites

- JDK used by the project wrapper and the Android SDK platform
  matching `compileSdk` (currently 37.2); point `ANDROID_HOME` to the
  SDK or create `local.properties` with `sdk.dir`.

### Commands

```bash
# Unit tests (JVM)
./gradlew :app:testDebugUnitTest

# Lint for the release variant (errors break the build)
./gradlew :app:lintRelease

# Release APK
./gradlew :app:assembleRelease

# Debug APK
./gradlew :app:assembleDebug

# Instrumented tests on device/emulator (releaseTest build type)
./gradlew :app:connectedReleaseTestAndroidTest
```

### Build types

| Type | Purpose |
| --- | --- |
| `debug` | Development; includes sample routines (`SEED_WORKOUT_TEMPLATES=true`) |
| `release` | Production; starts clean (catalog only, no sample routines), minified |
| `releaseTest` | Instrumentation with the release pipeline; includes sample routines, like debug |

One important detail: installing the release APK and then running
instrumentation (signed with the debug key) fails due to a signature
mismatch. In that case, uninstall the app before running
`connectedReleaseTestAndroidTest`.

### Main stack

- Kotlin + Jetpack Compose (Material 3), Navigation Compose
- Room 2.8 + SQLCipher 4.22.0, DataStore Preferences
- WorkManager 2.12 (automatic backup and local reminders), AndroidX Biometric (app lock)
- No networking library: the update check uses the platform's
  `HttpURLConnection`

## Project structure

```text
app/src/main/java/com/gymfiik/app/
├── data/          # database (Room/SQLCipher), backup, seed, updates (releases)
├── domain/        # models and pure rules (exercises, sessions, metrics, sex)
├── media/         # image storage (exercises, profile)
├── repository/    # repositories over DAOs/DataStore
├── release/       # release notes shown after updating
├── ui/
│   ├── components/  # reusable pieces (body figure, charts, buttons)
│   ├── navigation/  # routes and bottom bar (Workouts, Routines, Progress, Profile)
│   ├── onboarding/  # animated initial setup
│   ├── screens/     # screens by feature (session, routines, history, metrics…)
│   ├── theme/       # FORGE theme, app color, light/dark/device mode
│   └── update/      # new-version mini notice and download/install
└── MainActivity.kt  # gate composition: onboarding → notes → update → app
```

## Version history

| Version | Highlights |
| --- | --- |
| 0.1.1 – 0.1.3 | App foundation: routines, workouts, history, metrics, encrypted backup; visual evolution |
| 0.1.4 | “FORJA” redesign of the Workouts screen, icon bottom bar, theme derived from the app color (graphite default), Light/Dark/Device dark mode |
| 0.1.5 | Animated icon colored by muscle group for exercises without a photo |
| 0.1.6 | Automatic Drive backup (SAF + WorkManager, without touching the network) |
| 0.1.7 | Animated onboarding, profile with name/age/sex, male/female figure in metrics, workout stopwatch, compared metrics and CSV export |
| 0.1.8 | Update checking from releases: mini notice with notes, in-app download+installer, can be disabled in Settings |
| 0.1.9 | Compatibility: API 37, locked ABIs (32/64 bits, universal APK) and 16 KB-aligned native libs |
| 0.1.10 | Workout of the day by weekday and routine; edit exercises mid-workout and update the routine on finish; balanced light/dark themes and a visible settings button; rebalanced ranking with a rewards pass |
| 0.1.11 | One-time onboarding; swipeable Water/Tasks tabs in a session with daily tasks that pay XP; medal showcase on the profile |
| 0.1.12 | Water/Tasks tabs moved to the home Workouts tab; new-look profile medals; Play Protect notice on releases |
| 0.1.13 | Post-workout celebration summary (XP, personal records, next level) and a configurable weekly mission on the home screen |
| 0.1.14 | Collection and identity: unlockable frames, titles, pinned medal and special pass colors; personal timeline and monthly recap; animated version log in About |
| 0.1.15 | Personal challenges with paid milestones; weekly streak with freezes; evolving companion and weekly chest; monthly recap as a PNG card |
| 0.1.16 | Fix: readable monthly recap PNG card (accent, tier medal, bars and footer) |
| 0.1.17 | App language: Portuguese, English, Spanish, French, German, Italian and Japanese, with system detection and English fallback |
| 0.1.18 | Lighter profile (condensed medal showcase); water with custom amounts, animation and week/month/year chart; tasks with completion animation, XP roulette and 5/day cap; latest metric follows the selected day routine |
| 0.1.19 | Companion with life (pet follows the workout with hops, mood and growth); language change now asks for a restart; fixed the initial-setup final button; logs follow the active language |
| 0.1.20 | Fixes: the language change now really applies after the restart; the initial-setup final button and "Skip" leave the screen immediately |
| 0.1.21 | Exercise catalog names localized (171 exercises, groups and equipment); search matches the translated name; custom entries keep the typed text |
| 0.1.22 | Update check on every app launch (default); Settings can cap it to 1, 2, 4 or 8 times a day |
| 0.1.23 | Fix: no more crash when opening the workout screen with the companion pet; choose whether the workout counts for the missed day or for today |
| 0.1.24 | Fixes for issues from older versions |
| 0.1.25 | Pick your training days of the week (streak survives rest days); XP evolves the Companion; reworked challenge/profile UI; Dia/Week/Month/Year periods fixed |
| 0.1.26 | Set types (Warm-up, Working, Back-off, Failure); option to count warm-up sets toward ranking; draggable session pet with saved position and speech bubble |
| 0.1.27 | Session pet with more reactions (set type, first set, milestones, rest and tap) and longer-lasting speech bubble |
| 0.1.28 | Remaining notices and labels localized in all 7 languages; CSV metrics export with success, error and empty-state feedback; typo fixes and single rest-done notice |
| 0.1.29 | History CSV; per-exercise progress with max load, estimated 1RM and personal record; local workout reminders and overdue-backup notice; rest vibration/sound and screen stays on; release APK ARM-only; CI, lint and dependencies up to date |

## Known limitations

- **Android only.** There are no iOS, web or desktop versions.
- **Manual APK installation.** There is no Play Store publishing; an
  update depends on a release being published on GitHub.
- **No own real-time sync.** Portability is via a `.gfk` file (manual
  or automatic through an SAF/Drive folder).
- **Total loss without backup.** Uninstalling the app (or clearing its
  data) without a `.gfk` erases workouts and metrics; a forgotten
  manual-backup password makes the file unreadable — there is no
  recovery.
- **SAF providers vary.** Some pickers/folders do not accept document
  creation by the app; automatic backup records the failure on screen
  instead of pretending success.
- **Scheduling can be delayed.** WorkManager follows the device's
  battery optimizations; “daily” means a daily window, not an exact
  time.

## Frequently asked questions

**Does GymFiik need an account or internet to work out?**
No. There is no account and normal use (routines, sessions, metrics)
is 100% local. The internet only comes in for checking/downloading
updates — and it can be turned off in Settings.

**Is my workout data sent to any server?**
No. Workouts, measurements, photos and preferences stay on the
device. The only communications are: the update check/download on
GitHub and, if you enable it, writing the backup file to the folder
you chose (its sync belongs to the provider, e.g. Google Drive).

**I forgot the backup password. Can I recover it?**
No. In manual backups the password is never saved — without it, the
file does not open, by design. For automatic backup, the password
stays encrypted in this device's vault; if you remove it in Settings,
the app turns automatic backup off and asks for a new password to
reactivate.

**Can I change name, age or sex later?**
Yes: **Settings → Profile → Name, age and sex**. Sex changes the
figure shown in Progress → Body metrics.

**How do I change the color or go back to the light theme?**
**Settings → Appearance:** theme (Light/Dark/Device) and app color.
The default is the light theme with graphite color.

**Does updating through the app install by itself?**
No. The app downloads and verifies the APK, but the Android installer
performs the installation, always with your confirmation on its
screen.

## Contributing

Issues and suggestions are welcome in the GitHub repository. Before
opening a PR, run at least:

```bash
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

Prefer small, focused commits (one change per commit), following the
`<type>: <description>` pattern (`feat`, `fix`, `chore`, `docs`,
`test`).

## License

This project is licensed under the **GNU General Public License v3.0
(GPLv3)** — see the [LICENSE](LICENSE) file. Third-party vendored
materials (icons, fonts) follow their own licenses, documented in
`app/src/main/assets/licenses/` and `app/src/main/assets/fonts/` when
applicable.

---

GymFiik — your workouts, on your device.
