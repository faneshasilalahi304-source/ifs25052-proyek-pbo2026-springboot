package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DictionaryWasteClassifierTest {

    @Test
    void classifiesTextViaDictionaryAndRejectsImageOrMiss() {
        DictionaryUseCase dictUseCase = new DictionaryUseCase(
                new DictionaryRepository(),
                Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"))
        );
        dictUseCase.add(new User(1, "admin", "h", "Admin", Role.ADMIN, null),
                "Botol Plastik", List.of("botol air"), WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, "Bilas");

        DictionaryWasteClassifier classifier = new DictionaryWasteClassifier(dictUseCase);
        ClassificationResult hit = classifier.classify(new ClassificationRequest(null, "botol air", "id"));
        assertTrue(hit.isWaste());
        assertEquals(ScanSource.DICTIONARY, hit.source());
        assertEquals(WasteCategory.ANORGANIK, hit.items().get(0).category());

        assertThrows(AiUnavailableException.class, () -> classifier.classify(null));
        assertThrows(AiUnavailableException.class, () -> classifier.classify(
                new ClassificationRequest(new ProcessedImage(new byte[]{1}, "image/jpeg", 10, 10), null, "id")));
        assertThrows(AiUnavailableException.class, () -> classifier.classify(new ClassificationRequest(null, null, "id")));
        assertThrows(AiUnavailableException.class, () -> classifier.classify(new ClassificationRequest(null, "  ", "id")));
        assertThrows(AiUnavailableException.class, () -> classifier.classify(new ClassificationRequest(null, "tidak ada", "id")));
    }
}
