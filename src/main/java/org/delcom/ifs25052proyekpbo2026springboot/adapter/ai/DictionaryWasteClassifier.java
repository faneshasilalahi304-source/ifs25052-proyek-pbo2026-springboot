package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassifiedItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;

import java.util.List;
import java.util.Optional;

/**
 * Classifier berbasis Kamus Sampah untuk mode teks fallback/pengujian.
 */
public class DictionaryWasteClassifier implements IWasteClassifier {

    private final DictionaryUseCase dictionaryUseCase;

    public DictionaryWasteClassifier(DictionaryUseCase dictionaryUseCase) {
        this.dictionaryUseCase = dictionaryUseCase;
    }

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        if (request == null || request.image() != null || request.text() == null || request.text().isBlank()) {
            throw new AiUnavailableException("AI sedang tidak tersedia. Coba Kamus atau pilih jenis sampah secara manual.");
        }
        Optional<DictionaryEntry> match = dictionaryUseCase.lookup(request.text());
        if (match.isEmpty()) {
            throw new AiUnavailableException("AI sedang tidak tersedia. Coba Kamus atau pilih jenis sampah secara manual.");
        }
        DictionaryEntry entry = match.get();
        return new ClassificationResult(
                true,
                ImageQuality.OK,
                List.of(new ClassifiedItem(entry.getName(), entry.getCategory(), entry.getSubCategory(), 1.0, entry.getTip())),
                ScanSource.DICTIONARY
        );
    }
}
