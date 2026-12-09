package org.delcom.ifs25052proyekpbo2026springboot.domain.port;

import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;

public interface IWasteClassifier {

    ClassificationResult classify(ClassificationRequest request);
}
