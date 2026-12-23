package id.rizki.productmanagement.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public static final long TOKEN_LIFETIME_SECONDS = 1800;
    private static final String ISSUER = "product-management";
    private static final Logger log = LogManager.getLogger(JwtService.class);
    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        if (secret.isBlank()) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            secret = Base64.getEncoder().encodeToString(bytes);
            log.info("Using a temporary signing key. Set JWT_SECRET to keep tokens after a restart.");
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must use at least 32 bytes.");
        }

        algorithm = Algorithm.HMAC256(secret);
        verifier = JWT.require(algorithm).withIssuer(ISSUER).withClaimPresence("exp").build();
    }

    public String createToken(Integer userId) {
        Instant now = Instant.now();
        return JWT.create()
                .withIssuer(ISSUER)
                .withSubject(userId.toString())
                .withIssuedAt(now)
                .withExpiresAt(now.plusSeconds(TOKEN_LIFETIME_SECONDS))
                .sign(algorithm);
    }

    public Integer getUserId(String token) {
        return Integer.valueOf(verifier.verify(token).getSubject());
    }
}
