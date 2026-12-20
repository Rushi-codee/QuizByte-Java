package com.example.quizbyte.data.question;

import android.content.Context;

import com.example.quizbyte.R;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SubjectCatalog {

    private static final List<Subject> SUBJECTS = Collections.unmodifiableList(Arrays.asList(
            new Subject("c", "C", "Pointers, memory, and systems basics", R.drawable.ic_subject_quiz),
            new Subject("cpp", "C++", "OOP, STL, and modern C++", R.drawable.ic_subject_quiz),
            new Subject("java", "Java", "JVM, collections, and concurrency", R.drawable.ic_subject_quiz),
            new Subject("python", "Python", "Data structures and Pythonic idioms", R.drawable.ic_subject_quiz),
            new Subject("html_css", "HTML/CSS", "Semantic markup and layout styling", R.drawable.ic_subject_quiz),
            new Subject("javascript", "JavaScript", "DOM, closures, and async JS", R.drawable.ic_subject_quiz),
            new Subject("php", "PHP", "Server-side scripting and arrays", R.drawable.ic_subject_quiz),
            new Subject("kotlin", "Kotlin", "Null safety, coroutines, and classes", R.drawable.ic_subject_quiz),
            new Subject("swift", "Swift", "Optionals, structs, and protocols", R.drawable.ic_subject_quiz),
            new Subject("sql", "SQL", "Queries, joins, and aggregations", R.drawable.ic_subject_quiz),
            new Subject("go", "Go", "Goroutines, channels, and slices", R.drawable.ic_subject_quiz),
            new Subject("rust", "Rust", "Ownership, borrowing, and lifetimes", R.drawable.ic_subject_quiz),
            new Subject("csharp", "C#", ".NET types, LINQ, and async/await", R.drawable.ic_subject_quiz)
    ));

    private SubjectCatalog() {
    }

    public static List<Subject> getAll() {
        return SUBJECTS;
    }

    public static boolean hasQuestions(Context context, String subjectId) {
        if (context == null || subjectId == null || subjectId.isEmpty()) {
            return false;
        }
        try {
            String[] files = context.getAssets().list(BundledQuestionSource.QUESTIONS_DIR);
            if (files == null || files.length == 0) {
                return false;
            }
            Set<String> available = new HashSet<>(Arrays.asList(files));
            for (Difficulty difficulty : Difficulty.values()) {
                String expectedName = subjectId + "_" + difficulty.getFileSuffix() + ".json";
                if (!available.contains(expectedName)) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
