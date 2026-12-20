package ua.kpi.comsys.vthreads;

/**
 * Підсумковий вердикт скорингу.
 *
 * @param traceId          ідентифікатор транзакції ("TRACE-FIN-" + UUID)
 * @param request          вихідна заявка
 * @param finalScore       фінальний бал (0, якщо клієнт у чорному списку)
 * @param approved         рішення
 * @param processingTimeMs час обробки в мілісекундах
 */
public record ScoringVerdict(String traceId, CreditRequest request, int finalScore,
                             boolean approved, long processingTimeMs) {
}
