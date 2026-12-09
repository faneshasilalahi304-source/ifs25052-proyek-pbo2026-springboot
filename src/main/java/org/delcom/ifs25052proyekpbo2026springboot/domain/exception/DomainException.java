package org.delcom.ifs25052proyekpbo2026springboot.domain.exception;

/**
 * Kelas dasar seluruh exception terstruktur pada lapisan domain dan use case.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
