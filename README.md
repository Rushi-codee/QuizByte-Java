# QuizByte

![Java](https://img.shields.io/badge/Java-17-064E3B?style=flat-square)
![Android](https://img.shields.io/badge/Android-Min%20SDK%2024%20%7C%20Target%2036-064E3B?style=flat-square)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%26%20Firestore-064E3B?style=flat-square)

**Assess Your Programming Potential**

QuizByte is a native Android quiz application written in Java for students and programmers. It pairs timed programming assessments across 13 languages and core CS topics with local Room caching, Firebase Authentication, Cloud Firestore sync, achievement badges, and exportable PDF certificates.

---

## Features

### Learning
- **13 Programming Subjects**: C, C++, Java, Python, HTML/CSS, JavaScript, PHP, Kotlin, Swift, SQL, Go, Rust, and C#.
- **Difficulty Tracks & Per-Question Timers**:
  - **Easy Track**: 15 seconds per question (syntax foundations and definitions)
  - **Medium Track**: 10 seconds per question (reading code and applying concepts)
  - **Hard Track**: 5 seconds per question (edge cases, internals, and tricky output)
- **Instant Explanations**: Immediate visual feedback (correct/wrong indicators, haptics, and a one-sentence explanation after each question).
- **Non-Repeating Question Selection**: Tracks seen question IDs per user, subject, and difficulty via `SeenQuestionStore`, prioritizing unseen questions first.

### Progress
- **Scores & Assessment History**: Detailed history list with subject, difficulty track, fraction score, band-colored percentage chip, and timestamp.
- **Profile Stats, Streaks & Levels**: Derived stats (`ProfileStatsCalculator`) including total quizzes, average accuracy, best score, strongest subject (minimum 2 quizzes), consecutive calendar-day streaks, and XP-style level progression (`Beginner` through `Master`).
- **Achievement Badges**: 6 unlockable badges (`FIRST_QUIZ`, `FIVE_QUIZZES`, `PERFECT_SCORE`, `HIGH_SCORER`, `SUBJECT_EXPLORER`, `STREAK_3`).
- **PDF Certificates**: Automatic A4 landscape PDF certificates generated locally with `PdfDocument` for scores of 60% or higher, previewed with `PdfRenderer` and shared via `FileProvider`.

### Account
- **Firebase Authentication**: Email and password registration, login, auto-login check, and sign-out.
- **Password Management**: Neutral "Forgot password?" reset email flow and authenticated password change.
- **Profile & Avatar**: Academic profile (college, branch, year of study, country, phone, bio, interests, GitHub and LinkedIn links) plus a local JPEG profile photo downscaled to 512 px.
- **Account Deletion**: Re-authenticates and deletes Firestore subcollections (`scores`, `certificates`, `badges`), the Firestore profile document, the Firebase Auth user, and all local Room data and files.

### Experience
- **Main Shell**: Navigation drawer and 4-tab bottom navigation (`Home`, `History`, `Certificates`, `Profile`) plus `Stats` and `Settings`.
- **Subject Search & Track Selection**: Live subject filtering on Home with per-subject best score indicators, and a dedicated track selection screen showing best scores per difficulty.
- **Light & Dark Theme**: System, Light, and Dark mode switching in Settings backed by `ThemePreference`.
- **Orientation Support**: Scrollable layouts, landscape grid column adaptation, and ViewModel-held quiz/timer state across configuration changes.

---

## Screenshots

_Screenshots are to be added under `docs/screenshots/`._

| Screen | Preview |
| :--- | :--- |
| Home | `docs/screenshots/home.png` |
| Track Selection | `docs/screenshots/track_selection.png` |
| Quiz | `docs/screenshots/quiz.png` |
| Result | `docs/screenshots/result.png` |
| Profile | `docs/screenshots/profile.png` |
| Certificate | `docs/screenshots/certificate.png` |

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language | Java 17 |
| UI | XML layouts, ViewBinding, Material Components (`Material 3`) |
| Architecture | MVVM (`ViewModel`, `LiveData`), single-activity shell with Fragments + focused Activities |
| Backend | Firebase Authentication, Cloud Firestore |
| Local Storage | Room (`AppDatabase` v2 with `Migration(1, 2)`), `SharedPreferences`, app-private files |
| PDF Generation | `android.graphics.pdf.PdfDocument`, `PdfRenderer`, `FileProvider` |
| Testing | JUnit 4, `androidx.arch.core:core-testing`, `org.json` |

---

## Architecture

QuizByte follows an offline-first MVVM architecture where Room acts as the local source of truth for UI observation (`LiveData`), and Cloud Firestore synchronizes profile and activity data in the background:

```text
Activities & Fragments (ViewBinding)
        │
        ▼
ViewModels (LiveData, Quiz/Timer State)
        │
        ▼
Repositories (AuthRepository, ProfileRepository, ScoreRepository,
              CertificateRepository, BadgeRepository, QuestionRepository)
        │
        ├──► Room Local Cache (User, Score, Certificate, Badge) + Assets JSON
        └──► Cloud Interfaces (AuthService, ProfileCloudSource,
                               ActivityCloudSource, QuestionCloudSource)
                     │
                     ▼
             Firebase Auth & Cloud Firestore
```

### Question Loading (`QuestionSource`)
`QuestionRepository` defaults to `CloudFirstQuestionSource`, which loads question pools in order:
1. **In-memory session cache** (2-minute TTL per subject and difficulty).
2. **Firestore `Source.SERVER`** (8-second timeout), validated through `QuestionPoolValidator`.
3. **Firestore `Source.CACHE`** if the server fails, times out, or returns fewer than 5 valid questions.
4. **Bundled JSON fallback** (`BundledQuestionSource` reading `app/src/main/assets/questions/`).

### Package Structure

```text
app/src/main/java/com/example/quizbyte/
├── QuizByteApp.java
├── data/
│   ├── AppDatabase.java
│   ├── dao/             (BadgeDao, CertificateDao, ScoreDao, UserDao)
│   ├── entity/          (Badge, Certificate, Score, User)
│   ├── question/        (BundledQuestionSource, CloudFirstQuestionSource, Difficulty,
│   │                     FirestoreQuestionSource, Question, QuestionCloudSource,
│   │                     QuestionPoolValidator, QuestionRepository, QuestionSource,
│   │                     SeenQuestionSelector, SeenQuestionStore, Subject, SubjectCatalog)
│   └── repository/      (ActivityCloudSource, ActivitySyncManager, AuthRepository,
│                         AuthService, BadgeRepository, CertificateRepository,
│                         FirebaseAuthService, FirestoreActivitySource,
│                         FirestoreProfileSource, ProfileCloudSource,
│                         ProfileRepository, ScoreRepository)
├── ui/
│   ├── auth/            (AuthViewModel, Event)
│   ├── certificates/    (CertificateAdapter)
│   ├── history/         (HistoryAdapter)
│   ├── home/            (SubjectAdapter)
│   ├── main/            (HomeFragment, HistoryFragment, CertificatesFragment,
│   │                     ProfileFragment, StatsFragment, SettingsFragment)
│   ├── quiz/            (QuizResultViewModel, QuizViewModel, TimerState)
│   └── *Activity.java   (Splash, Login, Register, Main, SelectTrack, Quiz, QuizResult,
│                         CertificateDetail, EditProfile, ChangePassword)
└── util/                (ActivityMerger, AvatarHelper, BadgeRules, BadgeUiHelper,
                          CertificatePdfGenerator, CertificateRules, CertificateShareHelper,
                          FirebaseAuthErrorMapper, FirestoreActivityMapper,
                          FirestoreProfileMapper, MotionHelper, ProfilePhotoHelper,
                          ProfileStatsCalculator, SessionManager, SubjectSearchHelper,
                          ThemePreference, Validator)
```

---

## Data Model (Cloud Firestore)

Security rules enforce that each authenticated user can read and write only their own documents under `users/{uid}`, and `questionBank` is read-only for signed-in users.

| Collection / Path | Document ID | Fields |
| :--- | :--- | :--- |
| `users/{uid}` | Firebase Auth `uid` | `name`, `email`, `college`, `branch`, `yearOfStudy`, `country`, `phone`, `interests`, `bio`, `githubUrl`, `linkedinUrl` (strings, `""` when empty), `createdAt`, `updatedAt` (numbers) |
| `users/{uid}/scores/{scoreId}` | `s<takenAt>_<8-hex-hash>` | `subject`, `difficulty` (`"EASY"`, `"MEDIUM"`, `"HARD"`, or `""`), `correctAnswers`, `totalQuestions`, `percentage`, `takenAt` |
| `users/{uid}/certificates/{certId}` | `c<issuedAt>_<8-hex-hash>` | `subject`, `percentage`, `issuedAt` |
| `users/{uid}/badges/{badgeType}` | `<badgeType>` | `badgeType`, `earnedAt` |
| `questionBank/{poolId}` | `<subjectId>_<difficulty>` | `questions` (array of `{ id, text, options[4], correctIndex, explanation }`), `version`, `updatedAt` |

---

## Key Design Decisions

- **Rotation-Safe Timer**: Per-question countdown state (`TimerState`) stores an elapsed-realtime deadline inside `QuizViewModel` so screen rotation never resets the timer or restarts a quiz.
- **Deterministic Document IDs**: Score, certificate, and badge IDs are derived deterministically from timestamps/content, preventing duplicate cloud documents across retries or multi-device syncs.
- **Defensive Question Validation**: `QuestionPoolValidator` drops any malformed question rather than failing the whole pool, ensuring one bad entry never crashes a quiz.
- **Bundled Offline Fallback**: All 39 question files stay bundled in `assets/questions/` so quizzes always start even offline or before Firestore is populated.
- **Firebase-Only Passwords**: Passwords are managed exclusively by Firebase Authentication and are never stored in Room or Firestore.
- **Curated Question Bank vs. Live AI**: Questions are served from a curated cloud/bundled bank rather than generated live via an external AI API to avoid rate-limit failures, latency spikes, and unpredictable output formatting.

---

## Getting Started

### Prerequisites
- Android Studio (with Android SDK 36)
- JDK 17
- A Firebase project

### Setup Steps
1. Clone the repository:
   ```powershell
   git clone https://github.com/Rushi-codee/QuizByte-Java.git
   cd QuizByte-Java
   ```
2. In the Firebase Console, create a project and register an Android app with package name `com.example.quizbyte`.
3. Download `google-services.json` and place it at `app/google-services.json` (this file is git-ignored; every contributor must supply their own).
4. Enable **Email/Password** sign-in under **Authentication → Sign-in method**.
5. Create a **Cloud Firestore** database and publish the rules from `docs/firestore.rules`.
6. *(Optional)* Upload the bundled question bank to Firestore using the admin script in `tools/`:
   ```powershell
   cd tools
   npm install
   node upload-questions.js --key "C:\path\to\serviceAccountKey.json"
   ```
7. Build the debug APK from the repo root:
   ```powershell
   .\gradlew assembleDebug
   ```
8. Run the app on a physical device or emulator (`minSdk 24`) from Android Studio.

---

## Running Tests

Run all JVM unit tests (17 test classes):
```powershell
.\gradlew testDebugUnitTest
```

*(Note: 5 instrumented test classes exist under `app/src/androidTest/`, including Room migration and repository tests, and are not part of the default CI/local unit test flow because connected tests uninstall/reinstall the app.)*

---

## Security & Privacy

- User profile, scores, certificates, and badges are scoped strictly under `users/{uid}` and protected by Firestore Security Rules.
- **Delete Account** re-authenticates the user, deletes all Firestore subcollections and the profile document, deletes the Firebase Auth account, and removes local Room records, profile photo, and PDF files.
- Secrets (`app/google-services.json`, `local.properties`, and Firebase service account keys) are excluded via `.gitignore` and never committed.

---

## Roadmap

- [ ] Global / subject leaderboards *(planned)*
- [ ] Google Sign-In provider *(planned)*
- [ ] Automated CI workflow for unit tests and APK builds *(planned)*
- [ ] Google Play Store release preparation *(planned)*

---

## Author

- **GitHub**: [https://github.com/Rushi-codee](https://github.com/Rushi-codee)
- **LinkedIn**: _Add your LinkedIn profile URL here_
