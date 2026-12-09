package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DisabledWasteClassifierTest {

    @Test
    void alwaysThrowsAiUnavailable() {
        DisabledWasteClassifier classifier = new DisabledWasteClassifier();
        AiUnavailableException ex = assertThrows(AiUnavailableException.class,
                () -> classifier.classify(new ClassificationRequest(null, "botol", "id")));
        assertTrue(ex.getMessage().contains("Kamus"));
    }
}
