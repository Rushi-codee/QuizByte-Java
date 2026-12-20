# QuizByte

QuizByte is a native Android programming assessment app written in **Java** with XML layouts, ViewBinding, Material Components, MVVM architecture, Room persistence, and an offline bundled question bank.

## Features

- **13 Programming Subjects**: C, C++, Java, Python, HTML/CSS, JavaScript, PHP, Kotlin, Swift, SQL, Go, Rust, and C#.
- **Three Difficulty Tracks with Per-Question Timers**:
  - **Easy**: 15 seconds per question
  - **Medium**: 10 seconds per question
  - **Hard**: 5 seconds per question
- **Bundled Offline Question Bank**: 50 curated questions per subject and difficulty stored as JSON in `app/src/main/assets/questions/`, with non-repeating unseen-first selection via `SeenQuestionStore`.
- **Local Accounts & Security**: Registration and login backed by Room with per-user random salts and PBKDF2-HMAC-SHA1 password hashing, plus password change and full account deletion.
- **Profile, Stats & Streaks**:
  - Academic profile (college, branch, year of study, country, phone, bio, interests, GitHub/LinkedIn links) and downscaled JPEG profile photo stored in app-private storage.
  - Derived stats (`ProfileStatsCalculator`): level progression, calendar-day streaks, strongest subject, average accuracy, and recent activity.
- **Badges & PDF Certificates**:
  - 6 achievement badges (`FIRST_QUIZ`, `FIVE_QUIZZES`, `PERFECT_SCORE`, `HIGH_SCORER`, `SUBJECT_EXPLORER`, `STREAK_3`).
  - Automatic A4 landscape PDF certificates generated with `android.graphics.pdf.PdfDocument` for scores of 60% or higher, previewed with `PdfRenderer` and shared via `FileProvider`.
- **Premium Material 3 UI**: Emerald Ink & Champagne palette, Light and Dark theme support, navigation drawer, 4-tab bottom navigation, portrait & landscape support, and circular countdown/score rings.

## Tech Stack

- **Language**: Java 17 (no Kotlin)
- **Build System**: Gradle (Groovy DSL only)
- **UI**: XML layouts, ViewBinding, Material Components (`Theme.Material3.DayNight.NoActionBar`), `DrawerLayout`, `BottomNavigationView`, `NestedScrollView`, `ConstraintLayout`
- **Architecture**: MVVM (`ViewModel`, `LiveData`), single-activity main shell with Fragments (`ui.main`) and focused full-screen Activities
- **Persistence**: Room (`AppDatabase` v2 with `Migration(1, 2)`), `SharedPreferences` (`SessionManager`, `SeenQuestionStore`, `ThemePreference`)
- **PDF & Sharing**: `android.graphics.pdf.PdfDocument`, `PdfRenderer`, `androidx.core.content.FileProvider`

## Package Structure

```text
com.example.quizbyte
├── QuizByteApp.java
├── data
│   ├── AppDatabase.java
│   ├── dao            (BadgeDao, CertificateDao, ScoreDao, UserDao)
│   ├── entity         (Badge, Certificate, Score, User)
│   ├── question       (BundledQuestionSource, Difficulty, Question, QuestionRepository, QuestionSource, SeenQuestionStore, Subject, SubjectCatalog)
│   └── repository     (AuthRepository, BadgeRepository, CertificateRepository, ProfileRepository, ScoreRepository)
├── ui
│   ├── MainActivity.java, SplashActivity.java, LoginActivity.java, RegisterActivity.java
│   ├── SelectTrackActivity.java, QuizActivity.java, QuizResultActivity.java
│   ├── CertificateDetailActivity.java, EditProfileActivity.java, ChangePasswordActivity.java
│   ├── auth           (AuthViewModel, Event)
│   ├── certificates   (CertificateAdapter)
│   ├── history        (HistoryAdapter)
│   ├── home           (SubjectAdapter)
│   ├── main           (HomeFragment, HistoryFragment, CertificatesFragment, ProfileFragment, StatsFragment, SettingsFragment)
│   └── quiz           (QuizViewModel, QuizResultViewModel, TimerState)
└── util               (AvatarHelper, BadgeRules, BadgeUiHelper, CertificatePdfGenerator, CertificateRules, CertificateShareHelper, MotionHelper, PasswordHasher, ProfilePhotoHelper, ProfileStatsCalculator, SessionManager, SubjectSearchHelper, ThemePreference, Validator)
```

## Build & Run

1. Open `E:\QuizByteJava` in **Android Studio** with **JDK 17** configured.
2. Ensure Android SDK is installed (with `local.properties` pointing to `sdk.dir`).
3. Build the debug APK from PowerShell:
   ```powershell
   .\gradlew assembleDebug
   ```
4. Run on an Android emulator or physical device (minSdk 24) from Android Studio.

## Running Tests

- **Unit tests (JVM)**:
  ```powershell
  .\gradlew :app:testDebugUnitTest --rerun
  ```
- **Instrumented tests (Android device/emulator)** — note that running connected tests uninstalls/reinstalls the app and clears local test accounts:
  ```powershell
  .\gradlew connectedDebugAndroidTest
  ```

## Data & Privacy

All user accounts, quiz scores, badges, profile photos, and generated PDF certificates are stored **locally on the device** inside Room (`quizbyte.db`), `SharedPreferences`, and app-private internal storage (`getFilesDir()`). The app has no `INTERNET` permission and makes no network requests.

## Screenshots

_Add screenshots here (Home, Track Selection, Quiz, Result, Profile, Certificates, Dark Mode)._
