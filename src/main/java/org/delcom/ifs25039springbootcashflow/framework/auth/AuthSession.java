package org.delcom.ifs25039springbootcashflow.framework.auth;

import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;
import jakarta.servlet.http.Cookie;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Sesi login: VaadinSession + HTTP session + cookie (cashflow_uid).
 * Cookie memuat "id.hmac" (ditandatangani) sehingga tidak bisa dipalsukan hanya dengan mengganti id.
 * Flag LOGGED_OUT_KEY mencegah pemulihan sesi setelah logout.
 */
public final class AuthSession {

    private static final String USER_ID_KEY = "cashflow.userId";
    private static final String LOGGED_OUT_KEY = "cashflow.loggedOut";
    private static final String COOKIE_NAME = "cashflow_uid";
    private static final int COOKIE_MAX_AGE = 8 * 60 * 60;
    private static final byte[] SECRET = loadSecret();

    private AuthSession() {
    }

    public static void login(User user) {
        VaadinSession vaadin = VaadinSession.getCurrent();
        vaadin.setAttribute(USER_ID_KEY, user.getId());
        vaadin.setAttribute(LOGGED_OUT_KEY, null);
        WrappedSession http = vaadin.getSession();
        if (http != null) {
            http.setAttribute(USER_ID_KEY, user.getId());
            http.removeAttribute(LOGGED_OUT_KEY);
        }
        writeCookie(sign(user.getId()), COOKIE_MAX_AGE);
    }

    public static void logout() {
        VaadinSession vaadin = VaadinSession.getCurrent();
        if (vaadin != null) {
            vaadin.setAttribute(USER_ID_KEY, null);
            vaadin.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
            WrappedSession http = vaadin.getSession();
            if (http != null) {
                http.removeAttribute(USER_ID_KEY);
                http.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
            }
        }
        writeCookie("", 0);
    }

    /** Pengguna yang sedang login (dipulihkan dari HTTP session / cookie setelah refresh), atau null. */
    public static User currentUser(IUserRepository users) {
        VaadinSession vaadin = VaadinSession.getCurrent();
        if (vaadin == null) {
            return null;
        }
        WrappedSession http = vaadin.getSession();
        if (Boolean.TRUE.equals(vaadin.getAttribute(LOGGED_OUT_KEY))
                || (http != null && Boolean.TRUE.equals(http.getAttribute(LOGGED_OUT_KEY)))) {
            return null;
        }
        Integer id = null;
        if (vaadin.getAttribute(USER_ID_KEY) instanceof Integer value) {
            id = value;
        } else if (http != null && http.getAttribute(USER_ID_KEY) instanceof Integer value) {
            id = value;
        } else {
            id = idFromCookie();
        }
        if (id == null) {
            return null;
        }
        try {
            User user = users.findById(id).orElse(null);
            if (user != null) {
                vaadin.setAttribute(USER_ID_KEY, id);
            }
            return user;
        } catch (DomainException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ cookie

    private static void writeCookie(String value, int maxAge) {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAge);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private static Integer idFromCookie() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return verify(cookie.getValue());
            }
        }
        return null;
    }

    static String sign(int id) {
        return id + "." + hmac(String.valueOf(id));
    }

    static Integer verify(String token) {
        if (token == null) {
            return null;
        }
        int dot = token.indexOf('.');
        if (dot <= 0) {
            return null;
        }
        String idPart = token.substring(0, dot);
        String signature = token.substring(dot + 1);
        if (!MessageDigest.isEqual(hmac(idPart).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            return Integer.valueOf(idPart);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC tidak tersedia", e);
        }
    }

    private static byte[] loadSecret() {
        String configured = System.getenv("SESSION_SECRET");
        if (configured == null || configured.isBlank()) {
            configured = System.getProperty("SESSION_SECRET");
        }
        if (configured != null && !configured.isBlank()) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return random;
    }
}
