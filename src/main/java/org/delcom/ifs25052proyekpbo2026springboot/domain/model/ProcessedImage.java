package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

public record ProcessedImage(byte[] bytes, String mediaType, int width, int height) {
}
