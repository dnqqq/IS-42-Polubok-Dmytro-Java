package ua.kpi.comsys.collections;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Частотний аналізатор тексту.
 *
 * <p>Словом вважається послідовність буквено-цифрових символів латиниці.
 * Слова приводяться до нижнього регістру, порожні слова ігноруються.
 */
public class WordCounter {

    /** Роздільник: усе, що не є латинською літерою або цифрою. */
    private static final String SEPARATOR_REGEX = "[^a-zA-Z0-9]+";

    /**
     * Підраховує кількість входжень кожного слова.
     *
     * @param textLines рядки тексту
     * @return відображення «слово -> кількість входжень» (у порядку першої появи)
     * @throws IllegalArgumentException якщо {@code textLines == null}
     */
    public Map<String, Integer> countWords(List<String> textLines) {
        requireNotNull(textLines);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String line : textLines) {
            for (String word : split(line)) {
                counts.merge(word, 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * Повертає множину унікальних слів.
     *
     * @param textLines рядки тексту
     * @return множина унікальних слів (у порядку першої появи)
     * @throws IllegalArgumentException якщо {@code textLines == null}
     */
    public Set<String> getUniqueWords(List<String> textLines) {
        requireNotNull(textLines);
        Set<String> words = new LinkedHashSet<>();
        for (String line : textLines) {
            words.addAll(split(line));
        }
        return words;
    }

    private static void requireNotNull(List<String> textLines) {
        if (textLines == null) {
            throw new IllegalArgumentException("textLines cannot be null");
        }
    }

    /** Розбиває рядок на слова нижнього регістру; null-рядок дає порожній список. */
    private static List<String> split(String line) {
        if (line == null) {
            return List.of();
        }
        return java.util.Arrays.stream(line.toLowerCase(Locale.ROOT).split(SEPARATOR_REGEX))
                .filter(word -> !word.isEmpty())
                .toList();
    }
}
