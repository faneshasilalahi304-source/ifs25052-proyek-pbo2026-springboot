package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Implementasi {@link AiHttpTransport} memakai {@code java.net.http.HttpClient} bawaan JDK.
 */
public class JdkAiHttpTransport implements AiHttpTransport {

    private final HttpClient client;

    public JdkAiHttpTransport() {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    JdkAiHttpTransport(HttpClient client) {
        this.client = client;
    }

    @Override
    public AiHttpResponse post(String url, Map<String, String> headers, String body, Duration timeout) throws IOException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(timeout)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(builder::header);
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new AiHttpResponse(response.statusCode(), response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Permintaan ke layanan AI terganggu", e);
        }
    }
}
