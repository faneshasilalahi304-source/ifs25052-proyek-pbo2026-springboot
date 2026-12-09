package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiResponseParserTest {

    private final AiResponseParser parser = new AiResponseParser(new ObjectMapper());

    @Test
    void parsesStandardAndFencedMessagesApiResponse() {
        String envelope = """
                {
                  "content": [
                    {"type": "thinking", "text": "ignored"},
                    {"type": "text", "text": "```json\\n{\\"isWaste\\": true, \\"imageQuality\\": \\"OK\\", "},
                    {"type": "text", "text": "\\"items\\": [{\\"label\\": \\"Botol PET\\", \\"category\\": \\"anorganik\\", \\"subCategory\\": \\"PLASTIK\\", \\"confidence\\": 0.92, \\"reason\\": \\"Botol air\\"}, {\\"label\\": \\"X\\", \\"category\\": \\"UNKNOWN\\", \\"subCategory\\": \\"BAD\\"}, {\\"label\\": \\"Y\\"}]}```"}
                  ]
                }
                """;
        ClassificationResult result = parser.parse(envelope, ScanSource.AI_VISION);
        assertTrue(result.isWaste());
        assertEquals(ImageQuality.OK, result.imageQuality());
        assertEquals(3, result.items().size());
        assertEquals(WasteCategory.ANORGANIK, result.items().get(0).category());
        assertEquals(WasteSubCategory.PLASTIK, result.items().get(0).subCategory());
        assertNull(result.items().get(1).category());
        assertNull(result.items().get(1).subCategory());
        assertNull(result.items().get(2).category());
    }

    @Test
    void handlesNonArrayItemsUnknownQualityAndInvalidPayloads() {
        String missingItems = """
                {"content": [{"type": "text", "text": "{\\"isWaste\\": false, \\"imageQuality\\": \\"TIDAK_VALID\\", \\"items\\": \\"bukan-array\\"}"}]}
                """;
        ClassificationResult r = parser.parse(missingItems, ScanSource.AI_TEXT);
        assertEquals(ImageQuality.OK, r.imageQuality());
        assertTrue(r.items().isEmpty());

        assertThrows(AiUnavailableException.class, () -> parser.parse(null, ScanSource.AI_VISION));
        assertThrows(AiUnavailableException.class, () -> parser.parse("  ", ScanSource.AI_VISION));
        assertThrows(AiUnavailableException.class, () -> parser.parse("{}", ScanSource.AI_VISION));
        assertThrows(AiUnavailableException.class, () -> parser.parse("{\"content\": [{\"type\":\"text\",\"text\":\"   \"}]}", ScanSource.AI_VISION));
        assertThrows(AiUnavailableException.class, () -> parser.parse("{\"content\": [{\"type\":\"text\",\"text\":\"[]\"}]}", ScanSource.AI_VISION));
        assertThrows(AiUnavailableException.class, () -> parser.parse("{\"content\": [{\"type\":\"text\",\"text\":\"{rusak\"}]}", ScanSource.AI_VISION));
        assertEquals("{\"a\":1}", AiResponseParser.stripMarkdownFences("```{\"a\":1}"));
        assertEquals("{\"a\":1}", AiResponseParser.stripMarkdownFences("```json\n{\"a\":1}"));

        String openAiString = """
                {"choices":[{"message":{"content":"{\\"isWaste\\":true,\\"imageQuality\\":\\"OK\\",\\"items\\":[{\\"label\\":\\"Kardus\\",\\"category\\":\\"ANORGANIK\\",\\"subCategory\\":\\"KERTAS\\",\\"confidence\\":0.9}]}"}}]}
                """;
        ClassificationResult openAiRes = parser.parse(openAiString, ScanSource.AI_VISION);
        assertEquals(WasteCategory.ANORGANIK, openAiRes.items().get(0).category());
        assertEquals(WasteSubCategory.KERTAS, openAiRes.items().get(0).subCategory());

        String openAiArray = """
                {"choices":[{"message":{"content":[{"type":"text","text":"{\\"isWaste\\":true,\\"imageQuality\\":\\"OK\\",\\"items\\":[{\\"label\\":\\"Daun\\",\\"category\\":\\"ORGANIK\\",\\"confidence\\":0.85}]}"}]}}]}
                """;
        ClassificationResult openAiArrayRes = parser.parse(openAiArray, ScanSource.AI_TEXT);
        assertEquals(WasteCategory.ORGANIK, openAiArrayRes.items().get(0).category());

        assertThrows(AiUnavailableException.class, () -> parser.parse("{\"choices\":[]}", ScanSource.AI_VISION));
    }
}
