package com.example.receipts;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final String key;
    private final HttpClient http;
    private final String baseUrl = "https://api.infrai.cc/v1";

    public InfraiClient(String key) {
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public String publish(String queue, String payload, String idempotencyKey) throws Exception {
        return request("POST", "/queue/publish", "{\"queue\":\"" + queue
                + "\",\"payload\":" + payload + ",\"idempotency_key\":\""
                + idempotencyKey + "\"}");
    }

    public String consume(String queue) throws Exception {
        return request("POST", "/queue/consume", "{\"queue\":\"" + queue
                + "\",\"max_messages\":1,\"visibility_timeout\":60}");
    }

    public String upload(String filename, String fileBase64, String idempotencyKey) throws Exception {
        return request("POST", "/image/upload", "{\"file\":\"" + fileBase64
                + "\",\"filename\":\"" + filename + "\",\"idempotency_key\":\""
                + idempotencyKey + "\"}");
    }

    public String resize(String image, int width, int height, String idempotencyKey) throws Exception {
        return request("POST", "/image/resize", "{\"image\":\"" + image
                + "\",\"width\":" + width + ",\"height\":" + height
                + ",\"fit\":\"inside\",\"enlarge\":false,\"format\":\"jpeg\",\"store\":true"
                + ",\"idempotency_key\":\"" + idempotencyKey + "\"}");
    }

    private String request(String method, String path, String body) throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response;
            try {
                response = http.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (IOException | InterruptedException e) {
                throw e;
            }
            String envelope = response.body();
            if (response.statusCode() == 429 && attempt < 2) {
                String retryAfter = response.headers().firstValue("Retry-After").orElse("");
                long delay = retryAfter.isBlank() ? (long) Math.pow(2, attempt) * 250L : parseRetryAfter(retryAfter);
                Thread.sleep(delay);
                continue;
            }
            if (!envelope.contains("\"ok\":true")) {
                String code = extract(envelope, "code");
                throw new InfraiError(code, envelope, response.statusCode());
            }
            if (response.statusCode() >= 500) throw new IOException("server response " + response.statusCode());
            return envelope;
        }
        throw new IOException("retry limit reached");
    }

    private static long parseRetryAfter(String value) {
        try { return Math.max(0L, Long.parseLong(value.trim()) * 1000L); }
        catch (NumberFormatException ignored) { return 250L; }
    }

    private static String extract(String json, String field) {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "UNKNOWN";
        int value = start + marker.length();
        int end = json.indexOf('"', value);
        return end < 0 ? "UNKNOWN" : json.substring(value, end);
    }
}
