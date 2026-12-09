package org.delcom.ifs25052proyekpbo2026springboot.domain.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class DomainExceptionTest {

    @Test
    void allExceptionsExtendDomainExceptionWithMessages() {
        assertInstanceOf(DomainException.class, new EntityNotFoundException("e1"));
        assertInstanceOf(DomainException.class, new ValidationException("e2"));
        assertInstanceOf(DomainException.class, new ForbiddenException("e3"));
        assertInstanceOf(DomainException.class, new AiUnavailableException("e4"));
        assertInstanceOf(DomainException.class, new QuotaExceededException("e5"));

        assertEquals("e1", new EntityNotFoundException("e1").getMessage());
        assertEquals("e2", new ValidationException("e2").getMessage());
        assertEquals("e3", new ForbiddenException("e3").getMessage());
        assertEquals("e4", new AiUnavailableException("e4").getMessage());
        assertEquals("e5", new QuotaExceededException("e5").getMessage());
    }
}
