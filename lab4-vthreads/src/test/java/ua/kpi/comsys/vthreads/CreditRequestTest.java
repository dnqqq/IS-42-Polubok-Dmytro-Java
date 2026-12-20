package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CreditRequestTest {

    private static final BigDecimal OK_AMOUNT = new BigDecimal("1000.00");

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "123456789", "12345678901", "12345abcde", " 123456789", "123456789 "})
    void invalidTaxIdRejected(String taxId) {
        assertThrows(IllegalArgumentException.class, () -> new CreditRequest(taxId, OK_AMOUNT, 12));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "999.99", "-5000", "1000000.01", "99999999"})
    void invalidAmountRejected(String amount) {
        assertThrows(IllegalArgumentException.class,
                () -> new CreditRequest("1234567890", new BigDecimal(amount), 12));
    }

    @Test
    void nullAmountRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CreditRequest("1234567890", null, 12));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 121, Integer.MAX_VALUE, Integer.MIN_VALUE})
    void invalidTermRejected(int term) {
        assertThrows(IllegalArgumentException.class, () -> new CreditRequest("1234567890", OK_AMOUNT, term));
    }

    @Test
    void boundaryValuesAccepted() {
        assertDoesNotThrow(() -> new CreditRequest("0000000000", new BigDecimal("1000.00"), 1));
        assertDoesNotThrow(() -> new CreditRequest("9999999999", new BigDecimal("1000000.00"), 120));
    }
}
