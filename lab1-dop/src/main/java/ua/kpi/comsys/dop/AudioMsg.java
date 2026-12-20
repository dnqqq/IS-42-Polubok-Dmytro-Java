package ua.kpi.comsys.dop;

/**
 * Аудіоповідомлення.
 *
 * @param sender          відправник
 * @param durationSeconds тривалість у секундах
 */
public record AudioMsg(String sender, int durationSeconds) implements Notification {

    public AudioMsg {
        if (sender == null || sender.isBlank()) {
            throw new IllegalArgumentException("Sender cannot be null or blank");
        }
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duration must be greater than 0");
        }
    }
}
