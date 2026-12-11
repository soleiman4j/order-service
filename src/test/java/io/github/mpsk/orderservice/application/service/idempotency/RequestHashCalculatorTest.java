package io.github.mpsk.orderservice.application.service.idempotency;

import io.github.mpsk.orderservice.application.exception.RequestHashCalculatorException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RequestHashCalculatorTest {

    private static final Long CUSTOMER_ID = 1L;
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final BigDecimal VALID_AMOUNT = new BigDecimal("100.00");

    private final RequestHashCalculator calculator = new RequestHashCalculator();

    @Test
    void shouldProduceSameHashForSameInput() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldProduceDifferentHashForDifferentCustomerId() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));
        var hash2 = calculator.calculate(command(2L, VALID_AMOUNT));

        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldProduceDifferentHashForDifferentTotalAmount() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, new BigDecimal("200.00")));

        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldNormalizeBigDecimalScale() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, new BigDecimal("100.0000")));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldProduceSameHashForSamePayloadDifferentKeys() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT, UUID.randomUUID()));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT, UUID.randomUUID()));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldThrowForNullCommand() {
        assertInvalid(null);
    }

    @Test
    void shouldThrowForNullCustomerId() {
        assertInvalid(command(null, VALID_AMOUNT));
    }

    @Test
    void shouldThrowForZeroCustomerId() {
        assertInvalid(command(0L, VALID_AMOUNT));
    }

    @Test
    void shouldThrowForNegativeCustomerId() {
        assertInvalid(command(-1L, VALID_AMOUNT));
    }

    @Test
    void shouldThrowForNullTotalAmount() {
        assertInvalid(command(CUSTOMER_ID, null));
    }

    @Test
    void shouldThrowForZeroTotalAmount() {
        assertInvalid(command(CUSTOMER_ID, BigDecimal.ZERO));
    }

    @Test
    void shouldThrowForNegativeTotalAmount() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("-100.00")));
    }

    @Test
    void shouldThrowForMoreThanTwoDecimalPlaces() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("100.001")));
    }

    @Test
    void shouldThrowForExcessivePrecision() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("123456789012.00")));
    }

    @Test
    void shouldAcceptMaximumAllowedPrecision() {
        assertDoesNotThrow(() ->
                calculator.calculate(command(CUSTOMER_ID, new BigDecimal("9999999999.99")))
        );
    }

    @Test
    void shouldAcceptMinimumPositiveAmount() {
        assertDoesNotThrow(() ->
                calculator.calculate(command(CUSTOMER_ID, new BigDecimal("0.01")))
        );
    }

    @Test
    void hashShouldBeExactlyRequestHashLengthBytes() {
        var hash = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));

        assertEquals(RequestHash.LENGTH, hash.value().length);
    }

    @Test
    void shouldProduceExpectedHash() {
        var hash = calculator.calculate(command(CUSTOMER_ID, VALID_AMOUNT));

        assertEquals("11a38eda8f10a974f1d283e9405886ad5486b842b78681320a6bc19253c7e179", HexFormat.of().formatHex(hash.value()));
    }

    private static CreateOrderCommand command(Long customerId, BigDecimal amount) {
        return command(customerId, amount, IDEMPOTENCY_KEY);
    }

    private static CreateOrderCommand command(
            Long customerId,
            BigDecimal amount,
            UUID idempotencyKey
    ) {
        return new CreateOrderCommand(customerId, amount, idempotencyKey);
    }

    private void assertInvalid(CreateOrderCommand command) {
        assertThrows(
                RequestHashCalculatorException.class,
                () -> calculator.calculate(command)
        );
    }
}
