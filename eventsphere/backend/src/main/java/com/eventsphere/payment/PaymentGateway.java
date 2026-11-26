package com.eventsphere.payment;

/**
 * Payment abstraction. Ship with the mock; add a Stripe/Razorpay implementation
 * (annotated with @ConditionalOnProperty(app.payment.provider=stripe)) for real money.
 */
public interface PaymentGateway {
    record Result(boolean success, String reference, String message) {}
    Result charge(int amountCents, String currency, String idempotencyKey);
    void refund(String reference, int amountCents);
}
