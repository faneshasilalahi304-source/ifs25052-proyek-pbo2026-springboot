package org.delcom.ifs25052proyekpbo2026springboot.domain.port;

import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;

public interface IImageProcessor {

    ProcessedImage process(byte[] raw);

    ProcessedImage processProfile(byte[] raw);

    ProcessedImage thumbnail(ProcessedImage image, int maxSide);
}
