package com.mlbbgamingbuddies.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

import com.mlbbgamingbuddies.backend.auth.AuthProperties;

/** The prod profile binds from env-style properties and hardens defaults (docs off, Secure cookie). */
@SpringBootTest(properties = {
		"spring.profiles.active=prod",
		"DB_URL=jdbc:postgresql://example.invalid/db?sslmode=require",
		"DB_USERNAME=u", "DB_PASSWORD=p",
		"GOOGLE_CLIENT_ID=gid", "GOOGLE_CLIENT_SECRET=gsecret",
		"FRONTEND_ORIGIN=https://app.example.com",
		"JWT_SECRET=prod-secret-prod-secret-prod-secret-0123456789",
		"PORT=9090",
})
@Import(TestcontainersConfiguration.class) // @ServiceConnection overrides the dummy DB_URL
class ProdProfileTest {

	@Autowired
	Environment env;

	@Autowired
	AuthProperties auth;

	@Test
	void bindsFromEnvAndHardensDefaults() {
		assertThat(env.getProperty("server.port")).isEqualTo("9090");
		assertThat(env.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
		assertThat(env.getProperty("spring.security.oauth2.client.registration.google.redirect-uri"))
				.isEqualTo("https://app.example.com/login/oauth2/code/google");
		assertThat(env.getProperty("app.cors.allowed-origins")).isEqualTo("https://app.example.com");
		assertThat(auth.cookieSecure()).isTrue();
		assertThat(auth.frontendUrl()).isEqualTo("https://app.example.com");
	}

}
