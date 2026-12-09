package com.mlbbgamingbuddies.backend.media;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CloudinarySignerTest {

	@Test
	void signsTheSortedParametersFollowedByTheSecret() {
		// Expected values computed independently: printf '<sorted params><secret>' | sha1sum
		assertThat(CloudinarySigner.sign(Map.of("timestamp", "1700000000", "public_id", "mlbb/avatars/user-7"), "test-api-secret"))
				.isEqualTo("7f7508ec224f188054f21db245d82fbf7876aefd");
	}

	@Test
	void parameterOrderOfTheInputDoesNotMatter() {
		Map<String, String> a = new LinkedHashMap<>();
		a.put("timestamp", "1700000000");
		a.put("public_id", "mlbb/avatars/user-7");
		Map<String, String> b = new LinkedHashMap<>();
		b.put("public_id", "mlbb/avatars/user-7");
		b.put("timestamp", "1700000000");

		assertThat(CloudinarySigner.sign(a, "s")).isEqualTo(CloudinarySigner.sign(b, "s"));
	}

	@Test
	void aDifferentSecretOrValueChangesTheSignature() {
		Map<String, String> params = Map.of("public_id", "x", "timestamp", "1");
		String base = CloudinarySigner.sign(params, "secret-a");

		assertThat(CloudinarySigner.sign(params, "secret-b")).isNotEqualTo(base);
		assertThat(CloudinarySigner.sign(Map.of("public_id", "y", "timestamp", "1"), "secret-a")).isNotEqualTo(base);
	}

}
