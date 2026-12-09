package com.mlbbgamingbuddies.backend.auth;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under {@code app.auth}. */
@ConfigurationProperties("app.auth")
public record AuthProperties(
		String jwtSecret,
		Duration ttl,
		boolean cookieSecure,
		List<String> adminEmails,
		String frontendUrl) {

	public static final String COOKIE_NAME = "mlbb_token";

	public AuthProperties {
		if (ttl == null) {
			ttl = Duration.ofDays(7);
		}
		adminEmails = adminEmails == null ? List.of()
				: adminEmails.stream().map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase).toList();
	}

}
