package com.eventsphere.payment;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    @Override public Result charge(int amountCents, String currency, String idempotencyKey) {
        return new Result(true, "mock_" + UUID.randomUUID(), "ok");
    }
    @Override public void refund(String reference, int amountCents) { /* no-op */ }
}
