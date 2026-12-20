package ua.kpi.comsys.vthreads;

/**
 * Зовнішнє оцінне агентство (блокуючий I/O).
 */
@FunctionalInterface
public interface RiskAgency {

    RiskScore assess(CreditRequest request) throws Exception;
}
