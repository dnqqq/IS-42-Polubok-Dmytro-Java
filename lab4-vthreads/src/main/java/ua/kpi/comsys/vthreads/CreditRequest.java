package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;

/**
 * Кредитна заявка. Сувора валідація виконується в компактному конструкторі.
 *
 * @param taxId           ІПН: рівно 10 цифр
 * @param requestedAmount сума в діапазоні [1000.00, 1000000.00] UAH
 * @param termMonths      строк від 1 до 120 місяців
 */
public record CreditRequest(String taxId, BigDecimal requestedAmount, int termMonths) {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1000.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

    public CreditRequest {
        if (taxId == null || !taxId.matches("\\d{10}")) {
            throw new IllegalArgumentException("taxId must consist of exactly 10 digits");
        }
        if (requestedAmount == null
                || requestedAmount.compareTo(MIN_AMOUNT) < 0
                || requestedAmount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("requestedAmount must be in range [1000.00, 1000000.00]");
        }
        if (termMonths < 1 || termMonths > 120) {
            throw new IllegalArgumentException("termMonths must be in range [1, 120]");
        }
    }
}
