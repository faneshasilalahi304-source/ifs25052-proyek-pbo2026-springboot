package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Adapter AI menggunakan endpoint OpenAI-compatible Chat Completions (vision dan teks)
 * dengan pembatas konkurensi {@link Semaphore} serta retry tunggal untuk error sementara (429/529/5xx).
 */
public class OpenAiVisionWasteClassifier implements IWasteClassifier {

    private static final Logger log = LoggerFactory.getLogger(OpenAiVisionWasteClassifier.class);
    private static final String GENERIC_AI_ERROR =
            "AI sedang tidak tersedia. Coba Kamus atau pilih jenis sampah secara manual.";

    private final AiHttpTransport transport;
    private final ObjectMapper objectMapper;
    private final AiResponseParser parser;
    private final String completionsUrl;
    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final int maxTokens;
    private final Semaphore semaphore;
    private final Duration acquireTimeout;
    private final long retryDelayMs;

    public OpenAiVisionWasteClassifier(
            AiHttpTransport transport,
            ObjectMapper objectMapper,
            String endpoint,
            String apiKey,
            String model,
            Duration timeout,
            int maxTokens
    ) {
        this(transport, objectMapper, endpoint, apiKey, model, timeout, maxTokens,
                new Semaphore(4), Duration.ofSeconds(3), 800L);
    }

    OpenAiVisionWasteClassifier(
            AiHttpTransport transport,
            ObjectMapper objectMapper,
            String endpoint,
            String apiKey,
            String model,
            Duration timeout,
            int maxTokens,
            Semaphore semaphore,
            Duration acquireTimeout,
            long retryDelayMs
    ) {
        this.transport = transport;
        this.objectMapper = objectMapper;
        this.parser = new AiResponseParser(objectMapper);
        this.completionsUrl = resolveCompletionsUrl(endpoint);
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = timeout;
        this.maxTokens = maxTokens;
        this.semaphore = semaphore;
        this.acquireTimeout = acquireTimeout;
        this.retryDelayMs = retryDelayMs;
    }

    static String resolveCompletionsUrl(String endpoint) {
        String cleaned = endpoint.trim().replaceAll("/+$", "");
        if (cleaned.endsWith("/chat/completions")) {
            return cleaned;
        }
        return cleaned + "/chat/completions";
    }

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        boolean hasImage = request != null && request.image() != null;
        boolean hasText = request != null && request.text() != null && !request.text().isBlank();
        if (!hasImage && !hasText) {
            throw new AiUnavailableException(GENERIC_AI_ERROR);
        }

        acquireSlot();
        try {
            String requestBody = buildRequestJson(request, hasImage);
            ScanSource source = hasImage ? ScanSource.AI_VISION : ScanSource.AI_TEXT;
            AiHttpResponse response = sendWithRetry(requestBody);
            return parser.parse(response.body(), source);
        } finally {
            semaphore.release();
        }
    }

    private void acquireSlot() {
        try {
            if (!semaphore.tryAcquire(acquireTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new AiUnavailableException("Server sedang sibuk. Coba lagi sebentar atau gunakan Kamus.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException("Server sedang sibuk. Coba lagi sebentar atau gunakan Kamus.");
        }
    }

    private String buildRequestJson(ClassificationRequest request, boolean hasImage) {
        Object userContent;
        if (hasImage) {
            ProcessedImage img = request.image();
            String dataUri = "data:" + img.mediaType() + ";base64,"
                    + Base64.getEncoder().encodeToString(img.bytes());
            Map<String, Object> imageBlock = new LinkedHashMap<>();
            imageBlock.put("type", "image_url");
            imageBlock.put("image_url", Map.of("url", dataUri));
            userContent = List.of(
                    imageBlock,
                    Map.of("type", "text", "text", PromptBuilder.buildImageUserPrompt())
            );
        } else {
            userContent = PromptBuilder.buildTextUserPrompt(request.text());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", maxTokens);
        body.put("temperature", 0.2);
        body.put("messages", List.of(
                Map.of("role", "system", "content", PromptBuilder.buildSystemPrompt()),
                Map.of("role", "user", "content", userContent)
        ));
        return objectMapper.writeValueAsString(body);
    }

    private AiHttpResponse sendWithRetry(String requestBody) {
        Map<String, String> headers = Map.of(
                "Authorization", "Bearer " + apiKey,
                "Content-Type", "application/json"
        );
        AiHttpResponse response = executePost(headers, requestBody);
        int code = response.statusCode();
        if (isRetryable(code)) {
            sleepRetryDelay();
            response = executePost(headers, requestBody);
            code = response.statusCode();
        }
        if (code >= 200 && code < 300) {
            return response;
        }
        if (code == 401 || code == 403) {
            log.error("Otentikasi ke layanan AI ditolak dengan kode status {}", code);
        } else {
            log.warn("Layanan AI mengembalikan kode status {}", code);
        }
        throw new AiUnavailableException(GENERIC_AI_ERROR);
    }

    private AiHttpResponse executePost(Map<String, String> headers, String requestBody) {
        try {
            return transport.post(completionsUrl, headers, requestBody, timeout);
        } catch (IOException e) {
            throw new AiUnavailableException(GENERIC_AI_ERROR);
        }
    }

    private static boolean isRetryable(int statusCode) {
        return statusCode == 429 || statusCode == 529 || statusCode >= 500;
    }

    private void sleepRetryDelay() {
        try {
            Thread.sleep(retryDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException(GENERIC_AI_ERROR);
        }
    }
}
