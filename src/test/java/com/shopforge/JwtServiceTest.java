package com.shopforge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopforge.security.AuthUser;
import com.shopforge.security.JwtService;
import com.shopforge.user.Role;
import com.shopforge.user.User;
import io.jsonwebtoken.JwtException;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET =
            Base64.getEncoder().encodeToString("unit-test-only-secret-unit-test-only-secret".getBytes());

    private User user() {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail("a@b.com");
        u.setRole(Role.ADMIN);
        return u;
    }

    @Test
    void roundTripKeepsIdentityAndRole() {
        JwtService jwt = new JwtService(SECRET, 15);
        User u = user();
        AuthUser parsed = jwt.parse(jwt.createAccessToken(u));
        assertThat(parsed.id()).isEqualTo(u.getId());
        assertThat(parsed.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, 15);
        String token = jwt.createAccessToken(user());
        assertThatThrownBy(() -> jwt.parse(token + "x")).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1);
        assertThatThrownBy(() -> jwt.parse(jwt.createAccessToken(user()))).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretIsRefused() {
        String weak = Base64.getEncoder().encodeToString("short".getBytes());
        assertThatThrownBy(() -> new JwtService(weak, 15)).isInstanceOf(IllegalStateException.class);
    }
}
