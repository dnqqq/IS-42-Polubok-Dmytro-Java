package ua.kpi.comsys.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WordCounterTest {

    private final WordCounter counter = new WordCounter();

    // ---------- countWords ----------

    @Test
    @DisplayName("countWords: базовий підрахунок")
    void countsBasicWords() {
        Map<String, Integer> result = counter.countWords(List.of("one two two", "three two one"));
        assertEquals(Map.of("one", 2, "two", 3, "three", 1), result);
    }

    @Test
    @DisplayName("countWords: нормалізація регістру")
    void countIsCaseInsensitive() {
        assertEquals(Map.of("java", 3), counter.countWords(List.of("Java JAVA jAvA")));
    }

    @Test
    @DisplayName("countWords: розділювачі й пунктуація")
    void countSplitsOnNonAlphanumeric() {
        Map<String, Integer> result = counter.countWords(List.of("Hello, world! Hello-world; (hello)"));
        assertEquals(Map.of("hello", 3, "world", 2), result);
    }

    @Test
    @DisplayName("countWords: цифри є частиною слова")
    void countKeepsDigits() {
        assertEquals(Map.of("java21", 2, "21", 1), counter.countWords(List.of("Java21 21 java21")));
    }

    @Test
    @DisplayName("countWords: кирилиця є розділювачем")
    void countTreatsCyrillicAsSeparator() {
        assertEquals(Map.of("java", 1, "lab", 1), counter.countWords(List.of("Java привіт lab")));
    }

    @Test
    @DisplayName("countWords: порожні слова ігноруються")
    void countIgnoresEmptyWords() {
        assertEquals(Map.of("a", 1, "b", 1), counter.countWords(List.of("  ,,, a ;; b ...  ")));
    }

    @Test
    @DisplayName("countWords: порожній список, порожні та пробільні рядки")
    void countHandlesEmptyInputs() {
        assertTrue(counter.countWords(List.of()).isEmpty());
        assertTrue(counter.countWords(List.of("", "   ", "!!!")).isEmpty());
    }

    @Test
    @DisplayName("countWords: null-елемент списку пропускається")
    void countSkipsNullLine() {
        assertEquals(Map.of("x", 1), counter.countWords(Arrays.asList("x", null)));
    }

    @Test
    @DisplayName("countWords: слова з кількох рядків об'єднуються")
    void countAggregatesAcrossLines() {
        assertEquals(Map.of("a", 3), counter.countWords(List.of("a", "A", "a")));
    }

    @Test
    @DisplayName("countWords(null) -> IllegalArgumentException")
    void countNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> counter.countWords(null));
    }

    // ---------- getUniqueWords ----------

    @Test
    @DisplayName("getUniqueWords: унікальні слова")
    void uniqueWords() {
        Set<String> result = counter.getUniqueWords(List.of("Red green RED", "blue, green"));
        assertEquals(Set.of("red", "green", "blue"), result);
    }

    @Test
    @DisplayName("getUniqueWords: порожні входи")
    void uniqueWordsEmpty() {
        assertTrue(counter.getUniqueWords(List.of()).isEmpty());
        assertTrue(counter.getUniqueWords(List.of("", " ", "?!")).isEmpty());
    }

    @Test
    @DisplayName("getUniqueWords: null-елемент пропускається")
    void uniqueWordsSkipsNullLine() {
        assertEquals(Set.of("x"), counter.getUniqueWords(Arrays.asList(null, "x")));
    }

    @Test
    @DisplayName("getUniqueWords(null) -> IllegalArgumentException")
    void uniqueWordsNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> counter.getUniqueWords(null));
    }

    @Test
    @DisplayName("Ключі countWords збігаються з getUniqueWords")
    void keysMatchUniqueWords() {
        List<String> lines = List.of("To be, or not to be", "That is the question");
        assertEquals(counter.getUniqueWords(lines), counter.countWords(lines).keySet());
    }
}
