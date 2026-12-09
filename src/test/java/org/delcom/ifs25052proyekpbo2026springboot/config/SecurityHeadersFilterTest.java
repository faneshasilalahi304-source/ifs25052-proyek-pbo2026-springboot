package org.delcom.ifs25052proyekpbo2026springboot.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SecurityHeadersFilterTest {

    @Test
    void setsAllSecurityHeadersOnHttpResponseAndHandlesNonHttpResponse() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter();
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        assertEquals("nosniff", res.getHeader("X-Content-Type-Options"));
        assertEquals("strict-origin-when-cross-origin", res.getHeader("Referrer-Policy"));
        assertEquals("SAMEORIGIN", res.getHeader("X-Frame-Options"));
        assertEquals("camera=(self), microphone=(), geolocation=()", res.getHeader("Permissions-Policy"));
        verify(chain).doFilter(req, res);

        ServletRequest rawReq = mock(ServletRequest.class);
        ServletResponse rawRes = mock(ServletResponse.class);
        filter.doFilter(rawReq, rawRes, chain);
        verify(chain).doFilter(rawReq, rawRes);
    }
}
