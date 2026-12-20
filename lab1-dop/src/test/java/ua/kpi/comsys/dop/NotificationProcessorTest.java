package ua.kpi.comsys.dop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class NotificationProcessorTest {

    private final NotificationProcessor processor = new NotificationProcessor();

    // ---------- гілки switch ----------

    @Test
    @DisplayName("TextMsg -> шаблон TEXT")
    void processesTextMsg() {
        String expected = """
                Notification: TEXT
                From: Alice
                Message: Hello, world!
                """;
        assertEquals(expected, processor.process(new TextMsg("Alice", "Hello, world!")));
    }

    @Test
    @DisplayName("ImageMsg -> шаблон IMAGE")
    void processesImageMsg() {
        String expected = """
                Notification: IMAGE
                From: Bob
                URL: https://example.com/cat.png (256 KB)
                """;
        assertEquals(expected,
                processor.process(new ImageMsg("Bob", "https://example.com/cat.png", 256)));
    }

    @Test
    @DisplayName("AudioMsg -> шаблон AUDIO")
    void processesAudioMsg() {
        String expected = """
                Notification: AUDIO
                From: Carol
                Duration: 42 seconds
                """;
        assertEquals(expected, processor.process(new AudioMsg("Carol", 42)));
    }

    // ---------- null ----------

    @Test
    @DisplayName("process(null) -> IllegalArgumentException з повідомленням")
    void nullNotificationThrows() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> processor.process(null));
        assertEquals("Notification cannot be null", ex.getMessage());
    }

    // ---------- валідація TextMsg ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void textMsgRejectsInvalidSender(String sender) {
        assertThrows(IllegalArgumentException.class, () -> new TextMsg(sender, "text"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void textMsgRejectsInvalidText(String text) {
        assertThrows(IllegalArgumentException.class, () -> new TextMsg("Alice", text));
    }

    // ---------- валідація ImageMsg ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void imageMsgRejectsInvalidSender(String sender) {
        assertThrows(IllegalArgumentException.class, () -> new ImageMsg(sender, "http://x", 1));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void imageMsgRejectsInvalidUrl(String url) {
        assertThrows(IllegalArgumentException.class, () -> new ImageMsg("Bob", url, 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void imageMsgRejectsNonPositiveSize(int size) {
        assertThrows(IllegalArgumentException.class, () -> new ImageMsg("Bob", "http://x", size));
    }

    // ---------- валідація AudioMsg ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void audioMsgRejectsInvalidSender(String sender) {
        assertThrows(IllegalArgumentException.class, () -> new AudioMsg(sender, 10));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5, Integer.MIN_VALUE})
    void audioMsgRejectsNonPositiveDuration(int duration) {
        assertThrows(IllegalArgumentException.class, () -> new AudioMsg("Carol", duration));
    }

    // ---------- граничні значення та незмінність ----------

    @Test
    @DisplayName("Мінімальні допустимі значення (1) приймаються")
    void boundaryValuesAccepted() {
        assertEquals("Notification: IMAGE\nFrom: B\nURL: u (1 KB)\n",
                processor.process(new ImageMsg("B", "u", 1)));
        assertEquals("Notification: AUDIO\nFrom: C\nDuration: 1 seconds\n",
                processor.process(new AudioMsg("C", 1)));
    }

    @Test
    @DisplayName("Records: equals/hashCode/accessors")
    void recordsAreValueBased() {
        assertEquals(new TextMsg("A", "t"), new TextMsg("A", "t"));
        assertEquals(new TextMsg("A", "t").hashCode(), new TextMsg("A", "t").hashCode());
        assertEquals("A", new TextMsg("A", "t").sender());
        assertEquals(5, new ImageMsg("A", "u", 5).sizeKb());
        assertEquals(7, new AudioMsg("A", 7).durationSeconds());
    }
}
