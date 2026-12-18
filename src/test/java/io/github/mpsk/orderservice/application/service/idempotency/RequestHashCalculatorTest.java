package io.github.mpsk.orderservice.application.service.idempotency;

import io.github.mpsk.orderservice.application.exception.RequestHashCalculatorException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RequestHashCalculatorTest {

    private static final Long CUSTOMER_ID = 1L;
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final BigDecimal VALID_UNIT_PRICE = new BigDecimal("100.00");
    private static final int VALID_QUANTITY = 1;

    private final RequestHashCalculator calculator = new RequestHashCalculator();

    @Test
    void shouldProduceSameHashForSameInput() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldProduceDifferentHashForDifferentCustomerId() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));
        var hash2 = calculator.calculate(command(2L, VALID_UNIT_PRICE, VALID_QUANTITY));

        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldProduceDifferentHashForDifferentItems() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, new BigDecimal("200.00"), VALID_QUANTITY));

        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldNormalizeBigDecimalScale() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, new BigDecimal("100.0000"), VALID_QUANTITY));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldProduceSameHashForSamePayloadDifferentKeys() {
        var hash1 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY, UUID.randomUUID()));
        var hash2 = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY, UUID.randomUUID()));

        assertEquals(hash1, hash2);
    }

    @Test
    void shouldThrowForNullCommand() {
        assertInvalid(null);
    }

    @Test
    void shouldThrowForNullCustomerId() {
        assertInvalid(command(null, VALID_UNIT_PRICE, VALID_QUANTITY));
    }

    @Test
    void shouldThrowForZeroCustomerId() {
        assertInvalid(command(0L, VALID_UNIT_PRICE, VALID_QUANTITY));
    }

    @Test
    void shouldThrowForNegativeCustomerId() {
        assertInvalid(command(-1L, VALID_UNIT_PRICE, VALID_QUANTITY));
    }

    @Test
    void shouldThrowForNullItems() {
        assertInvalid(new CreateOrderCommand(CUSTOMER_ID, null, IDEMPOTENCY_KEY));
    }

    @Test
    void shouldThrowForEmptyItems() {
        assertInvalid(new CreateOrderCommand(CUSTOMER_ID, List.of(), IDEMPOTENCY_KEY));
    }

    @Test
    void shouldThrowForNullProductId() {
        assertInvalid(commandWithProduct(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY, null));
    }

    @Test
    void shouldThrowForZeroProductId() {
        assertInvalid(commandWithProduct(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY, 0L));
    }

    @Test
    void shouldThrowForNegativeProductId() {
        assertInvalid(commandWithProduct(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY, -1L));
    }

    @Test
    void shouldThrowForNullQuantity() {
        assertInvalid(commandWithNullQuantity(CUSTOMER_ID, VALID_UNIT_PRICE));
    }

    @Test
    void shouldThrowForZeroQuantity() {
        assertInvalid(command(CUSTOMER_ID, VALID_UNIT_PRICE, 0));
    }

    @Test
    void shouldThrowForNegativeQuantity() {
        assertInvalid(command(CUSTOMER_ID, VALID_UNIT_PRICE, -1));
    }

    @Test
    void shouldThrowForNullUnitPrice() {
        assertInvalid(command(CUSTOMER_ID, null, VALID_QUANTITY));
    }

    @Test
    void shouldThrowForZeroUnitPrice() {
        assertInvalid(command(CUSTOMER_ID, BigDecimal.ZERO, VALID_QUANTITY));
    }

    @Test
    void shouldThrowForNegativeUnitPrice() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("-100.00"), VALID_QUANTITY));
    }

    @Test
    void shouldThrowForMoreThanTwoDecimalPlaces() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("100.001"), VALID_QUANTITY));
    }

    @Test
    void shouldThrowForExcessivePrecision() {
        assertInvalid(command(CUSTOMER_ID, new BigDecimal("123456789012.00"), VALID_QUANTITY));
    }

    @Test
    void shouldAcceptMaximumAllowedPrecision() {
        assertDoesNotThrow(() ->
                calculator.calculate(command(CUSTOMER_ID, new BigDecimal("9999999999.99"), VALID_QUANTITY))
        );
    }

    @Test
    void shouldAcceptMinimumPositiveAmount() {
        assertDoesNotThrow(() ->
                calculator.calculate(command(CUSTOMER_ID, new BigDecimal("0.01"), VALID_QUANTITY))
        );
    }

    @Test
    void hashShouldBeExactlyRequestHashLengthBytes() {
        var hash = calculator.calculate(command(CUSTOMER_ID, VALID_UNIT_PRICE, VALID_QUANTITY));

        assertEquals(RequestHash.LENGTH, hash.value().length);
    }

    @Test
    void shouldProduceExpectedHash() {
        RequestHashCalculator calculator = new RequestHashCalculator();
        CreateOrderCommand command = new CreateOrderCommand(
                1L,
                List.of(
                        new CreateOrderCommand.OrderItemCommand(1L, 1, new BigDecimal("100.00"))
                ),
                IDEMPOTENCY_KEY
        );

        var hash = calculator.calculate(command);

        assertEquals("7ef4d659bdc09696a58600c1c1573f5e9411696858930548d689872c595211ae", HexFormat.of().formatHex(hash.value()));
    }

    private static CreateOrderCommand command(Long customerId, BigDecimal unitPrice, int quantity) {
        return command(customerId, unitPrice, quantity, IDEMPOTENCY_KEY);
    }

    private static CreateOrderCommand command(
            Long customerId,
            BigDecimal unitPrice,
            int quantity,
            UUID idempotencyKey
    ) {
        return new CreateOrderCommand(
                customerId,
                List.of(new CreateOrderCommand.OrderItemCommand(1L, quantity, unitPrice)),
                idempotencyKey
        );
    }

    private static CreateOrderCommand commandWithProduct(
            Long customerId,
            BigDecimal unitPrice,
            int quantity,
            Long productId
    ) {
        return new CreateOrderCommand(
                customerId,
                List.of(new CreateOrderCommand.OrderItemCommand(productId, quantity, unitPrice)),
                IDEMPOTENCY_KEY
        );
    }

    private static CreateOrderCommand commandWithNullQuantity(
            Long customerId,
            BigDecimal unitPrice
    ) {
        return new CreateOrderCommand(
                customerId,
                List.of(new CreateOrderCommand.OrderItemCommand(1L, null, unitPrice)),
                IDEMPOTENCY_KEY
        );
    }

    private void assertInvalid(CreateOrderCommand command) {
        assertThrows(
                RequestHashCalculatorException.class,
                () -> calculator.calculate(command)
        );
    }
}
