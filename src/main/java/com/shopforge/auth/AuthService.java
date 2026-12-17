package com.shopforge.auth;

import com.shopforge.auth.AuthDtos.*;
import com.shopforge.common.ApiException;
import com.shopforge.security.JwtService;
import com.shopforge.user.Role;
import com.shopforge.user.User;
import com.shopforge.user.UserRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final String REFRESH_PREFIX = "refresh:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwt;
    private final StringRedisTemplate redis;

    @Value("${app.jwt.refresh-ttl-days}")
    private long refreshTtlDays;

    @Transactional
    public TokenResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw ApiException.conflict("Email already registered");
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setFullName(r.fullName().trim());
        u.setRole(Role.USER);
        users.save(u);
        return issueTokens(u);
    }

    public TokenResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        authManager.authenticate(new UsernamePasswordAuthenticationToken(email, r.password())); // throws if bad
        return issueTokens(users.findByEmail(email).orElseThrow());
    }

    /** Refresh-token rotation: the old token is deleted atomically (GETDEL), so it cannot be replayed. */
    public TokenResponse refresh(String refreshToken) {
        String userId = redis.opsForValue().getAndDelete(REFRESH_PREFIX + refreshToken);
        if (userId == null) throw ApiException.unauthorized("Invalid refresh token");
        User u = users.findById(UUID.fromString(userId))
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));
        return issueTokens(u);
    }

    public void logout(String refreshToken) {
        redis.delete(REFRESH_PREFIX + refreshToken);
    }

    private TokenResponse issueTokens(User u) {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        redis.opsForValue().set(REFRESH_PREFIX + refresh, u.getId().toString(), Duration.ofDays(refreshTtlDays));
        return new TokenResponse(jwt.createAccessToken(u), refresh, "Bearer", jwt.accessTtlSeconds());
    }
}
