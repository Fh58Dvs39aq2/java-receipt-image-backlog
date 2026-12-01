package com.example.receipts;

public record OrderImageJob(String orderId, boolean paid, String filename, int width, int height) {
    public String queuePayload() {
        return "{\"order_id\":\"" + orderId + "\",\"filename\":\"" + filename
                + "\",\"width\":" + width + ",\"height\":" + height + "}";
    }
}
