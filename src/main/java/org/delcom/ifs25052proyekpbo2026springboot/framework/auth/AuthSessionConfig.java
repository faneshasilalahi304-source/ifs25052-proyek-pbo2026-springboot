package org.delcom.ifs25052proyekpbo2026springboot.framework.auth;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.security.TokenSigner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Menghubungkan konfigurasi {@link TokenSigner}, {@link Clock}, dan flag {@code cookieSecure}
 * dari Spring ke {@link AuthSession}.
 */
@Component
public class AuthSessionConfig {

    public AuthSessionConfig(
            TokenSigner tokenSigner,
            Clock clock,
            @Value("${app.cookie-secure:false}") boolean cookieSecure
    ) {
        AuthSession.configure(tokenSigner, clock, cookieSecure);
    }
}
