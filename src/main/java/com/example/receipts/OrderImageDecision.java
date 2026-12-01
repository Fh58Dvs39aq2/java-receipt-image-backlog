package com.example.receipts;

public final class OrderImageDecision {
    private OrderImageDecision() {}

    public static String decide(OrderImageJob job) {
        return job.paid() ? "READY_FOR_FULFILLMENT" : "HOLD_PAYMENT";
    }
}
