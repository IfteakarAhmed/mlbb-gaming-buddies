package com.mlbbgamingbuddies.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

/** Required prod env vars have no defaults: leaving one out must make its property unresolvable. */
class ProdProfileMissingConfigTest {

	private static final Map<String, Object> ALL = Map.of(
			"DB_URL", "jdbc:postgresql://example.invalid/db", "DB_USERNAME", "u", "DB_PASSWORD", "p",
			"GOOGLE_CLIENT_ID", "g", "GOOGLE_CLIENT_SECRET", "s",
			"FRONTEND_ORIGIN", "https://a.example.com", "JWT_SECRET", "x".repeat(40));

	@ParameterizedTest
	@CsvSource({
			"DB_URL,spring.datasource.url",
			"DB_USERNAME,spring.datasource.username",
			"DB_PASSWORD,spring.datasource.password",
			"GOOGLE_CLIENT_ID,spring.security.oauth2.client.registration.google.client-id",
			"GOOGLE_CLIENT_SECRET,spring.security.oauth2.client.registration.google.client-secret",
			"FRONTEND_ORIGIN,app.auth.frontend-url",
			"JWT_SECRET,app.auth.jwt-secret",
	})
	void requiredVarHasNoDefault(String missing, String property) throws IOException {
		assertThat(env(ALL).getProperty(property)).isNotBlank();

		Map<String, Object> without = new java.util.HashMap<>(ALL);
		without.remove(missing);
		assertThatThrownBy(() -> env(without).getProperty(property)).hasMessageContaining(missing);
	}

	private static StandardEnvironment env(Map<String, Object> vars) throws IOException {
		StandardEnvironment env = new StandardEnvironment();
		env.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
		env.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
		for (PropertySource<?> ps : new YamlPropertySourceLoader().load("prod",
				new ClassPathResource("application-prod.yaml"))) {
			env.getPropertySources().addLast(ps);
		}
		env.getPropertySources().addFirst(new MapPropertySource("vars", vars));
		return env;
	}

}
