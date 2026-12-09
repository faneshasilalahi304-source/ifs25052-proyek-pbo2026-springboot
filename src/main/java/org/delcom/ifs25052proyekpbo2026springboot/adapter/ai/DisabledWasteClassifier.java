package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;

public class DisabledWasteClassifier implements IWasteClassifier {

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        throw new AiUnavailableException("AI sedang tidak tersedia. Coba Kamus atau pilih jenis sampah secara manual.");
    }
}
