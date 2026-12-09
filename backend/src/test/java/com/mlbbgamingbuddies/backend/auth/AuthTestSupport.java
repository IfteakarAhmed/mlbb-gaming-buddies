package com.mlbbgamingbuddies.backend.auth;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Set;

import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

import jakarta.servlet.http.Cookie;

/** Helpers for forging users and tokens in tests. */
final class AuthTestSupport {

	static final String SECRET = "test-secret-test-secret-test-secret-0123456789";

	private AuthTestSupport() {
	}

	static User user(String sub, String email, Role... roles) {
		User u = new User(sub, email, "Name " + sub, null, Instant.now());
		u.setRoles(Set.of(roles), Instant.now());
		return u;
	}

	static AuthProperties props(String secret) {
		return new AuthProperties(secret, Duration.ofDays(7), true, List.of(), "http://localhost:5173");
	}

	/** A service signing with the given secret at the given instant. */
	static JwtService serviceAt(String secret, Instant now) {
		return new JwtService(props(secret), Clock.fixed(now, ZoneOffset.UTC));
	}

	/**
	 * Adds a matching XSRF-TOKEN cookie and X-XSRF-TOKEN header, like the SPA does. Deliberately not spring-security-test's
	 * csrf(), which permanently swaps the CsrfFilter's token repository for every later test sharing the context.
	 */
	static MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
		String token = java.util.UUID.randomUUID().toString();
		return request.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
	}

	static String b64(String json) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
	}

	static String unsignedToken(long userId) {
		long exp = Instant.now().plusSeconds(3600).getEpochSecond();
		return b64("{\"alg\":\"none\"}") + "." + b64("{\"iss\":\"mlbb-gaming-buddies\",\"sub\":\"" + userId
				+ "\",\"exp\":" + exp + "}") + ".";
	}

	/** Keeps header and signature but swaps in a payload for another user. */
	static String withPayloadFor(String validToken, long otherUserId) {
		String[] parts = validToken.split("\\.");
		String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
				.replaceAll("\"sub\":\"\\d+\"", "\"sub\":\"" + otherUserId + "\"");
		return parts[0] + "." + b64(payload) + "." + parts[2];
	}

}
