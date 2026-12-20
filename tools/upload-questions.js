#!/usr/bin/env node
"use strict";

const fs = require("fs");
const path = require("path");
const admin = require("firebase-admin");

const DEFAULT_DIR = "E:\\QuizByteJava\\app\\src\\main\\assets\\questions";
const COLLECTION = "questionBank";
const MIN_USABLE_POOL_SIZE = 5;

function parseArgs(argv) {
  const args = { dir: DEFAULT_DIR, key: process.env.GOOGLE_APPLICATION_CREDENTIALS || "" };
  for (let i = 2; i < argv.length; i++) {
    if (argv[i] === "--dir" && argv[i + 1]) {
      args.dir = argv[++i];
    } else if (argv[i] === "--key" && argv[i + 1]) {
      args.key = argv[++i];
    }
  }
  return args;
}

function validateQuestion(raw, index, seenIds) {
  const errors = [];
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) {
    return [`Question[${index}]: must be an object`];
  }

  const { id, text, options, correctIndex, explanation } = raw;

  if (typeof id !== "string" || id.trim().length === 0) {
    errors.push(`Question[${index}]: missing or empty string 'id'`);
  } else if (seenIds.has(id.trim())) {
    errors.push(`Question[${index}]: duplicate id '${id.trim()}'`);
  } else {
    seenIds.add(id.trim());
  }

  if (typeof text !== "string" || text.trim().length === 0) {
    errors.push(`Question[${index}] (${id || "?"}): missing or empty string 'text'`);
  }

  if (typeof explanation !== "string" || explanation.trim().length === 0) {
    errors.push(`Question[${index}] (${id || "?"}): missing or empty string 'explanation'`);
  }

  if (!Array.isArray(options) || options.length !== 4) {
    errors.push(`Question[${index}] (${id || "?"}): 'options' must be an array of 4 strings`);
  } else {
    const distinct = new Set();
    for (let j = 0; j < 4; j++) {
      if (typeof options[j] !== "string" || options[j].trim().length === 0) {
        errors.push(`Question[${index}] (${id || "?"}): option[${j}] must be a non-empty string`);
      } else {
        const trimmed = options[j].trim();
        if (distinct.has(trimmed)) {
          errors.push(`Question[${index}] (${id || "?"}): duplicate option '${trimmed}'`);
        }
        distinct.add(trimmed);
      }
    }
  }

  if (
    typeof correctIndex !== "number" ||
    !Number.isInteger(correctIndex) ||
    correctIndex < 0 ||
    correctIndex > 3
  ) {
    errors.push(
      `Question[${index}] (${id || "?"}): 'correctIndex' must be an integer between 0 and 3`
    );
  }

  return errors;
}

function validateFile(filePath) {
  const fileName = path.basename(filePath);
  const docId = fileName.replace(/\.json$/i, "");
  const errors = [];
  let parsed;

  try {
    parsed = JSON.parse(fs.readFileSync(filePath, "utf8"));
  } catch (err) {
    return { docId, fileName, questions: [], errors: [`Invalid JSON: ${err.message}`] };
  }

  if (!parsed || !Array.isArray(parsed.questions)) {
    return { docId, fileName, questions: [], errors: ["Missing 'questions' array"] };
  }

  const seenIds = new Set();
  const normalizedQuestions = [];

  for (let i = 0; i < parsed.questions.length; i++) {
    const q = parsed.questions[i];
    const qErrors = validateQuestion(q, i, seenIds);
    if (qErrors.length > 0) {
      errors.push(...qErrors);
    } else {
      normalizedQuestions.push({
        id: q.id.trim(),
        text: q.text.trim(),
        options: q.options.map((o) => o.trim()),
        correctIndex: q.correctIndex,
        explanation: q.explanation.trim(),
      });
    }
  }

  if (normalizedQuestions.length < MIN_USABLE_POOL_SIZE) {
    errors.push(
      `Pool has only ${normalizedQuestions.length} valid questions (minimum ${MIN_USABLE_POOL_SIZE})`
    );
  }

  return { docId, fileName, questions: normalizedQuestions, errors };
}

async function main() {
  const { dir, key } = parseArgs(process.argv);

  if (!fs.existsSync(dir)) {
    console.error(`Directory not found: ${dir}`);
    process.exit(1);
  }

  const files = fs
    .readdirSync(dir)
    .filter((f) => f.toLowerCase().endsWith(".json"))
    .sort()
    .map((f) => path.join(dir, f));

  if (files.length === 0) {
    console.error(`No JSON files found in: ${dir}`);
    process.exit(1);
  }

  // Validate all files BEFORE initializing Firebase or uploading anything.
  const validatedPools = [];
  let hasAnyError = false;

  for (const filePath of files) {
    const result = validateFile(filePath);
    if (result.errors.length > 0) {
      hasAnyError = true;
      console.error(`\n[INVALID] ${result.fileName}:`);
      for (const err of result.errors) {
        console.error(`  - ${err}`);
      }
    } else {
      validatedPools.push(result);
    }
  }

  if (hasAnyError) {
    console.error("\nValidation failed. Nothing was uploaded to Firestore.");
    process.exit(1);
  }

  if (!key || !fs.existsSync(key)) {
    console.error(
      "Service account key not found. Pass --key <path> or set GOOGLE_APPLICATION_CREDENTIALS."
    );
    process.exit(1);
  }

  const serviceAccount = JSON.parse(fs.readFileSync(key, "utf8"));
  admin.initializeApp({
    credential: admin.credential.cert(serviceAccount),
  });

  const db = admin.firestore();
  let totalQuestions = 0;

  for (const pool of validatedPools) {
    const docRef = db.collection(COLLECTION).doc(pool.docId);
    const existing = await docRef.get();
    const prevVersion =
      existing.exists && typeof existing.data().version === "number"
        ? existing.data().version
        : 0;
    const nextVersion = prevVersion + 1;

    await docRef.set({
      questions: pool.questions,
      version: nextVersion,
      updatedAt: Date.now(),
    });

    totalQuestions += pool.questions.length;
    console.log(
      `Uploaded ${COLLECTION}/${pool.docId}: ${pool.questions.length} questions (version ${nextVersion})`
    );
  }

  console.log(
    `\nDone. Uploaded ${validatedPools.length} files (${totalQuestions} total questions).`
  );
}

main().catch((err) => {
  console.error("Upload failed:", err.message);
  process.exit(1);
});
