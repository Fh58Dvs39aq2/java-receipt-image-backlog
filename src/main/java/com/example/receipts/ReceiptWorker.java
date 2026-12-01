package com.example.receipts;

public final class ReceiptWorker {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        InfraiClient infrai = new InfraiClient(key);
        OrderImageJob job = new OrderImageJob("order-1042", true, "receipt-1042.jpg", 1200, 1200);
        String queue = "receipt-image-backlog";
        System.out.println("published=" + infrai.publish(queue, job.queuePayload(), job.orderId()));
        System.out.println("consumed=" + infrai.consume(queue));
        String uploaded = infrai.upload(job.filename(), "base64-receipt-bytes", job.orderId() + "-upload");
        String resized = infrai.resize(uploaded, job.width(), job.height(), job.orderId() + "-resize");
        System.out.println("order=" + job.orderId() + " state=" + OrderImageDecision.decide(job));
        System.out.println("receipt=" + resized);
    }
}
