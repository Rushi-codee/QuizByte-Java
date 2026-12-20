package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;

import com.example.quizbyte.data.question.Subject;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class SubjectSearchHelperTest {

    private final List<Subject> sampleSubjects = Arrays.asList(
            new Subject("java", "Java", "JVM, collections, and concurrency", 0),
            new Subject("javascript", "JavaScript", "DOM, closures, and async JS", 0),
            new Subject("python", "Python", "Data structures and Pythonic idioms", 0),
            new Subject("sql", "SQL", "Queries, joins, and aggregations", 0)
    );

    @Test
    public void filterSubjects_blankQueryReturnsAll() {
        assertEquals(4, SubjectSearchHelper.filterSubjects(sampleSubjects, "").size());
        assertEquals(4, SubjectSearchHelper.filterSubjects(sampleSubjects, "   ").size());
        assertEquals(4, SubjectSearchHelper.filterSubjects(sampleSubjects, null).size());
    }

    @Test
    public void filterSubjects_matchesNameOrDescriptionCaseInsensitively() {
        List<Subject> javaMatches = SubjectSearchHelper.filterSubjects(sampleSubjects, "java");
        assertEquals(2, javaMatches.size());

        List<Subject> descMatches = SubjectSearchHelper.filterSubjects(sampleSubjects, "closures");
        assertEquals(1, descMatches.size());
        assertEquals("javascript", descMatches.get(0).getId());

        List<Subject> noMatches = SubjectSearchHelper.filterSubjects(sampleSubjects, "ruby");
        assertEquals(0, noMatches.size());
    }

    @Test
    public void formatBestScoreLabel_formatsOrShowsNotAttempted() {
        assertEquals("Not Attempted", SubjectSearchHelper.formatBestScoreLabel(null));
        assertEquals("Best: 80%", SubjectSearchHelper.formatBestScoreLabel(80.0));
        assertEquals("Best: 86%", SubjectSearchHelper.formatBestScoreLabel(85.7));
    }
}
