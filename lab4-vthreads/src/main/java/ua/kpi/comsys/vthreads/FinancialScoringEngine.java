package ua.kpi.comsys.vthreads;

public interface FinancialScoringEngine {

    /**
     * Оцінює кредитну заявку, паралельно опитуючи оцінні агентства.
     *
     * @throws IllegalArgumentException якщо {@code request == null}
     * @throws IllegalStateException    якщо не вдалося отримати відповідь від агентства
     */
    ScoringVerdict evaluateRequest(CreditRequest request);
}
