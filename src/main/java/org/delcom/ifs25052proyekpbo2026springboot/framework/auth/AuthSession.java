package org.delcom.ifs25052proyekpbo2026springboot.framework.auth;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Mengelola status autentikasi di {@link VaadinSession} dan cookie bertanda tangan
 * HMAC-SHA256 ({@code pilahpintar_auth}, masa berlaku 8 jam).
 */
public final class AuthSession {

    public static final String USER_KEY = "auth.user";
    public static final String LOGGED_OUT_KEY = "auth.loggedOut";
    public static final String AUTH_COOKIE = "pilahpintar_auth";
    private static final int COOKIE_MAX_AGE_SECONDS = 8 * 60 * 60;

    private static volatile TokenSigner tokenSigner = new TokenSigner(
            "pilahpintar-default-test-signing-key-32bytes".getBytes(StandardCharsets.UTF_8));
    private static volatile Clock clock = Clock.system(ZoneId.of("Asia/Jakarta"));
    private static volatile boolean cookieSecure = false;

    private AuthSession() {
    }

    public static void configure(TokenSigner signer, Clock appClock, boolean secure) {
        if (signer != null) {
            tokenSigner = signer;
        }
        if (appClock != null) {
            clock = appClock;
        }
        cookieSecure = secure;
    }

    public static void login(User user) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(USER_KEY, user);
            session.setAttribute(LOGGED_OUT_KEY, null);
        }
        String token = tokenSigner.sign(user.getId(), clock.instant().plusSeconds(COOKIE_MAX_AGE_SECONDS));
        writeAuthCookie(token, COOKIE_MAX_AGE_SECONDS);
    }

    public static void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(USER_KEY, null);
            session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        }
        writeAuthCookie("", 0);
    }

    public static Optional<User> getUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        return Optional.ofNullable((User) session.getAttribute(USER_KEY));
    }

    // Memulihkan sesi dari cookie bertanda tangan apabila VaadinSession kosong (kecuali setelah logout).
    public static Optional<User> resolveUser(IUserRepository userRepository) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null && Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
            return Optional.empty();
        }
        Optional<User> current = getUser();
        if (current.isPresent()) {
            return current;
        }
        OptionalInt cookieUserId = readAndVerifyAuthCookie();
        if (cookieUserId.isEmpty()) {
            return Optional.empty();
        }
        Optional<User> restored = userRepository.findById(cookieUserId.getAsInt());
        if (restored.isEmpty()) {
            writeAuthCookie("", 0);
            return Optional.empty();
        }
        if (session != null) {
            session.setAttribute(USER_KEY, restored.get());
        }
        return restored;
    }

    private static void writeAuthCookie(String value, int maxAgeSeconds) {
        VaadinResponse response = VaadinResponse.getCurrent();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(AUTH_COOKIE, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(maxAgeSeconds);
        response.addCookie(cookie);
    }

    private static OptionalInt readAndVerifyAuthCookie() {
        VaadinRequest request = VaadinRequest.getCurrent();
        if (request == null || request.getCookies() == null) {
            return OptionalInt.empty();
        }
        for (Cookie cookie : request.getCookies()) {
            if (AUTH_COOKIE.equals(cookie.getName())) {
                OptionalInt verified = tokenSigner.verify(cookie.getValue(), clock.instant());
                if (verified.isEmpty()) {
                    writeAuthCookie("", 0);
                }
                return verified;
            }
        }
        return OptionalInt.empty();
    }
}
