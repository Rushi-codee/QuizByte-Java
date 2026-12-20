package com.example.quizbyte.data.question;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class QuestionBankValidationTest {

    @Test
    public void allBundledQuestionFilesAreValid() throws Exception {
        File questionsDir = locateQuestionsDir();
        assertTrue("Questions assets directory not found: " + questionsDir.getAbsolutePath(),
                questionsDir.isDirectory());

        File[] files = questionsDir.listFiles((dir, name) -> name.endsWith(".json"));
        assertNotNull(files);
        assertTrue("Expected at least 3 pilot question files", files.length >= 3);

        Set<String> validSubjectIds = new HashSet<>();
        for (Subject s : SubjectCatalog.getAll()) {
            validSubjectIds.add(s.getId());
        }
        Set<String> validDifficulties = new HashSet<>();
        for (Difficulty d : Difficulty.values()) {
            validDifficulties.add(d.getFileSuffix());
        }

        for (File file : files) {
            String name = file.getName();
            String baseName = name.substring(0, name.length() - ".json".length());
            int lastUnderscore = baseName.lastIndexOf('_');
            assertTrue("Invalid filename format: " + name, lastUnderscore > 0);

            String subjectId = baseName.substring(0, lastUnderscore);
            String difficultySuffix = baseName.substring(lastUnderscore + 1);
            assertTrue("Unknown subject id in " + name + ": " + subjectId,
                    validSubjectIds.contains(subjectId));
            assertTrue("Unknown difficulty in " + name + ": " + difficultySuffix,
                    validDifficulties.contains(difficultySuffix));

            String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            JSONObject root = new JSONObject(content);
            JSONArray questions = root.getJSONArray("questions");

            if ("python".equals(subjectId)) {
                assertEquals("Pilot file " + name + " must have 50 questions",
                        50, questions.length());
            } else {
                assertTrue("File " + name + " must not be empty", questions.length() > 0);
            }

            String expectedDiffCode = "-" + difficultySuffix.charAt(0) + "-";
            String expectedPrefix = null;
            Set<String> seenIds = new HashSet<>();
            Set<String> seenNormalizedTexts = new HashSet<>();

            for (int i = 0; i < questions.length(); i++) {
                JSONObject item = questions.getJSONObject(i);
                String id = item.getString("id").trim();
                String text = item.getString("text").trim();
                String explanation = item.getString("explanation").trim();
                int correctIndex = item.getInt("correctIndex");
                JSONArray options = item.getJSONArray("options");

                assertFalse("Empty id in " + name, id.isEmpty());
                assertTrue("Id " + id + " in " + name + " must contain " + expectedDiffCode,
                        id.contains(expectedDiffCode));
                String prefix = id.substring(0, id.indexOf(expectedDiffCode) + expectedDiffCode.length());
                if (expectedPrefix == null) {
                    expectedPrefix = prefix;
                } else {
                    assertEquals("Inconsistent id prefix in " + name, expectedPrefix, prefix);
                }

                assertTrue("Duplicate id " + id + " in " + name, seenIds.add(id));
                assertFalse("Empty question text for " + id, text.isEmpty());
                assertFalse("Empty explanation for " + id, explanation.isEmpty());

                String normalized = text.toLowerCase(Locale.US).replaceAll("\\s+", " ");
                assertTrue("Duplicate question text in " + name + ": " + id,
                        seenNormalizedTexts.add(normalized));

                assertTrue("Invalid correctIndex for " + id,
                        correctIndex >= 0 && correctIndex <= 3);
                assertEquals("Question " + id + " must have 4 options", 4, options.length());

                Set<String> uniqueOptions = new HashSet<>();
                for (int j = 0; j < 4; j++) {
                    String opt = options.getString(j).trim();
                    assertFalse("Empty option in " + id, opt.isEmpty());
                    assertTrue("Duplicate option in " + id + ": " + opt,
                            uniqueOptions.add(opt));
                }
            }
        }
    }

    private static File locateQuestionsDir() {
        File direct = new File("src/main/assets/questions");
        if (direct.isDirectory()) {
            return direct;
        }
        return new File("app/src/main/assets/questions");
    }
}
