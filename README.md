# QuizByte

![Java](https://img.shields.io/badge/Java-17-064E3B?style=flat-square)
![Android](https://img.shields.io/badge/Android-Min%20SDK%2024-064E3B?style=flat-square)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%26%20Firestore-064E3B?style=flat-square)

**Assess Your Programming Potential**

QuizByte is a native Android quiz app written in Java for students and programmers. It offers timed programming quizzes in 13 subjects, tracks progress with scores, streaks and badges, and issues PDF certificates. Accounts, profiles, results and questions are stored in Firebase.

## Features

- **13 subjects:** C, C++, Java, Python, HTML/CSS, JavaScript, PHP, Kotlin, Swift, SQL, Go, Rust, C#
- **3 difficulty tracks with per-question timers:** Easy 15 s, Medium 10 s, Hard 5 s
- **Instant feedback:** correct/wrong indication and a one-line explanation after every question
- **No repeat questions:** unseen questions are picked first
- **Progress:** history, average accuracy, best score, day streaks and levels
- **6 achievement badges**
- **PDF certificates** for scores of 60% or higher, shareable from the app
- **Firebase login:** register, login, forgot password, change password, delete account
- **Profile:** photo, college, branch, year, country, bio, interests, GitHub and LinkedIn links
- **Light and dark theme**, search, navigation drawer and bottom navigation

## Screenshots

| Home | Track Selection | Quiz |
| :---: | :---: | :---: |
| <img src="docs\screenshots\home.jpeg" width="220"> | <img src="docs/screenshots/track_selection.jpeg" width="220"> | <img src="docs/screenshots/quiz.jpeg" width="220"> |

| Result | Certificate | Profile |
| :---: | :---: | :---: |
| <img src="docs/screenshots/result.jpeg" width="220"> | <img src="docs/screenshots/certificate.jpeg" width="220"> | <img src="docs/screenshots/profile1.jpeg" width="220"> |

| Profile (stats) |
| :---: |
| <img src="docs/screenshots/profile2.jpeg" width="220"> |

## Tech Stack

| Area | Technology |
| :--- | :--- |
| Language | Java 17 |
| UI | XML, ViewBinding, Material Components |
| Architecture | MVVM (ViewModel, LiveData) |
| Backend | Firebase Authentication, Cloud Firestore |
| Local storage | SharedPreferences, Firestore offline cache |
| PDF | `PdfDocument`, `PdfRenderer`, `FileProvider` |
| Testing | JUnit 4 |

## How It Works

- **Questions:** the app loads each question pool from Firestore, then falls back to Firestore's cache, then to bundled JSON files, so a quiz always starts.
- **Data:** each user's profile, scores, certificates and badges live under `users/{uid}`. Security rules let a user access only their own data.
- **Timer:** the countdown lives in the ViewModel, so rotating the screen never restarts it.
- **Validation:** malformed questions are dropped, so one bad entry never crashes a quiz.
- **Passwords:** handled by Firebase Authentication and never stored by the app.

## Getting Started

**Requirements:** Android Studio, JDK 17, a Firebase project.

1. Clone the repo:
   ```powershell
   git clone https://github.com/Rushi-codee/QuizByte-Java.git
   ```
2. In the Firebase console, create a project and add an Android app with package name `com.example.quizbyte`.
3. Download `google-services.json` and place it in `app/` (it is git-ignored, so you need your own).
4. Enable **Email/Password** sign-in and create a **Cloud Firestore** database.
5. Publish the rules from `docs/firestore.rules`.
6. *(Optional)* Upload the questions to Firestore with the script in `tools/`.
7. Build and run:
   ```powershell
   .\gradlew assembleDebug
   ```

## Tests

```powershell
.\gradlew testDebugUnitTest
```

## Security

Secrets (`google-services.json`, `local.properties`, service account keys) are never committed. Deleting an account removes the user's Firestore data and Firebase login.

## Author

[Rushi-codee](https://github.com/Rushi-codee)
