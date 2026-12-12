package org.visions.ems.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.visions.ems.entity.Role;
import org.visions.ems.entity.User;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "TestSecretKeyForVisionsEmsThatIsAtLeast256BitsLong123456",
            900_000L,
            604_800_000L
    );

    @Test
    void generateAndParseAccessToken_preservesClaims() {
        User user = new User();
        user.setId("user-123");
        user.setEmail("admin@visions-ems.org");
        user.setFullName("Priya Sundaram");
        user.setRole(Role.ADMIN);
        user.setActive(true);

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateAccessToken(principal);

        Claims claims = jwtService.parseToken(token);
        assertThat(claims.getSubject()).isEqualTo("user-123");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.get("email", String.class)).isEqualTo("admin@visions-ems.org");
    }

    @Test
    void parseToken_rejectsTamperedToken() {
        User user = new User();
        user.setId("user-1");
        user.setEmail("a@b.org");
        user.setRole(Role.STUDENT);
        user.setActive(true);

        String token = jwtService.generateAccessToken(new UserPrincipal(user));
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> jwtService.parseToken(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void hashRefreshToken_isDeterministicAndDistinctFromRaw() {
        String raw = jwtService.generateOpaqueRefreshToken();
        String hash1 = jwtService.hashRefreshToken(raw);
        String hash2 = jwtService.hashRefreshToken(raw);

        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).isNotEqualTo(raw);
        assertThat(hash1).hasSize(64);
    }
}
