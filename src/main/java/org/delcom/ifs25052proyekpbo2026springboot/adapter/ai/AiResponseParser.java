package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassifiedItem;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mengurai respons JSON OpenAI Chat Completions maupun Anthropic Messages API menjadi {@link ClassificationResult}.
 */
public class AiResponseParser {

    private final ObjectMapper objectMapper;

    public AiResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ClassificationResult parse(String responseBody, ScanSource source) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new AiUnavailableException("AI tidak mengembalikan respons.");
        }
        try {
            JsonNode envelope = objectMapper.readTree(responseBody);
            String combinedText = extractResponseText(envelope);
            String stripped = stripMarkdownFences(combinedText);
            if (stripped.isBlank()) {
                throw new AiUnavailableException("AI tidak mengembalikan teks klasifikasi.");
            }
            JsonNode payload = objectMapper.readTree(stripped);
            if (!payload.isObject()) {
                throw new AiUnavailableException("Format keluaran AI tidak valid.");
            }
            boolean isWaste = payload.path("isWaste").asBoolean(true);
            ImageQuality quality = parseQuality(payload.path("imageQuality").asString("OK"));
            List<ClassifiedItem> items = parseItems(payload.path("items"));
            return new ClassificationResult(isWaste, quality, items, source);
        } catch (JacksonException e) {
            throw new AiUnavailableException("Respons AI tidak dapat diurai.");
        }
    }

    private static String extractResponseText(JsonNode envelope) {
        JsonNode choices = envelope.path("choices");
        if (choices.isArray() && !choices.isEmpty()) {
            JsonNode msgContent = choices.get(0).path("message").path("content");
            if (msgContent.isString()) {
                return msgContent.asString("");
            }
            return extractTextBlocks(msgContent);
        }
        return extractTextBlocks(envelope.path("content"));
    }

    private static String extractTextBlocks(JsonNode contentNode) {
        if (!contentNode.isArray()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode block : contentNode) {
            if ("text".equals(block.path("type").asString(""))) {
                sb.append(block.path("text").asString(""));
            }
        }
        return sb.toString();
    }

    static String stripMarkdownFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            trimmed = firstNewline >= 0 ? trimmed.substring(firstNewline + 1) : trimmed.substring(3);
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private static List<ClassifiedItem> parseItems(JsonNode itemsNode) {
        if (!itemsNode.isArray()) {
            return List.of();
        }
        List<ClassifiedItem> items = new ArrayList<>();
        for (JsonNode itemNode : itemsNode) {
            String label = itemNode.path("label").asString("");
            WasteCategory category = parseEnum(WasteCategory.class, itemNode.path("category").asString(""));
            WasteSubCategory subCategory = parseEnum(WasteSubCategory.class, itemNode.path("subCategory").asString(""));
            double confidence = itemNode.path("confidence").asDouble(0.0);
            String reason = itemNode.path("reason").asString(null);
            items.add(new ClassifiedItem(label, category, subCategory, confidence, reason));
        }
        return items;
    }

    private static ImageQuality parseQuality(String raw) {
        ImageQuality parsed = parseEnum(ImageQuality.class, raw);
        return parsed != null ? parsed : ImageQuality.OK;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> enumType, String value) {
        if (value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
