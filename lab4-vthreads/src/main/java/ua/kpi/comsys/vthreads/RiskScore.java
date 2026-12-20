package ua.kpi.comsys.vthreads;

/**
 * Відповідь оцінного агентства.
 *
 * @param agencyName    назва агентства
 * @param score         кредитний рейтинг (300–850)
 * @param isBlacklisted чи перебуває клієнт у чорному списку
 */
public record RiskScore(String agencyName, int score, boolean isBlacklisted) {
}
