package com.example.receipts;

public final class OrderImageDecisionTest {
    public static void main(String[] args) {
        OrderImageJob paid = new OrderImageJob("paid-1", true, "receipt.jpg", 800, 800);
        OrderImageJob unpaid = new OrderImageJob("unpaid-1", false, "receipt.jpg", 800, 800);
        check("READY_FOR_FULFILLMENT", OrderImageDecision.decide(paid));
        check("HOLD_PAYMENT", OrderImageDecision.decide(unpaid));
        System.out.println("OrderImageDecisionTest passed");
    }

    private static void check(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
}
