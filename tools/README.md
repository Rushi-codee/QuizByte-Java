# QuizByte Question Bank Uploader

Admin Node.js CLI to validate and upload bundled question JSON files into Cloud Firestore (`questionBank/<subject>_<difficulty>`).

## Security Note

**NEVER** commit, copy, or print your Firebase service account key JSON file inside any Git repository (`E:\QuizByteJava` or elsewhere). Keep the key file in a private folder outside version control.

## Setup

```powershell
cd E:\QuizByteTools
npm install
```

## Usage

Pass the service account key with `--key` (or set `GOOGLE_APPLICATION_CREDENTIALS`):

```powershell
node upload-questions.js --key "C:\path\to\serviceAccountKey.json"
```

Optional `--dir` argument (defaults to `E:\QuizByteJava\app\src\main\assets\questions`):

```powershell
node upload-questions.js --key "C:\path\to\serviceAccountKey.json" --dir "E:\QuizByteJava\app\src\main\assets\questions"
```
